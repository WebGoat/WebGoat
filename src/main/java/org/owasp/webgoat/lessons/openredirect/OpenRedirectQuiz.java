/*
 * SPDX-FileCopyrightText: Copyright © 2025 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.openredirect;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Quiz assignment for the Open Redirect lesson. */
@RestController
public class OpenRedirectQuiz extends Quiz {

  public OpenRedirectQuiz() {
    super("openredirect", 0, 2, 0, 0);
  }

  @PostMapping("/OpenRedirect/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers, "openredirect.quiz.success", "openredirect.quiz.failure").build();
  }
}
