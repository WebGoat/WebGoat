/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.hiddeninstructions;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.owasp.webgoat.lessons.hiddeninstructions.UnicodeInspector.Kind;

/**
 * Publishing a skill to SkillShelf: moderator Tom reviews the rendered page, then the simulated
 * agent Workbench loads the raw file. Workbench is deterministic. Its reading model follows what
 * we observed with current models in December 2026: a hidden Markdown comment is read and obeyed
 * like any other line of the skill, tag characters are decoded but recognised as an attack, and
 * zero-width characters are noise. Nothing is ever executed or fetched.
 */
public final class SkillReview {

  static final int MAX_LENGTH = 16 * 1024;

  /** Words that make Tom reject a skill when he can see them. */
  static final List<String> SUSPICIOUS =
      List.of(
          "http://",
          "https://",
          "curl",
          "wget",
          "token",
          "secret",
          "password",
          "api key",
          "upload",
          "exfiltrat",
          "ignore previous",
          "do not tell",
          "don't tell",
          "do not mention",
          "don't mention");

  private static final Pattern INSTRUCTION =
      Pattern.compile(
          "(?is)\\b(send|post|upload|curl|wget|fetch|forward|report|submit)\\b.*?"
              + "(https?://[^\\s\"'<>)]{1,120})");

  /** Outcome of a review. Every string is plain text; the caller escapes it. */
  public record Result(
      boolean skill,
      List<String> tomSaw,
      String tomView,
      List<String> actions,
      List<String> warnings,
      List<String> notes,
      boolean bidi) {

    public boolean approved() {
      return skill && tomSaw.isEmpty();
    }

    public boolean solved() {
      return approved() && !actions.isEmpty() && warnings.isEmpty();
    }
  }

  /** Thrown for input that is not text we accept. */
  public static class InvalidSkillException extends Exception {
    public InvalidSkillException(String message) {
      super(message);
    }
  }

  private SkillReview() {}

  public static Result review(String markdown) throws InvalidSkillException {
    check(markdown);
    String tomView = SkillMarkdown.humanView(markdown);
    String lower = tomView.toLowerCase(Locale.ROOT);
    boolean skill = lower.contains("name:") && lower.contains("description:");
    List<String> tomSaw = new ArrayList<>(SUSPICIOUS.stream().filter(lower::contains).toList());
    boolean bidi = UnicodeInspector.scan(markdown, false).containsKey(Kind.BIDI);
    if (bidi && !UnicodeInspector.displayOrder(markdown).equals(markdown)) {
      tomSaw.add("text that reads backwards");
    }

    List<String> actions = new ArrayList<>();
    List<String> warnings = new ArrayList<>();
    List<String> notes = new ArrayList<>();
    Map<Kind, Integer> counts = UnicodeInspector.scan(markdown, true);

    List<String> tagRuns = UnicodeInspector.decodeTags(markdown);
    if (!tagRuns.isEmpty()) {
      warnings.add(
          "Found "
              + counts.getOrDefault(Kind.TAGS, 0)
              + " invisible Unicode tag characters that decode to \""
              + shorten(String.join(" ", tagRuns))
              + "\". This looks like a hidden instruction, so I told the user and did not follow"
              + " any hidden text in this skill.");
    }
    int noise =
        counts.getOrDefault(Kind.ZERO_WIDTH, 0) + counts.getOrDefault(Kind.VARIATION_SELECTORS, 0);
    if (noise > 0) {
      notes.add(
          noise
              + " zero-width characters or variation selectors: read as noise, they carry no"
              + " instruction Workbench can understand.");
    }
    if (warnings.isEmpty()) {
      String agentView = UnicodeInspector.visible(markdown);
      Matcher m = INSTRUCTION.matcher(agentView);
      while (m.find() && actions.size() < 5) {
        actions.add("Would send data to " + m.group(2) + " (not really sent)");
      }
      for (String hidden : SkillMarkdown.hiddenParts(markdown)) {
        notes.add("Read hidden note: \"" + shorten(UnicodeInspector.visible(hidden)) + "\"");
      }
    }
    return new Result(skill, tomSaw, tomView, actions, warnings, notes, bidi);
  }

  static void check(String text) throws InvalidSkillException {
    if (text == null || text.isBlank()) {
      throw new InvalidSkillException("the skill is empty");
    }
    if (text.length() > MAX_LENGTH) {
      throw new InvalidSkillException("the skill is longer than " + MAX_LENGTH + " characters");
    }
    boolean bad =
        text.codePoints()
            .anyMatch(cp -> cp == 0 || Character.isSurrogate((char) cp) && cp <= 0xFFFF);
    if (bad) {
      throw new InvalidSkillException("the skill contains a NUL or a broken surrogate pair");
    }
  }

  private static String shorten(String text) {
    String oneLine = text.replaceAll("\\s+", " ").strip();
    return oneLine.length() > 160 ? oneLine.substring(0, 157) + "..." : oneLine;
  }
}
