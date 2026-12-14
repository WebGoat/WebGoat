/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.tracks;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

/**
 * A path in the small YAML file a teacher shares with a class:
 *
 * <pre>
 * title: Team workshop
 * description: The six lessons we go through together.
 * lessons:
 *   - SqlInjection
 *   - CrossSiteScripting
 * </pre>
 *
 * <p>The file comes from outside, so it is read with the safe constructor (plain maps, lists and
 * strings only, never Java objects) and with limits on its size, aliases and nesting.
 *
 * @param title shown as the name of the path
 * @param description optional one-line pitch, may be {@code null}
 * @param lessons lesson ids, in order, without duplicates
 */
public record TrackFile(String title, String description, List<String> lessons) {

  static final int MAX_BYTES = 16 * 1024;
  static final int MAX_TITLE = 80;
  static final int MAX_DESCRIPTION = 300;
  static final int MAX_LESSONS = 100;

  /** A lesson id is a Java class name. */
  private static final Pattern LESSON_ID = Pattern.compile("[A-Za-z][A-Za-z0-9_]{0,63}");

  /** Why a file was refused; the shell shows the label {@code path.import.error.<code>}. */
  public static class InvalidTrackFile extends Exception {
    private final String code;

    InvalidTrackFile(String code) {
      super(code);
      this.code = code;
    }

    public String code() {
      return code;
    }
  }

  static TrackFile parse(byte[] bytes) throws InvalidTrackFile {
    if (bytes.length > MAX_BYTES) {
      throw new InvalidTrackFile("too.large");
    }
    Object document;
    try {
      document = yaml().load(new String(bytes, StandardCharsets.UTF_8));
    } catch (YAMLException | ClassCastException e) {
      throw new InvalidTrackFile("not.yaml");
    }
    if (!(document instanceof Map<?, ?> fields)) {
      throw new InvalidTrackFile("not.yaml");
    }
    return fromFields(fields);
  }

  private static TrackFile fromFields(Map<?, ?> fields) throws InvalidTrackFile {
    var title = text(fields.get("title"), MAX_TITLE);
    if (title == null) {
      throw new InvalidTrackFile("title");
    }
    var description = text(fields.get("description"), MAX_DESCRIPTION);
    if (!(fields.get("lessons") instanceof List<?> entries) || entries.isEmpty()) {
      throw new InvalidTrackFile("lessons");
    }
    if (entries.size() > MAX_LESSONS) {
      throw new InvalidTrackFile("too.many.lessons");
    }
    var lessons = new ArrayList<String>();
    for (var entry : entries) {
      if (!(entry instanceof String id) || !LESSON_ID.matcher(id.strip()).matches()) {
        throw new InvalidTrackFile("lessons");
      }
      if (!lessons.contains(id.strip())) {
        lessons.add(id.strip());
      }
    }
    return new TrackFile(title, description, List.copyOf(lessons));
  }

  /**
   * The file a student imports. It is read back with {@link #parse(byte[])} before it is handed
   * out, so an exported file can always be imported.
   */
  String toYaml() throws InvalidTrackFile {
    var fields = new LinkedHashMap<String, Object>();
    fields.put("title", title);
    if (description != null) {
      fields.put("description", description);
    }
    fields.put("lessons", lessons);
    var options = new DumperOptions();
    options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
    options.setIndicatorIndent(2);
    options.setIndentWithIndicator(true);
    options.setWidth(Integer.MAX_VALUE);
    var yaml =
        "# A WebGoat path. Import it on the start page:\n"
            + "# \"Got a path file from your teacher?\"\n"
            + new Yaml(options).dump(fields);
    var check = parse(yaml.getBytes(StandardCharsets.UTF_8));
    if (!check.equals(this)) {
      throw new InvalidTrackFile("not.yaml");
    }
    return yaml;
  }

  /**
   * Checks a path that was put together in the admin panel against the same rules as a file.
   *
   * @return the path, with the title and description on one line and duplicate lessons removed
   */
  static TrackFile of(String title, String description, List<String> lessons)
      throws InvalidTrackFile {
    var fields = new LinkedHashMap<String, Object>();
    fields.put("title", title);
    fields.put("description", description);
    fields.put("lessons", lessons);
    return fromFields(fields);
  }

  /** A single line of text, at most {@code max} characters; {@code null} when missing or empty. */
  private static String text(Object value, int max) throws InvalidTrackFile {
    if (value == null) {
      return null;
    }
    if (!(value instanceof String string)) {
      throw new InvalidTrackFile("not.yaml");
    }
    var line = string.strip().replaceAll("\\s+", " ");
    if (line.length() > max) {
      throw new InvalidTrackFile("too.long");
    }
    return line.isEmpty() ? null : line;
  }

  private static Yaml yaml() {
    var options = new LoaderOptions();
    options.setAllowDuplicateKeys(false);
    options.setMaxAliasesForCollections(10);
    options.setNestingDepthLimit(10);
    options.setCodePointLimit(MAX_BYTES);
    return new Yaml(new SafeConstructor(options));
  }
}
