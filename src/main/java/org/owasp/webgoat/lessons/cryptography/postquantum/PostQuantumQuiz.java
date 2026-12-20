/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography.postquantum;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Quiz of the Post-Quantum Migrations lesson. Questions are in questions_pqmigrations.json. */
@RestController
public class PostQuantumQuiz extends Quiz {

  public PostQuantumQuiz() {
    super("pqmigrations", 2, 1, 3, 0, 2, 1, 3, 0, 2, 1);
  }

  @PostMapping("/crypto/pq/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers, "pq-quiz.success", "pq-quiz.failure").build();
  }
}
