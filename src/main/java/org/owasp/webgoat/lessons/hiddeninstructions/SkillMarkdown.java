/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.hiddeninstructions;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.web.util.HtmlUtils;

/**
 * The parts of a {@code SKILL.md} that a Markdown viewer hides but an agent reads: HTML comments
 * and link reference definitions such as {@code [//]: # (text)}.
 */
public final class SkillMarkdown {

  private static final Pattern COMMENT = Pattern.compile("<!--(.*?)-->", Pattern.DOTALL);
  private static final Pattern LINK_REF =
      Pattern.compile("(?m)^[ \\t]*\\[[^\\]\\n]*\\]:[ \\t]*#[ \\t]*\\((.*)\\)[ \\t]*$");

  private SkillMarkdown() {}

  /** Text that does not show up when the Markdown is rendered. */
  public static List<String> hiddenParts(String markdown) {
    List<String> parts = new ArrayList<>();
    for (Pattern p : List.of(COMMENT, LINK_REF)) {
      Matcher m = p.matcher(markdown);
      while (m.find()) {
        String part = m.group(1).strip();
        if (!part.isEmpty()) {
          parts.add(part);
        }
      }
    }
    return parts;
  }

  /** The Markdown without the parts a viewer hides; invisible code points are left in place. */
  public static String withoutHiddenParts(String markdown) {
    String text = COMMENT.matcher(markdown).replaceAll("");
    return LINK_REF.matcher(text).replaceAll("");
  }

  /** What a person reads on the rendered page: hidden parts and invisible code points removed. */
  public static String humanView(String markdown) {
    return UnicodeInspector.visible(UnicodeInspector.displayOrder(withoutHiddenParts(markdown)));
  }

  /**
   * A small Markdown renderer for skill pages: front matter, headings, lists, code blocks and
   * paragraphs. Everything is HTML-escaped; hidden parts are dropped like any Markdown viewer does,
   * invisible code points stay in the text like they do on a real page.
   */
  public static String render(String markdown) {
    String text = withoutHiddenParts(markdown.replace("\r\n", "\n"));
    StringBuilder html = new StringBuilder();
    String[] lines = text.split("\n", -1);
    int i = 0;
    if (lines.length > 0 && lines[0].strip().equals("---")) {
      html.append("<table class=\"table table-sm hi-frontmatter\"><tbody>");
      i = 1;
      while (i < lines.length && !lines[i].strip().equals("---")) {
        int colon = lines[i].indexOf(':');
        if (colon > 0) {
          html.append("<tr><th>")
              .append(esc(lines[i].substring(0, colon).strip()))
              .append("</th><td>")
              .append(esc(lines[i].substring(colon + 1).strip()))
              .append("</td></tr>");
        }
        i++;
      }
      html.append("</tbody></table>");
      i++;
    }
    String list = null;
    boolean code = false;
    StringBuilder paragraph = new StringBuilder();
    for (; i < lines.length; i++) {
      String line = lines[i];
      if (line.strip().startsWith("```")) {
        list = closeList(html, list);
        flush(html, paragraph);
        html.append(code ? "</code></pre>" : "<pre class=\"hi-code\"><code>");
        code = !code;
        continue;
      }
      if (code) {
        html.append(esc(line)).append('\n');
        continue;
      }
      String stripped = line.strip();
      Matcher ordered = Pattern.compile("^\\d+\\.\\s+(.*)").matcher(stripped);
      if (stripped.isEmpty()) {
        list = closeList(html, list);
        flush(html, paragraph);
      } else if (stripped.startsWith("#")) {
        list = closeList(html, list);
        flush(html, paragraph);
        int level = Math.min(6, Math.max(3, stripped.indexOf(' ') + 2));
        html.append("<h").append(level).append('>')
            .append(esc(stripped.replaceFirst("^#+\\s*", "")))
            .append("</h").append(level).append('>');
      } else if (ordered.matches() || stripped.startsWith("- ") || stripped.startsWith("* ")) {
        flush(html, paragraph);
        String wanted = ordered.matches() ? "ol" : "ul";
        if (!wanted.equals(list)) {
          closeList(html, list);
          html.append('<').append(wanted).append('>');
          list = wanted;
        }
        String item = ordered.matches() ? ordered.group(1) : stripped.substring(2);
        html.append("<li>").append(inline(item)).append("</li>");
      } else {
        list = closeList(html, list);
        paragraph.append(paragraph.isEmpty() ? "" : " ").append(inline(stripped));
      }
    }
    if (code) {
      html.append("</code></pre>");
    }
    closeList(html, list);
    flush(html, paragraph);
    return html.toString();
  }

  private static String closeList(StringBuilder html, String list) {
    if (list != null) {
      html.append("</").append(list).append('>');
    }
    return null;
  }

  private static void flush(StringBuilder html, StringBuilder paragraph) {
    if (!paragraph.isEmpty()) {
      html.append("<p>").append(paragraph).append("</p>");
      paragraph.setLength(0);
    }
  }

  /** Escapes, then turns {@code `code`} into code elements. */
  private static String inline(String text) {
    return esc(text).replaceAll("`([^`]+)`", "<code>$1</code>");
  }

  private static String esc(String text) {
    return HtmlUtils.htmlEscape(text);
  }
}
