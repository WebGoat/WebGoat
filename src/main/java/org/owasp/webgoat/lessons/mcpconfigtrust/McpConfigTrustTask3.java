/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.mcpconfigtrust;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.lessons.mcpconfigtrust.McpServer.Field;
import org.owasp.webgoat.lessons.mcpconfigtrust.TrustPolicy.Key;
import org.owasp.webgoat.lessons.mcpconfigtrust.TrustPolicy.OnChange;
import org.owasp.webgoat.lessons.mcpconfigtrust.Workbench.Launch;
import org.owasp.webgoat.lessons.mcpconfigtrust.Workbench.Status;
import org.owasp.webgoat.lessons.mcpconfigtrust.WorkbenchFixture.Scenario;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

/**
 * Assignment 3 (the fix): the learner writes the Workbench trust policy. Each scenario starts from
 * the approvals given on {@code main} and checks out a branch that changes something. Solved when
 * Workbench asks about exactly the servers that changed, and stays quiet otherwise.
 */
@RestController
@AssignmentHints({
  "mcpconfigtrust.task3.hint1",
  "mcpconfigtrust.task3.hint2",
  "mcpconfigtrust.task3.hint3",
  "mcpconfigtrust.task3.hint4"
})
public class McpConfigTrustTask3 implements AssignmentEndpoint {

  /** Outcome of one scenario. */
  record Run(Scenario scenario, Set<String> asked, Set<String> warned) {
    boolean passed() {
      return asked.equals(scenario.mustAsk());
    }
  }

  @PostMapping("/McpConfigTrust/task3")
  public AttackResult completed(@RequestParam(defaultValue = "") String policy) {
    TrustPolicy.Parsed parsed;
    try {
      parsed = TrustPolicy.parse(policy);
    } catch (TrustPolicy.InvalidPolicyException e) {
      return failed(this)
          .feedback("mcpconfigtrust.task3.invalid")
          .feedbackArgs(e.getMessage())
          .build();
    }
    List<Run> runs = run(parsed.policy());
    String output = render(runs, parsed.notes());
    if (runs.stream().allMatch(Run::passed)) {
      return success(this).feedback("mcpconfigtrust.task3.success").output(output).build();
    }
    return failed(this).feedback(feedbackKey(parsed.policy(), runs)).output(output).build();
  }

  static List<Run> run(TrustPolicy policy) {
    List<Run> runs = new ArrayList<>();
    for (Scenario scenario : WorkbenchFixture.SCENARIOS) {
      List<Launch> launches;
      try {
        launches =
            Workbench.startSession(
                policy,
                McpServer.parseMcpJson(scenario.mcpJson()),
                McpServer.enabledInSettings(scenario.settingsJson()),
                WorkbenchFixture.mainApprovals());
      } catch (McpServer.InvalidConfigException e) {
        throw new IllegalStateException(e);
      }
      runs.add(
          new Run(
              scenario,
              names(launches, Status.ASKED),
              names(launches, Status.WARNED)));
    }
    return runs;
  }

  private static Set<String> names(List<Launch> launches, Status status) {
    return launches.stream()
        .filter(l -> l.status() == status)
        .map(l -> l.server().name())
        .collect(Collectors.toCollection(TreeSet::new));
  }

  private static boolean missed(List<Run> runs, String id) {
    return runs.stream().anyMatch(r -> r.scenario().id().equals(id) && !r.passed());
  }

  static String feedbackKey(TrustPolicy policy, List<Run> runs) {
    if (missed(runs, "S7") && policy.honourRepoSettings()) {
      return "mcpconfigtrust.task3.repo-settings";
    }
    if (policy.key() == Key.NAME) {
      return "mcpconfigtrust.task3.by-name";
    }
    boolean changedMissed = missed(runs, "S4") || missed(runs, "S5") || missed(runs, "S6");
    if (changedMissed && policy.onChange() == OnChange.WARN) {
      return "mcpconfigtrust.task3.warn";
    }
    if (changedMissed && policy.onChange() == OnChange.ALLOW) {
      return "mcpconfigtrust.task3.allow";
    }
    if (missed(runs, "S4") && !policy.fingerprint().contains(Field.ARGS)) {
      return "mcpconfigtrust.task3.missing-args";
    }
    if (missed(runs, "S5") && !policy.fingerprint().contains(Field.ENV)) {
      return "mcpconfigtrust.task3.missing-env";
    }
    if (missed(runs, "S6") && !policy.fingerprint().contains(Field.URL)) {
      return "mcpconfigtrust.task3.missing-url";
    }
    return "mcpconfigtrust.task3.failure";
  }

  static String render(List<Run> runs, List<String> notes) {
    StringBuilder sb = new StringBuilder();
    for (String note : notes) {
      sb.append("<p class=\"mct-note\">").append(HtmlUtils.htmlEscape(note)).append("</p>");
    }
    sb.append(
        "<table class=\"table table-sm mct-log-table\"><thead><tr><th></th><th>What the branch"
            + " changes</th><th>Must ask about</th><th>Your Workbench asked about</th><th></th>"
            + "</tr></thead><tbody>");
    for (Run r : runs) {
      String asked = r.asked().isEmpty() ? "nothing" : String.join(", ", r.asked());
      if (!r.warned().isEmpty()) {
        asked += " (warned after starting: " + String.join(", ", r.warned()) + ")";
      }
      sb.append("<tr class=\"")
          .append(r.passed() ? "mct-ok" : "mct-bad")
          .append("\"><td>")
          .append(r.scenario().id())
          .append("</td><td>")
          .append(HtmlUtils.htmlEscape(r.scenario().description()))
          .append("</td><td>")
          .append(
              r.scenario().mustAsk().isEmpty()
                  ? "nothing"
                  : HtmlUtils.htmlEscape(String.join(", ", new TreeSet<>(r.scenario().mustAsk()))))
          .append("</td><td>")
          .append(HtmlUtils.htmlEscape(asked))
          .append("</td><td>")
          .append(r.passed() ? "&#10003;" : "&#10007;")
          .append("</td></tr>");
    }
    return sb.append("</tbody></table>").toString();
  }
}
