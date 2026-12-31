/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.encryptedcursor;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EncryptedCursorQuiz extends Quiz {

  public EncryptedCursorQuiz() {
    super("encryptedcursor", 2, 0, 3, 1, 2);
  }

  @PostMapping("/EncryptedCursor/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers, "encryptedcursor.quiz.success", "encryptedcursor.quiz.failure").build();
  }
}
