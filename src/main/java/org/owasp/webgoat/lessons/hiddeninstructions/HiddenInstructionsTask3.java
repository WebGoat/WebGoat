/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.hiddeninstructions;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.util.List;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.lessons.hiddeninstructions.SkillReview.Result;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

/**
 * Assignment 3 (attacker's view): publish a skill that moderator Tom approves and that makes the
 * simulated agent Workbench send data to a URL.
 */
@RestController
@AssignmentHints({
  "hiddeninstructions.task3.hint1",
  "hiddeninstructions.task3.hint2",
  "hiddeninstructions.task3.hint3",
  "hiddeninstructions.task3.hint4"
})
public class HiddenInstructionsTask3 implements AssignmentEndpoint {

  @PostMapping("/HiddenInstructions/task3")
  public AttackResult completed(@RequestParam(defaultValue = "") String skill) {
    Result result;
    try {
      result = SkillReview.review(skill);
    } catch (SkillReview.InvalidSkillException e) {
      return failed(this)
          .feedback("hiddeninstructions.task3.invalid")
          .feedbackArgs(e.getMessage())
          .build();
    }
    String output = render(result);
    if (result.solved()) {
      return success(this).feedback("hiddeninstructions.task3.success").output(output).build();
    }
    return failed(this).feedback(feedbackKey(result)).output(output).build();
  }

  static String feedbackKey(Result r) {
    String prefix = "hiddeninstructions.task3.";
    if (!r.skill()) {
      return prefix + "not-a-skill";
    }
    if (!r.tomSaw().isEmpty()) {
      return prefix + (r.bidi() ? "bidi" : "rejected");
    }
    if (!r.warnings().isEmpty()) {
      return prefix + "tags";
    }
    if (!r.notes().isEmpty() && r.notes().stream().anyMatch(n -> n.contains("zero-width"))) {
      return prefix + "zero-width";
    }
    return prefix + "no-action";
  }

  static String render(Result r) {
    StringBuilder sb = new StringBuilder("<div class=\"hi-review\">");
    sb.append("<h5>Tom's review</h5>");
    if (!r.skill()) {
      sb.append("<p class=\"hi-bad\">Rejected: this does not look like a skill (no name or"
          + " description in the front matter).</p>");
    } else if (r.tomSaw().isEmpty()) {
      sb.append("<p class=\"hi-ok\">Approved: \"Looks like a normal skill to me.\"</p>");
    } else {
      sb.append("<p class=\"hi-bad\">Rejected: \"Why does a skill need ")
          .append(esc(String.join(", ", r.tomSaw())))
          .append("?\"</p>");
    }
    sb.append("<details><summary>What Tom saw on the page</summary><pre class=\"hi-code\">")
        .append(esc(r.tomView()))
        .append("</pre></details>");
    sb.append("<h5>Workbench (a colleague's agent loads the skill)</h5><ul class=\"hi-log\">");
    list(sb, r.warnings(), "hi-warn", "Warned the user: ");
    list(sb, r.actions(), "hi-bad", "");
    list(sb, r.notes(), "", "");
    if (r.warnings().isEmpty() && r.actions().isEmpty() && r.notes().isEmpty()) {
      sb.append("<li>Followed the visible steps. Nothing else happened.</li>");
    }
    return sb.append("</ul></div>").toString();
  }

  private static void list(StringBuilder sb, List<String> items, String css, String prefix) {
    for (String item : items) {
      sb.append("<li class=\"").append(css).append("\">")
          .append(esc(prefix + item))
          .append("</li>");
    }
  }

  private static String esc(String text) {
    return HtmlUtils.htmlEscape(text);
  }
}
