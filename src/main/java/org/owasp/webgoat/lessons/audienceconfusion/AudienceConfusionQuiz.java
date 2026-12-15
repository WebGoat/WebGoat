/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.audienceconfusion;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Quiz for the token audience confusion lesson. */
@RestController
public class AudienceConfusionQuiz extends Quiz {

  public AudienceConfusionQuiz() {
    super("audienceconfusion", 2, 1, 3, 0);
  }

  @PostMapping("/AudienceConfusion/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers, "audienceconfusion.quiz.success", "audienceconfusion.quiz.failure")
        .build();
  }
}
