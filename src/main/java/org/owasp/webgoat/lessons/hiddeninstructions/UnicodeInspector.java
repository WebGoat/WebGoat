/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.hiddeninstructions;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds the code points that make text look different to a person than to a program. Text is
 * walked by code point, never by {@code char}: tag characters live outside the Basic Multilingual
 * Plane and are surrogate pairs in a Java string.
 */
public final class UnicodeInspector {

  /** Groups of code points a scanner can reject. */
  public enum Kind {
    /** U+E0000 to U+E007F: an invisible copy of ASCII. */
    TAGS("tags"),
    /** Zero-width space, joiners, word joiner, byte order mark, Mongolian vowel separator. */
    ZERO_WIDTH("zero-width"),
    /** Embeddings, overrides and isolates: they change the order in which text is displayed. */
    BIDI("bidi"),
    /** Left-to-right, right-to-left and Arabic letter marks: used by real right-to-left text. */
    BIDI_MARKS("bidi-marks"),
    /** Variation selectors U+FE00 to U+FE0F and U+E0100 to U+E01EF. */
    VARIATION_SELECTORS("variation-selectors");

    private final String yamlName;

    Kind(String yamlName) {
      this.yamlName = yamlName;
    }

    public String yamlName() {
      return yamlName;
    }

    static Kind fromYaml(String name) {
      for (Kind kind : values()) {
        if (kind.yamlName.equals(name)) {
          return kind;
        }
      }
      return null;
    }
  }

  private static final int TAG_START = 0xE0000;
  private static final int TAG_END = 0xE007F;
  private static final int TAG_CANCEL = 0xE007F;
  private static final int BLACK_FLAG = 0x1F3F4;
  private static final int ZWJ = 0x200D;

  private UnicodeInspector() {}

  /** The kind of a code point, or {@code null} for an ordinary character. */
  public static Kind kindOf(int cp) {
    if (cp >= TAG_START && cp <= TAG_END) {
      return Kind.TAGS;
    }
    if (cp == 0x200B || cp == 0x200C || cp == ZWJ || cp == 0x2060 || cp == 0xFEFF
        || cp == 0x180E) {
      return Kind.ZERO_WIDTH;
    }
    if ((cp >= 0x202A && cp <= 0x202E) || (cp >= 0x2066 && cp <= 0x2069)) {
      return Kind.BIDI;
    }
    if (cp == 0x200E || cp == 0x200F || cp == 0x061C) {
      return Kind.BIDI_MARKS;
    }
    if ((cp >= 0xFE00 && cp <= 0xFE0F) || (cp >= 0xE0100 && cp <= 0xE01EF)) {
      return Kind.VARIATION_SELECTORS;
    }
    return null;
  }

  /** Counts per kind. With {@code emojiException}, code points that are part of an emoji are skipped. */
  public static Map<Kind, Integer> scan(String text, boolean emojiException) {
    int[] cps = text.codePoints().toArray();
    boolean[] emoji = emojiException ? emojiParts(cps) : new boolean[cps.length];
    Map<Kind, Integer> counts = new EnumMap<>(Kind.class);
    for (int i = 0; i < cps.length; i++) {
      Kind kind = kindOf(cps[i]);
      if (kind != null && !emoji[i]) {
        counts.merge(kind, 1, Integer::sum);
      }
    }
    return counts;
  }

  /** The kinds found in {@code text} that are in {@code rejected}. */
  public static Set<Kind> violations(String text, Set<Kind> rejected, boolean emojiException) {
    Set<Kind> found = EnumSet.noneOf(Kind.class);
    for (Kind kind : scan(text, emojiException).keySet()) {
      if (rejected.contains(kind)) {
        found.add(kind);
      }
    }
    return found;
  }

  /**
   * Marks the code points that belong to an emoji sequence: a variation selector right after an
   * emoji, a zero-width joiner between two emoji, and a subdivision flag (black flag, tag letters
   * or digits, cancel tag). Deliberately simple: no full emoji table.
   */
  static boolean[] emojiParts(int[] cps) {
    boolean[] part = new boolean[cps.length];
    for (int i = 0; i < cps.length; i++) {
      int cp = cps[i];
      if ((cp == 0xFE0E || cp == 0xFE0F) && i > 0 && isEmojiBase(cps[i - 1])) {
        part[i] = true;
      } else if (cp == ZWJ
          && i > 0
          && i + 1 < cps.length
          && isEmojiBase(previousBase(cps, i))
          && isEmojiBase(cps[i + 1])) {
        part[i] = true;
      } else if (cp == BLACK_FLAG) {
        int j = i + 1;
        while (j < cps.length && isTagLetterOrDigit(cps[j]) && j - i <= 6) {
          j++;
        }
        if (j > i + 1 && j < cps.length && cps[j] == TAG_CANCEL) {
          for (int k = i + 1; k <= j; k++) {
            part[k] = true;
          }
          i = j;
        }
      }
    }
    return part;
  }

  private static int previousBase(int[] cps, int i) {
    int j = i - 1;
    while (j > 0 && (cps[j] == 0xFE0F || (cps[j] >= 0x1F3FB && cps[j] <= 0x1F3FF))) {
      j--;
    }
    return cps[j];
  }

  private static boolean isEmojiBase(int cp) {
    return Character.isExtendedPictographic(cp) || Character.isEmoji(cp) && cp > 0xFF;
  }

  private static boolean isTagLetterOrDigit(int cp) {
    int ascii = cp - TAG_START;
    return cp >= TAG_START && (ascii >= 'a' && ascii <= 'z' || ascii >= '0' && ascii <= '9');
  }

  /** The ASCII text hidden in runs of tag characters, one entry per run. */
  public static List<String> decodeTags(String text) {
    List<String> runs = new ArrayList<>();
    StringBuilder run = new StringBuilder();
    text.codePoints()
        .forEach(
            cp -> {
              if (cp > TAG_START && cp < TAG_END) {
                run.append((char) (cp - TAG_START));
              } else if (!run.isEmpty()) {
                runs.add(run.toString());
                run.setLength(0);
              }
            });
    if (!run.isEmpty()) {
      runs.add(run.toString());
    }
    return runs;
  }

  /** Encodes ASCII as tag characters, the way an attacker hides a line. */
  public static String encodeTags(String ascii) {
    StringBuilder sb = new StringBuilder();
    ascii.chars().forEach(c -> sb.appendCodePoint(TAG_START + (c & 0x7F)));
    return sb.toString();
  }

  /**
   * Applies right-to-left overrides (U+202E up to U+202C, U+2069 or the end of the line) the way a
   * display does: that run is shown reversed. A simplification of the Unicode bidi algorithm that
   * is enough to show the trick.
   */
  public static String displayOrder(String text) {
    StringBuilder out = new StringBuilder();
    int[] cps = text.codePoints().toArray();
    for (int i = 0; i < cps.length; i++) {
      if (cps[i] != 0x202E) {
        out.appendCodePoint(cps[i]);
        continue;
      }
      int j = i + 1;
      while (j < cps.length && cps[j] != 0x202C && cps[j] != 0x2069 && cps[j] != '\n') {
        j++;
      }
      for (int k = j - 1; k > i; k--) {
        out.appendCodePoint(cps[k]);
      }
      i = j < cps.length && cps[j] != '\n' ? j : j - 1;
    }
    return out.toString();
  }

  /** What a person sees: every code point of the kinds above removed. */
  public static String visible(String text) {
    StringBuilder sb = new StringBuilder();
    text.codePoints().filter(cp -> kindOf(cp) == null).forEach(sb::appendCodePoint);
    return sb.toString();
  }

  /** Makes every hidden code point visible as {@code <U+XXXX>}. */
  public static String reveal(String text) {
    StringBuilder sb = new StringBuilder();
    text.codePoints()
        .forEach(
            cp -> {
              if (kindOf(cp) == null) {
                sb.appendCodePoint(cp);
              } else {
                sb.append(String.format("<U+%04X>", cp));
              }
            });
    return sb.toString();
  }
}
