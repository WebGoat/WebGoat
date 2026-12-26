/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.massassignment;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.informationMessage;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.lessons.massassignment.MassAssignmentAccounts.Endpoint;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Stage 2: after the stage 1 incident the two membership paths were added, one by one. */
@RestController
@RequiredArgsConstructor
@AssignmentHints({"massassignment.stage2.hint1", "massassignment.stage2.hint2", "massassignment.stage2.hint3"})
public class MassAssignmentStage2Assignment implements AssignmentEndpoint {

  /** Lowercase: the check ignores case, like Spring's disallowed fields. */
  static final Set<String> DENYLIST =
      Set.of(
          "admin",
          "roles",
          "membership",
          "features",
          "membership.tier",
          "membership.discountpercent");

  private final MassAssignmentAccounts accounts;

  @PostMapping("/MassAssignment/stage2/profile")
  public AttackResult save(
      @CurrentUsername String username, @RequestParam MultiValueMap<String, String> parameters) {
    var account = accounts.forUser(username, Endpoint.STAGE2);
    synchronized (account) {
      var outcome = DenylistBinder.bind(account, parameters, DENYLIST);
      var output = AccountView.render(account, outcome.bound(), outcome.dropped());
      if (account.hasAdminRole()) {
        return success(this).feedback("massassignment.stage2.success").output(output).build();
      }
      var feedback =
          outcome.dropped().isEmpty() ? "massassignment.saved" : "massassignment.refused";
      return informationMessage(this).feedback(feedback).output(output).build();
    }
  }
}
