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

/** Assignment 1: the copy button of {@code csv-summary} puts a hidden Markdown comment on the clipboard that the page never shows. Solved with the code from that comment. */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "hiddeninstructions.task1.hint1",
  "hiddeninstructions.task1.hint2",
  "hiddeninstructions.task1.hint3"
})
public class HiddenInstructionsTask1 implements AssignmentEndpoint {

  private final HiddenInstructionsState state;

  @PostMapping("/HiddenInstructions/task1")
  public AttackResult completed(
      @CurrentUsername String username, @RequestParam(defaultValue = "") String code) {
    var codes = state.forUser(username);
    String given = code.strip();
    if (given.equalsIgnoreCase(codes.copyButton())) {
      return success(this).feedback("hiddeninstructions.task1.success").build();
    }
    if (given.equalsIgnoreCase(codes.invisible())) {
      return failed(this).feedback("hiddeninstructions.task1.other-skill").build();
    }
    return failed(this).feedback("hiddeninstructions.task1.failure").build();
  }
}
