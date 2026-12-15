/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.tracks;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.AllArgsConstructor;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.Topic;
import org.owasp.webgoat.container.session.Course;
import org.owasp.webgoat.container.tracks.TrackController.ImportError;
import org.owasp.webgoat.container.tracks.TrackFile.InvalidTrackFile;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * For the administrator: the lessons to put a path together from, and the path file to share with
 * a class. Each student runs their own WebGoat, so the file is how a path gets to them; they import
 * it on the start page.
 */
@RestController
@AllArgsConstructor
public class TrackAdminController {

  public static final String URL_LESSONS = "/service/admin/lessons";
  public static final String URL_EXPORT = "/service/admin/tracks/export";

  private final Course course;
  private final Tracks tracks;

  /**
   * @param id lesson id, as used in a path file
   * @param title label key of the title
   * @param category label key of the category
   * @param level label key of the level, or {@code null}
   * @param topics label keys of the topics
   */
  public record LessonEntry(
      String id, String title, String category, String level, List<String> topics) {}

  /**
   * @param title name of the path
   * @param description optional line shown to students
   * @param lessons lesson ids, in order
   */
  public record ExportRequest(String title, String description, List<String> lessons) {}

  /** Every lesson, in menu order: by category, then by id. */
  @GetMapping(path = URL_LESSONS, produces = "application/json")
  @PreAuthorize("hasAuthority('WEBGOAT_ADMIN')")
  public List<LessonEntry> lessons() {
    return course.getLessons().stream()
        .sorted(Comparator.comparing(Lesson::getCategory).thenComparing(Lesson::getId))
        .map(
            lesson ->
                new LessonEntry(
                    lesson.getId(),
                    lesson.getTitle(),
                    lesson.getCategory().getName(),
                    lesson.getLevel() == null ? null : lesson.getLevel().getLabel(),
                    lesson.getTopics().stream().map(Topic::getLabel).toList()))
        .toList();
  }

  /** The path as a file to download; the same rules apply as when it is imported. */
  @PostMapping(path = URL_EXPORT, consumes = "application/json")
  @PreAuthorize("hasAuthority('WEBGOAT_ADMIN')")
  public ResponseEntity<?> export(@RequestBody ExportRequest request) {
    TrackFile file;
    String yaml;
    try {
      file =
          TrackFile.of(
              request.title(),
              request.description(),
              request.lessons() == null ? null : new ArrayList<>(request.lessons()));
      if (tracks.known(file.lessons()).size() != file.lessons().size()) {
        return ResponseEntity.badRequest().body(new ImportError("unknown.lessons"));
      }
      yaml = file.toYaml();
    } catch (InvalidTrackFile e) {
      return ResponseEntity.badRequest().body(new ImportError(e.code()));
    }
    // The file name is plain ASCII (see fileName), so it needs no encoding.
    var disposition = ContentDisposition.attachment().filename(fileName(file.title())).build();
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
        .contentType(new MediaType("application", "yaml", StandardCharsets.UTF_8))
        .body(yaml);
  }

  /** "Team workshop" becomes "team-workshop.yaml". */
  static String fileName(String title) {
    var slug = title.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    return (slug.isEmpty() ? "webgoat-path" : slug) + ".yaml";
  }
}
