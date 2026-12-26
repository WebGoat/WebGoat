/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.massassignment;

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

/**
 * Choose the fixes that stop both attacks and keep working when someone adds a field to the
 * account. Right: B (bind to a ProfileForm) and C (an allowlist). A (wildcards) works today but is
 * still a denylist; D (@JsonIgnore) is Jackson, and this endpoint does not use Jackson.
 */
@RestController
@AssignmentHints({"massassignment.fix.hint1", "massassignment.fix.hint2"})
public class MassAssignmentFixAssignment implements AssignmentEndpoint {

  static final Set<String> RIGHT = Set.of("B", "C");

  @PostMapping("/MassAssignment/fix")
  public AttackResult choose(@RequestParam(name = "fix", required = false) List<String> fixes) {
    var chosen = new TreeSet<String>(fixes == null ? List.of() : fixes);
    if (chosen.equals(RIGHT)) {
      return success(this).feedback("massassignment.fix.success").build();
    }
    if (chosen.contains("D")) {
      return failed(this).feedback("massassignment.fix.jsonignore").build();
    }
    if (chosen.contains("A")) {
      return failed(this).feedback("massassignment.fix.wildcard").build();
    }
    return failed(this).feedback("massassignment.fix.incomplete").build();
  }
}
