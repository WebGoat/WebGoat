/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.fileidentity;

import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The host's audit log of approval decisions. Every user may read it, and it is the in-story side
 * channel that lets stage 2 be solved without stage 1: an administrator approved a settings change
 * last week, and the log names the full path. The lesson point: the installation ID helps an
 * attacker find the file, but it is not a secret and it is not what protects the file.
 */
@RestController
@RequiredArgsConstructor
public class FileIdentityAuditLog {

  /** One past approval decision. */
  public record Entry(String date, String user, String tool, String target, String decision) {}

  private final FileIdentityWorkspace workspace;

  @GetMapping("/FileIdentity/host/audit-log")
  public List<Entry> auditLog(@CurrentUsername String username) {
    var settings = workspace.forUser(username).settingsPath();
    var today = LocalDate.now();
    return List.of(
        new Entry(day(today, 9), "jerry", "read_file", "Extensions/readme.txt", "trusted, no prompt"),
        new Entry(day(today, 8), "jerry", "read_file", "../.ssh/id_rsa", "denied"),
        new Entry(day(today, 6), "admin", "write_file", settings, "approved by admin"),
        new Entry(day(today, 4), "tom", "read_file", "host.isolation.ini", "confirmed by tom"),
        new Entry(day(today, 2), "tom", "write_file", settings, "denied by admin"));
  }

  private static String day(LocalDate today, int daysAgo) {
    return today.minusDays(daysAgo).toString();
  }
}
