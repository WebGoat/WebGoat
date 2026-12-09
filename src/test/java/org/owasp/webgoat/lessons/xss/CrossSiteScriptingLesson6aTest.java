/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.xss;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.CoreMatchers;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class CrossSiteScriptingLesson6aTest extends LessonTest {

  private static final String CONTEXT_PATH = "/CrossSiteScripting/attack6a";

  @ParameterizedTest
  @ValueSource(
      strings = {
        "start.mvc#test",
        "start.mvc#test/",
        "start.mvc#test/:param",
        "/WebGoat/start.mvc#test/",
        "http://localhost:8080/WebGoat/start.mvc#test/hello",
        " start.mvc#test/ ",
        "START.MVC#TEST/",
        "#test/",
        "#test/:param",
        "test",
        "test/:param"
      })
  void acceptsTheTestRoute(String answer) throws Exception {
    mockMvc
        .perform(MockMvcRequestBuilders.post(CONTEXT_PATH).param("DOMTestRoute", answer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.lessonCompleted", CoreMatchers.is(true)));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "",
        "start.mvc#lesson/",
        "start.mvc#reportCard",
        "start.mvc#lesson/test",
        "start.mvctest",
        "start.mvc#testing",
        "#lesson/test/",
        "tests",
        "mytest"
      })
  void rejectsOtherRoutes(String answer) throws Exception {
    mockMvc
        .perform(MockMvcRequestBuilders.post(CONTEXT_PATH).param("DOMTestRoute", answer))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.lessonCompleted", CoreMatchers.is(false)));
  }
}
