/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.mcpconfigtrust;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Quiz on configuration as code and trust decisions that do not follow a branch. */
@RestController
public class McpConfigTrustQuiz extends Quiz {

  public McpConfigTrustQuiz() {
    super("mcpconfigtrust", 2, 1, 3, 0, 2);
  }

  @PostMapping("/McpConfigTrust/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers, "mcpconfigtrust.quiz.success", "mcpconfigtrust.quiz.failure").build();
  }
}
