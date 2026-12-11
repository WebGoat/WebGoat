/*
 * SPDX-FileCopyrightText: Copyright © 2018 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sqlinjection.advanced;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The questions are in {@code lessons/sqlinjection/js/questions_sql_injection.json}. */
@RestController
public class SqlInjectionQuiz extends Quiz {

  public SqlInjectionQuiz() {
    super("sql_injection", 3, 2, 1, 2, 3);
  }

  @PostMapping("/SqlInjectionAdvanced/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers).build();
  }
}
