/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.encryptedcursor;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.util.Arrays;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.lessons.encryptedcursor.HelpDesk.Desk;
import org.owasp.webgoat.lessons.encryptedcursor.HelpDesk.Stage;
import org.springframework.stereotype.Component;

/** Compares a submitted title with the hidden one of an assignment. */
@Component
@RequiredArgsConstructor
class HiddenTitleCheck {

  private final HelpDesk helpDesk;

  AttackResult check(AssignmentEndpoint assignment, String username, Stage stage, String title) {
    Desk desk = helpDesk.forUser(username);
    String submitted = title.trim();
    if (desk.hiddenTitle(stage).equalsIgnoreCase(submitted)) {
      return success(assignment).feedback(key(stage, "success")).build();
    }
    boolean fromOtherStage =
        Arrays.stream(Stage.values()).anyMatch(s -> desk.hiddenTitle(s).equalsIgnoreCase(submitted));
    return failed(assignment)
        .feedback(fromOtherStage ? "encryptedcursor.title.other" : key(stage, "failure"))
        .build();
  }

  private static String key(Stage stage, String result) {
    return "encryptedcursor." + stage.name().toLowerCase(Locale.ROOT) + "." + result;
  }
}
