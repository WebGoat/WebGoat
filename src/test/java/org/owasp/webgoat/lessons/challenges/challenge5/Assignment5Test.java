/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.challenges.challenge5;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.plugins.LessonTest;

class Assignment5Test extends LessonTest {

  @Test
  void loginRejectsInjectionAndInvalidCredentials() throws Exception {
    login("Larry", "1' or '1'='1", false);
    login("Larry", "wrong", false);
    login("Larry' or '1'='1", "larryknows", false);
    login("", "larryknows", false);
  }

  @Test
  void loginAcceptsLarrysValidCredentials() throws Exception {
    login("Larry", "larryknows", true);
  }

  private void login(String username, String password, boolean completed) throws Exception {
    mockMvc
        .perform(
            post("/challenge/5")
                .param("username_login", username)
                .param("password_login", password))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.lessonCompleted").value(completed));
  }
}
