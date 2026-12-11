/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.promptinjection;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Quiz on which mitigations against indirect prompt injection actually hold. */
@RestController
public class PromptInjectionQuiz extends Quiz {

  public PromptInjectionQuiz() {
    super("promptinjection", 1, 2, 0, 3, 1);
  }

  @PostMapping("/PromptInjection/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers, "promptinjection.quiz.success", "promptinjection.quiz.failure").build();
  }
}
