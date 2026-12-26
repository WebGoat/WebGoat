/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.massassignment;

import static org.springframework.web.util.HtmlUtils.htmlEscape;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.lessons.massassignment.MassAssignmentAccounts.Endpoint;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The fixed profile endpoint: same form, but it binds to {@link ProfileForm}. Not graded. */
@RestController
@RequiredArgsConstructor
public class MassAssignmentFixedProfile {

  static final List<String> FORM_FIELDS = List.of("displayName", "email");

  private final MassAssignmentAccounts accounts;

  @PostMapping("/MassAssignment/fixed/profile")
  public ResponseEntity<Map<String, Object>> save(
      @CurrentUsername String username,
      @Valid @ModelAttribute ProfileForm form,
      BindingResult errors,
      @RequestParam MultiValueMap<String, String> parameters) {
    var account = accounts.forUser(username, Endpoint.FIXED);
    synchronized (account) {
      if (!errors.hasErrors()) {
        form.applyTo(account);
      }
      var ignored = parameters.keySet().stream().filter(n -> !FORM_FIELDS.contains(n)).toList();
      var used = parameters.keySet().stream().filter(FORM_FIELDS::contains).toList();
      return ResponseEntity.ok(
          Map.of(
              "feedback",
              htmlEscape(
                  errors.hasErrors()
                      ? "The form has invalid values; nothing was saved."
                      : "Saved. Only displayName and email exist on ProfileForm."),
              "output",
              AccountView.render(account, used, ignored),
              "ignored",
              ignored));
    }
  }
}
