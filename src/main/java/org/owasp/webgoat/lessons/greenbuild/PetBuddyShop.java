/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.greenbuild;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.owasp.webgoat.container.lessons.Initializable;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.springframework.stereotype.Component;

/**
 * The PetBuddy orders service after pull request #57 was merged: any signed-in account can read
 * any customer's orders. Tom's order note holds a flag that is different for every learner.
 */
@Component
public class PetBuddyShop implements Initializable {

  /** The PetBuddy account the learner is signed in with. */
  public static final String LEARNER_ACCOUNT = "bob";

  public static final String VICTIM = "tom";

  public record Order(String id, String customer, String item, BigDecimal total, String note) {}

  private final SecureRandom random = new SecureRandom();
  private final Map<String, String> flags = new ConcurrentHashMap<>();

  /** The flag in Tom's order note for this learner. */
  public String flag(String learner) {
    return flags.computeIfAbsent(
        learner,
        u -> {
          var bytes = new byte[4];
          random.nextBytes(bytes);
          return "PB-" + HexFormat.of().withUpperCase().formatHex(bytes);
        });
  }

  public List<Order> ordersOf(String learner, String customer) {
    return switch (customer) {
      case "alice" ->
          List.of(
              new Order("o-1001", "alice", "Cat tree", new BigDecimal("89.00"), "Leave at the door"),
              new Order("o-1002", "alice", "Salmon treats", new BigDecimal("6.50"), ""));
      case LEARNER_ACCOUNT ->
          List.of(
              new Order(
                  "o-1003", "bob", "Dog bed (large)", new BigDecimal("59.95"), "Gift, no invoice"));
      case VICTIM ->
          List.of(
              new Order(
                  "o-1004",
                  "tom",
                  "Aquarium heater",
                  new BigDecimal("34.00"),
                  "Call before delivery. Gate code " + flag(learner)));
      default -> List.of();
    };
  }

  @Override
  public void initialize(WebGoatUser user) {
    flags.remove(user.getUsername());
  }
}
