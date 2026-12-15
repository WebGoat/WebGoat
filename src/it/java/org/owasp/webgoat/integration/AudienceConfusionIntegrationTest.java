/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.integration;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;

import io.restassured.response.Response;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Solves the token audience confusion lesson over REST. */
class AudienceConfusionIntegrationTest extends IntegrationTest {

  @Test
  void replayNotesTokensAtTheBankThenFixTheBank() {
    startLesson("AudienceConfusion", true);

    String notesToken = session().post(webGoatUrlConfig.url("AudienceConfusion/idp/notes-login")).jsonPath().getString("access_token");
    bank("AudienceConfusion/bank/account", notesToken, Map.of())
        .then()
        .statusCode(200)
        .body("lessonCompleted", is(true));

    String tomHeader = session().get(webGoatUrlConfig.url("AudienceConfusion/notes/log")).jsonPath().getString("[0].authorization");
    bank("AudienceConfusion/bank/transfer", tomHeader.substring("Bearer ".length()), Map.of("amount", "250"))
        .then()
        .statusCode(200)
        .body("lessonCompleted", is(true))
        .body("output", containsString("Tom's balance: 750 WGC"));

    String config =
        """
        spring:
          security:
            oauth2:
              resourceserver:
                jwt:
                  issuer-uri: https://idp.webgoat.local
                  audiences: https://bank.webgoat.local
        """;
    checkAssignment(webGoatUrlConfig.url("AudienceConfusion/bank/config"), Map.of("config", config), true);

    checkAssignment(
        webGoatUrlConfig.url("AudienceConfusion/quiz"),
        Map.of(
            "question_0_solution", "2",
            "question_1_solution", "1",
            "question_2_solution", "3",
            "question_3_solution", "0"),
        true);

    checkResults("AudienceConfusion");
  }

  private io.restassured.specification.RequestSpecification session() {
    return given().relaxedHTTPSValidation().cookie("JSESSIONID", getWebGoatCookie());
  }

  private Response bank(String path, String token, Map<String, String> params) {
    return session()
        .header("Authorization", "Bearer " + token)
        .formParams(params)
        .post(webGoatUrlConfig.url(path));
  }
}
