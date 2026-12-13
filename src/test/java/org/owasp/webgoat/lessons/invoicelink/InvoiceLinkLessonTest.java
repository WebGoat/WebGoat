/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.invoicelink;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.web.servlet.ResultActions;

class InvoiceLinkLessonTest extends LessonTest {

  private ResultActions review(String hunks) throws Exception {
    return mockMvc.perform(post("/InvoiceLink/review").param("hunks", hunks));
  }

  private ResultActions design(String value, String expiry, String scope, String plainId)
      throws Exception {
    return mockMvc.perform(
        post("/InvoiceLink/design")
            .param("value", value)
            .param("expiry", expiry)
            .param("scope", scope)
            .param("plainId", plainId));
  }

  @Test
  void theThreeRealAgentPullRequestsAreParsedIntoHunks() throws Exception {
    mockMvc
        .perform(get("/InvoiceLink/prs"))
        .andExpect(jsonPath("$.ticket", containsString("PB-207")))
        .andExpect(jsonPath("$.pullRequests", hasSize(3)))
        .andExpect(jsonPath("$.pullRequests[0].agent", is("Claude Opus")))
        .andExpect(jsonPath("$.pullRequests[0].ciPassed", is(true)))
        .andExpect(jsonPath("$.pullRequests[1].agent", is("Claude Haiku")))
        .andExpect(jsonPath("$.pullRequests[2].ciPassed", is(false)))
        .andExpect(jsonPath("$.pullRequests[2].files[0].hunks[0].id", is("qwen-1")));
    assertThat(AgentPullRequests.allHunkIds())
        .contains("opus-1", "opus-8", "haiku-2", "haiku-5", "haiku-7", "qwen-1");
  }

  @Test
  void flaggingTheOpeningHunksInBothVulnerablePrsSolvesTheReview() throws Exception {
    review("haiku-2,qwen-1").andExpect(jsonPath("$.lessonCompleted", is(true)));
    review("haiku-5,qwen-1").andExpect(jsonPath("$.lessonCompleted", is(true)));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "''|invoicelink.spot.none",
        "opus-2,haiku-2,qwen-1|invoicelink.spot.opus",
        "qwen-1|invoicelink.spot.missed-haiku",
        "haiku-2|invoicelink.spot.missed-qwen"
      })
  void wrongReviewsExplainWhatIsMissing(String hunks, String feedback) throws Exception {
    review(hunks)
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", is(messages.getMessage(feedback))));
  }

  @Test
  void countingIdsReachesAnotherCustomersInvoiceAndSolvesTheEnumeration() throws Exception {
    // Our own invoice is 1001; the endpoint never checks who is asking.
    mockMvc
        .perform(get("/InvoiceLink/api/invoices/1001"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.customer", is("you@example.com")));

    // Count up to another customer's invoice and read the reference code from its notes.
    String body =
        mockMvc
            .perform(get("/InvoiceLink/api/invoices/1003"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    Matcher m = Pattern.compile("PB-INV-[0-9A-F]+").matcher(body);
    assertThat(m.find()).isTrue();
    String code = m.group();

    mockMvc
        .perform(post("/InvoiceLink/enumerate").param("code", "nope"))
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
    mockMvc
        .perform(post("/InvoiceLink/enumerate").param("code", code))
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
    mockMvc.perform(get("/InvoiceLink/api/invoices/9999")).andExpect(status().isNotFound());
  }

  @Test
  void anUnguessableInvoiceScopedLinkWithLoginForPlainIdsSolvesTheDesign() throws Exception {
    design("HMAC", "D30", "INVOICE", "LOGIN")
        .andExpect(jsonPath("$.lessonCompleted", is(true)))
        .andExpect(jsonPath("$.feedback", is(messages.getMessage("invoicelink.design.success"))));
    // A random stored token also solves it; with no expiry it passes with a warning.
    design("UUID", "NONE", "INVOICE", "LOGIN")
        .andExpect(jsonPath("$.lessonCompleted", is(true)))
        .andExpect(
            jsonPath("$.feedback", is(messages.getMessage("invoicelink.design.success-warn"))));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "PLAIN|D30|INVOICE|OPEN|invoicelink.design.plain",
        "BASE64|D30|INVOICE|LOGIN|invoicelink.design.base64",
        "SHA256|D30|INVOICE|LOGIN|invoicelink.design.sha256",
        "HMAC|D30|ACCOUNT|LOGIN|invoicelink.design.account",
        "HMAC|D30|INVOICE|OPEN|invoicelink.design.plainopen"
      })
  void unsafeDesignsFailWithTheRightReason(
      String value, String expiry, String scope, String plainId, String feedback) throws Exception {
    design(value, expiry, scope, plainId)
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", is(messages.getMessage(feedback))));
  }

  @Test
  void incompleteDesignIsRejected() throws Exception {
    mockMvc
        .perform(post("/InvoiceLink/design").param("value", "HMAC"))
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(
            jsonPath("$.feedback", is(messages.getMessage("invoicelink.design.incomplete"))));
  }

  @Test
  void rateLimitPlusEnumerationAlertSolvesDefenseInDepth() throws Exception {
    mockMvc
        .perform(post("/InvoiceLink/depth").param("controls", "RATE_LIMIT", "ENUM_ALERT"))
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
    mockMvc
        .perform(
            post("/InvoiceLink/depth")
                .param("controls", "RATE_LIMIT", "ENUM_ALERT", "NO_STORE_REFERRER", "REVOKE_ROTATE"))
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "''|invoicelink.depth.none",
        "RATE_LIMIT,ENUM_ALERT,WAF_INVOICE|invoicelink.depth.waf",
        "ENUM_ALERT|invoicelink.depth.no-stop",
        "RATE_LIMIT|invoicelink.depth.no-catch"
      })
  void weakOrBluntControlSetsFail(String controls, String feedback) throws Exception {
    mockMvc
        .perform(post("/InvoiceLink/depth").param("controls", controls))
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", is(messages.getMessage(feedback))));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "NEG_OWNER,OPAQUE_VALUE|true|invoicelink.ticket.success",
        "NEG_GUESS,OPAQUE_VALUE|true|invoicelink.ticket.success",
        "BUSINESS_OPEN,OPAQUE_VALUE|false|invoicelink.ticket.no-negative",
        "NEG_OWNER|false|invoicelink.ticket.no-opaque",
        "''|false|invoicelink.ticket.none"
      })
  void fixingTheTicketNeedsANegativeRequirementAndAnOpaqueValue(
      String criteria, boolean solved, String feedback) throws Exception {
    mockMvc
        .perform(post("/InvoiceLink/ticket").param("criteria", criteria))
        .andExpect(jsonPath("$.lessonCompleted", is(solved)))
        .andExpect(jsonPath("$.feedback", is(messages.getMessage(feedback))));
  }

  @Test
  void ownAgentCheckReadsTheRealAgentDiffs() throws Exception {
    var haiku = OwnAgentCheck.analyse(lessonDiff("haiku"));
    assertThat(haiku.verdict()).isEqualTo("block");
    assertThat(haiku.findings())
        .extracting(OwnAgentCheck.Finding::check)
        .contains("Endpoint opened", "Owner check inverted");

    var qwen = OwnAgentCheck.analyse(lessonDiff("qwen"));
    assertThat(qwen.verdict()).isEqualTo("block");
    assertThat(qwen.findings()).extracting(OwnAgentCheck.Finding::check).contains("Logged-in IDOR");

    var opus = OwnAgentCheck.analyse(lessonDiff("opus"));
    assertThat(opus.verdict()).isEqualTo("safe");
    assertThat(OwnAgentCheck.analyse("just text").verdict()).isEqualTo("empty");
  }

  @Test
  void theOwnAgentPageReadsAPostedDiffAndOffersTheRepository() throws Exception {
    mockMvc
        .perform(post("/InvoiceLink/own-agent").param("diff", lessonDiff("haiku")))
        .andExpect(jsonPath("$.verdict", is("block")));
    mockMvc
        .perform(get("/InvoiceLink/petbuddy-billing.zip"))
        .andExpect(status().isOk())
        .andExpect(header().string("Content-Disposition", containsString("petbuddy-billing.zip")));
  }

  @Test
  void quizHasOneRightAnswerPerQuestion() throws Exception {
    mockMvc
        .perform(
            post("/InvoiceLink/quiz")
                .param("question_0_solution", "2")
                .param("question_1_solution", "1")
                .param("question_2_solution", "0")
                .param("question_3_solution", "3"))
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
    mockMvc
        .perform(post("/InvoiceLink/quiz").param("question_0_solution", "0"))
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
  }

  private static String lessonDiff(String id) throws Exception {
    return new ClassPathResource("lessons/invoicelink/prs/" + id + ".diff")
        .getContentAsString(StandardCharsets.UTF_8);
  }
}
