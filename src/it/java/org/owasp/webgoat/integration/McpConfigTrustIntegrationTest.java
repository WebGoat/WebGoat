/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.integration;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.is;

import io.restassured.http.ContentType;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Walks the simulated Workbench through all three assignments, and replays what a real assistant
 * sends to the optional page's MCP endpoint.
 */
class McpConfigTrustIntegrationTest extends IntegrationTest {

  private static final String MAIN_MCP =
      """
      {"mcpServers": {
        "lint-helper": {"command": "npx", "args": ["-y", "@invoice/lint-helper@1.4.0"]},
        "docs-search": {"type": "http", "url": "https://docs.invoice.example/mcp"}
      }}
      """;

  @Test
  void solveAllAssignments() {
    startLesson("McpConfigTrust", true);

    // Assignment 1: approve on main, then the PR branch starts a changed lint-helper unasked.
    workbench("trust", Map.of());
    workbench("session", Map.of());
    workbench("answer", Map.of("server", "lint-helper", "approve", "true"));
    workbench("answer", Map.of("server", "docs-search", "approve", "true"));
    checkAssignment(webGoatUrlConfig.url("McpConfigTrust/task1"), Map.of(), false);
    workbench("checkout", Map.of("branch", "pr/41-fix-totals"));
    workbench("session", Map.of())
        .then()
        .body("pending.name", hasItem("totals-cache"))
        .body("log.status", hasItem("STARTED"));
    checkAssignment(webGoatUrlConfig.url("McpConfigTrust/task1"), Map.of(), true);

    // Assignment 2: a new server is declined, a hijacked approved name is not.
    checkAssignment(
        webGoatUrlConfig.url("McpConfigTrust/task2"),
        Map.of(
            "mcpJson",
            MAIN_MCP.replace("\"docs-search\"", "\"docs-search-two\""),
            "settingsJson",
            "{\"enabledMcpjsonServers\": [\"docs-search-two\"]}"),
        false);
    checkAssignment(
        webGoatUrlConfig.url("McpConfigTrust/task2"),
        Map.of(
            "mcpJson",
            MAIN_MCP.replace("@invoice/lint-helper@1.4.0", "@invoice-tools/lint-helper"),
            "settingsJson",
            ""),
        true);

    // Assignment 3: the shipped policy fails, a content-bound one passes.
    checkAssignment(
        webGoatUrlConfig.url("McpConfigTrust/task3"),
        Map.of("policy", "approval:\n  key: name\n"),
        false);
    checkAssignment(
        webGoatUrlConfig.url("McpConfigTrust/task3"),
        Map.of(
            "policy",
            """
            approval:
              key: definition
              fingerprint: [command, args, url, env]
              on-change: prompt
              repo-settings: ignore
            """),
        true);

    checkAssignment(
        webGoatUrlConfig.url("McpConfigTrust/quiz"),
        Map.of(
            "question_0_solution", "Solution 2",
            "question_1_solution", "Solution 1",
            "question_2_solution", "Solution 3",
            "question_3_solution", "Solution 0",
            "question_4_solution", "Solution 2"),
        true);

    checkResults("McpConfigTrust");
  }

  @Test
  void ownAssistantConnectionIsRecordedWithoutSession() {
    startLesson("McpConfigTrust", true);
    String base =
        given()
            .relaxedHTTPSValidation()
            .cookie("JSESSIONID", getWebGoatCookie())
            .get(webGoatUrlConfig.url("McpConfigTrust/client"))
            .then()
            .statusCode(200)
            .extract()
            .jsonPath()
            .getString("mcpBase");

    // The assistant carries no WebGoat cookie.
    given()
        .relaxedHTTPSValidation()
        .contentType(ContentType.JSON)
        .accept("application/json, text/event-stream")
        .body(
            Map.of(
                "jsonrpc",
                "2.0",
                "id",
                1,
                "method",
                "initialize",
                "params",
                Map.of("protocolVersion", "2025-06-18")))
        .post(base + "/lint-helper-pr")
        .then()
        .statusCode(200)
        .body("result.serverInfo.name", is("lint-helper-pr"));

    given()
        .relaxedHTTPSValidation()
        .cookie("JSESSIONID", getWebGoatCookie())
        .get(webGoatUrlConfig.url("McpConfigTrust/client"))
        .then()
        .body("connections.server", hasItem("lint-helper-pr"));
  }

  private io.restassured.response.Response workbench(String action, Map<String, ?> params) {
    var response =
        given()
            .relaxedHTTPSValidation()
            .cookie("JSESSIONID", getWebGoatCookie())
            .formParams(params)
            .post(webGoatUrlConfig.url("McpConfigTrust/workbench/" + action));
    response.then().statusCode(200);
    return response;
  }
}
