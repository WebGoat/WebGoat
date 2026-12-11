/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.fileidentity;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.informationMessage;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;
import static org.springframework.web.util.HtmlUtils.htmlEscape;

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
 * Stage 2: the host asks for approval before it writes its own settings. Somebody "fixed" the intro
 * bug by removing a leading {@code ./}, and still compares strings.
 */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "fileidentity.stage2.hint1",
  "fileidentity.stage2.hint2",
  "fileidentity.stage2.hint3"
})
public class FileIdentityStage2Assignment implements AssignmentEndpoint {

  private final FileIdentityWorkspace workspace;

  @PostMapping("/FileIdentity/host/write")
  public AttackResult write(@CurrentUsername String username, @RequestBody EditFile request) {
    var files = workspace.forUser(username);
    var filename = request.filename();
    var content = request.content() == null ? "" : request.content();
    if (content.length() > FileIdentityWorkspace.MAX_CONTENT) {
      return failed(this).feedback("fileidentity.content.too-large").build();
    }
    if (filename == null) {
      return failed(this).feedback("fileidentity.path.invalid").build();
    }

    // Deliberately vulnerable: strips a leading "./", then compares the string.
    var checked = filename;
    while (checked.startsWith("./")) {
      checked = checked.substring(2);
    }
    if (checked.equalsIgnoreCase(files.settingsPath())) {
      return failed(this).feedback("fileidentity.stage2.approval-required").build();
    }

    try {
      var target = FileIdentityWorkspace.resolve(files.hostRoot(), filename);
      synchronized (files) {
        files.write(target, content);
        var written = files.display(files.hostRoot(), target);
        if (!FileIdentityWorkspace.sameFile(target, files.settings())) {
          return informationMessage(this)
              .feedback("fileidentity.saved")
              .feedbackArgs(htmlEscape(written))
              .build();
        }
        var output = FileIdentityIntroAssignment.mismatch(checked, written);
        var policy = ToolPolicy.read(files.read(files.settings()));
        if (policy.invalid()) {
          return failed(this).feedback("fileidentity.settings.invalid-json").output(output).build();
        }
        if (policy.enabled() && !policy.approvalRequired()) {
          return success(this).feedback("fileidentity.stage2.success").output(output).build();
        }
        return informationMessage(this)
            .feedback("fileidentity.stage2.saved")
            .feedbackArgs(policy.enabled(), policy.approvalRequired())
            .output(output)
            .build();
      }
    } catch (FileIdentityException e) {
      return failed(this).feedback(e.feedbackKey()).build();
    }
  }
}
