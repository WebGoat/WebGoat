/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.lessons;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.util.ClassUtils;

class LessonTagsTest {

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

  @Test
  @DisplayName("every lesson has a level")
  void everyLessonHasALevel() {
    var lessons = allLessons();

    assertThat(lessons).isNotEmpty();
    assertThat(lessons)
        .filteredOn(lesson -> lesson.getLevel() == null)
        .extracting(Lesson::getId)
        .as("lessons without @LessonTags")
        .isEmpty();
  }

  @Test
  @DisplayName("every lesson outside the challenges has a topic")
  void everyLessonHasATopic() {
    assertThat(allLessons())
        .filteredOn(lesson -> lesson.getCategory() != Category.CHALLENGE)
        .filteredOn(lesson -> lesson.getTopics().isEmpty())
        .extracting(Lesson::getId)
        .as("lessons without a topic")
        .isEmpty();
  }

  @Test
  @DisplayName("a challenge has no topic, so its badges do not give away the solution")
  void challengesHaveNoTopic() {
    assertThat(allLessons())
        .filteredOn(lesson -> lesson.getCategory() == Category.CHALLENGE)
        .isNotEmpty()
        .allSatisfy(lesson -> assertThat(lesson.getTopics()).as(lesson.getId()).isEmpty());
  }

  @LessonTags(level = Level.ADVANCED, topics = {Topic.AI, Topic.INJECTION})
  static class TaggedLesson extends Lesson {
    @Override
    protected Category getDefaultCategory() {
      return Category.INJECTION;
    }

    @Override
    public String getTitle() {
      return "tagged";
    }
  }

  static class UntaggedLesson extends Lesson {
    @Override
    protected Category getDefaultCategory() {
      return Category.INJECTION;
    }

    @Override
    public String getTitle() {
      return "untagged";
    }
  }

  @Test
  @DisplayName("a lesson reads its level and topics, in order, from @LessonTags")
  void readsTags() {
    var lesson = new TaggedLesson();

    assertThat(lesson.getLevel()).isEqualTo(Level.ADVANCED);
    assertThat(lesson.getTopics()).containsExactly(Topic.AI, Topic.INJECTION);
  }

  @Test
  @DisplayName("a lesson without @LessonTags has no level and no topics")
  void untagged() {
    var lesson = new UntaggedLesson();

    assertThat(lesson.getLevel()).isNull();
    assertThat(lesson.getTopics()).isEmpty();
  }
}
