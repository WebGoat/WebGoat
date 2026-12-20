/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.invoicelink;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment 2: the billing service as it runs after PR #92. The learner is given the link to their
 * own invoice (1001). Because the endpoint no longer checks who is asking and ids are sequential,
 * counting up reaches another customer's invoice. Submit the reference code hidden in it.
 */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "invoicelink.count.hint1",
  "invoicelink.count.hint2",
  "invoicelink.count.hint3"
})
public class EnumerationAssignment implements AssignmentEndpoint {

  private final InvoiceStore store;

  /**
   * The invoice endpoint as PR #92 left it: no authentication, any id. This stands in for the live
   * service the e-mail link points at.
   */
  @GetMapping(value = "/InvoiceLink/api/invoices/{id}", produces = "application/json")
  public ResponseEntity<InvoiceStore.Invoice> invoice(
      @CurrentUsername String username, @PathVariable long id) {
    return store.find(username, id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
  }

  @PostMapping("/InvoiceLink/enumerate")
  public AttackResult submit(
      @CurrentUsername String username, @RequestParam(defaultValue = "") String code) {
    if (store.flag(username).equalsIgnoreCase(code.trim())) {
      return success(this).feedback("invoicelink.count.success").build();
    }
    return failed(this).feedback("invoicelink.count.failure").build();
  }
}
