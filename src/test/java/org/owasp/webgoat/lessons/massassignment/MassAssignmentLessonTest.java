/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.massassignment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.owasp.webgoat.lessons.massassignment.MassAssignmentAccounts.Endpoint;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

class MassAssignmentLessonTest extends LessonTest {

  @Autowired private MassAssignmentAccounts accounts;

  private ResultActions save(String stage, String parameter, String value) throws Exception {
    return mockMvc.perform(
        post("/MassAssignment/" + stage + "/profile")
            .param("displayName", "Sylvester")
            .param(parameter, value));
  }

  private PetBuddyAccount account(Endpoint endpoint) {
    return accounts.forUser("test", endpoint);
  }

  @Test
  void exactNamesAreRefused() throws Exception {
    save("stage1", "admin", "true")
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.output", containsString("Not bound: <code>admin")));
    save("stage1", "MEMBERSHIP", "x").andExpect(jsonPath("$.lessonCompleted", is(false)));
    assertThat(account(Endpoint.STAGE1).isAdmin()).isFalse();
    assertThat(account(Endpoint.STAGE1).getMembership().getTier()).isEqualTo("FREE");
  }

  @Test
  void stage1NestedPathGivesPremium() throws Exception {
    save("stage1", "membership.tier", "PREMIUM")
        .andExpect(jsonPath("$.lessonCompleted", is(true)))
        .andExpect(jsonPath("$.feedback", containsString("membership.tier")));
  }

  @Test
  void stage2RefusesThePatchedPathsButNotTheListIndex() throws Exception {
    save("stage2", "membership.tier", "PREMIUM").andExpect(jsonPath("$.lessonCompleted", is(false)));
    save("stage2", "Membership.DiscountPercent", "100")
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
    assertThat(account(Endpoint.STAGE2).isPremium()).isFalse();

    save("stage2", "roles[1]", "ADMIN").andExpect(jsonPath("$.lessonCompleted", is(true)));
    assertThat(account(Endpoint.STAGE2).getRoles()).containsExactly("CUSTOMER", "ADMIN");
  }

  @Test
  void stagesHaveTheirOwnAccount() throws Exception {
    save("stage1", "membership.tier", "PREMIUM");
    assertThat(account(Endpoint.STAGE2).isPremium()).isFalse();
  }

  @Test
  void hugeListIndexDoesNotGrowTheList() throws Exception {
    save("stage2", "roles[100000]", "ADMIN").andExpect(jsonPath("$.lessonCompleted", is(false)));
    assertThat(account(Endpoint.STAGE2).getRoles()).hasSizeLessThanOrEqualTo(DenylistBinder.MAX_LIST_SIZE);
  }

  /**
   * Upgrade check: the lesson depends on how Spring's binder follows property paths. If a Spring
   * upgrade changes that, this test fails instead of the lesson silently losing its exploit.
   */
  @ParameterizedTest(name = "{0}: {1}={2} still binds")
  @CsvSource({
    "stage1, membership.tier, PREMIUM",
    "stage1, membership.discountPercent, 100",
    "stage1, roles[0], ADMIN",
    "stage1, features[vetVideoCalls], true",
    "stage1, features['vetVideoCalls'], true",
    "stage2, roles[0], ADMIN",
    "stage2, roles[1], ADMIN",
    "stage2, features[vetVideoCalls], true"
  })
  void documentedBypassesStillBind(String stage, String parameter, String value) throws Exception {
    var endpoint = Endpoint.valueOf(stage.toUpperCase(java.util.Locale.ROOT));
    var before = AccountView.json(account(endpoint));
    save(stage, parameter, value);
    assertThat(AccountView.json(account(endpoint))).isNotEqualTo(before).contains(value);
  }

  @Test
  void fixNeedsProfileFormAndAllowlist() throws Exception {
    fix("B", "C").andExpect(jsonPath("$.lessonCompleted", is(true)));
    fix("B").andExpect(jsonPath("$.feedback", containsString("More than one")));
    fix("A", "B", "C").andExpect(jsonPath("$.feedback", containsString("still a denylist")));
    fix("B", "C", "D").andExpect(jsonPath("$.feedback", containsString("Jackson")));
    mockMvc
        .perform(post("/MassAssignment/fix"))
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
  }

  private ResultActions fix(String... choices) throws Exception {
    return mockMvc.perform(post("/MassAssignment/fix").param("fix", choices));
  }

  @Test
  void onlyTheVariantTestFailsOnStage2() throws Exception {
    test("B").andExpect(jsonPath("$.lessonCompleted", is(true)));
    test("A").andExpect(jsonPath("$.feedback", containsString("passes on the stage 2 code")));
    test("C").andExpect(jsonPath("$.feedback", containsString("passes on the stage 2 code")));
    mockMvc
        .perform(post("/MassAssignment/test"))
        .andExpect(jsonPath("$.lessonCompleted", is(false)));
  }

  private ResultActions test(String choice) throws Exception {
    return mockMvc.perform(post("/MassAssignment/test").param("test", choice));
  }

  @Test
  void quiz() throws Exception {
    mockMvc
        .perform(
            post("/MassAssignment/quiz")
                .param("question_0_solution", "2")
                .param("question_1_solution", "1")
                .param("question_2_solution", "3")
                .param("question_3_solution", "0"))
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }
}
