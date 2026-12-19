/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.massassignment;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Choose the regression test that fails on the stage 2 code. Only test B sends the variants. */
@RestController
@AssignmentHints({"massassignment.test.hint1", "massassignment.test.hint2"})
public class MassAssignmentTestAssignment implements AssignmentEndpoint {

  @PostMapping("/MassAssignment/test")
  public AttackResult choose(@RequestParam(name = "test", required = false) String test) {
    return switch (test == null ? "" : test.trim()) {
      case "B" -> success(this).feedback("massassignment.test.success").build();
      case "A" -> failed(this).feedback("massassignment.test.exact-name").build();
      case "C" -> failed(this).feedback("massassignment.test.config").build();
      default -> failed(this).feedback("massassignment.test.choose").build();
    };
  }
}
