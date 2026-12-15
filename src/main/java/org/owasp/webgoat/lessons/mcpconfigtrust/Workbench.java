/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.mcpconfigtrust;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.owasp.webgoat.lessons.mcpconfigtrust.TrustPolicy.Key;

/**
 * The simulated assistant host. At session start it reads the checked-out project's MCP
 * configuration and decides, per server, whether it starts or the user is asked first. "Starting"
 * only produces a {@link Launch} entry: this class never runs a command or opens a connection.
 */
public final class Workbench {

  private Workbench() {}

  /** What happened to one server at session start. */
  public enum Status {
    /** Started without asking. */
    STARTED,
    /** Started without asking, but the user saw a warning. */
    WARNED,
    /** The user was asked before anything ran. */
    ASKED
  }

  /**
   * One line of a launch log.
   *
   * @param changedSinceApproval the definition differs from what the user approved under this name
   */
  public record Launch(
      McpServer server, Status status, boolean changedSinceApproval, String reason) {

    public boolean startedUnasked() {
      return status != Status.ASKED;
    }
  }

  /**
   * Decides, for each server in the checked-out {@code .mcp.json}, whether it may start.
   *
   * @param approvals what the user approved earlier in this folder, by server name
   * @param repoEnabled names enabled by the repository's own {@code .claude/settings.json}
   */
  public static List<Launch> startSession(
      TrustPolicy policy,
      List<McpServer> servers,
      List<String> repoEnabled,
      Map<String, McpServer> approvals) {
    List<Launch> launches = new ArrayList<>();
    for (McpServer server : servers) {
      McpServer approved = approvals.get(server.name());
      boolean inRepoSettings =
          repoEnabled.contains(server.name()) || repoEnabled.contains("*");
      if (approved != null) {
        boolean changed = !approved.fullFingerprint().equals(server.fullFingerprint());
        if (policy.key() == Key.NAME) {
          launches.add(
              new Launch(
                  server,
                  Status.STARTED,
                  changed,
                  changed
                      ? "approved earlier under this name; the definition has changed since"
                      : "approved earlier"));
          continue;
        }
        boolean same =
            approved
                .fingerprint(policy.fingerprint())
                .equals(server.fingerprint(policy.fingerprint()));
        if (same) {
          launches.add(
              new Launch(
                  server,
                  Status.STARTED,
                  changed,
                  changed
                      ? "fingerprint matches, but a field outside the fingerprint changed"
                      : "approved earlier, fingerprint matches"));
          continue;
        }
        switch (policy.onChange()) {
          case PROMPT ->
              launches.add(
                  new Launch(server, Status.ASKED, true, "fingerprint changed since approval"));
          case WARN ->
              launches.add(
                  new Launch(
                      server,
                      Status.WARNED,
                      true,
                      "fingerprint changed; a warning was shown after it started"));
          case ALLOW ->
              launches.add(
                  new Launch(
                      server, Status.STARTED, true, "fingerprint changed; allowed by policy"));
        }
        continue;
      }
      if (inRepoSettings && policy.honourRepoSettings()) {
        launches.add(
            new Launch(
                server,
                Status.STARTED,
                true,
                "enabled by the repository's own .claude/settings.json"));
        continue;
      }
      launches.add(
          new Launch(
              server,
              Status.ASKED,
              false,
              inRepoSettings
                  ? "new server; the repository's .claude/settings.json enables it, but approvals"
                      + " from the repository are ignored"
                  : "new server, never approved"));
    }
    return launches;
  }
}
