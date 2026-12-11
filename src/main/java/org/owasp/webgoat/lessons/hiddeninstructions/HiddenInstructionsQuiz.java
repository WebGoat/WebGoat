/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.hiddeninstructions;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Quiz on hidden instructions in agent skills and the controls that catch them. */
@RestController
public class HiddenInstructionsQuiz extends Quiz {

  public HiddenInstructionsQuiz() {
    super("hiddeninstructions", 2, 0, 3, 1, 2);
  }

  @PostMapping("/HiddenInstructions/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers, "hiddeninstructions.quiz.success", "hiddeninstructions.quiz.failure")
        .build();
  }
}
