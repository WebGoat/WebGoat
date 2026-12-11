/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography.postquantum;

import java.util.List;
import java.util.Map;

/**
 * The crypto inventory of a fictional hospital system. Each row has the class the learner must
 * choose and whether it belongs in the first migration wave.
 */
final class CryptoInventory {

  enum Verdict {
    SAFE,
    WEAKENED,
    BROKEN;

    static Verdict parse(String value) {
      if (value == null) {
        return null;
      }
      for (Verdict verdict : values()) {
        if (verdict.name().equalsIgnoreCase(value.trim())) {
          return verdict;
        }
      }
      return null;
    }
  }

  record Row(int number, Verdict verdict, boolean migrateFirst) {}

  record Score(int verdictsCorrect, int prioritiesCorrect) {
    boolean perfect() {
      return verdictsCorrect == ROWS.size() && prioritiesCorrect == ROWS.size();
    }
  }

  static final List<Row> ROWS =
      List.of(
          new Row(1, Verdict.BROKEN, false), // RS256 session JWT, 15 minutes
          new Row(2, Verdict.BROKEN, true), // x25519 for patient records, HNDL
          new Row(3, Verdict.SAFE, false), // X25519MLKEM768 hybrid
          new Row(4, Verdict.SAFE, false), // AES-256-GCM backups
          new Row(5, Verdict.WEAKENED, false), // AES-128-CBC archive
          new Row(6, Verdict.BROKEN, false), // ssh-ed25519 deploy key
          new Row(7, Verdict.BROKEN, true), // P-256 root CA valid until 2045
          new Row(8, Verdict.SAFE, false), // bcrypt password hashes
          new Row(9, Verdict.SAFE, false), // LMS firmware signatures
          new Row(10, Verdict.BROKEN, true), // pinned RSA key in mobile app
          new Row(11, Verdict.SAFE, false)); // mlkem768x25519-sha256 SSH

  private CryptoInventory() {}

  /**
   * Score the answers. The form sends {@code verdict_<n>} with the class and {@code first_<n>} only
   * when the checkbox is checked.
   */
  static Score score(Map<String, String> answers) {
    int verdicts = 0;
    int priorities = 0;
    for (Row row : ROWS) {
      if (Verdict.parse(answers.get("verdict_" + row.number())) == row.verdict()) {
        verdicts++;
      }
      boolean first = answers.containsKey("first_" + row.number());
      if (first == row.migrateFirst()) {
        priorities++;
      }
    }
    return new Score(verdicts, priorities);
  }
}
