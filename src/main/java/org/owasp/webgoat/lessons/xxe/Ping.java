/*
 * SPDX-FileCopyrightText: Copyright © 2014 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.xxe;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.extern.slf4j.Slf4j;
import org.owasp.webgoat.container.CurrentUsername;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@Slf4j
public class Ping {

  @Value("${webgoat.user.directory}")
  private String webGoatHomeDirectory;

  @GetMapping
  @ResponseBody
  public String logRequest(
      @RequestHeader("User-Agent") String userAgent,
      @RequestParam(required = false) String text,
      @CurrentUsername String username) {
    String logLine = String.format("%s %s %s", "GET", userAgent, text);
    log.debug(logLine);
    Path logDirectory =
        Path.of(webGoatHomeDirectory).toAbsolutePath().normalize().resolve("XXE").normalize();
    String usernameId =
        DigestUtils.sha256DigestAsHex(username.getBytes(StandardCharsets.UTF_8));
    Path logFile = logDirectory.resolve("log" + usernameId + ".txt").normalize();
    if (!logFile.startsWith(logDirectory)) {
      throw new IllegalStateException("Log file must remain inside the XXE directory");
    }

    try {
      Files.createDirectories(logDirectory);
      try (var writer = Files.newBufferedWriter(logFile)) {
        writer.write(logLine);
        writer.newLine();
      }
    } catch (IOException e) {
      log.error("Error occurred while writing the logfile", e);
    }
    return "";
  }
}
