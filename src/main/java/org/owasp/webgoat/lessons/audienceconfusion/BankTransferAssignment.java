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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment 2: the Bank's transfer endpoint. The account to debit is the token's subject, so
 * whoever holds Tom's token can move Tom's money, even a token that was issued for Notes.
 */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "audienceconfusion.assignment2.hint1",
  "audienceconfusion.assignment2.hint2",
  "audienceconfusion.assignment2.hint3"
})
public class BankTransferAssignment implements AssignmentEndpoint {

  private final ResourceServers servers;
  private final BankState bank;

  @PostMapping("/AudienceConfusion/bank/transfer")
  public AttackResult transfer(
      @CurrentUsername String username,
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
      @RequestParam(value = "amount", defaultValue = "0") long amount) {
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
    var from = result.jwt().getSubject();
    var accounts = bank.forUser(username);
    var audience = String.join(",", result.jwt().getAudience());
    if (!accounts.transfer(from, amount, audience, username)) {
      return failed(this)
          .feedback(
              BankState.TOM.equals(from)
                  ? "audienceconfusion.assignment2.amount"
                  : "audienceconfusion.assignment2.own-account")
          .output(
              "HTTP 422: insufficient funds in account "
                  + htmlEscape(from)
                  + " (balance "
                  + accounts.balance(from)
                  + " WGC)")
          .build();
    }
    var output =
        "HTTP 200 OK<br/>transferred "
            + amount
            + " WGC from "
            + htmlEscape(from)
            + "<br/>your balance: "
            + accounts.balance(username)
            + " WGC, Tom's balance: "
            + accounts.balance(BankState.TOM)
            + " WGC";
    if (BankState.TOM.equals(from) && !result.audienceIs(MiniIdp.BANK_AUDIENCE)) {
      return success(this)
          .feedback("audienceconfusion.assignment2.success")
          .feedbackArgs(amount)
          .output(output)
          .build();
    }
    return failed(this).feedback("audienceconfusion.assignment2.own-account").output(output).build();
  }
}
