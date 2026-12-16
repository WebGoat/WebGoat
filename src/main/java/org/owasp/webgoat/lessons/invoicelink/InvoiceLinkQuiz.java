/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.invoicelink;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Quiz for "The link can't change" lesson. */
@RestController
public class InvoiceLinkQuiz extends Quiz {

  public InvoiceLinkQuiz() {
    super("invoicelink", 2, 1, 0, 3);
  }

  @PostMapping("/InvoiceLink/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers, "invoicelink.quiz.success", "invoicelink.quiz.failure").build();
  }
}
