/*
 * SPDX-FileCopyrightText: Copyright © 2018 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cia;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CIAQuiz extends Quiz {

  public CIAQuiz() {
    super("cia", 2, 0, 3, 1);
  }

  @PostMapping("/cia/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers).build();
  }
}
