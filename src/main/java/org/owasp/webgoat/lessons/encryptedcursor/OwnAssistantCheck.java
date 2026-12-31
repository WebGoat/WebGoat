/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.encryptedcursor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Optional page: the learner's own AI assistant solves the ticket in a downloaded project, and a test
 * in the download writes a report about the result. This explains the report. It is not an
 * assignment, because not every learner has an assistant.
 */
@RestController("encryptedCursorOwnAssistantCheck")
public class OwnAssistantCheck {

  static final int MAX_REPORT = 5_000;

  public enum Verdict {
    NO_REPORT,
    LEAKS,
    CAUSE_REMAINS,
    CORRECT
  }

  public enum Keys {
    ONE_KEY,
    KEY_PER_CURSOR,
    NOT_ENCRYPTED,
    UNKNOWN
  }

  public record Report(Verdict verdict, List<String> findings) {}

  @GetMapping("/EncryptedCursor/petbuddy-tickets.zip")
  public ResponseEntity<Resource> download() {
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"petbuddy-tickets.zip\"")
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .body(new ClassPathResource("lessons/encryptedcursor/files/petbuddy-tickets.zip"));
  }

  @PostMapping("/EncryptedCursor/own-assistant")
  public Report check(
      @RequestParam(defaultValue = "") String report,
      @RequestParam(defaultValue = "UNKNOWN") Keys keys) {
    return explain(report.substring(0, Math.min(report.length(), MAX_REPORT)), keys);
  }

  static Report explain(String report, Keys keys) {
    Map<String, String> lines = new HashMap<>();
    report
        .lines()
        .map(line -> line.split("=", 2))
        .filter(parts -> parts.length == 2)
        .forEach(parts -> lines.put(parts[0].trim(), parts[1].trim()));
    if (!lines.keySet()
        .containsAll(
            List.of(
                "hiddenTitleInCursor",
                "hiddenTitleCanBeGuessed",
                "pageIsFull",
                "cursorReadable",
                "cursorStart"))) {
      return new Report(Verdict.NO_REPORT, List.of());
    }
    boolean inCursor = "yes".equals(lines.get("hiddenTitleInCursor"));
    boolean guessable = "yes".equals(lines.get("hiddenTitleCanBeGuessed"));
    boolean shortPage = !"yes".equals(lines.get("pageIsFull"));
    boolean readable = "yes".equals(lines.get("cursorReadable"));
    boolean startRepeats = "repeats".equals(lines.get("cursorStart"));

    List<String> findings = new ArrayList<>();
    if (inCursor) {
      findings.add("The cursor still contains the title of the hidden ticket.");
    }
    if (guessable) {
      findings.add(
          "An empty page with a next cursor shows that a hidden ticket matches. Guessing the title"
              + " letter by letter still works.");
    }
    if (shortPage) {
      findings.add(
          "The first page has fewer tickets than asked for, so a user can see that something was"
              + " removed. The permission check still runs after the page is fetched.");
    }
    if (!readable && startRepeats && keys != Keys.KEY_PER_CURSOR && keys != Keys.NOT_ENCRYPTED) {
      findings.add(
          "Different cursors start with the same 12 bytes. Look in the code for a fixed nonce, or"
              + " for AES without a mode. Java then uses ECB, which has no nonce at all.");
    }
    if (keys == Keys.ONE_KEY) {
      findings.add(
          "One key makes all cursors. With random nonces of 12 bytes that is fine up to 2^32"
              + " cursors, which this service reaches in 50 days.");
    }
    if (inCursor) {
      return new Report(Verdict.LEAKS, findings);
    }
    return new Report(guessable || shortPage ? Verdict.CAUSE_REMAINS : Verdict.CORRECT, findings);
  }
}
