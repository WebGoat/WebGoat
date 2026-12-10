/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sessionfixation;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.owasp.webgoat.container.lessons.Initializable;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.springframework.stereotype.Component;

/**
 * The session store of the fictional Goat Shop. Each WebGoat user has an own shop with at most
 * {@link #MAX_SESSIONS} sessions, so students cannot use each other's sessions. Restarting the
 * lesson clears it.
 *
 * <p>The session IDs are long and random, guessing them is not the point of this lesson. The flaw
 * is in {@link #logIn}: the session a visitor got before the login is kept after the login.
 */
@Component
public class GoatShop implements Initializable {

  public static final String COOKIE = "SHOPSESSION";
  public static final String JANE = "jane";
  public static final String JANES_PASSWORD = "GoatLover42";
  static final int MAX_SESSIONS = 10;

  private static final SecureRandom RANDOM = new SecureRandom();

  /** Who started the session: the attacker console in the lesson, or the student's browser. */
  public enum Origin {
    ATTACKER,
    BROWSER
  }

  public static final class ShopSession {
    private final String id;
    private final Origin origin;
    private final List<String> cart = new ArrayList<>();
    private volatile String customer;

    private ShopSession(String id, Origin origin) {
      this.id = id;
      this.origin = origin;
    }

    public String id() {
      return id;
    }

    public Origin origin() {
      return origin;
    }

    public Optional<String> customer() {
      return Optional.ofNullable(customer);
    }

    public synchronized List<String> cart() {
      return List.copyOf(cart);
    }

    synchronized void addToCart(String item) {
      if (cart.size() < 20) {
        cart.add(item);
      }
    }
  }

  /** The sessions of one WebGoat user, the oldest is removed when there are too many. */
  private static final class Sessions {
    private final Map<String, ShopSession> byId =
        new LinkedHashMap<>() {
          @Override
          protected boolean removeEldestEntry(Map.Entry<String, ShopSession> eldest) {
            return size() > MAX_SESSIONS;
          }
        };

    synchronized ShopSession create(Origin origin) {
      var session = new ShopSession(newId(), origin);
      byId.put(session.id(), session);
      return session;
    }

    synchronized Optional<ShopSession> find(String id) {
      return Optional.ofNullable(id).map(byId::get);
    }

    synchronized void remove(String id) {
      byId.remove(id);
    }

    synchronized int size() {
      return byId.size();
    }
  }

  private final Map<String, Sessions> users = new ConcurrentHashMap<>();

  private Sessions of(String webGoatUser) {
    return users.computeIfAbsent(webGoatUser, u -> new Sessions());
  }

  public ShopSession newSession(String webGoatUser, Origin origin) {
    return of(webGoatUser).create(origin);
  }

  public Optional<ShopSession> find(String webGoatUser, String sessionId) {
    return of(webGoatUser).find(sessionId);
  }

  /** The session of this ID, or a new anonymous one when the shop does not know the ID. */
  public ShopSession findOrCreate(String webGoatUser, String sessionId) {
    return find(webGoatUser, sessionId).orElseGet(() -> newSession(webGoatUser, Origin.BROWSER));
  }

  public void remove(String webGoatUser, String sessionId) {
    of(webGoatUser).remove(sessionId);
  }

  int sessionCount(String webGoatUser) {
    return of(webGoatUser).size();
  }

  public static boolean validCredentials(String username, String password) {
    return JANE.equals(username) && JANES_PASSWORD.equals(password);
  }

  /**
   * Log a customer in. The shop only accepts session IDs it issued itself, but it keeps the
   * session the browser already had: whoever knew the ID before the login is logged in too.
   *
   * @return the session that is now logged in, with the same ID as before the login
   */
  public ShopSession logIn(String webGoatUser, String sessionId, String customer) {
    ShopSession session = findOrCreate(webGoatUser, sessionId);
    // Vulnerable: the ID is not changed, only the customer is added to the existing session.
    session.customer = customer;
    return session;
  }

  @Override
  public void initialize(WebGoatUser user) {
    users.remove(user.getUsername());
  }

  private static String newId() {
    byte[] bytes = new byte[16];
    RANDOM.nextBytes(bytes);
    return HexFormat.of().formatHex(bytes);
  }
}
