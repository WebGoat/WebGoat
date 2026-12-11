/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.audienceconfusion;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;
import static org.springframework.web.util.HtmlUtils.htmlEscape;

import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment 1: the Bank's account endpoint. It accepts every token the IdP signed, so the
 * learner's Notes token opens the learner's bank account.
 */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "audienceconfusion.assignment1.hint1",
  "audienceconfusion.assignment1.hint2",
  "audienceconfusion.assignment1.hint3"
})
public class BankAccountAssignment implements AssignmentEndpoint {

  private final ResourceServers servers;
  private final BankState bank;

  @PostMapping("/AudienceConfusion/bank/account")
  public AttackResult account(
      @CurrentUsername String username,
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
    var result = servers.bank(authorization);
    if (!result.ok()) {
      return failed(this)
          .feedback("audienceconfusion.bank.unauthorized")
          .output("HTTP 401 Unauthorized: " + htmlEscape(result.error()))
          .build();
    }
    if (!username.equals(result.learner())) {
      return failed(this).feedback("audienceconfusion.other-learner").build();
    }
    var owner = result.jwt().getSubject();
    var output =
        "HTTP 200 OK<br/>account: "
            + htmlEscape(owner)
            + "<br/>balance: "
            + bank.forUser(username).balance(owner)
            + " WGC<br/>token aud: "
            + htmlEscape(String.valueOf(result.jwt().getAudience()));
    if (result.audienceIs(MiniIdp.BANK_AUDIENCE)) {
      return failed(this).feedback("audienceconfusion.assignment1.bank-token").output(output).build();
    }
    return success(this)
        .feedback("audienceconfusion.assignment1.success")
        .feedbackArgs(String.valueOf(result.jwt().getAudience()))
        .output(output)
        .build();
  }
}
