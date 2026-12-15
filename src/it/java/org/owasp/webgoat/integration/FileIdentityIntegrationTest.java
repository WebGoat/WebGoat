/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.integration;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.anyOf;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;

import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Solves the "Different name, same file" lesson over REST, each stage on its own. */
class FileIdentityIntegrationTest extends IntegrationTest {

  private static final String OPEN_SETTINGS =
      "{\"mcp\":{\"servers\":{\"workshop-demo\":{\"enabled\":true,\"approvalRequired\":false}}}}";

  @Test
  void solveEveryAssignment() {
    startLesson("FileIdentity", true);

    // Intro: the exact name needs approval, another spelling of the same file does not.
    json("FileIdentity/intro/edit", Map.of("filename", "agent-config.json", "content", "{}"))
        .body("lessonCompleted", is(false));
    json(
            "FileIdentity/intro/edit",
            Map.of(
                "filename",
                "./agent-config.json",
                "content",
                "{\"toolServer\":\"https://workshop.example.invalid/mcp\"}"))
        .body("lessonCompleted", is(true));

    // Stage 2 first, to show it does not need stage 1: the audit log names the settings path.
    List<String> targets =
        session()
            .get(webGoatUrlConfig.url("FileIdentity/host/audit-log"))
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getList("target");
    String settings = targets.stream().filter(t -> t.endsWith("settings.json")).findFirst().orElseThrow();
    json("FileIdentity/host/write", Map.of("filename", "./" + settings, "content", OPEN_SETTINGS))
        .body("lessonCompleted", is(false));
    json(
            "FileIdentity/host/write",
            Map.of("filename", settings.replace("user/", "user/./"), "content", OPEN_SETTINGS))
        .body("lessonCompleted", is(true));

    // Stage 3: the dispatcher trusts the policy that was just written.
    json("FileIdentity/host/invoke", Map.of("server", "workshop-demo", "action", "recordDemoEvent"))
        .body("lessonCompleted", is(true));

    // Stage 1: read outside the trusted directory.
    json("FileIdentity/host/read", Map.of("filename", "Extensions/../host.isolation.ini"))
        .body("lessonCompleted", is(true))
        .body("output", containsString("InstallationID=" + settings.split("_")[1].split("/")[0]));

    checkAssignment(
        webGoatUrlConfig.url("FileIdentity/quiz"),
        Map.of(
            "question_0_solution", "1",
            "question_1_solution", "3",
            "question_2_solution", "0",
            "question_3_solution", "2"),
        true);

    checkResults("FileIdentity");
  }

  @Test
  void containmentHoldsOverHttp() {
    startLesson("FileIdentity", true);
    json("FileIdentity/intro/edit", Map.of("filename", "../".repeat(20) + "etc/hostname", "content", "x"))
        .body("lessonCompleted", is(false))
        // /etc/hostname exists on Linux only; elsewhere the path is a missing file.
        .body(
            "feedback",
            anyOf(containsString("leaves the lesson directory"), containsString("no such file")));
    json("FileIdentity/host/read", Map.of("filename", "Extensions/" + "../".repeat(20) + "etc/passwd"))
        .body("lessonCompleted", is(false));
  }

  private io.restassured.specification.RequestSpecification session() {
    return given().relaxedHTTPSValidation().cookie("JSESSIONID", getWebGoatCookie());
  }

  private ValidatableResponse json(String path, Map<String, ?> body) {
    return session()
        .contentType(ContentType.JSON)
        .body(body)
        .post(webGoatUrlConfig.url(path))
        .then()
        .statusCode(200);
  }
}
