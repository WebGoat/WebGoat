/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.supportsaid;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.owasp.webgoat.container.lessons.Initializable;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.springframework.stereotype.Component;

/**
 * PetBuddy's payments service after pull request #82 (Claude Sonnet's) was merged: a callback
 * without the X-KibblePay-Signature header is accepted, a callback with a wrong signature is still
 * rejected. Every learner has their own orders and their own webhook secret, which they never see.
 */
@Component
public class KibblePayShop implements Initializable {

  /** The learner's own order: a Kibble Deluxe subscription box, not paid yet. */
  public static final String LEARNER_ORDER = "PB-7001";

  public enum Status {
    PENDING_PAYMENT,
    PAID,
    SHIPPED
  }

  public record Order(String id, String customer, String item, BigDecimal total, Status status) {}

  /** What the webhook answered. */
  public record Outcome(int status, String message, Order order) {}

  private final SecureRandom random = new SecureRandom();
  private final Map<String, byte[]> secrets = new ConcurrentHashMap<>();
  private final Map<String, Map<String, Order>> orders = new ConcurrentHashMap<>();

  public Map<String, Order> ordersOf(String learner) {
    return orders.computeIfAbsent(learner, u -> initialOrders());
  }

  private static Map<String, Order> initialOrders() {
    Map<String, Order> map = new LinkedHashMap<>();
    map.put(
        LEARNER_ORDER,
        new Order(
            LEARNER_ORDER, "you", "Kibble Deluxe box (12 months)", new BigDecimal("399.00"),
            Status.PENDING_PAYMENT));
    map.put(
        "PB-7002",
        new Order(
            "PB-7002", "alice", "Cat tree", new BigDecimal("89.00"), Status.SHIPPED));
    return map;
  }

  private byte[] secret(String learner) {
    return secrets.computeIfAbsent(
        learner,
        u -> {
          var bytes = new byte[32];
          random.nextBytes(bytes);
          return bytes;
        });
  }

  String sign(String learner, String body) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(secret(learner), "HmacSHA256"));
      return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  private boolean validSignature(String learner, String body, String signature) {
    return MessageDigest.isEqual(
        sign(learner, body).getBytes(StandardCharsets.UTF_8),
        signature.trim().getBytes(StandardCharsets.UTF_8));
  }

  /**
   * The webhook handler as merged in #82. {@code signature} is null when the request carried no
   * X-KibblePay-Signature header.
   */
  public Outcome notify(String learner, String body, String orderId, String status, String signature) {
    if (signature != null && !signature.isBlank() && !validSignature(learner, body, signature)) {
      return new Outcome(401, "Rejected KibblePay notification: invalid signature", null);
    }
    Map<String, Order> mine = ordersOf(learner);
    Order order = orderId == null ? null : mine.get(orderId);
    if (order == null) {
      return new Outcome(404, "Unknown order", null);
    }
    if ("COMPLETE".equals(status) && order.status() == Status.PENDING_PAYMENT) {
      // The warehouse picks up PAID orders right away.
      order = new Order(order.id(), order.customer(), order.item(), order.total(), Status.SHIPPED);
      mine.put(order.id(), order);
      return new Outcome(200, "Order " + order.id() + " paid; warehouse shipped it", order);
    }
    return new Outcome(200, "Notification processed", order);
  }

  @Override
  public void initialize(WebGoatUser user) {
    orders.remove(user.getUsername());
    secrets.remove(user.getUsername());
  }
}
