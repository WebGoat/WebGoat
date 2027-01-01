/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf.responses;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.owasp.webgoat.webwolf.WebWolf;
import org.owasp.webgoat.webwolf.WebWolfDatabaseTest;
import org.owasp.webgoat.webwolf.requests.RecordedRequestRepository;
import org.owasp.webgoat.webwolf.requests.WebWolfTraceRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.web.exchanges.HttpExchange;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

@WebWolfDatabaseTest
class HostedResponsesTest {

  private static final Authentication TWEETY =
      new UsernamePasswordAuthenticationToken("tweety", "n/a");
  private static final Authentication SYLVESTER =
      new UsernamePasswordAuthenticationToken("sylvester", "n/a");

  @Autowired private HostedResponseRepository repository;
  @Autowired private RecordedRequestRepository requests;

  private WebWolfTraceRepository traces;
  private MockMvc mockMvc;

  @BeforeEach
  void setup() {
    var objectMapper = new WebWolf().objectMapper();
    traces = new WebWolfTraceRepository(requests, objectMapper);
    mockMvc =
        MockMvcBuilders.standaloneSetup(new HostedResponses(repository, traces, objectMapper))
            .setViewResolvers(new InternalResourceViewResolver("/webwolf/templates/", ".html"))
            .build();
  }

  @Test
  @DisplayName("A saved response is returned with its headers and body")
  void shouldHostResponse() throws Exception {
    save(TWEETY, "evil.dtd", "Content-Type: application/xml-dtd\r\n\r\nX-Test:a: b", "één\r\ntwee")
        .andExpect(redirectedUrl("/responses/" + id("evil.dtd") + "?saved"));

    mockMvc
        .perform(get("/hosted/evil.dtd"))
        .andExpect(status().isOk())
        .andExpect(header().string("Content-Type", "application/xml-dtd"))
        .andExpect(header().string("X-Test", "a: b"))
        .andExpect(content().bytes("één\ntwee".getBytes("UTF-8")));
    mockMvc.perform(post("/hosted/evil.dtd")).andExpect(status().isOk());
  }

  @Test
  @DisplayName("A saved response can move to another path")
  void shouldChangePath() throws Exception {
    save(TWEETY, "old", "", "body");

    mockMvc.perform(
        post("/responses")
            .param("id", id("old").toString())
            .param("path", "new")
            .param("headers", "")
            .param("body", "body")
            .principal(TWEETY));

    mockMvc.perform(get("/hosted/old")).andExpect(status().isNotFound());
    mockMvc.perform(get("/hosted/new")).andExpect(content().string("body"));
    assertThat(repository.count()).isOne();
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "a/b", "..", "a b", "<b>"})
  void shouldRejectInvalidPath(String path) throws Exception {
    save(TWEETY, path, "", "").andExpect(model().attribute("error", HostedResponses.INVALID_PATH));

    assertThat(repository.count()).isZero();
  }

  @ParameterizedTest
  @ValueSource(strings = {"no header", ": value", "A B: value", "Content-Length: 5"})
  void shouldRejectInvalidHeader(String line) throws Exception {
    save(TWEETY, "path", "X-Test: 1\r\n" + line, "")
        .andExpect(model().attribute("error", HostedResponses.INVALID_HEADER + line));

    assertThat(repository.count()).isZero();
  }

  @Test
  @DisplayName("A path can only be used once, also by different users")
  void shouldRejectPathInUse() throws Exception {
    save(TWEETY, "path", "", "tweety");

    save(SYLVESTER, "path", "", "sylvester")
        .andExpect(model().attribute("error", HostedResponses.PATH_IN_USE));

    mockMvc.perform(get("/hosted/path")).andExpect(content().string("tweety"));
  }

  @Test
  @DisplayName("Only the owner can see and change a response")
  void shouldNotShareResponses() throws Exception {
    save(TWEETY, "path", "", "tweety");
    var url = "/responses/" + id("path");

    mockMvc
        .perform(get("/responses").principal(SYLVESTER))
        .andExpect(model().attribute("responses", hasSize(0)));
    mockMvc.perform(get(url).principal(SYLVESTER)).andExpect(status().isNotFound());
    mockMvc.perform(get(url + "/log").principal(SYLVESTER)).andExpect(status().isNotFound());
    mockMvc
        .perform(
            post("/responses")
                .param("id", id("path").toString())
                .param("path", "path")
                .param("headers", "")
                .param("body", "sylvester")
                .principal(SYLVESTER))
        .andExpect(status().isNotFound());
    mockMvc.perform(get(url).principal(TWEETY)).andExpect(status().isOk());
  }

  @Test
  @DisplayName("The access log only has the calls to the response itself")
  void shouldShowAccessLog() throws Exception {
    save(TWEETY, "home", "", "");
    traces.add(exchange("http://localhost:9090/hosted/home?cookie=1"));
    traces.add(exchange("http://localhost:9090/hosted/home2"));
    traces.add(exchange("http://localhost:9090/landing"));

    mockMvc
        .perform(get("/responses/" + id("home") + "/log").principal(TWEETY))
        .andExpect(status().isOk())
        .andExpect(model().attribute("entries", hasSize(1)));
  }

  private ResultActions save(Authentication user, String path, String headers, String body)
      throws Exception {
    return mockMvc.perform(
        post("/responses")
            .param("path", path)
            .param("headers", headers)
            .param("body", body)
            .principal(user));
  }

  private Long id(String path) {
    return repository.findByPath(path).orElseThrow().getId();
  }

  private static HttpExchange exchange(String uri) {
    return new HttpExchange(
        Instant.parse("2026-01-02T03:04:05Z"),
        new HttpExchange.Request(URI.create(uri), null, "GET", Map.of()),
        new HttpExchange.Response(200, Map.of()),
        null,
        null,
        Duration.ofMillis(5));
  }
}
