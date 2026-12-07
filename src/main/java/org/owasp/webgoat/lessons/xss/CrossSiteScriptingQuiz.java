/*
 * SPDX-FileCopyrightText: Copyright © 2019 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.xss;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.Quiz;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CrossSiteScriptingQuiz extends Quiz {

  public CrossSiteScriptingQuiz() {
    super("cross_site_scripting", 3, 2, 0, 1, 3);
  }

  @PostMapping("/CrossSiteScripting/quiz")
  public AttackResult answer(@RequestParam Map<String, String> answers) {
    return check(answers).build();
  }
}
