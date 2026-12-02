/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

class LessonHtmlTest {

  private static final Pattern COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);

  /** Elements that have content, written as {@code <script ... />}. */
  private static final Pattern SELF_CLOSED =
      Pattern.compile(
          "<(script|style|textarea|select|button|title|iframe|div|span|form|table|p|a|i|label|ul|li)"
              + "\\b(?:\"[^\"]*\"|'[^']*'|[^\"'<>])*/>",
          Pattern.CASE_INSENSITIVE);

  @Test
  @DisplayName("elements with content have a closing tag")
  void elementsAreNotSelfClosed() throws IOException {
    // Browsers ignore the slash, so for example <script ... /> hides the rest of the lesson.
    var lessons =
        new PathMatchingResourcePatternResolver().getResources("classpath*:lessons/**/html/*.html");
    assertThat(lessons).isNotEmpty();

    List<String> selfClosed = new ArrayList<>();
    for (var lesson : lessons) {
      var html = lesson.getContentAsString(StandardCharsets.UTF_8);
      SELF_CLOSED
          .matcher(COMMENT.matcher(html).replaceAll(""))
          .results()
          .forEach(tag -> selfClosed.add(lesson.getFilename() + ": " + tag.group()));
    }

    assertThat(selfClosed).isEmpty();
  }
}
