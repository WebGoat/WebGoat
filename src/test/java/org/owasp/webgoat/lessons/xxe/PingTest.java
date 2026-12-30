/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.xxe;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

class PingTest {

  @TempDir Path tempDir;

  @Test
  void usernameCannotEscapeTheXxeLogDirectory() throws Exception {
    Ping ping = new Ping();
    ReflectionTestUtils.setField(ping, "webGoatHomeDirectory", tempDir.toString());

    ping.logRequest("test-agent", "test-request", "../../outside");

    Path logDirectory = tempDir.resolve("XXE");
    try (var files = Files.list(logDirectory)) {
      Path logFile = files.findFirst().orElseThrow();
      assertThat(logFile.getParent()).isEqualTo(logDirectory);
      assertThat(logFile.getFileName().toString()).matches("log[0-9a-f]{64}\\.txt");
      assertThat(Files.readString(logFile)).contains("test-agent", "test-request");
    }
    assertThat(tempDir.resolve("outside.txt")).doesNotExist();
  }
}
