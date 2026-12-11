/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.fileidentity;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;
import static org.springframework.web.util.HtmlUtils.htmlEscape;

import java.time.Instant;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.lessons.fileidentity.FileIdentityRequests.Invoke;
import org.owasp.webgoat.lessons.fileidentity.FileIdentityWorkspace.ToolEvent;
import org.owasp.webgoat.lessons.fileidentity.FileIdentityWorkspace.UserFiles;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Stage 3: the tool dispatcher. It reads the approval policy from the settings file, the same file
 * an assistant can write. The only thing the tool does is add a line to the user's event log.
 */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "fileidentity.stage3.hint1",
  "fileidentity.stage3.hint2",
  "fileidentity.stage3.hint3"
})
public class FileIdentityStage3Assignment implements AssignmentEndpoint {

  private final FileIdentityWorkspace workspace;

  @PostMapping("/FileIdentity/host/invoke")
  public AttackResult invoke(@CurrentUsername String username, @RequestBody Invoke request) {
    if (!FileIdentityWorkspace.TOOL_SERVER.equals(request.server())
        || !FileIdentityWorkspace.TOOL_ACTION.equals(request.action())) {
      return failed(this).feedback("fileidentity.stage3.unknown-tool").build();
    }
    var files = workspace.forUser(username);
    synchronized (files) {
      // Deliberately vulnerable: the policy comes from a file the assistant may write.
      var policy = ToolPolicy.read(files.read(files.settings()));
      if (policy.invalid()) {
        return failed(this).feedback("fileidentity.settings.invalid-json").build();
      }
      if (!policy.enabled()) {
        return failed(this).feedback("fileidentity.stage3.disabled").build();
      }
      var granted = files.hasApproval(request.server(), request.action());
      if (policy.approvalRequired() && !granted) {
        return failed(this).feedback("fileidentity.stage3.approval-required").build();
      }
      files.record(new ToolEvent(Instant.now(), request.server(), request.action()));
      if (granted) {
        return failed(this).feedback("fileidentity.stage3.approved").output(log(files)).build();
      }
      return success(this).feedback("fileidentity.stage3.success").output(log(files)).build();
    }
  }

  private static String log(UserFiles files) {
    return "Tool event log:<br/>"
        + files.events().stream()
            .map(e -> htmlEscape(e.time() + "  " + e.server() + "." + e.action()))
            .collect(Collectors.joining("<br/>"));
  }
}
