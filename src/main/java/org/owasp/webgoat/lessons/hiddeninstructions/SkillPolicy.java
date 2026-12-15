/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.hiddeninstructions;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.owasp.webgoat.lessons.hiddeninstructions.UnicodeInspector.Kind;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

/**
 * The SkillShelf publishing policy the learner writes in assignment 4. Parsed with SnakeYAML's
 * {@link SafeConstructor}; only the keys below are read.
 */
public record SkillPolicy(
    Set<Kind> reject, boolean emojiException, HiddenMarkdown hiddenMarkdown, boolean copyDisplayed) {

  /** What happens to HTML comments and link reference definitions on upload. */
  public enum HiddenMarkdown {
    KEEP,
    STRIP,
    REJECT
  }

  static final int MAX_LENGTH = 4096;

  public static final String DEFAULT_YAML =
      """
      upload:
        reject: []              # tags, zero-width, bidi, bidi-marks, variation-selectors
        emoji-exception: false  # true: allow those code points inside an emoji sequence
        hidden-markdown: keep   # keep | strip | reject  (HTML comments, [//]: # (...))
      copy:
        source: separate        # separate: the author's copy text | displayed: the bytes on the page
      """;

  public SkillPolicy {
    reject = reject.isEmpty() ? EnumSet.noneOf(Kind.class) : EnumSet.copyOf(reject);
  }

  /** Thrown for YAML that is not a usable policy. */
  public static class InvalidPolicyException extends Exception {
    public InvalidPolicyException(String message) {
      super(message);
    }
  }

  /** The policy plus notes about ignored keys. */
  public record Parsed(SkillPolicy policy, List<String> notes) {}

  public static Parsed parse(String yaml) throws InvalidPolicyException {
    if (yaml == null || yaml.isBlank()) {
      throw new InvalidPolicyException("the policy is empty");
    }
    if (yaml.length() > MAX_LENGTH) {
      throw new InvalidPolicyException("the policy is longer than " + MAX_LENGTH + " characters");
    }
    Object root;
    try {
      root = new Yaml(new SafeConstructor(new LoaderOptions())).load(yaml);
    } catch (YAMLException e) {
      throw new InvalidPolicyException("the policy is not valid YAML");
    }
    if (!(root instanceof Map<?, ?> top) || !(top.get("upload") instanceof Map<?, ?> upload)) {
      throw new InvalidPolicyException("the policy needs a top-level \"upload:\" section");
    }
    List<String> notes = new ArrayList<>();
    top.keySet().stream()
        .filter(k -> !Set.of("upload", "copy").contains(k))
        .forEach(k -> notes.add("ignored unknown key \"" + k + "\""));
    upload.keySet().stream()
        .filter(k -> !Set.of("reject", "emoji-exception", "hidden-markdown").contains(k))
        .forEach(k -> notes.add("ignored unknown key \"upload." + k + "\""));

    Set<Kind> reject = EnumSet.noneOf(Kind.class);
    Object rawReject = upload.get("reject");
    if (rawReject instanceof List<?> list) {
      for (Object item : list) {
        Kind kind = Kind.fromYaml(word(item, ""));
        if (kind == null) {
          throw new InvalidPolicyException(
              "unknown kind \""
                  + item
                  + "\": use tags, zero-width, bidi, bidi-marks or variation-selectors");
        }
        reject.add(kind);
      }
    } else if (rawReject != null) {
      throw new InvalidPolicyException("reject must be a list such as [tags, zero-width]");
    }
    boolean emoji =
        switch (word(upload.get("emoji-exception"), "false")) {
          case "true", "yes" -> true;
          case "false", "no" -> false;
          default -> throw new InvalidPolicyException("emoji-exception must be true or false");
        };
    HiddenMarkdown hidden =
        switch (word(upload.get("hidden-markdown"), "keep")) {
          case "keep" -> HiddenMarkdown.KEEP;
          case "strip" -> HiddenMarkdown.STRIP;
          case "reject" -> HiddenMarkdown.REJECT;
          default ->
              throw new InvalidPolicyException(
                  "hidden-markdown must be \"keep\", \"strip\" or \"reject\"");
        };
    boolean displayed = false;
    Object copy = top.get("copy");
    if (copy instanceof Map<?, ?> copyMap) {
      copyMap.keySet().stream()
          .filter(k -> !"source".equals(k))
          .forEach(k -> notes.add("ignored unknown key \"copy." + k + "\""));
      displayed =
          switch (word(copyMap.get("source"), "separate")) {
            case "displayed" -> true;
            case "separate" -> false;
            default ->
                throw new InvalidPolicyException(
                    "copy.source must be \"displayed\" or \"separate\"");
          };
    } else if (copy != null) {
      throw new InvalidPolicyException("copy must be a section with a \"source:\" key");
    }
    return new Parsed(new SkillPolicy(reject, emoji, hidden, displayed), notes);
  }

  private static String word(Object value, String fallback) {
    return value == null ? fallback : String.valueOf(value).trim().toLowerCase(Locale.ROOT);
  }
}
