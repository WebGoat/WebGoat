/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.Lesson;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.util.ClassUtils;

class LessonBrowserTestCoverageTest {

  private static final Path BROWSER_TESTS =
      Path.of("src", "it", "java", "org", "owasp", "webgoat", "playwright", "webgoat", "lessons");

  /** Lessons without an assignment. */
  private static final Set<String> NO_ASSIGNMENTS = Set.of("ChallengeIntro");

  @Test
  @DisplayName("every lesson with an assignment has a browser test")
  void everyLessonHasBrowserTest() throws IOException {
    var scanner = new ClassPathScanningCandidateComponentProvider(false);
    scanner.addIncludeFilter(new AssignableTypeFilter(Lesson.class));
    var lessons =
        scanner.findCandidateComponents("org.owasp.webgoat.lessons").stream()
            .map(lesson -> ClassUtils.getShortName(lesson.getBeanClassName()))
            .collect(Collectors.toSet());
    assertThat(lessons).hasSizeGreaterThan(40).containsAll(NO_ASSIGNMENTS);

    var tests = new StringBuilder();
    try (var files = Files.walk(BROWSER_TESTS)) {
      for (var file : files.filter(f -> f.toString().endsWith("UITest.java")).toList()) {
        tests.append(Files.readString(file));
      }
    }

    // A browser test opens a lesson by its name, such as "HttpBasics".
    assertThat(lessons)
        .filteredOn(lesson -> !NO_ASSIGNMENTS.contains(lesson))
        .allSatisfy(lesson -> assertThat(tests).contains("\"" + lesson + "\""));
  }
}
