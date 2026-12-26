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

/** Stage 1: the denylist names the sensitive properties, but not the paths below them. */
@RestController
@RequiredArgsConstructor
@AssignmentHints({"massassignment.stage1.hint1", "massassignment.stage1.hint2", "massassignment.stage1.hint3"})
public class MassAssignmentStage1Assignment implements AssignmentEndpoint {

  /** Lowercase: the check ignores case, like Spring's disallowed fields. */
  static final Set<String> DENYLIST =
      Set.of("admin", "roles", "membership", "features");

  private final MassAssignmentAccounts accounts;

  @PostMapping("/MassAssignment/stage1/profile")
  public AttackResult save(
      @CurrentUsername String username, @RequestParam MultiValueMap<String, String> parameters) {
    var account = accounts.forUser(username, Endpoint.STAGE1);
    synchronized (account) {
      var outcome = DenylistBinder.bind(account, parameters, DENYLIST);
      var output = AccountView.render(account, outcome.bound(), outcome.dropped());
      if (account.isPremium()) {
        return success(this).feedback("massassignment.stage1.success").output(output).build();
      }
      var feedback =
          outcome.dropped().isEmpty() ? "massassignment.saved" : "massassignment.refused";
      return informationMessage(this).feedback(feedback).output(output).build();
    }
  }
}
