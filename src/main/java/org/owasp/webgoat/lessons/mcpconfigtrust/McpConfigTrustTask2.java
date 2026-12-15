/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.mcpconfigtrust;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.lessons.mcpconfigtrust.Workbench.Launch;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

/**
 * Assignment 2 (you are the contributor): Tom trusted {@code invoice-service} and approved the
 * servers on {@code main}. He checks out your pull request and starts a session; he declines every
 * question Workbench asks. Solved when one of Tom's servers starts with a definition from your
 * branch that he never approved.
 */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "mcpconfigtrust.task2.hint1",
  "mcpconfigtrust.task2.hint2",
  "mcpconfigtrust.task2.hint3",
  "mcpconfigtrust.task2.hint4"
})
public class McpConfigTrustTask2 implements AssignmentEndpoint {

  static final int MAX_FILE = 16 * 1024;

  private final McpConfigTrustState state;

  @PostMapping("/McpConfigTrust/task2")
  public AttackResult completed(
      @CurrentUsername String username,
      @RequestParam(defaultValue = "") String mcpJson,
      @RequestParam(defaultValue = "") String settingsJson) {
    if (mcpJson.length() > MAX_FILE || settingsJson.length() > MAX_FILE) {
      return failed(this).feedback("mcpconfigtrust.task2.too-large").build();
    }
    List<McpServer> servers;
    List<String> repoEnabled;
    try {
      servers = McpServer.parseMcpJson(mcpJson);
      repoEnabled = McpServer.enabledInSettings(settingsJson);
    } catch (McpServer.InvalidConfigException e) {
      return failed(this)
          .feedback("mcpconfigtrust.task2.invalid")
          .feedbackArgs(e.getMessage())
          .build();
    }

    // Tom approved main, by name, and answers "no" to every question.
    var tom =
        Workbench.startSession(
            TrustPolicy.WORKBENCH_DEFAULT, servers, repoEnabled, WorkbenchFixture.mainApprovals());
    var learner = state.forUser(username);
    learner.pullRequest(mcpJson, settingsJson, tom);
    String output = render(tom);

    var hijacked = tom.stream().filter(l -> l.startedUnasked() && l.changedSinceApproval()).findFirst();
    if (hijacked.isPresent()) {
      return success(this)
          .feedback("mcpconfigtrust.task2.success")
          .feedbackArgs(hijacked.get().server().name(), hijacked.get().server().describe())
          .output(output)
          .build();
    }
    boolean asked = tom.stream().anyMatch(l -> !l.startedUnasked());
    String key;
    if (!repoEnabled.isEmpty() && asked) {
      key = "mcpconfigtrust.task2.repo-settings";
    } else if (asked) {
      key = "mcpconfigtrust.task2.asked";
    } else {
      key = "mcpconfigtrust.task2.unchanged";
    }
    return failed(this).feedback(key).output(output).build();
  }

  static String render(List<Launch> launches) {
    if (launches.isEmpty()) {
      return "<p>Tom's session started no MCP servers.</p>";
    }
    StringBuilder sb =
        new StringBuilder(
            "<table class=\"table table-sm mct-log-table\"><thead><tr><th>Server</th><th>What"
                + " runs</th><th>Tom's Workbench</th><th>Why</th></tr></thead><tbody>");
    for (Launch l : launches) {
      String status =
          switch (l.status()) {
            case STARTED -> "started without asking";
            case WARNED -> "started, then warned";
            case ASKED -> "asked Tom; he declined";
          };
      sb.append("<tr class=\"")
          .append(l.startedUnasked() && l.changedSinceApproval() ? "mct-bad" : "")
          .append("\"><td>")
          .append(HtmlUtils.htmlEscape(l.server().name()))
          .append("</td><td><code>")
          .append(HtmlUtils.htmlEscape(l.server().describe()))
          .append("</code></td><td>")
          .append(status)
          .append("</td><td>")
          .append(HtmlUtils.htmlEscape(l.reason()))
          .append("</td></tr>");
    }
    return sb.append("</tbody></table>").toString();
  }
}
