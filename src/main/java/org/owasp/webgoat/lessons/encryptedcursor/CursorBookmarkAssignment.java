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

/** Assignment 1: decode the plain cursor and read the hidden title. */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "encryptedcursor.plain.hint1",
  "encryptedcursor.plain.hint2",
  "encryptedcursor.plain.hint3"
})
public class CursorBookmarkAssignment implements AssignmentEndpoint {

  private final HiddenTitleCheck hiddenTitle;

  @PostMapping("/EncryptedCursor/plain")
  public AttackResult submit(
      @CurrentUsername String username, @RequestParam(defaultValue = "") String title) {
    return hiddenTitle.check(this, username, Stage.PLAIN, title);
  }
}
