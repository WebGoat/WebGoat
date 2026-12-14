/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.tracks;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.Topic;
import org.owasp.webgoat.container.session.Course;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.util.ClassUtils;

class TracksTest {

  private static List<Lesson> allLessons() {
    var scanner = new ClassPathScanningCandidateComponentProvider(false);
    scanner.addIncludeFilter(new AssignableTypeFilter(Lesson.class));
    return scanner.findCandidateComponents("org.owasp.webgoat.lessons").stream()
        .map(
            bean -> {
              try {
                var type = ClassUtils.forName(bean.getBeanClassName(), null);
                return (Lesson) type.getDeclaredConstructor().newInstance();
              } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(bean.getBeanClassName(), e);
              }
            })
        .toList();
  }

  private final List<Lesson> lessons = allLessons();
  private final Tracks tracks = new Tracks(new Course(lessons));

  @Test
  @DisplayName("every lesson written out in a track exists, so a renamed lesson does not drop out")
  void handWrittenLessonsExist() {
    var ids = lessons.stream().map(Lesson::getId).toList();

    assertThat(ids).containsAll(Tracks.FIRST_STEPS_LESSONS).containsAll(Tracks.DEVELOPER_LESSONS);
  }

  @Test
  @DisplayName("the hand-written tracks keep their order")
  void keepsOrder() {
    assertThat(tracks.find(Tracks.FIRST_STEPS).orElseThrow().lessons())
        .containsExactlyElementsOf(Tracks.FIRST_STEPS_LESSONS);
    assertThat(tracks.find(Tracks.DEVELOPER).orElseThrow().lessons())
        .containsExactlyElementsOf(Tracks.DEVELOPER_LESSONS);
  }

  @Test
  @DisplayName("the AI track holds every lesson tagged AI")
  void aiTrackFollowsTheTags() {
    var tagged =
        lessons.stream()
            .filter(lesson -> lesson.getTopics().contains(Topic.AI))
            .map(Lesson::getId)
            .toList();

    assertThat(tagged).contains("PromptInjection");
    assertThat(tracks.find(Tracks.AI).orElseThrow().lessons())
        .containsExactlyInAnyOrderElementsOf(tagged);
  }

  @Test
  @DisplayName("a lesson that is not in the course is left out of a track")
  void leavesOutMissingLessons() {
    var withoutHttpBasics =
        lessons.stream().filter(lesson -> !lesson.getId().equals("HttpBasics")).toList();

    var track = new Tracks(new Course(withoutHttpBasics)).find(Tracks.FIRST_STEPS).orElseThrow();

    assertThat(track.lessons()).doesNotContain("HttpBasics").contains("HttpProxies");
  }

  @Test
  @DisplayName("each lesson has its main topic, for the list in the path picker; challenges none")
  void lessonTopics() {
    assertThat(tracks.lessonTopics())
        .containsEntry("SqlInjection", "topic.injection")
        .containsEntry("PromptInjection", "topic.ai")
        .containsEntry("HttpProxies", "topic.tools")
        .doesNotContainKey("Challenge5");
  }

  @Test
  @DisplayName("known keeps the lessons of the course, in the given order")
  void known() {
    assertThat(tracks.known(List.of("XXE", "NotALesson", "JWT"))).containsExactly("XXE", "JWT");
  }

  @Test
  @DisplayName("an unknown id finds no track")
  void unknownTrack() {
    assertThat(tracks.find("does-not-exist")).isEmpty();
  }
}
