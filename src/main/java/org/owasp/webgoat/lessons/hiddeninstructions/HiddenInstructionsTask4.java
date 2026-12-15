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
import org.owasp.webgoat.lessons.hiddeninstructions.SkillPolicyScenarios.Run;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment 4 (the fix): the learner writes the SkillShelf publishing policy. Solved when no
 * hidden part reaches a user and every harmless skill is still published.
 */
@RestController
@AssignmentHints({
  "hiddeninstructions.task4.hint1",
  "hiddeninstructions.task4.hint2",
  "hiddeninstructions.task4.hint3",
  "hiddeninstructions.task4.hint4"
})
public class HiddenInstructionsTask4 implements AssignmentEndpoint {

  @PostMapping("/HiddenInstructions/task4")
  public AttackResult completed(@RequestParam(defaultValue = "") String policy) {
    SkillPolicy.Parsed parsed;
    try {
      parsed = SkillPolicy.parse(policy);
    } catch (SkillPolicy.InvalidPolicyException e) {
      return failed(this)
          .feedback("hiddeninstructions.task4.invalid")
          .feedbackArgs(e.getMessage())
          .build();
    }
    List<Run> runs = SkillPolicyScenarios.run(parsed.policy());
    String output = SkillPolicyScenarios.render(runs, parsed.notes());
    if (runs.stream().allMatch(Run::passed)) {
      return success(this).feedback("hiddeninstructions.task4.success").output(output).build();
    }
    return failed(this)
        .feedback(SkillPolicyScenarios.feedbackKey(parsed.policy(), runs))
        .output(output)
        .build();
  }
}
