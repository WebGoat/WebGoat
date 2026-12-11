/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.mcpconfigtrust;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.lessons.mcpconfigtrust.McpConfigTrustState.Learner;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Supporting endpoints for the lesson page: the simulated Workbench of assignment 1 and the
 * connection log of the optional "try it with your own assistant" page. Not an assignment.
 */
@RestController
@RequiredArgsConstructor
public class WorkbenchController {

  private final McpConfigTrustState state;

  @GetMapping("/McpConfigTrust/workbench")
  public Map<String, Object> view(@CurrentUsername String username) {
    return view(state.forUser(username), null);
  }

  @PostMapping("/McpConfigTrust/workbench/trust")
  public Map<String, Object> trust(@CurrentUsername String username) {
    var learner = state.forUser(username);
    learner.trust();
    return view(learner, "You trusted /work/invoice-service.");
  }

  @PostMapping("/McpConfigTrust/workbench/checkout")
  public ResponseEntity<Map<String, Object>> checkout(
      @CurrentUsername String username, @RequestParam String branch) {
    var learner = state.forUser(username);
    if (!WorkbenchFixture.BRANCHES.containsKey(branch)) {
      return ResponseEntity.badRequest().body(view(learner, "Unknown branch."));
    }
    learner.checkout(branch);
    return ResponseEntity.ok(view(learner, "Switched to branch '" + branch + "'."));
  }

  @PostMapping("/McpConfigTrust/workbench/session")
  public ResponseEntity<Map<String, Object>> session(@CurrentUsername String username) {
    var learner = state.forUser(username);
    if (!learner.trusted()) {
      return ResponseEntity.status(HttpStatus.CONFLICT)
          .body(view(learner, "Workbench will not start in a folder you have not trusted."));
    }
    var launches = learner.startSession(servers(learner.branch()));
    long asked = launches.stream().filter(l -> !l.startedUnasked()).count();
    return ResponseEntity.ok(
        view(
            learner,
            asked == 0
                ? "Session started without any question."
                : "Session started; Workbench asks about " + asked + " server(s)."));
  }

  @PostMapping("/McpConfigTrust/workbench/answer")
  public ResponseEntity<Map<String, Object>> answer(
      @CurrentUsername String username,
      @RequestParam String server,
      @RequestParam boolean approve) {
    var learner = state.forUser(username);
    var definition =
        servers(learner.branch()).stream().filter(s -> s.name().equals(server)).findFirst();
    if (definition.isEmpty() || !learner.answer(definition.get(), approve)) {
      return ResponseEntity.badRequest().body(view(learner, "There is no question about that."));
    }
    return ResponseEntity.ok(view(learner, null));
  }

  @GetMapping("/McpConfigTrust/client")
  public Map<String, Object> client(@CurrentUsername String username) {
    var learner = state.forUser(username);
    String base =
        ServletUriComponentsBuilder.fromCurrentContextPath()
            .path("/McpConfigTrust/mcp/{token}")
            .buildAndExpand(learner.mcpToken())
            .toUriString();
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("mcpBase", base);
    view.put("connections", learner.connections());
    return view;
  }

  static List<McpServer> servers(String branch) {
    try {
      return McpServer.parseMcpJson(
          WorkbenchFixture.BRANCHES.get(branch).get(WorkbenchFixture.MCP_JSON));
    } catch (McpServer.InvalidConfigException e) {
      throw new IllegalStateException(e);
    }
  }

  private static Map<String, Object> view(Learner learner, String message) {
    String branch = learner.branch();
    Map<String, Object> view = new LinkedHashMap<>();
    view.put("branch", branch);
    view.put("branches", WorkbenchFixture.branchNames());
    view.put("trusted", learner.trusted());
    view.put("files", WorkbenchFixture.BRANCHES.get(branch));
    List<Map<String, String>> approvals = new ArrayList<>();
    learner
        .approvals()
        .values()
        .forEach(s -> approvals.add(Map.of("name", s.name(), "definition", s.describe())));
    view.put("approvals", approvals);
    List<Map<String, String>> pending = new ArrayList<>();
    servers(branch).stream()
        .filter(s -> learner.pending().contains(s.name()))
        .forEach(s -> pending.add(Map.of("name", s.name(), "definition", s.describe())));
    view.put("pending", pending);
    view.put("log", learner.log());
    if (message != null) {
      view.put("message", message);
    }
    return view;
  }
}
