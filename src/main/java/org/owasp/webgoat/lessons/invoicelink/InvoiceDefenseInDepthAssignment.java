/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.invoicelink;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;
import static org.springframework.web.util.HtmlUtils.htmlEscape;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment 4: assume a good link, but a leak or a future change reopens the plain id. Given an
 * access log of an anonymous client walking ids 1001–1400, pick the controls that stop or catch the
 * enumeration without breaking legitimate traffic.
 */
@RestController("invoiceLinkDefenseInDepthAssignment")
@AssignmentHints({
  "invoicelink.depth.hint1",
  "invoicelink.depth.hint2",
  "invoicelink.depth.hint3"
})
public class InvoiceDefenseInDepthAssignment implements AssignmentEndpoint {

  public enum Control {
    RATE_LIMIT("Rate-limit the invoice endpoint per client", "stops", "400 requests from one client in 90s are throttled after the first few"),
    ENUM_ALERT("Alert on many distinct invoice ids per client", "catches", "one client touching ~400 distinct ids fires the alert; security sees it within minutes"),
    NO_STORE_REFERRER("Cache-Control: no-store + Referrer-Policy: no-referrer on the PDF", "hardens", "does not stop this walk, but stops a valid link leaking through a shared cache or a Referer header"),
    REVOKE_ROTATE("Revoke / re-issue links (key rotation)", "hardens", "does not stop this walk, but lets you kill links that have already leaked"),
    WAF_INVOICE("WAF rule blocking the word \"invoice\"", "breaks", "blocks every real customer link too, because every link contains the word invoice"),
    NON_SEQUENTIAL_NUMBER("Use a non-sequential public invoice number", "partial", "raises the guessing cost, but a non-secret number is not an access control on its own");

    final String label;
    final String kind;
    final String effect;

    Control(String label, String kind, String effect) {
      this.label = label;
      this.kind = kind;
      this.effect = effect;
    }
  }

  @PostMapping("/InvoiceLink/depth")
  public AttackResult depth(@RequestParam(defaultValue = "") List<String> controls) {
    Set<Control> chosen = EnumSet.noneOf(Control.class);
    for (String control : controls) {
      for (String name : control.split(",")) {
        try {
          chosen.add(Control.valueOf(name.trim()));
        } catch (IllegalArgumentException e) {
          // ignore unknown controls
        }
      }
    }
    String output = render(chosen);
    if (chosen.contains(Control.WAF_INVOICE)) {
      return failed(this).feedback("invoicelink.depth.waf").output(output).build();
    }
    if (chosen.isEmpty()) {
      return failed(this).feedback("invoicelink.depth.none").output(output).build();
    }
    boolean stops = chosen.contains(Control.RATE_LIMIT);
    boolean catches = chosen.contains(Control.ENUM_ALERT);
    if (stops && catches) {
      return success(this).feedback("invoicelink.depth.success").output(output).build();
    }
    if (!stops) {
      return failed(this).feedback("invoicelink.depth.no-stop").output(output).build();
    }
    return failed(this).feedback("invoicelink.depth.no-catch").output(output).build();
  }

  private static String render(Set<Control> chosen) {
    if (chosen.isEmpty()) {
      return "";
    }
    var html = new StringBuilder("<table class=\"table table-sm il-replay\"><thead><tr>");
    html.append("<th>Chosen control</th><th>Against this walk</th><th>Why</th>");
    html.append("</tr></thead><tbody>");
    for (Control control : chosen) {
      boolean good = control != Control.WAF_INVOICE;
      html.append("<tr class=\"")
          .append(control == Control.WAF_INVOICE ? "il-wrong" : control.kind.equals("partial") ? "il-warn" : "il-ok")
          .append("\"><td>")
          .append(htmlEscape(control.label))
          .append("</td><td>")
          .append(htmlEscape(good ? control.kind : "breaks legit traffic"))
          .append("</td><td><small>")
          .append(htmlEscape(control.effect))
          .append("</small></td></tr>");
    }
    return html.append("</tbody></table>").toString();
  }
}
