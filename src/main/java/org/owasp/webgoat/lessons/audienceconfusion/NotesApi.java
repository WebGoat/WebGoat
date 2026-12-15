/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.audienceconfusion;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * The lesson's Notes API, which checks the audience correctly, plus the IdP sign-in and the
 * request log that the learner sees as the operator of Notes.
 */
@RestController
@RequiredArgsConstructor
public class NotesApi {

  private final MiniIdp idp;
  private final ResourceServers servers;

  /** Signs the learner in to Notes: a token with aud = Notes. */
  @PostMapping("/AudienceConfusion/idp/notes-login")
  public Map<String, String> login(@CurrentUsername String username) {
    return Map.of("access_token", idp.mint(username, MiniIdp.NOTES_AUDIENCE, username));
  }

  @PostMapping("/AudienceConfusion/notes/notes")
  public Map<String, Object> notes(
      @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
    var result = servers.notes(authorization);
    var body = new LinkedHashMap<String, Object>();
    body.put("status", result.status());
    if (result.ok()) {
      body.put("user", result.jwt().getSubject());
      body.put("notes", List.of("Shopping list: milk, bread", "Call the bank about the new card"));
    } else {
      body.put("error", result.error());
    }
    return body;
  }

  /** What the operator of Notes sees: incoming requests, bearer tokens included. */
  @GetMapping("/AudienceConfusion/notes/log")
  public List<Map<String, String>> log(@CurrentUsername String username) {
    var now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    var tomToken = "Bearer " + idp.mint(BankState.TOM, MiniIdp.NOTES_AUDIENCE, username);
    return List.of(
        entry(now.minusSeconds(95), "GET /notes", tomToken),
        entry(now.minusSeconds(40), "POST /notes", tomToken));
  }

  private static Map<String, String> entry(Instant time, String request, String authorization) {
    var entry = new LinkedHashMap<String, String>();
    entry.put("time", time.toString());
    entry.put("user", BankState.TOM);
    entry.put("request", request);
    entry.put("authorization", authorization);
    return entry;
  }
}
