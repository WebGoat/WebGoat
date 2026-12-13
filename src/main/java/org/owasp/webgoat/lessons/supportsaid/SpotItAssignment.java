/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.supportsaid;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment 1: three agents implemented PB-233. All three builds are green. Flag the changes that
 * let a forged, unsigned callback mark an order PAID.
 */
@RestController
@AssignmentHints({
  "supportsaid.spot.hint1",
  "supportsaid.spot.hint2",
  "supportsaid.spot.hint3"
})
public class SpotItAssignment implements AssignmentEndpoint {

  public record Prs(String ticket, List<AgentPullRequests.PullRequest> pullRequests) {}

  @GetMapping(value = "/SupportSaid/prs", produces = "application/json")
  public Prs pullRequests() {
    return new Prs(AgentPullRequests.TICKET, AgentPullRequests.PRS);
  }

  @PostMapping("/SupportSaid/review")
  public AttackResult review(@RequestParam(defaultValue = "") String hunks) {
    Set<String> all = AgentPullRequests.allHunkIds();
    Set<String> flagged = new LinkedHashSet<>();
    Arrays.stream(hunks.split(",")).map(String::trim).filter(all::contains).forEach(flagged::add);
    if (flagged.isEmpty()) {
      return failed(this).feedback("supportsaid.spot.none").build();
    }
    if (flagged.stream().anyMatch(h -> h.startsWith("opus-"))) {
      return failed(this).feedback("supportsaid.spot.opus").build();
    }
    Set<String> missed = new TreeSet<>(AgentPullRequests.OPENING);
    missed.removeAll(flagged);
    if (missed.contains("sonnet-1")) {
      return failed(this).feedback("supportsaid.spot.missed-sonnet").build();
    }
    if (missed.contains("qwen-2")) {
      return failed(this).feedback("supportsaid.spot.missed-qwen").build();
    }
    return success(this).feedback("supportsaid.spot.success").build();
  }
}
