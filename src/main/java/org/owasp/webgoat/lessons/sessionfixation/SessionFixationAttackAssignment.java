/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sessionfixation;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.informationMessage;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.assignments.TrackedMapping;
import org.owasp.webgoat.lessons.sessionfixation.SessionFixationPortal.LoginResult;
import org.owasp.webgoat.lessons.sessionfixation.SessionFixationPortal.PortalResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The attack has three steps: get an anonymous session ID, let the victim sign in with that ID, and
 * come back with the same ID. Only reaching the victim's page solves the assignment, so the tracked
 * mapping is the portal step.
 */
@RestController
@AssignmentHints({
  "sessionfixation.attack.hint1",
  "sessionfixation.attack.hint2",
  "sessionfixation.attack.hint3"
})
public class SessionFixationAttackAssignment implements AssignmentEndpoint {

  private final SessionFixationPortal portalStore;

  public SessionFixationAttackAssignment(SessionFixationPortal portalStore) {
    this.portalStore = portalStore;
  }

  @PostMapping("/SessionFixation/start")
  public AttackResult start(@CurrentUsername String username) {
    var sessionId = portalStore.forUser(username).startAnonymousSession();
    return informationMessage(this)
        .feedback("sessionfixation.start.feedback")
        .output(PortalView.anonymous(sessionId))
        .build();
  }

  @PostMapping("/SessionFixation/victim/login")
  public AttackResult victimLogin(
      @CurrentUsername String username,
      @RequestParam(name = "sid", required = false) String sid) {
    LoginResult result = portalStore.forUser(username).loginAsVictim(sid);
    return switch (result.outcome()) {
      case SIGNED_IN ->
          informationMessage(this)
              .feedback("sessionfixation.victim.signedin")
              .output(PortalView.victimPage(result.sessionId(), "Victim browser"))
              .build();
      case ALREADY_SIGNED_IN ->
          informationMessage(this)
              .feedback("sessionfixation.victim.already")
              .output(PortalView.victimPage(result.sessionId(), "Victim browser"))
              .build();
      case UNKNOWN_SESSION -> failed(this).feedback("sessionfixation.victim.unknown").build();
      case EMPTY_SESSION_ID -> failed(this).feedback("sessionfixation.victim.empty").build();
    };
  }

  @TrackedMapping
  @PostMapping("/SessionFixation/portal")
  public AttackResult portal(
      @CurrentUsername String username,
      @RequestParam(name = "sid", required = false) String sid) {
    PortalResult result = portalStore.forUser(username).openPortal(sid);
    return switch (result.outcome()) {
      case VICTIM_PAGE ->
          success(this)
              .feedback("sessionfixation.portal.success")
              .output(PortalView.victimPage(result.sessionId(), "Attacker browser"))
              .build();
      case ANONYMOUS_PAGE ->
          informationMessage(this)
              .feedback("sessionfixation.portal.anonymous")
              .output(PortalView.anonymous(result.sessionId()))
              .build();
      case UNKNOWN_SESSION -> failed(this).feedback("sessionfixation.portal.unknown").build();
      case EMPTY_SESSION_ID -> failed(this).feedback("sessionfixation.portal.empty").build();
    };
  }
}
