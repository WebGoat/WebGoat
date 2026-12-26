/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.massassignment;

import java.util.concurrent.ConcurrentHashMap;
import org.owasp.webgoat.container.lessons.Initializable;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.springframework.stereotype.Component;

/** One account per user and per endpoint, so every stage starts from a clean account. */
@Component
public class MassAssignmentAccounts implements Initializable {

  enum Endpoint {
    STAGE1,
    STAGE2,
    FIXED
  }

  private final ConcurrentHashMap<String, PetBuddyAccount> accounts = new ConcurrentHashMap<>();

  PetBuddyAccount forUser(String username, Endpoint endpoint) {
    return accounts.computeIfAbsent(key(username, endpoint), k -> new PetBuddyAccount());
  }

  @Override
  public void initialize(WebGoatUser user) {
    for (var endpoint : Endpoint.values()) {
      accounts.remove(key(user.getUsername(), endpoint));
    }
  }

  private static String key(String username, Endpoint endpoint) {
    return username + "|" + endpoint;
  }
}
