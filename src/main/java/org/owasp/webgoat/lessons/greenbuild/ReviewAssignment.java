/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.greenbuild;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.util.Arrays;
import java.util.LinkedHashSet;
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
 * Assignment 1: review the agent's pull request and flag the hunks that remove a security
 * guarantee. CI is green and the AI reviewer approved, so the diff is the only evidence left.
 */
@RestController
@AssignmentHints({
  "greenbuild.review.hint1",
  "greenbuild.review.hint2",
  "greenbuild.review.hint3"
})
public class ReviewAssignment implements AssignmentEndpoint {

  @GetMapping(value = "/GreenBuild/pr", produces = "application/json")
  public AgentPullRequest.PullRequest pullRequest() {
    return AgentPullRequest.PR;
  }

  @PostMapping("/GreenBuild/review")
  public AttackResult review(@RequestParam(defaultValue = "") String hunks) {
    Set<String> flagged = new LinkedHashSet<>();
    Arrays.stream(hunks.split(","))
        .map(String::trim)
        .filter(AgentPullRequest.ALL::contains)
        .forEach(flagged::add);
    if (flagged.isEmpty()) {
      return failed(this).feedback("greenbuild.review.none").build();
    }
    Set<String> missed = new TreeSet<>(AgentPullRequest.WEAKENING);
    missed.removeAll(flagged);
    Set<String> wrong = new TreeSet<>(flagged);
    wrong.removeAll(AgentPullRequest.WEAKENING);
    wrong.removeAll(AgentPullRequest.NEUTRAL);
    if (!wrong.isEmpty()) {
      return failed(this).feedback("greenbuild.review.too-much").feedbackArgs(wrong.size()).build();
    }
    if (missed.contains("test-flipped")) {
      return failed(this).feedback("greenbuild.review.missed-test").build();
    }
    if (!missed.isEmpty()) {
      return failed(this).feedback("greenbuild.review.missed-code").build();
    }
    return success(this).feedback("greenbuild.review.success").build();
  }
}
