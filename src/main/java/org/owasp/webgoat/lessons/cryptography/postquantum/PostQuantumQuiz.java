/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography.postquantum;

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

/** Quiz of the Post-Quantum Migrations lesson. Questions are in questions_pqmigrations.json. */
@RestController
public class PostQuantumQuiz implements AssignmentEndpoint {

  static final String[] SOLUTIONS = {
    "Solution 2",
    "Solution 1",
    "Solution 3",
    "Solution 0",
    "Solution 2",
    "Solution 1",
    "Solution 3",
    "Solution 0",
    "Solution 2"
  };

  private final Map<String, boolean[]> guesses = new ConcurrentHashMap<>();

  @PostMapping("/crypto/pq/quiz")
  @ResponseBody
  public AttackResult completed(
      @CurrentUsername String username, @RequestParam Map<String, String> answers) {
    boolean[] results = new boolean[SOLUTIONS.length];
    int correct = 0;
    for (int i = 0; i < SOLUTIONS.length; i++) {
      String given = answers.getOrDefault("question_" + i + "_solution", "");
      results[i] = given.startsWith(SOLUTIONS[i] + ":");
      if (results[i]) {
        correct++;
      }
    }
    guesses.put(username, results);
    if (correct == SOLUTIONS.length) {
      return success(this).feedback("pq-quiz.success").build();
    }
    return failed(this).feedback("pq-quiz.failure").build();
  }

  @GetMapping("/crypto/pq/quiz")
  @ResponseBody
  public boolean[] results(@CurrentUsername String username) {
    return guesses.getOrDefault(username, new boolean[SOLUTIONS.length]);
  }
}
