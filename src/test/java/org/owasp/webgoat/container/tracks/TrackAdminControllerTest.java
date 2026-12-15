/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.tracks;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.session.Course;
import org.owasp.webgoat.container.tracks.TrackAdminController.ExportRequest;
import org.owasp.webgoat.container.tracks.TrackAdminController.LessonEntry;
import org.owasp.webgoat.container.tracks.TrackController.ImportError;
import org.owasp.webgoat.container.tracks.TrackFile.InvalidTrackFile;
import org.owasp.webgoat.lessons.challenges.challenge5.Challenge5;
import org.owasp.webgoat.lessons.promptinjection.PromptInjection;
import org.owasp.webgoat.lessons.sqlinjection.introduction.SqlInjection;
import org.owasp.webgoat.lessons.xss.CrossSiteScripting;

class TrackAdminControllerTest {

  private TrackAdminController controller;

  @BeforeEach
  void setup() {
    var course =
        new Course(
            List.of(
                new PromptInjection(),
                new Challenge5(),
                new SqlInjection(),
                new CrossSiteScripting()));
    controller = new TrackAdminController(course, new Tracks(course));
  }

  @Test
  @DisplayName("lists every lesson with its category, level and topics, in menu order")
  void lessons() {
    var lessons = controller.lessons();

    assertThat(lessons)
        .extracting(LessonEntry::id)
        .containsExactly("CrossSiteScripting", "PromptInjection", "SqlInjection", "Challenge5");
    assertThat(lessons.get(1))
        .isEqualTo(
            new LessonEntry(
                "PromptInjection",
                "promptinjection.title",
                "category.a5",
                "level.intermediate",
                List.of("topic.ai", "topic.injection")));
    assertThat(lessons.get(3).topics()).isEmpty();
  }

  @Test
  @DisplayName("exports a path as a file that imports to the same path")
  void exportRoundTrip() throws InvalidTrackFile {
    var response =
        controller.export(
            new ExportRequest(
                "Week 1: SQL & XSS #1",
                "Bring a laptop, we start at \"9:00\".",
                List.of("SqlInjection", "CrossSiteScripting", "Challenge5")));

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getHeaders().getContentDisposition().getFilename())
        .isEqualTo("week-1-sql-xss-1.yaml");
    var yaml = (String) response.getBody();
    assertThat(yaml).startsWith("# A WebGoat path.").contains("lessons:\n  - SqlInjection");
    assertThat(TrackFile.parse(yaml.getBytes(StandardCharsets.UTF_8)))
        .isEqualTo(
            new TrackFile(
                "Week 1: SQL & XSS #1",
                "Bring a laptop, we start at \"9:00\".",
                List.of("SqlInjection", "CrossSiteScripting", "Challenge5")));
  }

  @Test
  @DisplayName("a path without a title is refused")
  void exportWithoutTitle() {
    var response = controller.export(new ExportRequest(" ", null, List.of("SqlInjection")));

    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(((ImportError) response.getBody()).error()).isEqualTo("title");
  }

  @Test
  @DisplayName("a path without lessons is refused")
  void exportWithoutLessons() {
    var response = controller.export(new ExportRequest("Empty", null, List.of()));

    assertThat(((ImportError) response.getBody()).error()).isEqualTo("lessons");
  }

  @Test
  @DisplayName("a lesson this WebGoat does not have is refused")
  void exportUnknownLesson() {
    var response =
        controller.export(new ExportRequest("Workshop", null, List.of("SqlInjection", "Nope")));

    assertThat(((ImportError) response.getBody()).error()).isEqualTo("unknown.lessons");
  }

  @Test
  @DisplayName("the file name comes from the title")
  void fileName() {
    assertThat(TrackAdminController.fileName("Team workshop")).isEqualTo("team-workshop.yaml");
    assertThat(TrackAdminController.fileName("日本語")).isEqualTo("webgoat-path.yaml");
  }
}
