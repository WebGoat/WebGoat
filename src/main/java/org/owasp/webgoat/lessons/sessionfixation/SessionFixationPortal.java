/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sessionfixation;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.owasp.webgoat.container.lessons.Initializable;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.springframework.stereotype.Component;

/**
 * The simulated support portal of the lesson, with its own login and its own session store. It is
 * deliberately vulnerable to session fixation: it accepts any session ID from the request and keeps
 * that ID when the victim signs in. Everything here belongs to the lesson; WebGoat's own login and
 * JSESSIONID are not involved.
 *
 * <p>Every WebGoat user gets a separate portal with a bounded number of sessions, so learners
 * cannot reach each other's simulated sessions and the store cannot grow without limit.
 */
@Component
public class SessionFixationPortal implements Initializable {

  static final int MAX_SESSIONS = 32;
  static final int SESSION_ID_BYTES = 24;
  static final String VICTIM = "Alice Morgan";
  static final String VICTIM_ACCOUNT = "NW-48213";

  enum LoginOutcome {
    SIGNED_IN,
    ALREADY_SIGNED_IN,
    UNKNOWN_SESSION,
    EMPTY_SESSION_ID
  }

  enum PortalOutcome {
    VICTIM_PAGE,
    ANONYMOUS_PAGE,
    UNKNOWN_SESSION,
    EMPTY_SESSION_ID
  }

  record LoginResult(LoginOutcome outcome, String sessionId) {}

  record PortalResult(PortalOutcome outcome, String sessionId) {}

  private final Map<String, Portal> portals = new ConcurrentHashMap<>();

  Portal forUser(String username) {
    return portals.computeIfAbsent(username, key -> new Portal());
  }

  @Override
  public void initialize(WebGoatUser user) {
    portals.remove(user.getUsername());
  }

  /** The simulated portal of one learner. Its methods are serialized by the instance lock. */
  static final class Portal {

    private final SecureRandom random = new SecureRandom();
    private final LinkedHashMap<String, SimulatedSession> sessions = new LinkedHashMap<>();

    synchronized String startAnonymousSession() {
      String id = newSessionId();
      while (sessions.containsKey(id)) {
        id = newSessionId();
      }
      while (sessions.size() >= MAX_SESSIONS) {
        var oldest = sessions.keySet().iterator().next();
        sessions.remove(oldest);
      }
      sessions.put(id, new SimulatedSession());
      return id;
    }

    /**
     * The vulnerable login: the portal looks up the session with the ID from the request, keeps that
     * session and adds the victim to it. It never replaces the session ID.
     */
    synchronized LoginResult loginAsVictim(String suppliedId) {
      String id = clean(suppliedId);
      if (id.isEmpty()) {
        return new LoginResult(LoginOutcome.EMPTY_SESSION_ID, id);
      }
      var session = sessions.get(id);
      if (session == null) {
        return new LoginResult(LoginOutcome.UNKNOWN_SESSION, id);
      }
      if (session.authenticated()) {
        return new LoginResult(LoginOutcome.ALREADY_SIGNED_IN, id);
      }
      session.signIn(VICTIM);
      return new LoginResult(LoginOutcome.SIGNED_IN, id);
    }

    /** Opens the portal with the session ID from the request, as the vulnerable app does. */
    synchronized PortalResult openPortal(String suppliedId) {
      String id = clean(suppliedId);
      if (id.isEmpty()) {
        return new PortalResult(PortalOutcome.EMPTY_SESSION_ID, id);
      }
      var session = sessions.get(id);
      if (session == null) {
        return new PortalResult(PortalOutcome.UNKNOWN_SESSION, id);
      }
      if (!session.authenticated()) {
        return new PortalResult(PortalOutcome.ANONYMOUS_PAGE, id);
      }
      return new PortalResult(PortalOutcome.VICTIM_PAGE, id);
    }

    synchronized int sessionCount() {
      return sessions.size();
    }

    synchronized boolean hasSession(String id) {
      return sessions.containsKey(id);
    }

    private String newSessionId() {
      byte[] bytes = new byte[SESSION_ID_BYTES];
      random.nextBytes(bytes);
      return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
  }

  private static final class SimulatedSession {

    private String username;

    boolean authenticated() {
      return username != null;
    }

    void signIn(String username) {
      this.username = username;
    }
  }

  private static String clean(String suppliedId) {
    return suppliedId == null ? "" : suppliedId.trim();
  }
}
