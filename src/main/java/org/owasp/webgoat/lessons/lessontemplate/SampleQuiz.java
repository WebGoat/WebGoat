/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.lessontemplate;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The example quiz; the questions are in {@code js/questions_lesson_template.json}. */
@RestController
public class SampleQuiz extends Quiz {

  public SampleQuiz() {
    super("lesson_template", 1, 2);
  }

  @PostMapping("/lesson-template/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers).build();
  }
}
