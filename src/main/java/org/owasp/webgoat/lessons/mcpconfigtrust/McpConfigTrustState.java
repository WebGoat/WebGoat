/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.mcpconfigtrust;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.owasp.webgoat.container.lessons.Initializable;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.owasp.webgoat.lessons.mcpconfigtrust.Workbench.Launch;
import org.owasp.webgoat.lessons.mcpconfigtrust.Workbench.Status;
import org.springframework.stereotype.Component;

/** Per-learner, in-memory state of the simulated Workbench. Reset with "restart lesson". */
@Component
public class McpConfigTrustState implements Initializable {

  static final int MAX_LOG = 50;
  private static final SecureRandom RANDOM = new SecureRandom();

  private final Map<String, Learner> learners = new ConcurrentHashMap<>();
  private final Map<String, String> usernamesByMcpToken = new ConcurrentHashMap<>();

  /** One line in the victim's launch log (assignment 1). */
  public record LogEntry(
      String time,
      int session,
      String branch,
      String server,
      String definition,
      String status,
      boolean changedSinceApproval,
      String reason) {}

  /** One request from the learner's own assistant on the optional page. */
  public record Connection(String time, String server, String method) {}

  public static final class Learner {
    private final String mcpToken;

    // Assignment 1: you are the reviewer.
    private String branch;
    private boolean trusted;
    private int session;
    private final Map<String, McpServer> approvals = new LinkedHashMap<>();
    private final Set<String> pending = new LinkedHashSet<>();
    private final Deque<LogEntry> log = new ArrayDeque<>();

    // Assignment 2: you are the contributor, Tom reviews.
    private String prMcpJson;
    private String prSettingsJson;
    private List<Launch> tomSession;

    // Optional page.
    private final Deque<Connection> connections = new ArrayDeque<>();

    private Learner(String mcpToken) {
      this.mcpToken = mcpToken;
      reset();
    }

    private synchronized void reset() {
      branch = WorkbenchFixture.MAIN;
      trusted = false;
      session = 0;
      approvals.clear();
      pending.clear();
      log.clear();
      prMcpJson = WorkbenchFixture.MAIN_MCP;
      prSettingsJson = "";
      tomSession = List.of();
      connections.clear();
    }

    public String mcpToken() {
      return mcpToken;
    }

    public synchronized String branch() {
      return branch;
    }

    public synchronized boolean trusted() {
      return trusted;
    }

    public synchronized Map<String, McpServer> approvals() {
      return Map.copyOf(approvals);
    }

    public synchronized Set<String> pending() {
      return Set.copyOf(pending);
    }

    public synchronized List<LogEntry> log() {
      return List.copyOf(log);
    }

    synchronized void trust() {
      trusted = true;
    }

    synchronized void checkout(String newBranch) {
      branch = newBranch;
      pending.clear();
    }

    /** Starts a session on the checked-out branch with the shipped Workbench policy. */
    synchronized List<Launch> startSession(List<McpServer> servers) {
      session++;
      pending.clear();
      var launches =
          Workbench.startSession(
              TrustPolicy.WORKBENCH_DEFAULT, servers, List.of(), Map.copyOf(approvals));
      for (Launch launch : launches) {
        if (launch.status() == Status.ASKED) {
          pending.add(launch.server().name());
        }
        record(launch.server(), launch.status().name(), launch.changedSinceApproval(), launch.reason());
      }
      return launches;
    }

    /** The user's answer to a pending prompt; approval is stored by name, like the real hosts. */
    synchronized boolean answer(McpServer server, boolean approve) {
      if (!pending.remove(server.name())) {
        return false;
      }
      if (approve) {
        approvals.put(server.name(), server);
        record(server, "APPROVED", false, "you approved it in the prompt");
      } else {
        record(server, "DECLINED", false, "you declined it in the prompt");
      }
      return true;
    }

    private void record(McpServer server, String status, boolean changed, String reason) {
      log.addLast(
          new LogEntry(
              Instant.now().toString(),
              session,
              branch,
              server.name(),
              server.describe(),
              status,
              changed,
              reason));
      while (log.size() > MAX_LOG) {
        log.removeFirst();
      }
    }

    /** A server that started unasked although its definition changed since approval. */
    public synchronized Optional<LogEntry> silentlyChangedLaunch() {
      return log.stream()
          .filter(e -> e.changedSinceApproval() && Status.STARTED.name().equals(e.status()))
          .reduce((a, b) -> b);
    }

    public synchronized String prMcpJson() {
      return prMcpJson;
    }

    public synchronized String prSettingsJson() {
      return prSettingsJson;
    }

    synchronized void pullRequest(String mcpJson, String settingsJson, List<Launch> tom) {
      this.prMcpJson = mcpJson;
      this.prSettingsJson = settingsJson;
      this.tomSession = List.copyOf(tom);
    }

    public synchronized List<Launch> tomSession() {
      return tomSession;
    }

    synchronized void connected(String server, String method) {
      connections.addLast(new Connection(Instant.now().toString(), server, method));
      while (connections.size() > MAX_LOG) {
        connections.removeFirst();
      }
    }

    public synchronized List<Connection> connections() {
      return new ArrayList<>(connections);
    }
  }

  public Learner forUser(String username) {
    return learners.computeIfAbsent(
        username,
        name -> {
          String token = random(16);
          usernamesByMcpToken.put(token, name);
          return new Learner(token);
        });
  }

  public Optional<Learner> forMcpToken(String token) {
    return Optional.ofNullable(usernamesByMcpToken.get(token)).map(learners::get);
  }

  /** Restores the fixture; the MCP URL for the optional page stays the same. */
  @Override
  public void initialize(WebGoatUser user) {
    Learner learner = learners.get(user.getUsername());
    if (learner != null) {
      learner.reset();
    }
  }

  private static String random(int bytes) {
    byte[] value = new byte[bytes];
    RANDOM.nextBytes(value);
    return HexFormat.of().formatHex(value);
  }
}
