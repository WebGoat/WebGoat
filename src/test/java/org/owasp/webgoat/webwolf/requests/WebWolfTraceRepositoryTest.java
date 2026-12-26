/*
 * SPDX-FileCopyrightText: Copyright © 2023 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf.requests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.webwolf.WebWolf;
import org.owasp.webgoat.webwolf.WebWolfDatabaseTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.actuate.web.exchanges.HttpExchange;
import org.springframework.dao.DataAccessResourceFailureException;

@WebWolfDatabaseTest
class WebWolfTraceRepositoryTest {

  private final ObjectMapper objectMapper = new WebWolf().objectMapper();

  @Autowired private RecordedRequestRepository requests;

  private WebWolfTraceRepository repository;

  @BeforeEach
  void setup() {
    repository = new WebWolfTraceRepository(requests, objectMapper);
  }

  @Test
  @DisplayName("When a user hits a file upload it should be recorded")
  void shouldAddFilesRequest() {
    repository.add(exchange("http://localhost:9090/files/test1234/test.jpg"));

    assertThat(repository.findAll()).hasSize(1);
  }

  @Test
  @DisplayName("When a user hits file upload page ('/files') it should not be recorded")
  void shouldAddNotAddFilesRequestOverview() {
    repository.add(exchange("http://localhost:9090/files"));

    assertThat(repository.findAll()).isEmpty();
  }

  @Test
  @DisplayName("After a restart the requests are the same, in the order they came in")
  void shouldKeepRequestsAfterRestart() throws Exception {
    var first = exchange("http://localhost:9090/landing?uniqueCode=a%20b");
    var second =
        new HttpExchange(
            Instant.parse("2026-01-02T03:04:06Z"),
            new HttpExchange.Request(
                URI.create("http://localhost:9090/landing/2"), "127.0.0.1", "POST", Map.of()),
            new HttpExchange.Response(302, Map.of()),
            new HttpExchange.Principal("tweety"),
            new HttpExchange.Session("session-id"),
            Duration.ofMillis(7));
    repository.add(first);
    repository.add(second);

    var afterRestart = new WebWolfTraceRepository(requests, objectMapper).findAll();

    assertThat(objectMapper.writeValueAsString(afterRestart))
        .isEqualTo(objectMapper.writeValueAsString(List.of(first, second)));
  }

  @Test
  @DisplayName("Only the latest requests are kept")
  void shouldDropOldestRequests() {
    var oldest = requests.saveAndFlush(new RecordedRequest("{}"));
    var next = requests.saveAndFlush(new RecordedRequest("{}"));

    requests.deleteUpTo(oldest.getId());

    assertThat(requests.findAllByOrderById())
        .extracting(RecordedRequest::getId)
        .containsExactly(next.getId());
  }

  @Test
  @DisplayName("A database problem does not break the request that is recorded")
  void shouldNotFailWhenStoringFails() {
    RecordedRequestRepository broken = mock();
    when(broken.save(any())).thenThrow(new DataAccessResourceFailureException("no database"));

    assertThatCode(
            () ->
                new WebWolfTraceRepository(broken, objectMapper)
                    .add(exchange("http://localhost:9090/landing")))
        .doesNotThrowAnyException();
  }

  private static HttpExchange exchange(String uri) {
    return new HttpExchange(
        Instant.parse("2026-01-02T03:04:05.123456Z"),
        new HttpExchange.Request(
            URI.create(uri), null, "GET", Map.of("host", List.of("localhost:9090"))),
        new HttpExchange.Response(200, Map.of("X-Test", List.of("a", "b"))),
        null,
        null,
        Duration.ofMillis(5));
  }
}
