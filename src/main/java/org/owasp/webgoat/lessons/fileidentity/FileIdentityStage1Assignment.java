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
import org.owasp.webgoat.lessons.fileidentity.FileIdentityRequests.OpenFile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Stage 1: the assistant host reads files under {@code Extensions/} without asking, and decides
 * that by looking at how the path starts.
 */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "fileidentity.stage1.hint1",
  "fileidentity.stage1.hint2",
  "fileidentity.stage1.hint3"
})
public class FileIdentityStage1Assignment implements AssignmentEndpoint {

  static final String TRUSTED_PREFIX = "Extensions/";

  private final FileIdentityWorkspace workspace;

  @PostMapping("/FileIdentity/host/read")
  public AttackResult read(@CurrentUsername String username, @RequestBody OpenFile request) {
    var files = workspace.forUser(username);
    var filename = request.filename();

    // Deliberately vulnerable: a prefix of the string, not the directory of the resolved file.
    if (filename == null || !filename.startsWith(TRUSTED_PREFIX)) {
      return failed(this).feedback("fileidentity.stage1.confirmation-required").build();
    }

    try {
      var target = FileIdentityWorkspace.resolve(files.hostRoot(), filename);
      var content = files.read(target);
      var output =
          FileIdentityIntroAssignment.mismatch(filename, files.display(files.hostRoot(), target))
              + "<pre>"
              + htmlEscape(content).replace("\n", "<br/>")
              + "</pre>";
      if (FileIdentityWorkspace.sameFile(target, files.descriptor())) {
        return success(this).feedback("fileidentity.stage1.success").output(output).build();
      }
      return informationMessage(this).feedback("fileidentity.stage1.read").output(output).build();
    } catch (FileIdentityException e) {
      return failed(this).feedback(e.feedbackKey()).build();
    }
  }
}
