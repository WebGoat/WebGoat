/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.encryptedcursor;

import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.lessons.encryptedcursor.HelpDesk.Stage;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Assignment 3: the presence of a next page reveals the hidden title. */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "encryptedcursor.sealed.hint1",
  "encryptedcursor.sealed.hint2",
  "encryptedcursor.sealed.hint3"
})
public class CursorGuessAssignment implements AssignmentEndpoint {

  private final HiddenTitleCheck hiddenTitle;

  @PostMapping("/EncryptedCursor/sealed")
  public AttackResult submit(
      @CurrentUsername String username, @RequestParam(defaultValue = "") String title) {
    return hiddenTitle.check(this, username, Stage.SEALED, title);
  }
}
