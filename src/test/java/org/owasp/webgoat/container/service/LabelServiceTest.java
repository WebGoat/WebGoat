/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.json.JsonMapper;

class LabelServiceTest extends LessonTest {

  @Autowired private Environment environment;

  @SuppressWarnings("unchecked")
  private Map<String, String> labels() throws Exception {
    var body =
        mockMvc
            .perform(
                get("/service/labels.mvc")
                    .principal(SecurityContextHolder.getContext().getAuthentication()))
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonMapper.builder().build().readValue(body, Map.class);
  }

  @Test
  @DisplayName("hints show the addresses of this WebGoat and WebWolf and the username")
  void hintsWithAddresses() throws Exception {
    var labels = labels();

    assertThat(labels.get("xxe.blind.hints.4"))
        .contains(environment.getProperty("webgoat.url") + "/xxe/sampledtd");
    // The user of @WithWebGoatUser.
    assertThat(labels.get("xxe.blind.hints.5"))
        .contains(environment.getProperty("webwolf.url") + "/files/test/test.dtd");
  }

  @Test
  @DisplayName("no label contains a placeholder that was not filled in")
  void noPlaceholdersLeft() throws Exception {
    assertThat(labels())
        .allSatisfy((key, text) -> assertThat(text).as(key).doesNotContain("[[", "]]"));
  }
}
