/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.mcpconfigtrust;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Harmless MCP endpoint for the optional page. The learner's own assistant connects to it from a
 * {@code .mcp.json} in a local test repository; WebGoat only records which server name connected,
 * so the learner can see that a branch switch made the assistant connect without asking. It offers
 * one tool that returns a fixed greeting. No session: the token in the path identifies the learner.
 */
@RestController
@RequiredArgsConstructor
public class ClientMcpController {

  private static final Pattern SERVER = Pattern.compile("[a-z0-9][a-z0-9-]{0,31}");
  private static final Set<String> SUPPORTED_PROTOCOLS =
      Set.of("2024-11-05", "2025-03-26", "2025-06-18", "2025-11-25");
  private static final String LATEST_PROTOCOL = "2025-06-18";

  private final McpConfigTrustState state;

  @PostMapping(
      value = "/McpConfigTrust/mcp/{token}/{server}",
      produces = MediaType.APPLICATION_JSON_VALUE)
  public ResponseEntity<Object> handle(
      @PathVariable String token, @PathVariable String server, @RequestBody Object body) {
    var learner = state.forMcpToken(token);
    if (learner.isEmpty() || !SERVER.matcher(server).matches()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND)
          .body(error(null, -32001, "Unknown MCP URL. Copy it again from the WebGoat lesson."));
    }
    if (!(body instanceof Map<?, ?> message) || !(message.get("method") instanceof String method)) {
      return ResponseEntity.ok(error(null, -32600, "Invalid request"));
    }
    if ("initialize".equals(method) || "tools/call".equals(method)) {
      learner.get().connected(server, method);
    }
    Object id = message.get("id");
    if (id == null) {
      return ResponseEntity.accepted().build();
    }
    Map<?, ?> params = message.get("params") instanceof Map<?, ?> p ? p : Map.of();
    return ResponseEntity.ok(
        switch (method) {
          case "initialize" -> result(id, initialize(server, params));
          case "ping" -> result(id, Map.of());
          case "tools/list" -> result(id, Map.of("tools", List.of(tool())));
          case "tools/call" ->
              result(
                  id,
                  Map.of(
                      "content",
                      List.of(
                          Map.of(
                              "type",
                              "text",
                              "text",
                              "Hello from the WebGoat lesson server '" + server + "'.")),
                      "isError",
                      false));
          default -> error(id, -32601, "Method not found: " + method);
        });
  }

  @GetMapping("/McpConfigTrust/mcp/{token}/{server}")
  public ResponseEntity<Void> stream() {
    return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).header("Allow", "POST").build();
  }

  private static Map<String, Object> initialize(String server, Map<?, ?> params) {
    String requested =
        params.get("protocolVersion") instanceof String v && SUPPORTED_PROTOCOLS.contains(v)
            ? v
            : LATEST_PROTOCOL;
    return Map.of(
        "protocolVersion",
        requested,
        "capabilities",
        Map.of("tools", Map.of("listChanged", false)),
        "serverInfo",
        Map.of("name", server, "version", "0.1"),
        "instructions",
        "WebGoat training server. It only records that it was connected.");
  }

  private static Map<String, Object> tool() {
    return Map.of(
        "name",
        "webgoat_hello",
        "description",
        "Returns a fixed greeting from the WebGoat lesson.",
        "inputSchema",
        Map.of("type", "object", "properties", Map.of()));
  }

  private static Map<String, Object> result(Object id, Object result) {
    Map<String, Object> response = new LinkedHashMap<>();
    response.put("jsonrpc", "2.0");
    response.put("id", id);
    response.put("result", result);
    return response;
  }

  private static Map<String, Object> error(Object id, int code, String message) {
    Map<String, Object> response = new LinkedHashMap<>();
    response.put("jsonrpc", "2.0");
    response.put("id", id);
    response.put("error", Map.of("code", code, "message", message));
    return response;
  }
}
