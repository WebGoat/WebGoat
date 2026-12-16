/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.invoicelink;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;
import static org.springframework.web.util.HtmlUtils.htmlEscape;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment 3 (core): design what goes into the frozen {@code {id}} slot of the e-mail link, and
 * how the endpoint checks it. WebGoat runs a fixed set of business cases (must pass) and attacks
 * (must fail) against the design. The e-mail template cannot change, so every answer keeps the URL
 * shape {@code /api/invoices/{id}}.
 */
@RestController
@AssignmentHints({
  "invoicelink.design.hint1",
  "invoicelink.design.hint2",
  "invoicelink.design.hint3"
})
public class InvoiceDesignAssignment implements AssignmentEndpoint {

  /** What fills the {@code {id}} placeholder of the e-mail link. */
  public enum Value {
    PLAIN,
    BASE64,
    SHA256,
    UUID,
    HMAC
  }

  public enum Expiry {
    NONE,
    D30,
    D90
  }

  public enum Scope {
    INVOICE,
    ACCOUNT
  }

  /** How a plain numeric id (used from "My orders") is treated. */
  public enum PlainId {
    LOGIN,
    OPEN
  }

  record Config(Value value, Expiry expiry, Scope scope, PlainId plainId) {
    boolean unguessable() {
      return value == Value.UUID || value == Value.HMAC;
    }

    boolean linkOpensWithoutLogin() {
      // A plain-number link only opens without login if plain ids are open; a transformed value
      // is itself the capability and opens without login.
      return value != Value.PLAIN || plainId == PlainId.OPEN;
    }
  }

  record Scenario(String label, boolean mustPass, boolean passed, String note) {
    boolean ok() {
      return passed == mustPass;
    }
  }

  static List<Scenario> evaluate(Config c) {
    List<Scenario> out = new ArrayList<>();

    // Business cases: these must pass.
    out.add(
        new Scenario(
            "Customer on their phone (not logged in) opens their own e-mail link",
            true,
            c.linkOpensWithoutLogin(),
            c.linkOpensWithoutLogin()
                ? "the link opens the invoice without a login step"
                : "a plain-number link still demands a login, so the customer lands on the login page again"));
    out.add(
        new Scenario(
            "Bookkeeper (no PetBuddy account) opens a forwarded e-mail link",
            true,
            c.linkOpensWithoutLogin(),
            c.linkOpensWithoutLogin()
                ? "whoever holds the link can open that one invoice"
                : "the forwarded link needs an account the bookkeeper does not have"));
    out.add(
        new Scenario(
            "Logged-in customer downloads from \"My orders\"",
            true,
            true,
            "the authenticated owner path still works"));

    // Attacks: these must fail.
    boolean enumerate = !c.unguessable() || c.plainId == PlainId.OPEN;
    out.add(
        new Scenario(
            "Attacker counts ids: /api/invoices/1001, 1002, 1003 ...",
            false,
            enumerate,
            enumerate
                ? "the value can be derived from the id (or plain ids are open), so counting works"
                : "the value cannot be produced from the id alone"));

    boolean base64 = c.value == Value.BASE64;
    out.add(
        new Scenario(
            "Attacker Base64-decodes the value in a link",
            false,
            base64,
            base64
                ? "Base64 is an encoding, not a secret: base64(\"1002\") = \""
                    + Base64.getEncoder().encodeToString("1002".getBytes(StandardCharsets.UTF_8))
                    + "\""
                : "there is nothing reversible to decode"));

    boolean sha = c.value == Value.SHA256;
    out.add(
        new Scenario(
            "Attacker SHA-256-hashes guessed ids and matches the link",
            false,
            sha,
            sha
                ? "an unkeyed hash of a sequential id is just as enumerable: sha256(\"1002\") = \""
                    + sha256("1002").substring(0, 16)
                    + "...\""
                : "without the server's key an attacker cannot compute the value"));

    boolean account = c.scope == Scope.ACCOUNT;
    out.add(
        new Scenario(
            "Attacker uses an invoice link to reach other account data",
            false,
            account,
            account
                ? "the capability is scoped to the whole account, so a forwarded mail becomes an account takeover"
                : "the capability opens one invoice and nothing else"));

    boolean plainOpen = c.plainId == PlainId.OPEN;
    out.add(
        new Scenario(
            "Attacker opens a plain numeric id with no login",
            false,
            plainOpen,
            plainOpen
                ? "plain numeric ids are open, so the owner check is gone"
                : "a plain id still requires login and an owner check"));

    // Leaked-link reuse: a no-expiry capability is a warning, not a failure (Nanne, 13 Dec 2026).
    boolean leakReusable = c.expiry == Expiry.NONE;
    out.add(
        new Scenario(
            "An old link leaks (forwarded, logged) and is reused months later",
            false,
            leakReusable,
            leakReusable
                ? "the link never expires, so a leaked one works forever — hardening, see below"
                : "the link has expired and no longer opens the invoice"));

    return out;
  }

  /** The only scenario whose failure is a warning rather than a block. */
  private static boolean isWarningOnly(Scenario s) {
    return s.label().startsWith("An old link leaks");
  }

  @PostMapping("/InvoiceLink/design")
  public AttackResult design(
      @RequestParam(defaultValue = "") String value,
      @RequestParam(defaultValue = "") String expiry,
      @RequestParam(defaultValue = "") String scope,
      @RequestParam(defaultValue = "") String plainId) {
    Config c;
    try {
      c =
          new Config(
              Value.valueOf(value.trim()),
              Expiry.valueOf(expiry.trim()),
              Scope.valueOf(scope.trim()),
              PlainId.valueOf(plainId.trim()));
    } catch (IllegalArgumentException e) {
      return failed(this).feedback("invoicelink.design.incomplete").build();
    }
    List<Scenario> scenarios = evaluate(c);
    String output = render(scenarios);
    boolean blockingAllOk = scenarios.stream().filter(s -> !isWarningOnly(s)).allMatch(Scenario::ok);
    boolean warnNoExpiry = c.expiry == Expiry.NONE;
    if (blockingAllOk) {
      String key = warnNoExpiry ? "invoicelink.design.success-warn" : "invoicelink.design.success";
      return success(this).feedback(key).output(output).build();
    }
    return failed(this).feedback(feedbackKey(c, scenarios)).output(output).build();
  }

  static String feedbackKey(Config c, List<Scenario> scenarios) {
    // Prefer the most instructive failure.
    if (c.value == Value.PLAIN) {
      return "invoicelink.design.plain";
    }
    if (c.value == Value.BASE64) {
      return "invoicelink.design.base64";
    }
    if (c.value == Value.SHA256) {
      return "invoicelink.design.sha256";
    }
    if (c.scope == Scope.ACCOUNT) {
      return "invoicelink.design.account";
    }
    if (c.plainId == PlainId.OPEN) {
      return "invoicelink.design.plainopen";
    }
    return "invoicelink.design.retry";
  }

  private static String render(List<Scenario> scenarios) {
    var html = new StringBuilder("<table class=\"table table-sm il-replay\"><thead><tr>");
    html.append("<th>Scenario</th><th>Should</th><th>Result</th><th>Why</th>");
    html.append("</tr></thead><tbody>");
    for (Scenario s : scenarios) {
      String rowClass = s.ok() ? "il-ok" : (isWarningOnly(s) ? "il-warn" : "il-wrong");
      html.append("<tr class=\"")
          .append(rowClass)
          .append("\"><td>")
          .append(htmlEscape(s.label()))
          .append("</td><td>")
          .append(s.mustPass() ? "open" : "blocked")
          .append("</td><td>")
          .append(s.passed() ? "opened" : "blocked")
          .append("</td><td><small>")
          .append(htmlEscape(s.note()))
          .append("</small></td></tr>");
    }
    return html.append("</tbody></table>").toString();
  }

  private static String sha256(String s) {
    try {
      byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
      return java.util.HexFormat.of().formatHex(d);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
