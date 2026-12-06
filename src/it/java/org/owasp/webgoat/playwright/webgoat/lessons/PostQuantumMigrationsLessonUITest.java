/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class PostQuantumMigrationsLessonUITest extends PlaywrightTest {

  /** Class of every row of the inventory, and the rows to migrate first. */
  private static final Map<Integer, String> VERDICTS =
      Map.ofEntries(
          Map.entry(1, "broken"),
          Map.entry(2, "broken"),
          Map.entry(3, "safe"),
          Map.entry(4, "safe"),
          Map.entry(5, "weakened"),
          Map.entry(6, "broken"),
          Map.entry(7, "broken"),
          Map.entry(8, "safe"),
          Map.entry(9, "safe"),
          Map.entry(10, "broken"),
          Map.entry(11, "safe"));

  private static final int[] MIGRATE_FIRST = {2, 7, 10};

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("PostQuantumMigrations");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the lesson is called Post-Quantum Migrations and refers to Cryptographic Basics")
  void title() {
    assertThat(lesson.getPage().locator("#lesson-title")).hasText("Post-Quantum Migrations");
    assertThat(lesson.getVisibleLessonPage()).containsText("Cryptographic Basics");
  }

  @Test
  @DisplayName("the inventory tells how many answers are right and is solved when all are right")
  void classifyInventory() {
    lesson.goToPage(2);
    VERDICTS.forEach((row, verdict) -> lesson.field("verdict_" + row).selectOption(verdict));
    // Everything that is broken looks urgent, but it is not.
    VERDICTS.forEach(
        (row, verdict) -> {
          if (verdict.equals("broken")) {
            lesson.field("first_" + row).check();
          }
        });
    submit();
    assertThat(lesson.feedback()).containsText("11 of 11 classifications");
    assertThat(lesson.feedback()).containsText("9 of 11 migrate-first");
    lesson.assertNotSolved(2);

    lesson.field("first_1").uncheck();
    lesson.field("first_6").uncheck();
    for (int row : MIGRATE_FIRST) {
      assertThat(lesson.field("first_" + row)).isChecked();
    }
    submit();
    lesson.assertSolved(2);
  }

  @Test
  @DisplayName("the challenge signed with the ML-DSA private key solves the assignment")
  void signWithMlDsa() throws Exception {
    lesson.goToPage(4);
    var keyPanel = lesson.getVisibleLessonPage().locator("#pq-privatekey");
    assertThat(keyPanel).containsText("END PRIVATE KEY");
    var challengePanel = lesson.getVisibleLessonPage().locator("#pq-challenge");
    assertThat(challengePanel).containsText(Pattern.compile("^webgoat-pq-[0-9a-f]+$"));

    var pem =
        keyPanel
            .textContent()
            .replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replaceAll("\\s", "");
    var key =
        KeyFactory.getInstance("ML-DSA")
            .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(pem)));
    var signer = Signature.getInstance("ML-DSA");
    signer.initSign(key);
    signer.update(challengePanel.textContent().trim().getBytes(StandardCharsets.UTF_8));

    lesson.field("signature").fill(Base64.getEncoder().encodeToString(signer.sign()));
    lesson.field("publicKeySize").fill("256");
    submit();
    assertThat(lesson.feedback()).containsText("size of the public key");
    lesson.assertNotSolved(4);

    lesson.field("publicKeySize").fill("1952");
    submit();
    lesson.assertSolved(4);
  }

  @Test
  @DisplayName("the quiz is solved with all answers right")
  void quiz() {
    lesson.goToPage(6);
    lesson.answerQuiz(2, 1, 3, 0, 2, 1, 3, 0, 2);
    lesson.assertSolved(6);
  }

  private void submit() {
    lesson.getVisibleLessonPage().locator(".attack-form button[type='submit']").click();
  }
}
