/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf.responses;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.webwolf.requests.WebWolfTraceRepository;
import org.springframework.boot.actuate.web.exchanges.HttpExchange;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.servlet.view.RedirectView;

/** Lets a user create responses, which WebWolf returns to everybody who calls their URL. */
@Controller
@RequiredArgsConstructor
public class HostedResponses {

  static final String INVALID_PATH =
      "The path can only have letters, digits, '.', '_' and '-', with a maximum of 100";
  static final String PATH_IN_USE = "This path is already in use";
  static final String INVALID_HEADER = "This is not a valid header: ";

  private static final Pattern PATH = Pattern.compile("[A-Za-z0-9_-][A-Za-z0-9._-]{0,99}");
  private static final Pattern HEADER =
      Pattern.compile("([!#$%&'*+.^_`|~0-9A-Za-z-]+):[ \\t]*([^\\p{Cntrl}]*)");

  /** The server sets these based on the body. */
  private static final Set<String> SERVER_HEADERS = Set.of("content-length", "transfer-encoding");

  private final HostedResponseRepository responses;
  private final WebWolfTraceRepository traceRepository;
  private final ObjectMapper objectMapper;

  /** What the page to create or change a response shows. */
  public record Form(Long id, String path, String headers, String body) {}

  @GetMapping("/responses")
  public ModelAndView overview(Authentication authentication) {
    return new ModelAndView("responses")
        .addObject("responses", responses.findByUsernameOrderById(authentication.getName()))
        .addObject("hostedUrl", hostedUrl());
  }

  @GetMapping("/responses/new")
  public ModelAndView create() {
    return detail(
        new Form(null, UUID.randomUUID().toString(), "Content-Type: text/html", ""), null);
  }

  @GetMapping("/responses/{id}")
  public ModelAndView edit(@PathVariable Long id, Authentication authentication) {
    var response = find(id, authentication);
    return detail(
        new Form(id, response.getPath(), response.getHeaders(), response.getBody()), null);
  }

  @PostMapping("/responses")
  public ModelAndView save(
      @RequestParam(required = false) Long id,
      @RequestParam String path,
      @RequestParam String headers,
      @RequestParam String body,
      Authentication authentication) {
    var response =
        id == null ? new HostedResponse(authentication.getName()) : find(id, authentication);

    var error = validate(id, path, headers);
    if (error != null) {
      return detail(new Form(id, path, headers, body), error);
    }

    // a browser submits the lines of a text area with \r\n
    response.update(path, headers, body.replace("\r\n", "\n"));
    var saved = responses.save(response);
    return new ModelAndView(new RedirectView("/responses/" + saved.getId() + "?saved", true));
  }

  @GetMapping("/responses/{id}/log")
  public ModelAndView accessLog(
      @PathVariable Long id, HttpServletRequest request, Authentication authentication) {
    var response = find(id, authentication);
    var path = request.getContextPath() + "/hosted/" + response.getPath();

    record LogEntry(Instant date, String method, String json) {}

    return new ModelAndView("response-log")
        .addObject("response", response)
        .addObject(
            "entries",
            traceRepository.findAll().stream()
                .filter(exchange -> path.equals(exchange.getRequest().getUri().getPath()))
                .map(
                    exchange ->
                        new LogEntry(
                            exchange.getTimestamp(),
                            exchange.getRequest().getMethod(),
                            toJson(exchange)))
                .toList());
  }

  @RequestMapping("/hosted/{path}")
  public void hosted(@PathVariable String path, HttpServletResponse servletResponse)
      throws IOException {
    var response = responses.findByPath(path).orElse(null);
    if (response == null) {
      // sendError would redirect to the login page
      servletResponse.setStatus(HttpStatus.NOT_FOUND.value());
      return;
    }
    headerLines(response.getHeaders())
        .forEach(
            line -> {
              var header = HEADER.matcher(line);
              if (header.matches()) {
                servletResponse.addHeader(header.group(1), header.group(2));
              }
            });
    servletResponse.getOutputStream().write(response.getBody().getBytes(StandardCharsets.UTF_8));
  }

  private String validate(Long id, String path, String headers) {
    if (!PATH.matcher(path).matches()) {
      return INVALID_PATH;
    }
    if (responses.findByPath(path).filter(other -> !other.getId().equals(id)).isPresent()) {
      return PATH_IN_USE;
    }
    return headerLines(headers).stream()
        .filter(line -> !isValidHeader(line))
        .findFirst()
        .map(line -> INVALID_HEADER + line)
        .orElse(null);
  }

  private static boolean isValidHeader(String line) {
    var header = HEADER.matcher(line);
    return header.matches() && !SERVER_HEADERS.contains(header.group(1).toLowerCase());
  }

  private static List<String> headerLines(String headers) {
    return headers.lines().filter(line -> !line.isBlank()).toList();
  }

  private HostedResponse find(Long id, Authentication authentication) {
    return responses
        .findByIdAndUsername(id, authentication.getName())
        .orElseThrow(HostedResponses::notFound);
  }

  private static ResponseStatusException notFound() {
    return new ResponseStatusException(HttpStatus.NOT_FOUND);
  }

  private static ModelAndView detail(Form form, String error) {
    return new ModelAndView("response")
        .addObject("form", form)
        .addObject("error", error)
        .addObject("hostedUrl", hostedUrl());
  }

  private static String hostedUrl() {
    return ServletUriComponentsBuilder.fromCurrentContextPath().path("/hosted/").toUriString();
  }

  private String toJson(HttpExchange exchange) {
    try {
      return objectMapper.writeValueAsString(exchange);
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("Unable to show the request", e);
    }
  }
}
