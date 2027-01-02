/*
 * SPDX-FileCopyrightText: Copyright © 2017 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf.requests;

import static org.owasp.webgoat.webwolf.requests.WebWolfTraceRepository.Exclusion.contains;
import static org.owasp.webgoat.webwolf.requests.WebWolfTraceRepository.Exclusion.endsWith;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.web.exchanges.HttpExchange;
import org.springframework.boot.actuate.web.exchanges.HttpExchangeRepository;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.TransactionException;

/**
 * Keep track of all the incoming requests, we are only keeping track of request originating from
 * WebGoat. The requests are in the database, so they are still there after a restart.
 */
@RequiredArgsConstructor
@Slf4j
public class WebWolfTraceRepository implements HttpExchangeRepository {
  private enum MatchingMode {
    CONTAINS,
    ENDS_WITH,
    EQUALS;
  }

  record Exclusion(String path, MatchingMode mode) {
    public boolean matches(String path) {
      return switch (mode) {
        case CONTAINS -> path.contains(this.path);
        case ENDS_WITH -> path.endsWith(this.path);
        case EQUALS -> path.equals(this.path);
      };
    }

    public static Exclusion contains(String exclusionPattern) {
      return new Exclusion(exclusionPattern, MatchingMode.CONTAINS);
    }

    public static Exclusion endsWith(String exclusionPattern) {
      return new Exclusion(exclusionPattern, MatchingMode.ENDS_WITH);
    }
  }

  /** Only the latest requests are kept. */
  static final int MAX_REQUESTS = 10_000;

  private static final TypeReference<Map<String, List<String>>> HEADERS = new TypeReference<>() {};

  private final RecordedRequestRepository repository;
  private final ObjectMapper objectMapper;
  private final List<Exclusion> exclusionList =
      List.of(
          contains("/tmpdir"),
          contains("/home"),
          endsWith("/files"),
          contains("/images/"),
          contains("/js/"),
          contains("/webjars/"),
          contains("/requests"),
          contains("/responses"),
          contains("/css/"),
          contains("/mail"));

  @Override
  public List<HttpExchange> findAll() {
    return repository.findAllByOrderById().stream()
        .map(this::toHttpExchange)
        .filter(Objects::nonNull)
        .toList();
  }

  private boolean isInExclusionList(String path) {
    // the user picks the last part of this path, it can be the same as one of the exclusions
    if (path.contains("/hosted/")) {
      return false;
    }
    return exclusionList.stream().anyMatch(e -> e.matches(path));
  }

  @Override
  public void add(HttpExchange httpTrace) {
    var path = httpTrace.getRequest().getUri().getPath();
    if (!isInExclusionList(path)) {
      store(httpTrace);
    }
  }

  /** Recording happens while the response is on its way, a failure must not break that response. */
  private void store(HttpExchange httpExchange) {
    try {
      var json = objectMapper.writeValueAsString(httpExchange);
      var recorded = repository.save(new RecordedRequest(json));
      repository.deleteUpTo(recorded.getId() - MAX_REQUESTS);
    } catch (JsonProcessingException | DataAccessException | TransactionException e) {
      log.error("Unable to store the request", e);
    }
  }

  private HttpExchange toHttpExchange(RecordedRequest recorded) {
    try {
      var exchange = objectMapper.readTree(recorded.getExchange());
      var request = exchange.path("request");
      var response = exchange.path("response");
      var principal = exchange.path("principal").path("name").textValue();
      var session = exchange.path("session").path("id").textValue();

      return new HttpExchange(
          objectMapper.treeToValue(exchange.get("timestamp"), Instant.class),
          new HttpExchange.Request(
              URI.create(request.path("uri").asText()),
              request.path("remoteAddress").textValue(),
              request.path("method").textValue(),
              headers(request)),
          new HttpExchange.Response(response.path("status").asInt(), headers(response)),
          principal == null ? null : new HttpExchange.Principal(principal),
          session == null ? null : new HttpExchange.Session(session),
          objectMapper.treeToValue(exchange.get("timeTaken"), Duration.class));
    } catch (JsonProcessingException | IllegalArgumentException e) {
      log.error("Unable to read stored request {}", recorded.getId(), e);
      return null;
    }
  }

  private Map<String, List<String>> headers(JsonNode message) {
    return message.has("headers")
        ? objectMapper.convertValue(message.get("headers"), HEADERS)
        : Map.of();
  }
}
