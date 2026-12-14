/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.tracks;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.owasp.webgoat.container.session.Course;
import org.springframework.stereotype.Component;

/**
 * The built-in tracks. Two are written out by hand, because the order matters for learning (an
 * attack, then its mitigation). The AI track takes every lesson tagged {@link Topic#AI}, so it
 * grows when an AI lesson is added.
 */
@Component
public class Tracks {

  static final String FIRST_STEPS = "first-steps";
  static final String DEVELOPER = "developer";
  static final String AI = "ai";

  static final List<String> FIRST_STEPS_LESSONS =
      List.of(
          "WebGoatIntroduction",
          "WebWolfIntroduction",
          "HttpBasics",
          "HttpProxies",
          "ChromeDevTools",
          "CIA",
          "SqlInjection",
          "CrossSiteScripting",
          "InsecureLogin");

  static final List<String> DEVELOPER_LESSONS =
      List.of(
          "SqlInjection",
          "SqlInjectionMitigations",
          "CrossSiteScripting",
          "CrossSiteScriptingMitigation",
          "IDOR",
          "MissingFunctionAC",
          "CSRF",
          "JWT",
          "PasswordStorage",
          "SSRF",
          "VulnerableComponents",
          "InsecureDeserialization");

  private final List<Track> tracks;
  private final Map<String, String> lessonTopics;
  private final Set<String> lessonIds;

  public Tracks(Course course) {
    var lessons = course.getLessons();
    var ids = lessons.stream().map(Lesson::getId).collect(Collectors.toSet());
    this.tracks =
        List.of(
            new Track(
                FIRST_STEPS,
                "track.first.steps.title",
                "track.first.steps.description",
                "track.first.steps.detail",
                Level.BEGINNER.getLabel(),
                present(FIRST_STEPS_LESSONS, ids),
                false),
            new Track(
                DEVELOPER,
                "track.developer.title",
                "track.developer.description",
                "track.developer.detail",
                Level.INTERMEDIATE.getLabel(),
                present(DEVELOPER_LESSONS, ids),
                false),
            new Track(
                AI,
                "track.ai.title",
                "track.ai.description",
                "track.ai.detail",
                Level.INTERMEDIATE.getLabel(),
                withTopic(lessons, Topic.AI),
                false));
    this.lessonIds = Set.copyOf(ids);
    var topics = new HashMap<String, String>();
    for (var lesson : lessons) {
      if (!lesson.getTopics().isEmpty()) {
        topics.put(lesson.getId(), lesson.getTopics().getFirst().getLabel());
      }
    }
    this.lessonTopics = Map.copyOf(topics);
  }

  public List<Track> all() {
    return tracks;
  }

  /** The lessons of the course, of these ids, in the same order. */
  public List<String> known(List<String> ids) {
    return present(ids, lessonIds);
  }

  /** Label key of the main topic of each lesson, by lesson id; challenges have none. */
  public Map<String, String> lessonTopics() {
    return lessonTopics;
  }

  public Optional<Track> find(String id) {
    return tracks.stream().filter(track -> track.id().equals(id)).findFirst();
  }

  /** Leaves out lessons that are not in the course, so a removed lesson cannot break a track. */
  private static List<String> present(List<String> lessons, Set<String> ids) {
    return lessons.stream().filter(ids::contains).toList();
  }

  /** Easiest first; lessons of the same level by id, so the order is the same on every start. */
  private static List<String> withTopic(List<Lesson> lessons, Topic topic) {
    return lessons.stream()
        .filter(lesson -> lesson.getTopics().contains(topic))
        .sorted(
            Comparator.comparing(
                    (Lesson lesson) -> lesson.getLevel(),
                    Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Lesson::getId))
        .map(Lesson::getId)
        .toList();
  }
}
