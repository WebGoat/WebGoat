/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography.postquantum;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CryptoInventoryTest {

  /** The answers of the inventory, as the form sends them. */
  static Map<String, String> correctAnswers() {
    Map<String, String> answers = new HashMap<>();
    for (var row : CryptoInventory.ROWS) {
      answers.put("verdict_" + row.number(), row.verdict().name().toLowerCase());
      if (row.migrateFirst()) {
        answers.put("first_" + row.number(), "true");
      }
    }
    return answers;
  }

  @Test
  void allAnswersRight() {
    var score = CryptoInventory.score(correctAnswers());

    assertThat(score.perfect()).isTrue();
    assertThat(score.verdictsCorrect()).isEqualTo(11);
    assertThat(score.prioritiesCorrect()).isEqualTo(11);
  }

  @Test
  void classesRightButPriorityWrong() {
    var answers = correctAnswers();
    // Row 1 is broken, but a 15-minute session token is not urgent.
    answers.put("first_1", "true");
    // Row 10 is urgent because of the app release, not because of the data.
    answers.remove("first_10");

    var score = CryptoInventory.score(answers);

    assertThat(score.perfect()).isFalse();
    assertThat(score.verdictsCorrect()).isEqualTo(11);
    assertThat(score.prioritiesCorrect()).isEqualTo(9);
  }

  @Test
  void oneClassWrong() {
    var answers = correctAnswers();
    // The hybrid group looks like X25519, but is safe.
    answers.put("verdict_3", "broken");

    var score = CryptoInventory.score(answers);

    assertThat(score.perfect()).isFalse();
    assertThat(score.verdictsCorrect()).isEqualTo(10);
    assertThat(score.prioritiesCorrect()).isEqualTo(11);
  }

  @Test
  void missingAndUnknownAnswersCountAsWrong() {
    var answers = correctAnswers();
    answers.remove("verdict_8");
    answers.put("verdict_9", "maybe");

    assertThat(CryptoInventory.score(answers).verdictsCorrect()).isEqualTo(9);
  }

  @Test
  void theUrgentRowsAreTheHarvestedDataTheRootAndThePinnedKey() {
    assertThat(CryptoInventory.ROWS)
        .filteredOn(CryptoInventory.Row::migrateFirst)
        .extracting(CryptoInventory.Row::number)
        .containsExactly(2, 7, 10);
  }
}
