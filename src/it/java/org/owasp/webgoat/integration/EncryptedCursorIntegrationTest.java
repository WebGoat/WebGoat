/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.integration;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import io.restassured.path.json.JsonPath;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Solves "The next page knows too much" over REST. */
class EncryptedCursorIntegrationTest extends IntegrationTest {

  private static final String CHARACTERS = "abcdefghijklmnopqrstuvwxyz0123456789 :";
  private static final String OWN_TITLE = "My own ticket ".repeat(6).trim();
  private static final int NONCE_BYTES = 12;
  private static final int MAX_ROUNDS = 100;
  private static final int CURSORS_PER_ROUND = 200;

  /**
   * The attacks need thousands of requests. REST Assured opens a connection for each of them, and
   * then Windows runs out of ports for the tests that follow. This client reuses its connections.
   */
  private final HttpClient client =
      HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

  private String next(String version, String text, int size) {
    var url =
        webGoatUrlConfig.url(
            "EncryptedCursor/%s/tickets/search?q=%s&size=%d"
                .formatted(version, URLEncoder.encode(text, StandardCharsets.UTF_8), size));
    var request =
        HttpRequest.newBuilder(URI.create(url))
            .header("Cookie", "JSESSIONID=" + getWebGoatCookie())
            .build();
    try {
      var response = client.send(request, HttpResponse.BodyHandlers.ofString());
      assertThat(response.statusCode()).isEqualTo(200);
      return JsonPath.from(response.body()).getString("next");
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(e);
    }
  }

  private static byte[] decode(String cursor) {
    return Base64.getUrlDecoder().decode(cursor);
  }

  private static String titleIn(String cursorText) {
    return JsonPath.from(cursorText).getString("after");
  }

  @Test
  void solveTheLesson() {
    startLesson("EncryptedCursor", true);

    checkAssignment(
        webGoatUrlConfig.url("EncryptedCursor/plain"),
        Map.of("title", titleIn(new String(decode(next("plain", "", 3)), StandardCharsets.UTF_8))),
        true);
    checkAssignment(
        webGoatUrlConfig.url("EncryptedCursor/nonce"),
        Map.of("title", titleFromRepeatedNonce()),
        true);
    checkAssignment(
        webGoatUrlConfig.url("EncryptedCursor/sealed"), Map.of("title", guessTitle()), true);
    checkAssignment(
        webGoatUrlConfig.url("EncryptedCursor/fix"),
        Map.of("check", "AFTER_PAGE", "nonce", "KEY_PER_CURSOR", "bound", "YES"),
        false);
    checkAssignment(
        webGoatUrlConfig.url("EncryptedCursor/fix"),
        Map.of("check", "IN_QUERY", "nonce", "KEY_PER_CURSOR", "bound", "YES"),
        true);
    checkAssignment(
        webGoatUrlConfig.url("EncryptedCursor/quiz"),
        Map.of(
            "question_0_solution", "2",
            "question_1_solution", "0",
            "question_2_solution", "3",
            "question_3_solution", "1",
            "question_4_solution", "2"),
        true);

    checkResults("EncryptedCursor");
  }

  private String titleFromRepeatedNonce() {
    given()
        .relaxedHTTPSValidation()
        .cookie("JSESSIONID", getWebGoatCookie())
        .formParam("title", OWN_TITLE)
        .post(webGoatUrlConfig.url("EncryptedCursor/own-ticket"))
        .then()
        .statusCode(200);

    Map<String, byte[]> own = new HashMap<>();
    Map<String, byte[]> hidden = new HashMap<>();
    for (int round = 0; round < MAX_ROUNDS; round++) {
      own.putAll(collect(OWN_TITLE));
      hidden.putAll(collect("Confidential"));
      for (var entry : own.entrySet()) {
        byte[] other = hidden.get(entry.getKey());
        if (other != null) {
          return decrypt(entry.getValue(), other);
        }
      }
    }
    throw new AssertionError("no repeated nonce");
  }

  private Map<String, byte[]> collect(String text) {
    Map<String, byte[]> cursors = new HashMap<>();
    IntStream.range(0, CURSORS_PER_ROUND)
        .parallel()
        .mapToObj(i -> next("nonce", text, 1))
        .toList()
        // 16 characters of base64 are the 12 bytes of the nonce.
        .forEach(cursor -> cursors.put(cursor.substring(0, 16), decode(cursor)));
    return cursors;
  }

  private static String decrypt(byte[] own, byte[] hidden) {
    byte[] ownText =
        "{\"after\":\"%s\",\"id\":9}".formatted(OWN_TITLE).getBytes(StandardCharsets.UTF_8);
    int tagBytes = 16;
    byte[] text = new byte[hidden.length - NONCE_BYTES - tagBytes];
    for (int i = 0; i < text.length; i++) {
      text[i] = (byte) (ownText[i] ^ own[NONCE_BYTES + i] ^ hidden[NONCE_BYTES + i]);
    }
    return titleIn(new String(text, StandardCharsets.UTF_8));
  }

  private String guessTitle() {
    String known = "confidential: ";
    while (true) {
      String prefix = known;
      var found =
          CHARACTERS
              .chars()
              .mapToObj(c -> prefix + (char) c)
              .filter(text -> next("sealed", text, 1) != null)
              .findFirst();
      if (found.isEmpty()) {
        return known;
      }
      known = found.get();
    }
  }
}
