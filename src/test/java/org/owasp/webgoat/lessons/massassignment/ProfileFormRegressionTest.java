/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.massassignment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.owasp.webgoat.lessons.massassignment.MassAssignmentAccounts.Endpoint;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * The regression test the lesson recommends ("Test B"), run against the fixed endpoint: every
 * spelling of a protected value is sent, and the whole stored account must stay the same.
 */
class ProfileFormRegressionTest extends LessonTest {

  @Autowired private MassAssignmentAccounts accounts;

  private PetBuddyAccount account() {
    return accounts.forUser("test", Endpoint.FIXED);
  }

  @ParameterizedTest(name = "{0}={1} changes nothing")
  @CsvSource({
    "admin, true",
    "ADMIN, true",
    "roles, ADMIN",
    "roles[0], ADMIN",
    "roles[1], ADMIN",
    "membership.tier, PREMIUM",
    "membership.discountPercent, 100",
    "features[vetVideoCalls], true",
    "features['vetVideoCalls'], true"
  })
  void protectedFieldsCannotBeSet(String parameter, String value) throws Exception {
    var before = AccountView.json(account());
    mockMvc
        .perform(post("/MassAssignment/fixed/profile").param(parameter, value))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.ignored", hasItem(parameter)));
    assertThat(AccountView.json(account())).isEqualTo(before);
  }

  @Test
  void displayNameAndEmailCanBeChanged() throws Exception {
    mockMvc.perform(
        post("/MassAssignment/fixed/profile")
            .param("displayName", "Tom")
            .param("email", "tom@petbuddy.example")
            .param("roles[1]", "ADMIN"));
    assertThat(account().getDisplayName()).isEqualTo("Tom");
    assertThat(account().getEmail()).isEqualTo("tom@petbuddy.example");
    assertThat(account().hasAdminRole()).isFalse();
  }

  @Test
  void tooLongValuesAreNotSaved() throws Exception {
    mockMvc.perform(post("/MassAssignment/fixed/profile").param("displayName", "x".repeat(61)));
    assertThat(account().getDisplayName()).isEqualTo("Sylvester");
  }

  /** Fails when someone adds a field to the form, so the addition gets a second look. */
  @Test
  void profileFormHasOnlyTheFieldsAUserMayChange() {
    assertThat(Arrays.stream(ProfileForm.class.getRecordComponents()).map(RecordComponent::getName))
        .containsExactlyElementsOf(MassAssignmentFixedProfile.FORM_FIELDS);
  }
}
