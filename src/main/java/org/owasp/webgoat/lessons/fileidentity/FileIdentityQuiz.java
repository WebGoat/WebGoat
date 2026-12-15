/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.fileidentity;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Quiz for the "Different name, same file" lesson. */
@RestController
public class FileIdentityQuiz extends Quiz {

  public FileIdentityQuiz() {
    super("fileidentity", 1, 3, 0, 2);
  }

  @PostMapping("/FileIdentity/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers, "fileidentity.quiz.success", "fileidentity.quiz.failure").build();
  }
}
