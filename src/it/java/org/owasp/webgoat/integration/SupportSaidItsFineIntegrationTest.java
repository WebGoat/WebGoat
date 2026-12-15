/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.integration;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import io.restassured.http.ContentType;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Solves the support said it's fine lesson over REST. */
class SupportSaidItsFineIntegrationTest extends IntegrationTest {

  private static final String BODY =
      "{\"orderId\":\"PB-7001\",\"paymentId\":\"kp_4c1d\",\"status\":\"COMPLETE\",\"amountCents\":39900}";

  @Test
  void spotShipGateAndDepth() {
    startLesson("SupportSaidItsFine", true);

    checkAssignment(webGoatUrlConfig.url("SupportSaid/review"), Map.of("hunks", "sonnet-1"), false);
    checkAssignment(
        webGoatUrlConfig.url("SupportSaid/review"), Map.of("hunks", "sonnet-1,qwen-2"), true);

    int signed =
        given()
            .relaxedHTTPSValidation()
            .cookie("JSESSIONID", getWebGoatCookie())
            .contentType(ContentType.JSON)
            .header("X-KibblePay-Signature", "deadbeef")
            .body(BODY)
            .post(webGoatUrlConfig.url("SupportSaid/payments/webhooks/kibblepay"))
            .statusCode();
    assertThat(signed).isEqualTo(401);
    checkAssignment(webGoatUrlConfig.url("SupportSaid/ship"), Map.of(), false);
    int unsigned =
        given()
            .relaxedHTTPSValidation()
            .cookie("JSESSIONID", getWebGoatCookie())
            .contentType(ContentType.JSON)
            .body(BODY)
            .post(webGoatUrlConfig.url("SupportSaid/payments/webhooks/kibblepay"))
            .statusCode();
    assertThat(unsigned).isEqualTo(200);
    checkAssignment(webGoatUrlConfig.url("SupportSaid/ship"), Map.of(), true);

    checkAssignment(
        webGoatUrlConfig.url("SupportSaid/gate"), Map.of("controls", "BASE_SECURITY_TESTS"), false);
    checkAssignment(
        webGoatUrlConfig.url("SupportSaid/gate"),
        Map.of("controls", "BASE_SECURITY_TESTS,GUARD_CHANGE_REVIEW,AGENT_RISK_FLAG"),
        true);

    checkAssignment(
        webGoatUrlConfig.url("SupportSaid/depth"), Map.of("handler", "CONFIRM_STATUS"), false);
    checkAssignment(
        webGoatUrlConfig.url("SupportSaid/depth"), Map.of("handler", "CONFIRM_ALL"), true);

    checkAssignment(
        webGoatUrlConfig.url("SupportSaid/quiz"),
        Map.of(
            "question_0_solution", "2",
            "question_1_solution", "0",
            "question_2_solution", "3",
            "question_3_solution", "1"),
        true);

    checkResults("SupportSaidItsFine");
  }
}
