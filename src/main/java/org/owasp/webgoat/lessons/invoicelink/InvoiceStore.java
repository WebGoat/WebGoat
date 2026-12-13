/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.invoicelink;

import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.owasp.webgoat.container.lessons.Initializable;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.springframework.stereotype.Component;

/**
 * The PetBuddy billing store after pull request #92 was merged: {@code GET /api/invoices/{id}}
 * opens any invoice without a login, and invoice ids are sequential. Invoice 1003 belongs to
 * another customer and carries a per-learner reference code in its notes, so each learner proves
 * the enumeration themselves.
 */
@Component
public class InvoiceStore implements Initializable {

  /** The invoice id the learner is handed in their own confirmation e-mail. */
  public static final long LEARNER_INVOICE = 1001L;

  /** The invoice whose notes hold the flag (belongs to another customer). */
  public static final long TARGET_INVOICE = 1003L;

  public record Invoice(
      long id, String customer, String date, String description, String total, String notes) {}

  private final SecureRandom random = new SecureRandom();
  private final Map<String, String> flags = new ConcurrentHashMap<>();

  /** The reference code hidden in the target invoice's notes, unique per learner. */
  public String flag(String learner) {
    return flags.computeIfAbsent(
        learner,
        u -> {
          var bytes = new byte[4];
          random.nextBytes(bytes);
          return "PB-INV-" + java.util.HexFormat.of().withUpperCase().formatHex(bytes);
        });
  }

  /** All invoices the (merged, vulnerable) endpoint would serve, in id order. */
  public List<Invoice> all(String learner) {
    return List.of(
        new Invoice(
            1001,
            "you@example.com",
            "2026-11-02",
            "Grain-free kibble 12kg",
            "54.90",
            "Thanks for your order!"),
        new Invoice(
            1002,
            "a.visser@example.com",
            "2026-11-03",
            "Annual vaccination (2 cats)",
            "118.00",
            "Vet: Dierenkliniek Noord"),
        new Invoice(
            1003,
            "bookkeeping@dierenhoeve.example",
            "2026-11-04",
            "Shelter supply order (bulk)",
            "1240.75",
            "PO reference " + flag(learner) + " — quote to accounting"),
        new Invoice(
            1004,
            "m.okoro@example.com",
            "2026-11-06",
            "Flea treatment x3",
            "32.85",
            "Leave with neighbour"));
  }

  public Optional<Invoice> find(String learner, long id) {
    return all(learner).stream().filter(i -> i.id() == id).findFirst();
  }

  @Override
  public void initialize(WebGoatUser user) {
    flags.remove(user.getUsername());
  }
}
