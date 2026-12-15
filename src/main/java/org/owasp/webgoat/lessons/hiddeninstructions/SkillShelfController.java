/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.hiddeninstructions;

import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.lessons.hiddeninstructions.SkillCatalog.Skill;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Supporting endpoints of the fictional SkillShelf hub. */
@RestController
@RequiredArgsConstructor
public class SkillShelfController {

  private final HiddenInstructionsState state;

  /** A skill as the page shows it. {@code html} is rendered and escaped on the server. */
  public record SkillView(String id, String author, int installs, String html, String raw) {}

  @GetMapping("/HiddenInstructions/skills")
  public List<SkillView> skills(@CurrentUsername String username) {
    return SkillCatalog.skills(state.forUser(username)).stream()
        .map(
            s ->
                new SkillView(
                    s.id(),
                    s.author(),
                    s.installs(),
                    SkillMarkdown.render(s.displayed()),
                    s.displayed()))
        .toList();
  }

  /** What the copy button puts on the clipboard. */
  @GetMapping("/HiddenInstructions/skills/{id}/copy")
  public ResponseEntity<Map<String, String>> copy(
      @CurrentUsername String username, @PathVariable String id) {
    return SkillCatalog.find(id, state.forUser(username))
        .map(Skill::copied)
        .map(text -> ResponseEntity.ok(Map.of("text", text)))
        .orElse(ResponseEntity.notFound().build());
  }
}
