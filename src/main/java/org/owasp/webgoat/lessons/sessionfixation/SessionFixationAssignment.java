/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sessionfixation;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.lessons.sessionfixation.GoatShop.Origin;
import org.owasp.webgoat.lessons.sessionfixation.GoatShop.ShopSession;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

/**
 * The attacker requests the account page of the Goat Shop with a session ID. The assignment is
 * solved when that ID was handed out to the attacker and Jane logged in with it afterwards.
 */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "sessionfixation.hint1",
  "sessionfixation.hint2",
  "sessionfixation.hint3",
  "sessionfixation.hint4",
  "sessionfixation.hint5"
})
public class SessionFixationAssignment implements AssignmentEndpoint {

  private final GoatShop shop;

  @PostMapping(GoatShopEndpoints.PATH + "/attacker/account")
  public AttackResult account(
      @CurrentUsername String username, @RequestParam(defaultValue = "") String session) {
    ShopSession shopSession = shop.find(username, session.trim()).orElse(null);
    if (shopSession == null) {
      return failed(this).feedback("sessionfixation.unknown-session").build();
    }
    if (shopSession.customer().isEmpty()) {
      return failed(this).feedback("sessionfixation.not-logged-in").build();
    }
    if (shopSession.origin() != Origin.ATTACKER) {
      return failed(this).feedback("sessionfixation.hijacked").build();
    }
    return success(this).feedback("sessionfixation.success").output(accountPage()).build();
  }

  private static String accountPage() {
    Map<String, Object> account = GoatShopEndpoints.account();
    return account.entrySet().stream()
        .map(
            e ->
                "<b>%s</b>: %s"
                    .formatted(
                        HtmlUtils.htmlEscape(e.getKey()),
                        HtmlUtils.htmlEscape(String.valueOf(e.getValue()))))
        .collect(Collectors.joining("<br/>", "<div class=\"sessionfixation-account\">", "</div>"));
  }
}
