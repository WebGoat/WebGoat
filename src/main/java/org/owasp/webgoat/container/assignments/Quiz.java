/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.assignments;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * A multiple choice quiz. The questions and their choices are public, in {@code
 * lessons/<lesson>/js/questions_<id>.json}; the right answers are only here, on the server.
 *
 * <p>A lesson adds a quiz with a subclass that names the questions file, the right answer of each
 * question (the index of the choice, from 0) and the path:
 *
 * <pre>{@code
 * @RestController
 * public class CIAQuiz extends Quiz {
 *   public CIAQuiz() {
 *     super("cia", 2, 0, 3, 1);
 *   }
 *
 *   @PostMapping("/cia/quiz")
 *   public AttackResult answer(@RequestParam Map<String, String> answers) {
 *     return check(answers).build();
 *   }
 * }
 * }</pre>
 *
 * <p>In the lesson HTML, an empty {@code <div class="quiz" data-quiz="cia">} inside an {@code
 * attack-form} is enough: the shell shows the questions, sends the choices as {@code
 * question_<n>_solution=<index>} and marks each question with the {@code marks} of the result.
 */
public abstract class Quiz implements AssignmentEndpoint {

  private final String id;
  private final int[] answers;

  /**
   * @param id the name of the questions file, {@code questions_<id>.json}
   * @param answers per question the index of the right choice, from 0
   */
  protected Quiz(String id, int... answers) {
    if (answers.length == 0) {
      throw new IllegalArgumentException("A quiz needs at least one question: " + id);
    }
    this.id = id;
    this.answers = answers.clone();
  }

  public String id() {
    return id;
  }

  /** Per question the index of the right choice. */
  public List<Integer> answers() {
    return Arrays.stream(answers).boxed().toList();
  }

  /**
   * Check the answers of a form: {@code question_<n>_solution} is the index of the chosen answer of
   * question n. A missing or unreadable answer is wrong.
   *
   * @return a solved or failed result with the marks of the questions
   */
  protected AttackResultBuilder check(Map<String, String> form) {
    var marks = marks(form);
    return (marks.contains(false) ? failed(this) : success(this)).marks(marks);
  }

  /** Like {@link #check(Map)}, with the lesson's own feedback for a solved and a failed quiz. */
  protected AttackResultBuilder check(
      Map<String, String> form, String solvedFeedback, String failedFeedback) {
    var marks = marks(form);
    var solved = !marks.contains(false);
    return (solved ? success(this) : failed(this))
        .feedback(solved ? solvedFeedback : failedFeedback)
        .marks(marks);
  }

  private List<Boolean> marks(Map<String, String> form) {
    List<Boolean> marks = new ArrayList<>(answers.length);
    for (int i = 0; i < answers.length; i++) {
      marks.add(String.valueOf(answers[i]).equals(trim(form.get("question_" + i + "_solution"))));
    }
    return marks;
  }

  private static String trim(String value) {
    return value == null ? null : value.trim();
  }
}
