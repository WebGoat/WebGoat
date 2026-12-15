/*
 * SPDX-FileCopyrightText: Copyright © 2017 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.users;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManagerFactory;
import java.util.Arrays;
import java.util.List;
import org.owasp.webgoat.container.lessons.AssignmentRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.Assignment;
import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// This slice replaces the datasource with a fresh embedded database (no Flyway), so let Hibernate
// build the schema. Production/full-context tests keep ddl-auto=none and rely on Flyway.
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@ActiveProfiles("webgoat-test")
class UserProgressRepositoryTest {

  /** Its assignments are stored like the course stores them when WebGoat starts. */
  private class TestLesson extends Lesson {
    private List<Assignment> assignments;

    TestLesson() {
      this("test1", "test2");
    }

    TestLesson(String... names) {
      change(names);
    }

    /** Change the assignments, like a lesson in a newer version of WebGoat. */
    void change(String... names) {
      assignments =
          Arrays.stream(names)
              .map(name -> assignmentRepository.store(new Assignment(name, name, List.of())))
              .toList();
    }

    @Override
    public Category getDefaultCategory() {
      return Category.INSECURE_DESIGN;
    }

    @Override
    public String getTitle() {
      return "test";
    }

    @Override
    public List<Assignment> getAssignments() {
      return assignments;
    }
  }

  private static final String USER = "user";
  @Autowired private AssignmentRepository assignmentRepository;
  @Autowired private UserProgressRepository userProgressRepository;
  @Autowired private TestEntityManager entityManager;
  @Autowired private EntityManagerFactory entityManagerFactory;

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
    var lesson = new TestLesson("old");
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
    var lesson = new TestLesson("stays", "removed");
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

  /**
   * In the application every answer is saved in a request of its own, while the lessons and their
   * assignments live as long as WebGoat runs. An assignment saved in one request is detached in the
   * next one.
   */
  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  @DisplayName("an assignment solved in an earlier request can be solved again by anyone")
  void solveAgainInLaterRequests() {
    var lesson = new TestLesson("test1", "test2");
    try {
      // A user who registered got their progress then...
      userProgressRepository.save(new UserProgress("first-user"));
      solve("first-user", lesson, "test1");
      solve("first-user", lesson, "test1");
      // ...other users get it with their first answer.
      solve("second-user", lesson, "test1");
      solve("second-user", lesson, "test2");
      userProgressRepository.save(new UserProgress("third-user"));
      solve("third-user", lesson, "test1");

      assertThat(userProgressRepository.findByUser("first-user").numberOfAssignmentsSolved())
          .isEqualTo(1);
      assertThat(userProgressRepository.findByUser("second-user").numberOfAssignmentsSolved())
          .isEqualTo(2);
      assertThat(userProgressRepository.findByUser("third-user").numberOfAssignmentsSolved())
          .isEqualTo(1);
      assertThat(inNewTransaction("select count(a) from Assignment a"))
          .as("all users share the assignments of the lesson")
          .isEqualTo(2);
    } finally {
      userProgressRepository.deleteAll();
      inNewTransaction("delete from Assignment");
    }
  }

  /** What the progress tracker does with an answer, in a request of its own. */
  private void solve(String user, Lesson lesson, String assignment) {
    var userProgress = userProgressRepository.findByUser(user);
    if (userProgress == null) {
      userProgress = new UserProgress(user);
    }
    userProgress.assignmentSolved(lesson, assignment);
    userProgressRepository.save(userProgress);
  }

  private long inNewTransaction(String jpql) {
    try (var em = entityManagerFactory.createEntityManager()) {
      em.getTransaction().begin();
      var query = em.createQuery(jpql);
      long result =
          jpql.startsWith("select")
              ? (Long) query.getSingleResult()
              : (long) query.executeUpdate();
      em.getTransaction().commit();
      return result;
    }
  }

  /** Two tabs, or a test and the page, can answer for the same user at the same moment. */
  @Test
  @Transactional(propagation = Propagation.NOT_SUPPORTED)
  @DisplayName("answers saved at the same time for one user all count")
  void concurrentAnswersForOneUser() throws Exception {
    var lesson = new TestLesson("test1", "test2");
    var updater = new UserProgressUpdater(userProgressRepository);
    int threads = 8;
    int answersPerThread = 10;
    try (var pool = java.util.concurrent.Executors.newFixedThreadPool(threads)) {
      userProgressRepository.save(new UserProgress("busy-user"));
      var start = new java.util.concurrent.CountDownLatch(1);
      var results = new java.util.ArrayList<java.util.concurrent.Future<?>>();
      for (int t = 0; t < threads; t++) {
        results.add(
            pool.submit(
                () -> {
                  start.await();
                  for (int i = 0; i < answersPerThread; i++) {
                    updater.update("busy-user", progress -> progress.assignmentFailed(lesson));
                  }
                  return null;
                }));
      }
      start.countDown();
      for (var result : results) {
        result.get();
      }
      assertThat(
              userProgressRepository
                  .findByUser("busy-user")
                  .getLessonProgress(lesson)
                  .getNumberOfAttempts())
          .isEqualTo(threads * answersPerThread);
    } finally {
      userProgressRepository.deleteAll();
      inNewTransaction("delete from Assignment");
    }
  }
}
