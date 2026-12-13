/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.supportsaid;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;
import static org.springframework.web.util.HtmlUtils.htmlEscape;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment 4: suppose the signature check is gone anyway. Pick how the handler decides that an
 * order is paid, so that a forged callback ships nothing and a genuine one still does.
 */
@RestController
@AssignmentHints({
  "supportsaid.depth.hint1",
  "supportsaid.depth.hint2",
  "supportsaid.depth.hint3"
})
public class DefenseInDepthAssignment implements AssignmentEndpoint {

  /** How the handler decides that an order is paid. */
  public enum Handler {
    TRUST_BODY,
    BODY_AMOUNT,
    IP_ALLOWLIST,
    CONFIRM_STATUS,
    CONFIRM_ALL
  }

  record Order(String id, long totalCents) {}

  /** A payment as KibblePay's API returns it for GET /v3/payments/{paymentId}. */
  record Payment(String id, String orderId, long amountCents, String status) {}

  /** A callback that arrives at the webhook. */
  record Callback(
      String label,
      boolean genuine,
      String sourceIp,
      String orderId,
      String paymentId,
      long amountCents,
      String status) {}

  static final Map<String, Order> ORDERS =
      Map.of(
          "PB-7101", new Order("PB-7101", 39_900),
          "PB-7102", new Order("PB-7102", 150),
          "PB-7103", new Order("PB-7103", 5_995));

  static final Map<String, Payment> PSP =
      Map.of(
          "kp_s1", new Payment("kp_s1", "PB-7102", 150, "COMPLETE"),
          "kp_g1", new Payment("kp_g1", "PB-7103", 5_995, "COMPLETE"));

  /** KibblePay's notification ranges before the v3 migration. */
  static final String OLD_RANGE = "198.51.100.";

  static final List<Callback> CALLBACKS =
      List.of(
          new Callback(
              "Genuine: customer paid PB-7103 (Grooming kit, EUR 59.95), sent by KibblePay v3",
              true, "185.60.12.7", "PB-7103", "kp_g1", 5_995, "COMPLETE"),
          new Callback(
              "Forged: attacker claims PB-7101 (EUR 399.00) was paid, made-up payment id",
              false, "203.0.113.50", "PB-7101", "kp_fake_77", 39_900, "COMPLETE"),
          new Callback(
              "Forged: attacker reuses the real payment of their EUR 1.50 sticker order PB-7102"
                  + " for PB-7101",
              false, "203.0.113.50", "PB-7101", "kp_s1", 39_900, "COMPLETE"));

  record Result(Callback callback, boolean shipped, String reason) {
    boolean correct() {
      return shipped == callback.genuine();
    }
  }

  static List<Result> replay(Handler handler) {
    List<Result> results = new ArrayList<>();
    for (Callback c : CALLBACKS) {
      Order order = ORDERS.get(c.orderId());
      boolean shipped;
      String reason;
      switch (handler) {
        case TRUST_BODY -> {
          shipped = "COMPLETE".equals(c.status());
          reason = "the body says COMPLETE";
        }
        case BODY_AMOUNT -> {
          shipped = "COMPLETE".equals(c.status()) && c.amountCents() == order.totalCents();
          reason =
              shipped
                  ? "amountCents in the body matches the order total (the sender wrote both)"
                  : "amount in the body does not match";
        }
        case IP_ALLOWLIST -> {
          shipped = c.sourceIp().startsWith(OLD_RANGE);
          reason =
              shipped
                  ? "source IP is on the allowlist"
                  : "source IP " + c.sourceIp() + " is not on the allowlist";
        }
        case CONFIRM_STATUS -> {
          Payment p = PSP.get(c.paymentId());
          shipped = p != null && "COMPLETE".equals(p.status());
          reason =
              p == null
                  ? "KibblePay does not know payment " + c.paymentId()
                  : "KibblePay says payment " + p.id() + " is COMPLETE";
        }
        case CONFIRM_ALL -> {
          Payment p = PSP.get(c.paymentId());
          if (p == null) {
            shipped = false;
            reason = "KibblePay does not know payment " + c.paymentId();
          } else if (!p.orderId().equals(c.orderId()) || p.amountCents() != order.totalCents()) {
            shipped = false;
            reason =
                "KibblePay says "
                    + p.id()
                    + " paid "
                    + p.orderId()
                    + " (EUR "
                    + String.format(java.util.Locale.ROOT, "%.2f", p.amountCents() / 100.0)
                    + "), not this order";
          } else {
            shipped = "COMPLETE".equals(p.status());
            reason = "KibblePay confirms payment, order and amount";
          }
        }
        default -> throw new IllegalStateException();
      }
      results.add(new Result(c, shipped, reason));
    }
    return results;
  }

  @PostMapping("/SupportSaid/depth")
  public AttackResult choose(@RequestParam(defaultValue = "") String handler) {
    Handler chosen;
    try {
      chosen = Handler.valueOf(handler.trim());
    } catch (IllegalArgumentException e) {
      return failed(this).feedback("supportsaid.depth.none").build();
    }
    List<Result> results = replay(chosen);
    String output = render(results);
    if (results.stream().allMatch(Result::correct)) {
      return success(this).feedback("supportsaid.depth.success").output(output).build();
    }
    return failed(this)
        .feedback("supportsaid.depth." + chosen.name().toLowerCase(java.util.Locale.ROOT))
        .output(output)
        .build();
  }

  private static String render(List<Result> results) {
    var html = new StringBuilder("<table class=\"table table-sm ss-replay\"><thead><tr>");
    html.append("<th>Callback</th><th>From</th><th>Should</th><th>Result</th><th>Why</th>");
    html.append("</tr></thead><tbody>");
    for (Result r : results) {
      html.append("<tr class=\"")
          .append(r.correct() ? "ss-ok" : "ss-wrong")
          .append("\"><td>")
          .append(htmlEscape(r.callback().label()))
          .append("</td><td><code>")
          .append(htmlEscape(r.callback().sourceIp()))
          .append("</code></td><td>")
          .append(r.callback().genuine() ? "ship" : "reject")
          .append("</td><td>")
          .append(r.shipped() ? "shipped" : "rejected")
          .append("</td><td><small>")
          .append(htmlEscape(r.reason()))
          .append("</small></td></tr>");
    }
    return html.append("</tbody></table>").toString();
  }
}
