/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.integration;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AuthBypassProgressIntegrationTest extends IntegrationTest {

  @ParameterizedTest(name = "lesson visited: {0}, failed attempt first: {1}")
  @CsvSource({"false, false", "false, true", "true, false", "true, true"})
  void recordsAssignmentAndReportCardProgress(boolean visitLesson, boolean failFirst) {
    login("auth-" + UUID.randomUUID());
    if (visitLesson) {
      startLesson("AuthBypass");
    }

    if (failFirst) {
      checkAssignment(
          webGoatUrlConfig.url("auth-bypass/verify-account"),
          Map.of(
              "userId", "12309746",
              "verifyMethod", "SEC_QUESTIONS",
              "secQuestion0", "incorrect",
              "secQuestion1", "incorrect"),
          false);
      assertReportCard(false, 1);
    }

    checkAssignment(
        webGoatUrlConfig.url("auth-bypass/verify-account"),
        Map.of(
            "userId", "12309746",
            "verifyMethod", "SEC_QUESTIONS",
            "secQuestion2", "John",
            "secQuestion3", "Main"),
        true);

    given()
        .relaxedHTTPSValidation()
        .cookie("JSESSIONID", getWebGoatCookie())
        .get(webGoatUrlConfig.url("service/lessonoverview.mvc/AuthBypass"))
        .then()
        .statusCode(200)
        .body("", hasSize(1))
        .body("[0].assignment.name", equalTo("VerifyAccount"))
        .body("[0].solved", equalTo(true));
    assertReportCard(true, failFirst ? 2 : 1);
  }

  private void assertReportCard(boolean solved, int attempts) {
    given()
        .relaxedHTTPSValidation()
        .cookie("JSESSIONID", getWebGoatCookie())
        .header("Accept-Language", "en")
        .get(webGoatUrlConfig.url("service/reportcard.mvc"))
        .then()
        .statusCode(200)
        .body(
            "lessonStatistics.findAll { it.name == 'Authentication Bypasses' }", hasSize(1))
        .body(
            "lessonStatistics.find { it.name == 'Authentication Bypasses' }.solved",
            equalTo(solved))
        .body(
            "lessonStatistics.find { it.name == 'Authentication Bypasses' }.numberOfAttempts",
            equalTo(attempts));
  }
}
