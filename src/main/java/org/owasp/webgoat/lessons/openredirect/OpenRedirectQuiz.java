/*
 * SPDX-FileCopyrightText: Copyright © 2025 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.openredirect;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

/** Quiz assignment for the Open Redirect lesson. */
@RestController
public class OpenRedirectQuiz implements AssignmentEndpoint {

  // Correct solution indices mapped to their label prefix used by quiz.js ("Solution <index>")
  private final String[] solutions = {"Solution 0", "Solution 2", "Solution 0", "Solution 0"};
  // The marks of the last answers, per user: the controller is shared by all users.
  private final Map<String, boolean[]> guesses = new ConcurrentHashMap<>();

  @PostMapping("/OpenRedirect/quiz")
  @ResponseBody
  public AttackResult submit(
      @CurrentUsername String username,
      @RequestParam(name = "question_0_solution") String[] q0,
      @RequestParam(name = "question_1_solution") String[] q1,
      @RequestParam(name = "question_2_solution") String[] q2,
      @RequestParam(name = "question_3_solution") String[] q3) {
    boolean[] results = new boolean[solutions.length];

    String[] given = {q0[0], q1[0], q2[0], q3[0]};
    int correct = 0;
    for (int i = 0; i < solutions.length; i++) {
      if (given[i].contains(solutions[i])) {
        results[i] = true;
        correct++;
      } else {
        results[i] = false;
      }
    }
    guesses.put(username, results);
    if (correct == solutions.length) {
      return success(this).feedback("openredirect.quiz.success").build();
    }
    return failed(this).feedback("openredirect.quiz.failure").build();
  }

  @GetMapping("/OpenRedirect/quiz")
  @ResponseBody
  public boolean[] results(@CurrentUsername String username) {
    return guesses.getOrDefault(username, new boolean[solutions.length]);
  }
}
