/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography.postquantum;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import java.util.Map;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

/** Classify a crypto inventory and pick what to migrate first. */
@RestController
@AssignmentHints({
  "pq-inventory.hints.1",
  "pq-inventory.hints.2",
  "pq-inventory.hints.3",
  "pq-inventory.hints.4",
  "pq-inventory.hints.5"
})
public class PostQuantumInventoryAssignment implements AssignmentEndpoint {

  @PostMapping("/crypto/pq/inventory")
  @ResponseBody
  public AttackResult completed(@RequestParam Map<String, String> answers) {
    CryptoInventory.Score score = CryptoInventory.score(answers);
    if (score.perfect()) {
      return success(this).feedback("pq-inventory.success").build();
    }
    // Only counts, never which rows, so the learner has to reason about each row.
    return failed(this)
        .feedback("pq-inventory.partial")
        .feedbackArgs(
            score.verdictsCorrect(),
            CryptoInventory.ROWS.size(),
            score.prioritiesCorrect(),
            CryptoInventory.ROWS.size())
        .build();
  }
}
