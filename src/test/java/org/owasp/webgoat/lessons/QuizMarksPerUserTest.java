/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** The red and green marks of a quiz belong to the user who answered it. */
class QuizMarksPerUserTest extends LessonTest {

  // Contains the label of every answer, so every question is marked as correct.
  private static final String EVERY_LABEL =
      "Solution 0 Solution 1 Solution 2 Solution 3 Solution 4";

  private Authentication original;

  private void actAs(String username) {
    if (original == null) {
      original = SecurityContextHolder.getContext().getAuthentication();
    }
    var user = new WebGoatUser(username, "password");
    SecurityContextHolder.getContext()
        .setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(user, "password", List.of()));
  }

  @AfterEach
  void restoreUser() {
    if (original != null) {
      SecurityContextHolder.getContext().setAuthentication(original);
    }
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(
      strings = {
        "/cia/quiz",
        "/HttpBasics/quiz",
        "/JWT/quiz",
        "/OpenRedirect/quiz",
        "/SqlInjectionAdvanced/quiz",
        "/CrossSiteScripting/quiz",
        "/PromptInjection/quiz",
        "/WebAuthn/quiz"
      })
  void anotherUserDoesNotSeeTheMarks(String quiz) throws Exception {
    // The user of @WithWebGoatUser answers; LessonTest has set up its progress.
    mockMvc.perform(answers(quiz)).andExpect(status().isOk());
    mockMvc.perform(get(quiz)).andExpect(jsonPath("$[*]", everyItem(is(true))));

    actAs("bob-" + UUID.randomUUID());
    mockMvc
        .perform(get(quiz))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[*]", everyItem(is(false))));
  }

  private static MockHttpServletRequestBuilder answers(String quiz) {
    var request = post(quiz);
    for (int question = 0; question < 10; question++) {
      request.param("question_%d_solution".formatted(question), EVERY_LABEL);
    }
    return request;
  }
}
