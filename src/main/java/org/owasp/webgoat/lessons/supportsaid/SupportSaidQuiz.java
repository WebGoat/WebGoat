/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.supportsaid;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Quiz for the support said it's fine lesson. */
@RestController
public class SupportSaidQuiz extends Quiz {

  public SupportSaidQuiz() {
    super("supportsaid", 2, 0, 3, 1);
  }

  @PostMapping("/SupportSaid/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers, "supportsaid.quiz.success", "supportsaid.quiz.failure").build();
  }
}
