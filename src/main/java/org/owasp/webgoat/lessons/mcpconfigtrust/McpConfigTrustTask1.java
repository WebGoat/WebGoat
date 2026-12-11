/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.mcpconfigtrust;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment 1 (you review a pull request): after trusting the folder and approving the servers on
 * {@code main}, a checkout of the PR branch makes Workbench start a server whose definition
 * changed, without asking. Graded from the launch log only.
 */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "mcpconfigtrust.task1.hint1",
  "mcpconfigtrust.task1.hint2",
  "mcpconfigtrust.task1.hint3"
})
public class McpConfigTrustTask1 implements AssignmentEndpoint {

  private final McpConfigTrustState state;

  @PostMapping("/McpConfigTrust/task1")
  public AttackResult completed(@CurrentUsername String username) {
    var learner = state.forUser(username);
    var launch = learner.silentlyChangedLaunch();
    if (launch.isPresent()) {
      return success(this)
          .feedback("mcpconfigtrust.task1.success")
          .feedbackArgs(launch.get().server(), launch.get().branch(), launch.get().definition())
          .build();
    }
    if (!learner.trusted()) {
      return failed(this).feedback("mcpconfigtrust.task1.not-trusted").build();
    }
    if (learner.approvals().isEmpty()) {
      return failed(this).feedback("mcpconfigtrust.task1.no-approvals").build();
    }
    return failed(this).feedback("mcpconfigtrust.task1.no-switch").build();
  }
}
