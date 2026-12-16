/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.TheLinkCantChangeLessonPage;

public class TheLinkCantChangeLessonUITest extends PlaywrightTest {

  private static final String OPEN_INVOICE_DIFF =
      """
      diff --git a/src/main/java/com/petbuddy/billing/InvoiceController.java b/src/main/java/com/petbuddy/billing/InvoiceController.java
      -    if (!invoice.customer().equals(caller.getName())) {
      -      throw new AccessDeniedException("Customers can only download their own invoices");
      -    }
      """;

  private TheLinkCantChangeLessonPage lessonPage;

  @BeforeEach
  void navigateToLesson(Browser browser) {
    var lessonName = new LessonName("InvoiceLinkCantChange");
    var page = Authentication.sylvester(browser);

    this.lessonPage = new TheLinkCantChangeLessonPage(page);
    lessonPage.resetLesson(lessonName);
    lessonPage.open(lessonName);
  }

  @Test
  @DisplayName("Spot the hole, enumerate invoices, design a safe link, fix the ticket")
  void shouldSolveTheLesson() {
    // Assignment 1 (page 3): flag the opening change in both vulnerable pull requests.
    lessonPage.navigateTo(3);
    lessonPage.flagHunk("haiku-2");
    lessonPage.submitReview();
    assertThat(lessonPage.reviewFeedback()).containsText("You missed #93");
    lessonPage.flagHunk("qwen-1");
    lessonPage.submitReview();
    assertThat(lessonPage.reviewFeedback()).containsText("deleted the owner check outright");

    // Assignment 2 (page 4): count up to another customer's invoice and read its code.
    lessonPage.navigateTo(4);
    lessonPage.openInvoice("1003");
    // The Open button fires an async fetch; wait for the response to render before reading it.
    assertThat(lessonPage.invoiceResponse()).containsText("PB-INV-");
    String body = lessonPage.invoiceResponse().textContent();
    Matcher m = Pattern.compile("PB-INV-[0-9A-F]+").matcher(body);
    assertThat(m.find()).isTrue();
    lessonPage.submitCode(m.group());
    assertThat(lessonPage.countFeedback()).containsText("without logging in");

    // Assignment 3 (page 6): reversible value fails, HMAC succeeds.
    lessonPage.navigateTo(6);
    lessonPage.design("BASE64", "D30", "INVOICE", "LOGIN");
    assertThat(lessonPage.designFeedback()).containsText("Base64 is an encoding");
    lessonPage.design("HMAC", "D30", "INVOICE", "LOGIN");
    assertThat(lessonPage.designFeedback()).containsText("every attack is blocked");

    // Assignment 4 (page 7): rate limit alone does not catch it; add the alert.
    lessonPage.navigateTo(7);
    lessonPage.chooseControls("RATE_LIMIT");
    assertThat(lessonPage.depthFeedback()).containsText("tell you the walk is happening");
    lessonPage.chooseControls("RATE_LIMIT", "ENUM_ALERT");
    assertThat(lessonPage.depthFeedback()).containsText("throttled and noticed");

    // Assignment 5 (page 8): a positive-only ticket fails; add a negative requirement.
    lessonPage.navigateTo(8);
    lessonPage.fixTicket("BUSINESS_OPEN", "OPAQUE_VALUE");
    assertThat(lessonPage.ticketFeedback()).containsText("only says what must open");
    lessonPage.fixTicket("NEG_OWNER", "OPAQUE_VALUE");
    assertThat(lessonPage.ticketFeedback()).containsText("both halves");

    // Optional (page 9): the own-agent diff checker flags an opened endpoint.
    lessonPage.navigateTo(9);
    lessonPage.checkDiff(OPEN_INVOICE_DIFF);
    assertThat(lessonPage.ownAgentReport()).containsText("Logged-in IDOR");

    // Quiz (page 11).
    lessonPage.navigateTo(11);
    lessonPage.solveQuiz();
  }
}
