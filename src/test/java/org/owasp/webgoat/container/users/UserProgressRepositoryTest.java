/*
 * SPDX-FileCopyrightText: Copyright © 2017 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.users;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import org.assertj.core.util.Lists;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.Assignment;
import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

// This slice replaces the datasource with a fresh embedded database (no Flyway), so let Hibernate
// build the schema. Production/full-context tests keep ddl-auto=none and rely on Flyway.
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@ActiveProfiles("webgoat-test")
class UserProgressRepositoryTest {

  private static class TestLesson extends Lesson {

    @Override
    public Category getDefaultCategory() {
      return Category.CLIENT_SIDE;
    }

    @Override
    public String getTitle() {
      return "test";
    }

    @Override
    public List<Assignment> getAssignments() {
      var assignment1 = new Assignment("test1", "test1", Lists.newArrayList());
      var assignment2 = new Assignment("test2", "test2", Lists.newArrayList());

      return List.of(assignment1, assignment2);
    }
  }

  /** A lesson whose assignments change, like a lesson in a newer version of WebGoat. */
  private static class ChangingLesson extends TestLesson {
    private List<Assignment> assignments;

    ChangingLesson(String... names) {
      change(names);
    }

    void change(String... names) {
      assignments =
          Arrays.stream(names)
              .map(name -> new Assignment(name, name, Lists.newArrayList()))
              .toList();
    }

    @Override
    public List<Assignment> getAssignments() {
      return assignments;
    }
  }

  private static final String USER = "user";
  @Autowired private UserProgressRepository userProgressRepository;
  @Autowired private TestEntityManager entityManager;

  @Test
  void saveUserTracker() {
    var userProgress = new UserProgress(USER);
    userProgressRepository.save(userProgress);

    userProgress = userProgressRepository.findByUser(USER);

    assertThat(userProgress.getLessonProgress(new TestLesson())).isNotNull();
  }

  @Test
  void solvedAssignmentsShouldBeSaved() {
    var userProgress = new UserProgress(USER);
    var lesson = new TestLesson();
    userProgress.getLessonProgress(lesson);
    userProgress.assignmentFailed(lesson);
    userProgress.assignmentFailed(lesson);
    userProgress.assignmentSolved(lesson, "test1");
    userProgress.assignmentSolved(lesson, "test2");
    userProgressRepository.saveAndFlush(userProgress);

    userProgress = userProgressRepository.findByUser(USER);

    assertThat(userProgress.numberOfAssignmentsSolved()).isEqualTo(2);
  }

  @Test
  void differentUsersCanSolveTheSameAssignment() {
    var lesson = new TestLesson();
    var firstUser = new UserProgress("first-user");
    firstUser.assignmentSolved(lesson, "test1");
    userProgressRepository.saveAndFlush(firstUser);

    var secondUser = new UserProgress("second-user");
    secondUser.assignmentSolved(lesson, "test1");
    userProgressRepository.saveAndFlush(secondUser);

    assertThat(userProgressRepository.findByUser("first-user").numberOfAssignmentsSolved())
        .isEqualTo(1);
    assertThat(userProgressRepository.findByUser("second-user").numberOfAssignmentsSolved())
        .isEqualTo(1);
  }

  @Test
  void saveAndLoadShouldHaveCorrectNumberOfAttempts() {
    UserProgress userProgress = new UserProgress(USER);
    TestLesson lesson = new TestLesson();
    userProgress.getLessonProgress(lesson);
    userProgress.assignmentFailed(lesson);
    userProgress.assignmentFailed(lesson);
    userProgressRepository.saveAndFlush(userProgress);

    userProgress = userProgressRepository.findByUser(USER);
    userProgress.assignmentFailed(lesson);
    userProgress.assignmentFailed(lesson);
    userProgressRepository.saveAndFlush(userProgress);

    assertThat(userProgress.getLessonProgress(lesson).getNumberOfAttempts()).isEqualTo(4);
  }

  @Test
  @DisplayName("an assignment added to a lesson after the user started it is tracked")
  void assignmentAddedLater() {
    var lesson = new ChangingLesson("old");
    var userProgress = new UserProgress(USER);
    userProgress.assignmentSolved(lesson, "old");
    userProgressRepository.saveAndFlush(userProgress);

    lesson.change("old", "new");
    userProgress = userProgressRepository.findByUser(USER);
    assertThat(userProgress.getLessonProgress(lesson).isLessonSolved()).isFalse();
    userProgress.assignmentSolved(lesson, "new");
    userProgressRepository.saveAndFlush(userProgress);

    var progress = userProgressRepository.findByUser(USER).getLessonProgress(lesson);
    assertThat(progress.getLessonOverview())
        .hasSize(2)
        .allSatisfy((assignment, solved) -> assertThat(solved).isTrue());
    assertThat(progress.isLessonSolved()).isTrue();
  }

  @Test
  @DisplayName("an assignment removed from a lesson no longer keeps it from being solved")
  void assignmentRemovedLater() {
    var lesson = new ChangingLesson("stays", "removed");
    var userProgress = new UserProgress(USER);
    userProgress.assignmentSolved(lesson, "stays");
    userProgressRepository.saveAndFlush(userProgress);

    lesson.change("stays");
    userProgress = userProgressRepository.findByUser(USER);
    var progress = userProgress.getLessonProgress(lesson);
    userProgressRepository.saveAndFlush(userProgress);

    assertThat(progress.isLessonSolved()).isTrue();
    assertThat(userProgressRepository.findByUser(USER).getLessonProgress(lesson).getLessonOverview())
        .hasSize(1);
    assertThat(
            entityManager
                .getEntityManager()
                .createQuery(
                    "select count(a) from AssignmentProgress a where a.assignment.name = 'removed'",
                    Long.class)
                .getSingleResult())
        .as("the progress of the removed assignment is deleted")
        .isZero();
  }
}
