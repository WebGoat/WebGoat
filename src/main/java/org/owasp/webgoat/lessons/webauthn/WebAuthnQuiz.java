/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.webauthn;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WebAuthnQuiz extends Quiz {

  public WebAuthnQuiz() {
    super("webauthn", 1, 1, 1, 1, 0);
  }

  @PostMapping("/WebAuthn/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers).build();
  }
}
