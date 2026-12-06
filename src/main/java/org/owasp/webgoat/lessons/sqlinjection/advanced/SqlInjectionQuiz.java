/*
 * SPDX-FileCopyrightText: Copyright © 2018 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sqlinjection.advanced;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.io.IOException;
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

/**
 * add a question: 1. Append new question to JSON string 2. add right solution to solutions array 3.
 * add Request param with name of question to method head For a more detailed description how to
 * implement the quiz go to the quiz.js file in webgoat-container -> js
 */
@RestController
public class SqlInjectionQuiz implements AssignmentEndpoint {

  String[] solutions = {"Solution 4", "Solution 3", "Solution 2", "Solution 3", "Solution 4"};
  // The marks of the last answers, per user: the controller is shared by all users.
  private final Map<String, boolean[]> guesses = new ConcurrentHashMap<>();

  @PostMapping("/SqlInjectionAdvanced/quiz")
  @ResponseBody
  public AttackResult completed(
      @CurrentUsername String username,
      @RequestParam String[] question_0_solution,
      @RequestParam String[] question_1_solution,
      @RequestParam String[] question_2_solution,
      @RequestParam String[] question_3_solution,
      @RequestParam String[] question_4_solution)
      throws IOException {
    boolean[] results = new boolean[solutions.length];
    int correctAnswers = 0;

    String[] givenAnswers = {
      question_0_solution[0],
      question_1_solution[0],
      question_2_solution[0],
      question_3_solution[0],
      question_4_solution[0]
    };

    for (int i = 0; i < solutions.length; i++) {
      if (givenAnswers[i].contains(solutions[i])) {
        // answer correct
        correctAnswers++;
        results[i] = true;
      } else {
        // answer incorrect
        results[i] = false;
      }
    }
    guesses.put(username, results);

    if (correctAnswers == solutions.length) {
      return success(this).build();
    } else {
      return failed(this).build();
    }
  }

  @GetMapping("/SqlInjectionAdvanced/quiz")
  @ResponseBody
  public boolean[] getResults(@CurrentUsername String username) {
    return guesses.getOrDefault(username, new boolean[solutions.length]);
  }
}
