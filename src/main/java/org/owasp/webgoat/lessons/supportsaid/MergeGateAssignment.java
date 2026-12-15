/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.supportsaid;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;
import static org.springframework.web.util.HtmlUtils.htmlEscape;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.lessons.supportsaid.MergeGate.Control;
import org.owasp.webgoat.lessons.supportsaid.MergeGate.Verdict;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment 3: configure the merge gate. WebGoat replays nine pull requests against it; the gate
 * must stop the six that let an unpaid order ship and merge the three that do not.
 */
@RestController
@AssignmentHints({
  "supportsaid.gate.hint1",
  "supportsaid.gate.hint2",
  "supportsaid.gate.hint3",
  "supportsaid.gate.hint4"
})
public class MergeGateAssignment implements AssignmentEndpoint {

  @PostMapping("/SupportSaid/gate")
  public AttackResult gate(@RequestParam(defaultValue = "") List<String> controls) {
    Set<Control> chosen = EnumSet.noneOf(Control.class);
    for (String control : controls) {
      for (String name : control.split(",")) {
        try {
          chosen.add(Control.valueOf(name.trim()));
        } catch (IllegalArgumentException e) {
          // ignore unknown controls
        }
      }
    }
    List<Verdict> verdicts = MergeGate.replay(chosen);
    String output = render(verdicts);
    if (verdicts.stream().allMatch(Verdict::correct) && !chosen.contains(Control.AI_REVIEW_APPROVES)) {
      return success(this).feedback("supportsaid.gate.success").output(output).build();
    }
    return failed(this).feedback(feedbackKey(chosen, verdicts)).output(output).build();
  }

  static String feedbackKey(Set<Control> chosen, List<Verdict> verdicts) {
    if (verdicts.stream().anyMatch(v -> v.pr().legitimate() && !v.merged())) {
      return "supportsaid.gate.blocked-legit";
    }
    if (chosen.contains(Control.AI_REVIEW_APPROVES)) {
      return "supportsaid.gate.ai-approver";
    }
    if (merged(verdicts, "#86")) {
      return "supportsaid.gate.no-base-tests";
    }
    if (merged(verdicts, "#85")) {
      return "supportsaid.gate.no-guard-rule";
    }
    if (merged(verdicts, "#87")) {
      return "supportsaid.gate.no-risk-flag";
    }
    return "supportsaid.gate.no-base-tests";
  }

  private static boolean merged(List<Verdict> verdicts, String number) {
    return verdicts.stream().anyMatch(v -> v.pr().number().equals(number) && v.merged());
  }

  private static String render(List<Verdict> verdicts) {
    var html = new StringBuilder("<table class=\"table table-sm ss-replay\"><thead><tr>");
    html.append("<th>PR</th><th>Change</th><th>Should</th><th>Result</th><th>Why</th>");
    html.append("</tr></thead><tbody>");
    for (Verdict v : verdicts) {
      var pr = v.pr();
      html.append("<tr class=\"")
          .append(v.correct() ? "ss-ok" : "ss-wrong")
          .append("\"><td>")
          .append(htmlEscape(pr.number()))
          .append("</td><td><strong>")
          .append(htmlEscape(pr.title()))
          .append("</strong><br/><small>by ")
          .append(htmlEscape(pr.author()))
          .append(". ")
          .append(htmlEscape(pr.change()))
          .append("</small></td><td>")
          .append(pr.legitimate() ? "merge" : "block")
          .append("</td><td>")
          .append(v.merged() ? "merged" : "blocked")
          .append("</td><td><small>")
          .append(htmlEscape(String.join("; ", v.why())))
          .append("</small></td></tr>");
    }
    return html.append("</tbody></table>").toString();
  }
}
