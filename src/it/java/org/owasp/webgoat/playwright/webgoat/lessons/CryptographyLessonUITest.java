/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Locator;
import java.nio.charset.StandardCharsets;
import java.security.interfaces.RSAPrivateKey;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.lessons.cryptography.CryptoUtil;
import org.owasp.webgoat.lessons.cryptography.HashingAssignment;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class CryptographyLessonUITest extends PlaywrightTest {

  private static final Pattern HASH = Pattern.compile("^[0-9A-F]{32,}$");

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("Cryptography");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the lesson is called Cryptographic Basics and every field has a label")
  void titleAndLabels() {
    assertThat(lesson.getPage().locator("#lesson-title")).hasText("Cryptographic Basics");
    for (int page : new int[] {2, 3, 4, 6, 8}) {
      lesson.goToPage(page);
      assertThat(lesson.getVisibleLessonPage().locator(".lesson-panel")).isVisible();
      for (var field : lesson.getVisibleLessonPage().locator(".attack-form input").all()) {
        assertThat(field).hasAccessibleName(Pattern.compile("\\S"));
      }
    }
  }

  @Test
  @DisplayName("the header contains the encoded username and password")
  void decodeBasicAuthentication() {
    lesson.goToPage(2);
    var token = loaded("#basicauthtoken", "Basic ");
    var credentials =
        new String(
                Base64.getDecoder().decode(token.substring(token.indexOf("Basic ") + 6).trim()),
                StandardCharsets.UTF_8)
            .split(":");
    lesson.field("answer_user").fill(credentials[0]);
    lesson.field("answer_pwd").fill("wrong");
    submit();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(2);

    lesson.field("answer_pwd").fill(credentials[1]);
    submit();
    lesson.assertSolved(2);
  }

  @Test
  @DisplayName("the XOR encoded password can be decoded")
  void decodeXor() {
    lesson.goToPage(3);
    var encoded =
        Pattern.compile("\\{xor}([\\w+/=]+)")
            .matcher(loaded("#xortoken", "{xor}"));
    assertThat(encoded.find()).isTrue();
    var bytes = Base64.getDecoder().decode(encoded.group(1));
    for (int i = 0; i < bytes.length; i++) {
      bytes[i] ^= '_';
    }
    lesson.field("answer_pwd1").fill(new String(bytes, StandardCharsets.UTF_8));
    submit();
    lesson.assertSolved(3);
  }

  @Test
  @DisplayName("the passwords behind the hashes can be found")
  void findHashedPasswords() throws Exception {
    lesson.goToPage(4);
    lesson.field("answer_pwd1").fill(findSecret(loaded("#md5token", HASH), "MD5"));
    lesson.field("answer_pwd2").fill(findSecret(loaded("#sha256token", HASH), "SHA-256"));
    submit();
    lesson.assertSolved(4);
  }

  @Test
  @DisplayName("the hashes stay the same when they are requested again")
  void hashesStayTheSame() {
    lesson.goToPage(4);
    var md5 = loaded("#md5token", HASH);
    var sha256 = loaded("#sha256token", HASH);

    // A new password is chosen at random from a short list, so one request can miss a change.
    for (int i = 0; i < 20; i++) {
      assertThat(requestHash("md5")).isEqualTo(md5);
      assertThat(requestHash("sha256")).isEqualTo(sha256);
    }
  }

  /** Request the hash in the browser, with the session of the user. */
  private String requestHash(String algorithm) {
    return (String)
        lesson
            .getPage()
            .evaluate(
                "async algorithm => (await fetch('crypto/hashing/' + algorithm)).text()",
                algorithm);
  }

  @Test
  @DisplayName("the private key gives the modulus and the signature")
  void signModulus() throws Exception {
    lesson.goToPage(6);
    var key = CryptoUtil.getPrivateKeyFromPEM(loaded("#privatekey", "END PRIVATE KEY"));
    var modulus =
        HexFormat.of()
            .withUpperCase()
            .formatHex(((RSAPrivateKey) key).getModulus().toByteArray());
    lesson.field("modulus").fill(modulus);
    lesson.field("signature").fill(CryptoUtil.signMessage(modulus, key));
    submit();
    lesson.assertSolved(6);
  }

  @Test
  @DisplayName("the decrypted message and the file name solve the assignment")
  void useDefaultSecret() {
    // The student finds these answers in the Docker image.
    lesson.goToPage(8);
    lesson.field("secretText").fill("Leaving passwords in docker images is not so secure");
    lesson.field("secretFileName").fill("default_secret");
    submit();
    lesson.assertSolved(8);
  }

  private String findSecret(String hash, String algorithm) throws Exception {
    for (var secret : HashingAssignment.SECRETS) {
      if (hash.trim().equals(HashingAssignment.getHash(secret, algorithm))) {
        return secret;
      }
    }
    throw new AssertionError(
        "No password for " + hash + " in " + Arrays.toString(HashingAssignment.SECRETS));
  }

  /** The text of an element that a lesson script fills. */
  private String loaded(String selector, String expected) {
    Locator element = lesson.getVisibleLessonPage().locator(selector);
    assertThat(element).containsText(expected);
    return element.textContent();
  }

  private String loaded(String selector, Pattern expected) {
    Locator element = lesson.getVisibleLessonPage().locator(selector);
    assertThat(element).containsText(expected);
    return element.textContent();
  }

  private void submit() {
    lesson.getVisibleLessonPage().locator(".attack-form button[type='submit']").click();
  }
}
