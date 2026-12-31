/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.integration;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.CoreMatchers.is;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Solves the "Session Fixation" lesson over REST and checks the simulated portal. */
class SessionFixationIntegrationTest extends IntegrationTest {

  private static final Pattern SESSION_ID =
      Pattern.compile("<code class=[^>]*>([A-Za-z0-9_-]{32})<");

  @Test
  void solveEveryAssignment() {
    startLesson("SessionFixation", true);

    String startOutput =
        given()
            .relaxedHTTPSValidation()
            .cookie("JSESSIONID", getWebGoatCookie())
            .post(url("start"))
            .then()
            .statusCode(200)
            .body("lessonCompleted", is(false))
            .extract()
            .path("output");
    var matcher = SESSION_ID.matcher(startOutput);
    assertThat(matcher.find()).isTrue();
    String sid = matcher.group(1);

    checkAssignment(url("portal"), Map.of("sid", sid), false);
    checkAssignment(url("victim/login"), Map.of("sid", sid), false);
    checkAssignment(url("portal"), Map.of("sid", sid), true);

    checkAssignment(url("fix"), Map.of("fix", List.of("A", "B", "C")), false);
    checkAssignment(url("fix"), Map.of("fix", List.of("A", "B")), true);

    checkAssignment(
        url("quiz"),
        Map.of(
            "question_0_solution", "1",
            "question_1_solution", "2",
            "question_2_solution", "1",
            "question_3_solution", "2"),
        true);

    checkResults("SessionFixation");
  }

  private String url(String path) {
    return webGoatUrlConfig.url("SessionFixation/" + path);
  }
}
