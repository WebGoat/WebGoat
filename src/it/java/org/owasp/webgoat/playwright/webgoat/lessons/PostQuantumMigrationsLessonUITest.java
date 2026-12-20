/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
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
    lesson.goToPage(5);
    lesson
        .getVisibleLessonPage()
        .getByRole(AriaRole.TAB, new Locator.GetByRoleOptions().setName("OpenSSL"))
        .click();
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
    lesson.assertNotSolved(5);

    lesson.field("publicKeySize").fill("1952");
    submit();
    lesson.assertSolved(5);
  }

  @Test
  @DisplayName("the code editor signs with ML-DSA, and its output solves the assignment")
  void signInTheEditor() {
    lesson.goToPage(5);
    var output = lesson.getVisibleLessonPage().locator(".pq-code-output");
    var run = lesson.button("Run");

    // The RSA example of Cryptographic Basics does not fit the ML-DSA key.
    run.click();
    assertThat(output).containsText("line 4: java.security.InvalidKeyException");
    assertThat(output.locator(".pq-code-explanation"))
        .hasText("The key of your session is an ML-DSA-65 key, and a SHA256withRSA signature cannot use it.");
    assertThat(lesson.getVisibleLessonPage().locator(".ace_gutter-cell.ace_error")).hasCount(1);

    lesson.typeCode(
        "pq-editor",
        """
        var signer = Signature.getInstance("ML-DSA");
        signer.initSign(privateKey);
        signer.update(challenge.getBytes(StandardCharsets.UTF_8));
        System.out.println(publicKey.getEncoded().length);
        System.out.println(Base64.getEncoder().encodeToString(signer.sign()));
        """);
    run.click();
    assertThat(output.locator(".pq-code-line")).hasCount(2);
    assertThat(output.locator(".pq-code-line").first()).hasText("1974");

    lesson.button("Use as signature").click();
    assertThat(lesson.field("signature")).hasValue(Pattern.compile("^[A-Za-z0-9+/=]{4000,}$"));
    lesson.field("publicKeySize").fill("1974");
    submit();
    lesson.assertSolved(5);
  }

  @Test
  @DisplayName("the quiz is solved with all answers right")
  void quiz() {
    lesson.goToPage(7);
    lesson.answerQuiz(2, 1, 3, 0, 2, 1, 3, 0, 2, 1);
    lesson.assertSolved(7);
  }

  private void submit() {
    lesson.getVisibleLessonPage().locator(".attack-form button[type='submit']").click();
  }
}
