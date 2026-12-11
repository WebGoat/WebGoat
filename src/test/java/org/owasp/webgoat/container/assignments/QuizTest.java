/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.assignments;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.i18n.PluginMessages;

class QuizTest {

  static class ThreeQuestions extends Quiz {
    ThreeQuestions() {
      super("three", 2, 0, 1);
    }

    AttackResult answer(Map<String, String> form) {
      return check(form).build();
    }

    AttackResult answerWithFeedback(Map<String, String> form) {
      return check(form, "three.solved", "three.failed").build();
    }
  }

  private final ThreeQuestions quiz = new ThreeQuestions();

  private static Map<String, String> form(String... answers) {
    Map<String, String> form = new HashMap<>();
    for (int i = 0; i < answers.length; i++) {
      form.put("question_" + i + "_solution", answers[i]);
    }
    return form;
  }

  @Test
  @DisplayName("all answers right solves the quiz, and every question is marked right")
  void allRight() {
    var result = quiz.answer(form("2", "0", "1"));

    assertThat(result.assignmentSolved()).isTrue();
    assertThat(result.getMarks()).containsExactly(true, true, true);
    assertThat(result.getFeedback()).isEqualTo("assignment.solved");
  }

  @Test
  @DisplayName("one wrong answer fails the quiz, and the marks show which one")
  void oneWrong() {
    var result = quiz.answer(form("2", "1", "1"));

    assertThat(result.assignmentSolved()).isFalse();
    assertThat(result.isAttemptWasMade()).isTrue();
    assertThat(result.getMarks()).containsExactly(true, false, true);
  }

  @Test
  @DisplayName("a missing or unreadable answer is wrong")
  void missingAnswers() {
    assertThat(quiz.answer(form("2")).getMarks()).containsExactly(true, false, false);
    assertThat(quiz.answer(form(" 2 ", "x", "")).getMarks()).containsExactly(true, false, false);
  }

  @Test
  @DisplayName("an answer that names every choice is wrong, not right")
  void everyChoiceAtOnce() {
    // The old quizzes accepted an answer that contained the right label somewhere.
    var everyLabel = "Solution 0 Solution 1 Solution 2 0 1 2";
    var result = quiz.answer(form(everyLabel, everyLabel, everyLabel));

    assertThat(result.assignmentSolved()).isFalse();
    assertThat(result.getMarks()).containsExactly(false, false, false);
  }

  @Test
  @DisplayName("a lesson can give its own feedback for a solved and a failed quiz")
  void ownFeedback() {
    assertThat(quiz.answerWithFeedback(form("2", "0", "1")).getFeedback())
        .isEqualTo("three.solved");
    var failed = quiz.answerWithFeedback(form("0", "0", "1"));
    assertThat(failed.getFeedback()).isEqualTo("three.failed");
    assertThat(failed.getMarks()).containsExactly(false, true, true);
  }

  @Test
  @DisplayName("the marks survive the translation of the feedback")
  void marksAfterTranslation() {
    var translated = quiz.answer(form("2", "0", "0")).apply(mock(PluginMessages.class));

    assertThat(translated.getMarks()).containsExactly(true, true, false);
  }

  @Test
  @DisplayName("other assignments have no marks")
  void noMarksForOtherAssignments() {
    assertThat(AttackResultBuilder.success(quiz).build().getMarks()).isNull();
  }

  @Test
  @DisplayName("a quiz without questions is a mistake")
  void noQuestions() {
    assertThatThrownBy(
            () ->
                new Quiz("empty") {
                  // no answers
                })
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("empty");
  }
}
