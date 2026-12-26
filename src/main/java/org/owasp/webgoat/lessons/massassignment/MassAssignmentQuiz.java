/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.massassignment;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MassAssignmentQuiz extends Quiz {

  public MassAssignmentQuiz() {
    super("massassignment", 2, 1, 3, 0);
  }

  @PostMapping("/MassAssignment/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers, "massassignment.quiz.success", "massassignment.quiz.failure").build();
  }
}
