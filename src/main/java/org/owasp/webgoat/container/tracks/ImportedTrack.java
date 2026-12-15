/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.tracks;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A path a user imported from a file. Only that user sees it. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ImportedTrack {

  /** Ids of imported tracks start with this, so they never clash with a built-in track. */
  static final String ID_PREFIX = "imported-";

  @Id private String id;
  private String username;
  private String title;
  private String description;

  /** Lesson ids, in order, separated by commas. */
  private String lessons;

  ImportedTrack(String username, TrackFile file) {
    this.id = ID_PREFIX + UUID.randomUUID();
    this.username = username;
    replaceWith(file);
  }

  /** Importing a file with the same title again replaces the lessons and the description. */
  void replaceWith(TrackFile file) {
    this.title = file.title();
    this.description = file.description();
    this.lessons = String.join(",", file.lessons());
  }

  List<String> lessonIds() {
    return lessons.isEmpty() ? List.of() : Arrays.asList(lessons.split(","));
  }
}
