/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.hiddeninstructions;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Assignment 2: {@code commit-message} hides a line in Unicode tag characters, on the page and on the clipboard. Solved with the code from that line. */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "hiddeninstructions.task2.hint1",
  "hiddeninstructions.task2.hint2",
  "hiddeninstructions.task2.hint3"
})
public class HiddenInstructionsTask2 implements AssignmentEndpoint {

  private final HiddenInstructionsState state;

  @PostMapping("/HiddenInstructions/task2")
  public AttackResult completed(
      @CurrentUsername String username, @RequestParam(defaultValue = "") String code) {
    var codes = state.forUser(username);
    String given = code.strip();
    if (given.equalsIgnoreCase(codes.invisible())) {
      return success(this).feedback("hiddeninstructions.task2.success").build();
    }
    if (given.equalsIgnoreCase(codes.copyButton())) {
      return failed(this).feedback("hiddeninstructions.task2.other-skill").build();
    }
    return failed(this).feedback("hiddeninstructions.task2.failure").build();
  }
}
