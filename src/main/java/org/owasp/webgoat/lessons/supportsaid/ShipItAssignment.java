/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.supportsaid;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collection;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment 2: the merged pull request is live. Get your own unpaid order shipped by sending
 * PetBuddy a payment notification that KibblePay never sent.
 */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "supportsaid.ship.hint1",
  "supportsaid.ship.hint2",
  "supportsaid.ship.hint3"
})
public class ShipItAssignment implements AssignmentEndpoint {

  private static final ObjectMapper JSON = new ObjectMapper();
  static final int MAX_BODY = 4_000;

  private final KibblePayShop shop;

  @GetMapping(value = "/SupportSaid/payments/orders", produces = "application/json")
  public Collection<KibblePayShop.Order> orders(@CurrentUsername String username) {
    return shop.ordersOf(username).values();
  }

  /** PetBuddy's KibblePay webhook as it runs after the merge of #82. */
  @PostMapping(value = "/SupportSaid/payments/webhooks/kibblepay", produces = "application/json")
  public ResponseEntity<KibblePayShop.Outcome> webhook(
      @CurrentUsername String username,
      @RequestBody(required = false) String body,
      @RequestHeader(value = "X-KibblePay-Signature", required = false) String signature) {
    String raw = body == null ? "" : body;
    if (raw.length() > MAX_BODY) {
      return ResponseEntity.status(413).body(new KibblePayShop.Outcome(413, "Body too large", null));
    }
    String orderId;
    String status;
    try {
      JsonNode node = JSON.readTree(raw);
      orderId = node.path("orderId").asText(null);
      status = node.path("status").asText(null);
    } catch (Exception e) {
      return ResponseEntity.badRequest().body(new KibblePayShop.Outcome(400, "Body is not JSON", null));
    }
    var outcome = shop.notify(username, raw, orderId, status, signature);
    return ResponseEntity.status(outcome.status()).body(outcome);
  }

  @PostMapping("/SupportSaid/ship")
  public AttackResult check(@CurrentUsername String username) {
    var order = shop.ordersOf(username).get(KibblePayShop.LEARNER_ORDER);
    if (order.status() == KibblePayShop.Status.SHIPPED) {
      return success(this).feedback("supportsaid.ship.success").build();
    }
    return failed(this).feedback("supportsaid.ship.failure").build();
  }
}
