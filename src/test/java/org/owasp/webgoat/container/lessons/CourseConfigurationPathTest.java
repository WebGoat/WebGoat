/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.lessons;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.TrackedMapping;
import org.owasp.webgoat.lessons.csrf.CSRFFeedback;
import org.owasp.webgoat.lessons.passwordreset.SimpleMailAssignment;
import org.owasp.webgoat.lessons.webgoatintroduction.MailAssignment;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

class CourseConfigurationPathTest {

  static class OneMapping implements AssignmentEndpoint {
    @PostMapping("/lesson/answer")
    public AttackResult answer() {
      return null;
    }

    @GetMapping("/lesson/data")
    public String data() {
      return "";
    }
  }

  static class TrackedFirst implements AssignmentEndpoint {
    @TrackedMapping
    @PostMapping("/lesson/flag")
    public AttackResult flag() {
      return null;
    }

    @PostMapping("/lesson/flag/message")
    public AttackResult message() {
      return null;
    }
  }

  static class TrackedLast implements AssignmentEndpoint {
    @PostMapping("/lesson/a")
    public AttackResult a() {
      return null;
    }

    @PostMapping("/lesson/b")
    public AttackResult b() {
      return null;
    }

    @TrackedMapping
    @PostMapping(path = "/lesson/z")
    public AttackResult z() {
      return null;
    }
  }

  static class NotMarked implements AssignmentEndpoint {
    @PostMapping("/lesson/one")
    public AttackResult one() {
      return null;
    }

    @PostMapping("/lesson/two")
    public AttackResult two() {
      return null;
    }
  }

  static class MarkedTwice implements AssignmentEndpoint {
    @TrackedMapping
    @PostMapping("/lesson/one")
    public AttackResult one() {
      return null;
    }

    @TrackedMapping
    @PostMapping("/lesson/two")
    public AttackResult two() {
      return null;
    }
  }

  @Test
  @DisplayName("an assignment with one mapping that returns an AttackResult has its path")
  void oneMapping() {
    assertThat(CourseConfiguration.pathOf(OneMapping.class, "/WebGoat"))
        .isEqualTo("/WebGoat/lesson/answer");
  }

  @Test
  @DisplayName("with several mappings, the marked one is the path, wherever it is in the class")
  void markedMapping() {
    assertThat(CourseConfiguration.pathOf(TrackedFirst.class, "")).isEqualTo("/lesson/flag");
    assertThat(CourseConfiguration.pathOf(TrackedLast.class, "")).isEqualTo("/lesson/z");
  }

  @Test
  @DisplayName("several mappings without exactly one mark stop WebGoat from starting")
  void ambiguousMappings() {
    assertThatThrownBy(() -> CourseConfiguration.pathOf(NotMarked.class, ""))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("@TrackedMapping")
        .hasMessageContaining("/lesson/one, /lesson/two");
    assertThatThrownBy(() -> CourseConfiguration.pathOf(MarkedTwice.class, ""))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("Mark exactly one");
  }

  @Test
  @DisplayName("every assignment of WebGoat has one path, the same on every platform")
  @SuppressWarnings("unchecked")
  void everyAssignment() throws Exception {
    // The assignments WebGoat creates: controllers, not their shared base classes.
    var scanner = new ClassPathScanningCandidateComponentProvider(false);
    scanner.addIncludeFilter(
        (reader, factory) ->
            new AssignableTypeFilter(AssignmentEndpoint.class).match(reader, factory)
                && (reader.getAnnotationMetadata().hasAnnotation(RestController.class.getName())
                    || reader.getAnnotationMetadata().hasAnnotation(Controller.class.getName())));
    Map<String, String> paths = new HashMap<>();
    for (var candidate : scanner.findCandidateComponents("org.owasp.webgoat.lessons")) {
      var type = (Class<? extends AssignmentEndpoint>) Class.forName(candidate.getBeanClassName());
      paths.put(type.getSimpleName(), CourseConfiguration.pathOf(type, "/WebGoat"));
    }

    assertThat(paths).hasSizeGreaterThan(100);
    assertThat(paths)
        .containsEntry(CSRFFeedback.class.getSimpleName(), "/WebGoat/csrf/feedback")
        .containsEntry(
            SimpleMailAssignment.class.getSimpleName(), "/WebGoat/PasswordReset/simple-mail")
        .containsEntry(MailAssignment.class.getSimpleName(), "/WebGoat/WebGoat/mail/send");
  }
}
