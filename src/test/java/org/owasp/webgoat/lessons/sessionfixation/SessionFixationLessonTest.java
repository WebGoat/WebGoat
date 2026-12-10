/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sessionfixation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

class SessionFixationLessonTest extends LessonTest {

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Pattern SET_COOKIE = Pattern.compile("SHOPSESSION=([0-9a-f]+);");

  @Test
  void plantedAttackerSessionSolvesTheAssignment() throws Exception {
    String planted = attackerVisit();

    logInAsJane(planted).andExpect(jsonPath("$.newSession", is(false)));

    attackerOpensAccount(planted)
        .andExpect(jsonPath("$.lessonCompleted", is(true)))
        .andExpect(jsonPath("$.output", containsString("Jane Goatley")));
  }

  @Test
  void loginKeepsThePlantedSessionId() throws Exception {
    String planted = attackerVisit();

    var response = logInAsJane(planted).andReturn().getResponse();

    // No new cookie: the browser keeps sending the planted ID, which is now logged in.
    assertThat(response.getHeader(HttpHeaders.SET_COOKIE)).isNull();
    mockMvc
        .perform(get("/SessionFixation/shop/account").cookie(shopCookie(planted)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name", is("Jane Goatley")));
  }

  @Test
  void attackerSessionWithoutLoginDoesNotSolve() throws Exception {
    String planted = attackerVisit();

    attackerOpensAccount(planted)
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", containsString("nobody logged in")));
  }

  @Test
  void stealingJanesOwnSessionIsHijackingNotFixation() throws Exception {
    var response =
        mockMvc
            .perform(
                post("/SessionFixation/shop/login")
                    .param("customer", GoatShop.JANE)
                    .param("password", GoatShop.JANES_PASSWORD))
            .andExpect(jsonPath("$.newSession", is(true)))
            .andReturn()
            .getResponse();
    var matcher = SET_COOKIE.matcher(response.getHeader(HttpHeaders.SET_COOKIE));
    assertThat(matcher.find()).isTrue();

    attackerOpensAccount(matcher.group(1))
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", containsString("session hijacking")));
  }

  @Test
  void unknownSessionDoesNotSolve() throws Exception {
    attackerOpensAccount("0123456789abcdef")
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", containsString("does not know")));
  }

  @Test
  void wrongPasswordIsRejected() throws Exception {
    mockMvc
        .perform(
            post("/SessionFixation/shop/login")
                .param("customer", GoatShop.JANE)
                .param("password", "wrong"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void shopSetsAnHttpOnlyCookieOnTheFirstVisit() throws Exception {
    mockMvc
        .perform(get("/SessionFixation/shop/cart"))
        .andExpect(status().isOk())
        .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
        .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Path=/SessionFixation")));
  }

  @Test
  void logoutRemovesTheSession() throws Exception {
    String planted = attackerVisit();
    logInAsJane(planted);

    mockMvc
        .perform(post("/SessionFixation/shop/logout").cookie(shopCookie(planted)))
        .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

    attackerOpensAccount(planted).andExpect(jsonPath("$.lessonCompleted", is(false)));
  }

  private String attackerVisit() throws Exception {
    var body =
        mockMvc
            .perform(post("/SessionFixation/attacker/visit"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.exchange", containsString("Set-Cookie: SHOPSESSION=")))
            .andReturn()
            .getResponse()
            .getContentAsString();
    return (String) MAPPER.readValue(body, Map.class).get("sessionId");
  }

  private ResultActions logInAsJane(String sessionId) throws Exception {
    return mockMvc
        .perform(
            post("/SessionFixation/shop/login")
                .cookie(shopCookie(sessionId))
                .param("customer", GoatShop.JANE)
                .param("password", GoatShop.JANES_PASSWORD))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.customer", is(GoatShop.JANE)));
  }

  private ResultActions attackerOpensAccount(String sessionId) throws Exception {
    return mockMvc.perform(post("/SessionFixation/attacker/account").param("session", sessionId));
  }

  private static Cookie shopCookie(String sessionId) {
    return new Cookie(GoatShop.COOKIE, sessionId);
  }
}
