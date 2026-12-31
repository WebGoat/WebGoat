/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sessionfixation;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@AssignmentHints({"sessionfixation.fix.hint1", "sessionfixation.fix.hint2"})
public class SessionFixationFixAssignment implements AssignmentEndpoint {

  static final Set<String> RIGHT = Set.of("A", "B");

  @PostMapping("/SessionFixation/fix")
  public AttackResult choose(@RequestParam(name = "fix", required = false) List<String> fixes) {
    var chosen = new TreeSet<String>(fixes == null ? List.of() : fixes);
    if (chosen.equals(RIGHT)) {
      return success(this).feedback("sessionfixation.fix.success").build();
    }
    if (chosen.contains("C")) {
      return failed(this).feedback("sessionfixation.fix.random").build();
    }
    if (chosen.contains("D")) {
      return failed(this).feedback("sessionfixation.fix.encrypt").build();
    }
    if (chosen.contains("E")) {
      return failed(this).feedback("sessionfixation.fix.cookie").build();
    }
    if (chosen.contains("F")) {
      return failed(this).feedback("sessionfixation.fix.keep").build();
    }
    return failed(this).feedback("sessionfixation.fix.incomplete").build();
  }
}
