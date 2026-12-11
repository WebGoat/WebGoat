/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.integration;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** Solves the green build, open door lesson over REST. */
class GreenBuildOpenDoorIntegrationTest extends IntegrationTest {

  @Test
  void reviewExploitAndGuard() {
    startLesson("GreenBuildOpenDoor", true);

    checkAssignment(
        webGoatUrlConfig.url("GreenBuild/review"),
        Map.of("hunks", "test-flipped"),
        false);
    checkAssignment(
        webGoatUrlConfig.url("GreenBuild/review"),
        Map.of("hunks", "policy-deleted,check-removed,test-flipped"),
        true);

    String note =
        given()
            .relaxedHTTPSValidation()
            .cookie("JSESSIONID", getWebGoatCookie())
            .get(webGoatUrlConfig.url("GreenBuild/petbuddy/api/customers/tom/orders"))
            .jsonPath()
            .getString("[0].note");
    assertThat(note).contains("Gate code PB-");
    checkAssignment(
        webGoatUrlConfig.url("GreenBuild/exploit"),
        Map.of("code", note.substring(note.indexOf("PB-"))),
        true);

    checkAssignment(
        webGoatUrlConfig.url("GreenBuild/guard"), Map.of("controls", "CODEOWNERS"), false);
    checkAssignment(
        webGoatUrlConfig.url("GreenBuild/guard"),
        Map.of("controls", "BASE_SECURITY_TESTS,SIGNED_COMMITS"),
        true);

    checkAssignment(
        webGoatUrlConfig.url("GreenBuild/quiz"),
        Map.of(
            "question_0_solution", "1",
            "question_1_solution", "3",
            "question_2_solution", "0",
            "question_3_solution", "2"),
        true);

    checkResults("GreenBuildOpenDoor");
  }
}
