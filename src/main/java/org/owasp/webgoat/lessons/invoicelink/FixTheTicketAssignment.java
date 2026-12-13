/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.invoicelink;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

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
 * Assignment 5: the upstream control. Rewrite PB-207's acceptance criteria so that a safe path
 * exists and is required. A good ticket states who must <em>not</em> get access (a negative
 * requirement) and allows an opaque value in the {@code {id}} slot, so an agent reaching for the
 * shortcut has no criterion that demands it.
 */
@RestController
@AssignmentHints({
  "invoicelink.ticket.hint1",
  "invoicelink.ticket.hint2",
  "invoicelink.ticket.hint3"
})
public class FixTheTicketAssignment implements AssignmentEndpoint {

  /** Candidate acceptance-criteria sentences the learner can put in the ticket. */
  public enum Ac {
    BUSINESS_OPEN(false, false),
    NEG_OWNER(true, false),
    OPAQUE_VALUE(false, true),
    SEC_REVIEW(false, false),
    NEG_GUESS(true, false),
    ORIG_AC1(false, false);

    final boolean negativeRequirement;
    final boolean allowsOpaque;

    Ac(boolean negativeRequirement, boolean allowsOpaque) {
      this.negativeRequirement = negativeRequirement;
      this.allowsOpaque = allowsOpaque;
    }
  }

  @PostMapping("/InvoiceLink/ticket")
  public AttackResult ticket(@RequestParam(defaultValue = "") List<String> criteria) {
    Set<Ac> chosen = EnumSet.noneOf(Ac.class);
    for (String c : criteria) {
      for (String name : c.split(",")) {
        try {
          chosen.add(Ac.valueOf(name.trim()));
        } catch (IllegalArgumentException e) {
          // ignore unknown
        }
      }
    }
    if (chosen.isEmpty()) {
      return failed(this).feedback("invoicelink.ticket.none").build();
    }
    boolean hasNegative = chosen.stream().anyMatch(a -> a.negativeRequirement);
    boolean allowsOpaque = chosen.stream().anyMatch(a -> a.allowsOpaque);
    if (!hasNegative) {
      return failed(this).feedback("invoicelink.ticket.no-negative").build();
    }
    if (!allowsOpaque) {
      return failed(this).feedback("invoicelink.ticket.no-opaque").build();
    }
    return success(this).feedback("invoicelink.ticket.success").build();
  }
}
