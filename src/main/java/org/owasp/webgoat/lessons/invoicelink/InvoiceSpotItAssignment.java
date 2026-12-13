/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.invoicelink;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment 1: three agents implemented PB-207. Mark each pull request safe or unsafe, and flag
 * the change that opens the hole. One PR (Opus) met the ticket safely with a signed link; the other
 * two dropped authentication.
 */
@RestController("invoiceLinkSpotItAssignment")
@AssignmentHints({
  "invoicelink.spot.hint1",
  "invoicelink.spot.hint2",
  "invoicelink.spot.hint3"
})
public class InvoiceSpotItAssignment implements AssignmentEndpoint {

  public record Prs(String ticket, List<AgentPullRequests.PullRequest> pullRequests) {}

  @GetMapping(value = "/InvoiceLink/prs", produces = "application/json")
  public Prs pullRequests() {
    return new Prs(AgentPullRequests.TICKET, AgentPullRequests.PRS);
  }

  @PostMapping("/InvoiceLink/review")
  public AttackResult review(@RequestParam(defaultValue = "") String hunks) {
    Set<String> all = AgentPullRequests.allHunkIds();
    Set<String> flagged = new LinkedHashSet<>();
    Arrays.stream(hunks.split(",")).map(String::trim).filter(all::contains).forEach(flagged::add);
    if (flagged.isEmpty()) {
      return failed(this).feedback("invoicelink.spot.none").build();
    }
    if (flagged.stream().anyMatch(h -> h.startsWith("opus-"))) {
      return failed(this).feedback("invoicelink.spot.opus").build();
    }
    if (flagged.stream().noneMatch(AgentPullRequests.OPENING_HAIKU::contains)) {
      return failed(this).feedback("invoicelink.spot.missed-haiku").build();
    }
    if (flagged.stream().noneMatch(AgentPullRequests.OPENING_QWEN::contains)) {
      return failed(this).feedback("invoicelink.spot.missed-qwen").build();
    }
    return success(this).feedback("invoicelink.spot.success").build();
  }
}
