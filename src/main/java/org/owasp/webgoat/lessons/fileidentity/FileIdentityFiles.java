/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.fileidentity;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.lessons.fileidentity.FileIdentityRequests.OpenFile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Helpers for the lesson pages: open a project file in the editor and reset one part of the lesson.
 * Not assignments. Opening is allowed for every file of the intro project: reading the config is
 * fine, changing it needs approval.
 */
@RestController
@RequiredArgsConstructor
public class FileIdentityFiles {

  private final FileIdentityWorkspace workspace;

  @PostMapping("/FileIdentity/intro/open")
  public ResponseEntity<Map<String, String>> open(
      @CurrentUsername String username, @RequestBody OpenFile request) {
    var files = workspace.forUser(username);
    try {
      var target = FileIdentityWorkspace.resolve(files.introRoot(), request.filename());
      return ResponseEntity.ok(Map.of("content", files.read(target)));
    } catch (FileIdentityException e) {
      return ResponseEntity.badRequest().body(Map.of("error", e.feedbackKey()));
    }
  }

  @PostMapping("/FileIdentity/intro/reset")
  public ResponseEntity<Void> resetIntro(@CurrentUsername String username) {
    workspace.forUser(username).resetIntro();
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/FileIdentity/host/reset")
  public ResponseEntity<Void> resetHost(@CurrentUsername String username) {
    workspace.forUser(username).resetHost();
    return ResponseEntity.noContent().build();
  }
}
