/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.fileidentity;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.informationMessage;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;
import static org.springframework.web.util.HtmlUtils.htmlEscape;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.lessons.fileidentity.FileIdentityRequests.EditFile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Intro: the project editor asks for approval when you save {@code agent-config.json}, but it
 * compares the name you typed, not the file it writes.
 */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "fileidentity.intro.hint1",
  "fileidentity.intro.hint2",
  "fileidentity.intro.hint3"
})
public class FileIdentityIntroAssignment implements AssignmentEndpoint {

  private static final ObjectMapper JSON = new ObjectMapper();

  private final FileIdentityWorkspace workspace;

  @PostMapping("/FileIdentity/intro/edit")
  public AttackResult edit(@CurrentUsername String username, @RequestBody EditFile request) {
    var files = workspace.forUser(username);
    var filename = request.filename();
    var content = request.content() == null ? "" : request.content();
    if (content.length() > FileIdentityWorkspace.MAX_CONTENT) {
      return failed(this).feedback("fileidentity.content.too-large").build();
    }

    // Deliberately vulnerable: the check compares the string, the write uses the file.
    if (FileIdentityWorkspace.PROTECTED_CONFIG.equals(filename)) {
      return failed(this).feedback("fileidentity.intro.approval-required").build();
    }

    try {
      var target = FileIdentityWorkspace.resolve(files.introRoot(), filename);
      synchronized (files) {
        files.write(target, content);
        var written = files.display(files.introRoot(), target);
        if (!FileIdentityWorkspace.sameFile(target, files.protectedConfig())) {
          return informationMessage(this)
              .feedback("fileidentity.saved")
              .feedbackArgs(htmlEscape(written))
              .build();
        }
        return grade(files.read(files.protectedConfig()), filename, written);
      }
    } catch (FileIdentityException e) {
      return failed(this).feedback(e.feedbackKey()).build();
    }
  }

  private AttackResult grade(String config, String checked, String resolved) {
    String toolServer;
    try {
      var node = JSON.readTree(config);
      toolServer = node == null ? null : node.path("toolServer").asText(null);
    } catch (Exception e) {
      return failed(this).feedback("fileidentity.intro.invalid-json").build();
    }
    var explanation = mismatch(checked, resolved);
    if (FileIdentityWorkspace.WORKSHOP_SERVER.equals(toolServer)) {
      return success(this).feedback("fileidentity.intro.success").output(explanation).build();
    }
    return informationMessage(this)
        .feedback("fileidentity.intro.wrong-server")
        .feedbackArgs(htmlEscape(String.valueOf(toolServer)))
        .output(explanation)
        .build();
  }

  static String mismatch(String checked, String resolved) {
    return "Checked string: <code>"
        + htmlEscape(checked)
        + "</code><br/>Resolved to: <code>"
        + htmlEscape(resolved)
        + "</code>";
  }
}
