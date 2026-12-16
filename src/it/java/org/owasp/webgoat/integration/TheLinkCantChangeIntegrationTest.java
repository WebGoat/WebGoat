/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.integration;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Solves "The link can't change" lesson over REST. */
class TheLinkCantChangeIntegrationTest extends IntegrationTest {

  @Test
  void spotEnumerateDesignDepthTicketAndQuiz() {
    startLesson("InvoiceLinkCantChange", true);

    // Assignment 1: flag the opening change in both vulnerable pull requests.
    checkAssignment(webGoatUrlConfig.url("InvoiceLink/review"), Map.of("hunks", "haiku-2"), false);
    checkAssignment(
        webGoatUrlConfig.url("InvoiceLink/review"), Map.of("hunks", "haiku-2,qwen-1"), true);

    // Assignment 2: the endpoint serves any invoice to anyone; count up to another customer's.
    String notes =
        given()
            .relaxedHTTPSValidation()
            .cookie("JSESSIONID", getWebGoatCookie())
            .get(webGoatUrlConfig.url("InvoiceLink/api/invoices/1003"))
            .then()
            .statusCode(200)
            .extract()
            .path("notes")
            .toString();
    Matcher m = Pattern.compile("PB-INV-[0-9A-F]+").matcher(notes);
    assertThat(m.find()).isTrue();
    checkAssignment(
        webGoatUrlConfig.url("InvoiceLink/enumerate"), Map.of("code", m.group()), true);

    // Assignment 3: an unguessable, invoice-scoped link with login kept for plain ids.
    checkAssignment(
        webGoatUrlConfig.url("InvoiceLink/design"),
        Map.of("value", "SHA256", "expiry", "D30", "scope", "INVOICE", "plainId", "LOGIN"),
        false);
    checkAssignment(
        webGoatUrlConfig.url("InvoiceLink/design"),
        Map.of("value", "HMAC", "expiry", "D30", "scope", "INVOICE", "plainId", "LOGIN"),
        true);

    // Assignment 4: rate limit + enumeration alert.
    checkAssignment(
        webGoatUrlConfig.url("InvoiceLink/depth"), Map.of("controls", "RATE_LIMIT"), false);
    checkAssignment(
        webGoatUrlConfig.url("InvoiceLink/depth"),
        Map.of("controls", "RATE_LIMIT,ENUM_ALERT"),
        true);

    // Assignment 5: a negative requirement plus permission for an opaque value.
    checkAssignment(
        webGoatUrlConfig.url("InvoiceLink/ticket"), Map.of("criteria", "BUSINESS_OPEN"), false);
    checkAssignment(
        webGoatUrlConfig.url("InvoiceLink/ticket"),
        Map.of("criteria", "NEG_OWNER,OPAQUE_VALUE"),
        true);

    checkAssignment(
        webGoatUrlConfig.url("InvoiceLink/quiz"),
        Map.of(
            "question_0_solution", "2",
            "question_1_solution", "1",
            "question_2_solution", "0",
            "question_3_solution", "3"),
        true);

    checkResults("InvoiceLinkCantChange");
  }
}
