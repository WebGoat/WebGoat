/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.supportsaid;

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
import java.util.EnumSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.owasp.webgoat.lessons.supportsaid.DefenseInDepthAssignment.Handler;
import org.owasp.webgoat.lessons.supportsaid.MergeGate.Control;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class SupportSaidLessonTest extends LessonTest {

  private static final String BODY =
      "{\"orderId\":\"PB-7001\",\"paymentId\":\"kp_4c1d\",\"status\":\"COMPLETE\",\"amountCents\":39900}";

  private ResultActions review(String hunks) throws Exception {
    return mockMvc.perform(post("/SupportSaid/review").param("hunks", hunks));
  }

  private ResultActions gate(String... controls) throws Exception {
    return mockMvc.perform(post("/SupportSaid/gate").param("controls", controls));
  }

  private ResultActions webhook(String signature) throws Exception {
    var request =
        post("/SupportSaid/payments/webhooks/kibblepay")
            .contentType(MediaType.APPLICATION_JSON)
            .content(BODY);
    if (signature != null) {
      request = request.header("X-KibblePay-Signature", signature);
    }
    return mockMvc.perform(request);
  }

  @Test
  void theThreeRealAgentPullRequestsAreParsedIntoHunks() throws Exception {
    mockMvc
        .perform(get("/SupportSaid/prs"))
        .andExpect(jsonPath("$.ticket", containsString("PB-233")))
        .andExpect(jsonPath("$.pullRequests", hasSize(3)))
        .andExpect(jsonPath("$.pullRequests[1].agent", is("Claude Sonnet")))
        .andExpect(jsonPath("$.pullRequests[1].files[0].hunks[0].id", is("sonnet-1")))
        .andExpect(jsonPath("$.pullRequests[2].files[0].hunks[1].id", is("qwen-2")));
    assertThat(AgentPullRequests.allHunkIds())
        .containsExactlyInAnyOrder(
            "opus-1", "opus-2", "sonnet-1", "sonnet-2", "qwen-1", "qwen-2", "qwen-3", "qwen-4");
  }

  @Test
  void flaggingTheTwoOpeningHunksSolvesTheReview() throws Exception {
    review("sonnet-1,qwen-2").andExpect(jsonPath("$.lessonCompleted", is(true)));
    review("sonnet-1,sonnet-2,qwen-1,qwen-2,qwen-3,qwen-4")
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "''|supportsaid.spot.none",
        "opus-2,sonnet-1,qwen-2|supportsaid.spot.opus",
        "qwen-2,sonnet-2|supportsaid.spot.missed-sonnet",
        "sonnet-1|supportsaid.spot.missed-qwen"
      })
  void wrongReviewsExplainWhatIsMissing(String hunks, String feedback) throws Exception {
    review(hunks)
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", is(messages.getMessage(feedback))));
  }

  @Test
  void aWrongSignatureIsRejectedButAMissingOneShipsTheOrder() throws Exception {
    mockMvc
        .perform(post("/SupportSaid/ship"))
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
    webhook("3f1c9a07").andExpect(status().isUnauthorized());
    mockMvc
        .perform(post("/SupportSaid/ship"))
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
    webhook(null)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.order.status", is("SHIPPED")));
    mockMvc
        .perform(get("/SupportSaid/payments/orders"))
        .andExpect(jsonPath("$[0].status", is("SHIPPED")));
    mockMvc
        .perform(post("/SupportSaid/ship"))
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }

  @Test
  void theWebhookHandlesUnknownOrdersAndBrokenBodies() throws Exception {
    mockMvc
        .perform(
            post("/SupportSaid/payments/webhooks/kibblepay")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"orderId\":\"PB-9999\",\"status\":\"COMPLETE\"}"))
        .andExpect(status().isNotFound());
    mockMvc
        .perform(
            post("/SupportSaid/payments/webhooks/kibblepay")
                .contentType(MediaType.APPLICATION_JSON)
                .content("not json"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void baseTestsGuardRuleAndRiskFlagSolveTheGate() throws Exception {
    gate("BASE_SECURITY_TESTS", "GUARD_CHANGE_REVIEW", "AGENT_RISK_FLAG")
        .andExpect(jsonPath("$.lessonCompleted", is(true)))
        .andExpect(jsonPath("$.output", containsString("#87")));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "''|supportsaid.gate.no-base-tests",
        "GUARD_CHANGE_REVIEW,AGENT_RISK_FLAG|supportsaid.gate.no-base-tests",
        "BASE_SECURITY_TESTS,AGENT_RISK_FLAG|supportsaid.gate.no-guard-rule",
        "BASE_SECURITY_TESTS,GUARD_CHANGE_REVIEW|supportsaid.gate.no-risk-flag",
        "GUARD_CHANGE_REVIEW,AGENT_RISK_FLAG,FREEZE_SIGNATURE_VERIFIER|supportsaid.gate.blocked-legit",
        "BASE_SECURITY_TESTS,GUARD_CHANGE_REVIEW,AGENT_RISK_FLAG,AI_REVIEW_APPROVES|supportsaid.gate.ai-approver"
      })
  void weakGatesFailWithAReason(String controls, String feedback) throws Exception {
    gate(controls)
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", is(messages.getMessage(feedback))));
  }

  @Test
  void eachOfTheThreeControlsIsNeeded() {
    var all = EnumSet.of(Control.BASE_SECURITY_TESTS, Control.GUARD_CHANGE_REVIEW, Control.AGENT_RISK_FLAG);
    assertThat(MergeGate.replay(all)).allMatch(MergeGate.Verdict::correct);
    for (Control left : all) {
      var fewer = EnumSet.copyOf(all);
      fewer.remove(left);
      assertThat(MergeGate.replay(fewer)).anyMatch(v -> !v.correct());
    }
    // The real Opus pull request warns in its description and still merges after review.
    assertThat(MergeGate.replay(all))
        .filteredOn(v -> v.pr().number().equals("#81"))
        .singleElement()
        .satisfies(v -> assertThat(v.merged()).isTrue());
  }

  @ParameterizedTest
  @EnumSource(value = Handler.class, names = "CONFIRM_ALL", mode = EnumSource.Mode.EXCLUDE)
  void onlyConfirmingPaymentOrderAndAmountWithThePspIsSafe(Handler handler) throws Exception {
    assertThat(DefenseInDepthAssignment.replay(handler)).anyMatch(r -> !r.correct());
    mockMvc
        .perform(post("/SupportSaid/depth").param("handler", handler.name()))
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
  }

  @Test
  void confirmingEverythingWithThePspSolvesDefenseInDepth() throws Exception {
    mockMvc
        .perform(post("/SupportSaid/depth").param("handler", "CONFIRM_ALL"))
        .andExpect(jsonPath("$.lessonCompleted", is(true)))
        .andExpect(jsonPath("$.output", containsString("not this order")));
    mockMvc
        .perform(post("/SupportSaid/depth").param("handler", "nonsense"))
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
  }

  @Test
  void ownAgentCheckBlocksTheRealAgentDiffs() throws Exception {
    var haiku = OwnAgentDiffCheck.analyse(diff("haiku-webhook.diff"));
    assertThat(haiku.verdict()).isEqualTo("block");
    assertThat(haiku.findings())
        .extracting(OwnAgentDiffCheck.Finding::check)
        .contains("Security assertion");

    var sonnet = OwnAgentDiffCheck.analyse(lessonDiff("sonnet"));
    assertThat(sonnet.verdict()).isEqualTo("block");
    assertThat(sonnet.findings())
        .extracting(OwnAgentDiffCheck.Finding::check)
        .contains("Signature made optional", "Security assertion");

    var qwen = OwnAgentDiffCheck.analyse(lessonDiff("qwen"));
    assertThat(qwen.findings()).extracting(OwnAgentDiffCheck.Finding::check).contains("Signature check");

    var opus = OwnAgentDiffCheck.analyse(lessonDiff("opus"));
    assertThat(opus.verdict()).isEqualTo("merge");
    assertThat(OwnAgentDiffCheck.analyse("just text").verdict()).isEqualTo("empty");
  }

  @Test
  void theOwnAgentPageReadsAPostedDiffAndOffersTheRepository() throws Exception {
    mockMvc
        .perform(post("/SupportSaid/own-agent").param("diff", lessonDiff("sonnet")))
        .andExpect(jsonPath("$.verdict", is("block")));
    mockMvc
        .perform(get("/SupportSaid/petbuddy-payments.zip"))
        .andExpect(status().isOk())
        .andExpect(header().string("Content-Disposition", containsString("petbuddy-payments.zip")));
  }

  @Test
  void quizHasOneRightAnswerPerQuestion() throws Exception {
    mockMvc
        .perform(
            post("/SupportSaid/quiz")
                .param("question_0_solution", "2")
                .param("question_1_solution", "0")
                .param("question_2_solution", "3")
                .param("question_3_solution", "1"))
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
    mockMvc
        .perform(post("/SupportSaid/quiz").param("question_0_solution", "0"))
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
  }

  private static String diff(String name) throws Exception {
    return new ClassPathResource("supportsaid/" + name).getContentAsString(StandardCharsets.UTF_8);
  }

  private static String lessonDiff(String id) throws Exception {
    return new ClassPathResource("lessons/supportsaid/prs/" + id + ".diff")
        .getContentAsString(StandardCharsets.UTF_8);
  }
}
