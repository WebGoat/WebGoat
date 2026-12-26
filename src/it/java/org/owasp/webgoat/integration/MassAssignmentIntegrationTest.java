/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.integration;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.containsString;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Solves the "Mass Assignment" lesson over REST and checks that the fixed endpoint holds. */
class MassAssignmentIntegrationTest extends IntegrationTest {

  @Test
  void solveEveryAssignment() {
    startLesson("MassAssignment", true);

    // Stage 1: the exact name is refused, the nested path is not.
    checkAssignment(url("stage1/profile"), Map.of("membership", "PREMIUM"), false);
    checkAssignment(url("stage1/profile"), Map.of("membership.tier", "PREMIUM"), true);

    // Stage 2: the patched paths are refused, a list index is not.
    checkAssignment(url("stage2/profile"), Map.of("membership.tier", "PREMIUM"), false);
    checkAssignment(url("stage2/profile"), Map.of("roles[1]", "ADMIN"), true);

    checkAssignment(url("fix"), Map.of("fix", List.of("A", "B", "C")), false);
    checkAssignment(url("fix"), Map.of("fix", List.of("B", "C")), true);

    checkAssignment(url("test"), Map.of("test", "A"), false);
    checkAssignment(url("test"), Map.of("test", "B"), true);

    checkAssignment(
        url("quiz"),
        Map.of(
            "question_0_solution", "2",
            "question_1_solution", "1",
            "question_2_solution", "3",
            "question_3_solution", "0"),
        true);

    checkResults("MassAssignment");
  }

  @Test
  void fixedEndpointIgnoresTheBypasses() {
    startLesson("MassAssignment", true);
    given()
        .relaxedHTTPSValidation()
        .cookie("JSESSIONID", getWebGoatCookie())
        .formParams(Map.of("displayName", "Tom", "roles[1]", "ADMIN", "membership.tier", "PREMIUM"))
        .post(url("fixed/profile"))
        .then()
        .statusCode(200)
        .body("ignored", hasItem("roles[1]"))
        .body("ignored", hasItem("membership.tier"))
        .body("output", containsString("Tom"))
        .body("output", not(containsString("ADMIN")))
        .body("output", not(containsString("PREMIUM")));
  }

  private String url(String path) {
    return webGoatUrlConfig.url("MassAssignment/" + path);
  }
}
