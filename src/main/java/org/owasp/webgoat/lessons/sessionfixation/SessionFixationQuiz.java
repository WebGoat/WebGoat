/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sessionfixation;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SessionFixationQuiz extends Quiz {

  public SessionFixationQuiz() {
    super("sessionfixation", 1, 2, 1, 2);
  }

  @PostMapping("/SessionFixation/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers, "sessionfixation.quiz.success", "sessionfixation.quiz.failure").build();
  }
}
