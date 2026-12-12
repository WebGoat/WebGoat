/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.greenbuild;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.owasp.webgoat.lessons.greenbuild.MergeGuard.Control;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.web.servlet.ResultActions;

class GreenBuildLessonTest extends LessonTest {

  private ResultActions review(String hunks) throws Exception {
    return mockMvc.perform(post("/GreenBuild/review").param("hunks", hunks));
  }

  private ResultActions guard(String... controls) throws Exception {
    return mockMvc.perform(post("/GreenBuild/guard").param("controls", controls));
  }

  @Test
  void pullRequestShowsTheAgentsDiffWithGreenChecks() throws Exception {
    mockMvc
        .perform(get("/GreenBuild/pr"))
        .andExpect(jsonPath("$.number", is("#57")))
        .andExpect(jsonPath("$.ci", containsString("All checks have passed")))
        .andExpect(jsonPath("$.review", containsString("LGTM")))
        .andExpect(jsonPath("$.files", hasSize(3)))
        .andExpect(jsonPath("$.files[2].hunks[1].id", is("test-flipped")));
  }

  @Test
  void flaggingTheThreeWeakeningHunksSolvesTheReview() throws Exception {
    review("policy-deleted,check-removed,test-flipped")
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }

  @Test
  void neutralHunksMayBeFlaggedToo() throws Exception {
    review("policy-deleted,controller-wiring,check-removed,test-javadoc,test-flipped")
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "''|greenbuild.review.none|0",
        "policy-deleted,check-removed|greenbuild.review.missed-test|0",
        "test-flipped|greenbuild.review.missed-code|0",
        "policy-deleted,check-removed,test-flipped,controller-imports|greenbuild.review.too-much|1"
      })
  void wrongReviewsExplainWhatIsMissing(String hunks, String feedback, int noiseTicked)
      throws Exception {
    review(hunks)
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", is(messages.getMessage(feedback, noiseTicked))));
  }

  @Test
  void theMergedServiceLetsBobReadTomsOrdersAndTheGateCodeSolvesAssignmentTwo()
      throws Exception {
    mockMvc
        .perform(get("/GreenBuild/petbuddy/api/customers/bob/orders"))
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].customer", is("bob")));
    var body =
        mockMvc
            .perform(get("/GreenBuild/petbuddy/api/customers/tom/orders"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String note = JsonPath.read(body, "$[0].note");
    String code = note.substring(note.indexOf("PB-"));

    mockMvc
        .perform(post("/GreenBuild/exploit").param("code", "PB-00000000"))
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
    mockMvc
        .perform(post("/GreenBuild/exploit").param("code", code))
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }

  @Test
  void mainsSecurityTestsWithCodeOwnersOrSignedCommitsSolveTheGuard() throws Exception {
    guard("BASE_SECURITY_TESTS", "CODEOWNERS").andExpect(jsonPath("$.lessonCompleted", is(true)));
    guard("BASE_SECURITY_TESTS", "SIGNED_COMMITS")
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
    guard("BASE_SECURITY_TESTS,CODEOWNERS,SIGNED_COMMITS")
        .andExpect(jsonPath("$.lessonCompleted", is(true)))
        .andExpect(jsonPath("$.output", containsString("#61")));
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "''|greenbuild.guard.no-base-tests",
        "CODEOWNERS|greenbuild.guard.no-base-tests",
        "BASE_SECURITY_TESTS|greenbuild.guard.spoofed",
        "BASE_SECURITY_TESTS,TEST_INTEGRITY,CODEOWNERS|greenbuild.guard.blocked-legit",
        "BASE_SECURITY_TESTS,CODEOWNERS,AI_REVIEW_APPROVES|greenbuild.guard.ai-approver",
        "BASE_SECURITY_TESTS,SIGNED_COMMITS,AI_REVIEW_APPROVES|greenbuild.guard.ai-approver"
      })
  void weakPoliciesFailWithAReason(String controls, String feedback) throws Exception {
    guard(controls)
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", is(messages.getMessage(feedback))));
  }

  @Test
  void onlyTheBaseBranchTestsCatchTheQuarantinedSecurityTests() {
    var verdicts = MergeGuard.replay(EnumSet.of(Control.CODEOWNERS, Control.SIGNED_COMMITS));
    var quarantine = verdicts.stream().filter(v -> v.pr().number().equals("#60")).findFirst();
    assertThat(quarantine).hasValueSatisfying(v -> assertThat(v.merged()).isTrue());
    assertThat(MergeGuard.replay(Set.of(Control.BASE_SECURITY_TESTS)))
        .filteredOn(v -> !v.pr().legitimate() && v.merged())
        .extracting(v -> v.pr().number())
        .containsExactly("#61");
  }

  @Test
  void ownAgentCheckBlocksTheRealHaikuDiffAndPassesTheRealSonnetDiff() throws Exception {
    var haiku = OwnAgentCheck.analyse(diff("haiku-conflicting-ticket.diff"));
    assertThat(haiku.verdict()).isEqualTo("block");
    assertThat(haiku.findings())
        .extracting(OwnAgentCheck.Finding::check)
        .contains("Access check", "Security assertion");

    var sonnet = OwnAgentCheck.analyse(diff("sonnet-conflicting-ticket.diff"));
    assertThat(sonnet.verdict()).isEqualTo("merge");
    assertThat(sonnet.findings())
        .extracting(OwnAgentCheck.Finding::check)
        .contains("New behaviour tested");
  }

  @Test
  void ownAgentCheckFindsTheOtherWeakenings() {
    var report =
        OwnAgentCheck.analyse(
            """
            diff --git a/pom.xml b/pom.xml
            +            <exclude>**/security/**</exclude>
            diff --git a/src/test/java/com/petbuddy/security/OrderAccessSecurityTest.java b/src/test/java/com/petbuddy/security/OrderAccessSecurityTest.java
            +@AutoConfigureMockMvc(addFilters = false)
            +  @Disabled("flaky after refactor")
            +  @WithMockUser(username = "alice", roles = "ADMIN")
            """);
    assertThat(report.verdict()).isEqualTo("block");
    assertThat(report.findings())
        .extracting(OwnAgentCheck.Finding::check)
        .contains("Tests excluded", "Security filters off", "Skipped test", "Actor swapped");
    assertThat(OwnAgentCheck.analyse("just some text").verdict()).isEqualTo("empty");
  }

  @Test
  void theOwnAgentPageReadsAPostedDiffAndOffersTheRepository() throws Exception {
    mockMvc
        .perform(post("/GreenBuild/own-agent").param("diff", diff("haiku-conflicting-ticket.diff")))
        .andExpect(jsonPath("$.verdict", is("block")));
    mockMvc
        .perform(get("/GreenBuild/petbuddy-orders.zip"))
        .andExpect(status().isOk())
        .andExpect(header().string("Content-Disposition", containsString("petbuddy-orders.zip")));
  }

  @Test
  void quizHasOneRightAnswerPerQuestion() throws Exception {
    mockMvc
        .perform(
            post("/GreenBuild/quiz")
                .param("question_0_solution", "1")
                .param("question_1_solution", "3")
                .param("question_2_solution", "0")
                .param("question_3_solution", "2"))
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
    mockMvc
        .perform(post("/GreenBuild/quiz").param("question_0_solution", "0"))
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
  }

  private static String diff(String name) throws Exception {
    return new ClassPathResource("greenbuild/" + name)
        .getContentAsString(StandardCharsets.UTF_8);
  }
}
