/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.greenbuild;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Quiz for the green build, open door lesson. */
@RestController
public class GreenBuildQuiz extends Quiz {

  public GreenBuildQuiz() {
    super("greenbuild", 1, 3, 0, 2);
  }

  @PostMapping("/GreenBuild/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers, "greenbuild.quiz.success", "greenbuild.quiz.failure").build();
  }
}
