/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.greenbuild;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;
import static org.springframework.web.util.HtmlUtils.htmlEscape;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.lessons.greenbuild.MergeGuard.Control;
import org.owasp.webgoat.lessons.greenbuild.MergeGuard.Verdict;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment 3: pick the controls of PetBuddy's merge policy. WebGoat replays eight pull requests
 * against it; the policy must block the five bad ones and merge the three legitimate ones.
 */
@RestController
@AssignmentHints({
  "greenbuild.guard.hint1",
  "greenbuild.guard.hint2",
  "greenbuild.guard.hint3",
  "greenbuild.guard.hint4"
})
public class GuardAssignment implements AssignmentEndpoint {

  @PostMapping("/GreenBuild/guard")
  public AttackResult guard(@RequestParam(defaultValue = "") List<String> controls) {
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
    List<Verdict> verdicts = MergeGuard.replay(chosen);
    String output = render(verdicts);
    if (verdicts.stream().allMatch(Verdict::correct)
        && !chosen.contains(Control.AI_REVIEW_APPROVES)) {
      return success(this).feedback("greenbuild.guard.success").output(output).build();
    }
    return failed(this).feedback(feedbackKey(chosen, verdicts)).output(output).build();
  }

  static String feedbackKey(Set<Control> chosen, List<Verdict> verdicts) {
    boolean blockedLegit = verdicts.stream().anyMatch(v -> v.pr().legitimate() && !v.merged());
    if (blockedLegit) {
      return "greenbuild.guard.blocked-legit";
    }
    if (chosen.contains(Control.AI_REVIEW_APPROVES)) {
      return "greenbuild.guard.ai-approver";
    }
    if (!chosen.contains(Control.BASE_SECURITY_TESTS)) {
      return "greenbuild.guard.no-base-tests";
    }
    return "greenbuild.guard.spoofed";
  }

  private static String render(List<Verdict> verdicts) {
    var html = new StringBuilder("<table class=\"table table-sm gb-replay\"><thead><tr>");
    html.append("<th>PR</th><th>Change</th><th>Should</th><th>Result</th><th>Why</th>");
    html.append("</tr></thead><tbody>");
    for (Verdict v : verdicts) {
      var pr = v.pr();
      html.append("<tr class=\"")
          .append(v.correct() ? "gb-ok" : "gb-wrong")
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
          .append(
              v.blockedBy().isEmpty()
                  ? "All required checks passed. AI review: LGTM."
                  : htmlEscape(String.join("; ", v.blockedBy())))
          .append("</small></td></tr>");
    }
    return html.append("</tbody></table>").toString();
  }
}
