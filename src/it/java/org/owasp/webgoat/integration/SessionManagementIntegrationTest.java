/*
 * SPDX-FileCopyrightText: Copyright © 2014 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.integration;

import static org.assertj.core.api.Assertions.assertThat;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SessionManagementIntegrationTest extends IntegrationTest {

  private static final String HIJACK_LOGIN_CONTEXT_PATH = "HijackSession/login";
  private static final String COOKIE_NAME = "hijack_cookie";
  private static final int MAX_NEW_SESSIONS = 80;
  private static final int MAX_TIMESTAMPS = 50;

  private record SessionId(long id, long time) {
    static SessionId parse(String value) {
      var parts = value.split("-");
      return new SessionId(Long.parseLong(parts[0]), Long.parseLong(parts[1]));
    }
  }

  @Test
  void hijackSessionTest() {
    startLesson("HijackSession");

    checkAssignment(
        webGoatUrlConfig.url(HIJACK_LOGIN_CONTEXT_PATH),
        Map.of("username", "webgoat", "password", "webgoat"),
        false);

    assertThat(findHijackedSession()).as("hijacked session").isPresent();
    checkResults("HijackSession");
  }

  /**
   * Looks for a skipped number between two session ids. That session belongs to another user and
   * was made right after the first one, so its timestamp lies between the two. Both loops have a
   * fixed limit.
   */
  private Optional<String> findHijackedSession() {
    var previous = newSession();
    for (int i = 0; i < MAX_NEW_SESSIONS; i++) {
      var next = newSession();
      if (next.id() - previous.id() == 2) {
        for (long t = previous.time(); t <= next.time() && t < previous.time() + MAX_TIMESTAMPS; t++) {
          var session = (previous.id() + 1) + "-" + t;
          if (hijackLogin(session).jsonPath().getBoolean("lessonCompleted")) {
            return Optional.of(session);
          }
        }
      }
      previous = next;
    }
    return Optional.empty();
  }

  /** Logs in without a cookie, the response sets a new session id. */
  private SessionId newSession() {
    var cookie = hijackLogin(null).then().statusCode(200).extract().cookie(COOKIE_NAME);
    assertThat(cookie).as(COOKIE_NAME).isNotBlank();
    return SessionId.parse(cookie);
  }

  private Response hijackLogin(String hijackCookie) {
    var request =
        RestAssured.given()
            .when()
            .relaxedHTTPSValidation()
            .cookie("JSESSIONID", getWebGoatCookie())
            .formParams(Map.of("username", "user", "password", "password"));
    if (hijackCookie != null) {
      request.cookie(COOKIE_NAME, hijackCookie);
    }
    return request.post(webGoatUrlConfig.url(HIJACK_LOGIN_CONTEXT_PATH));
  }
}
