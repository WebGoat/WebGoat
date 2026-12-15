/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.audienceconfusion;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.owasp.webgoat.container.lessons.Initializable;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.springframework.stereotype.Component;

/** In-memory, per-learner accounts of the lesson's Bank: the learner's own account and Tom's. */
@Component
public class BankState implements Initializable {

  public static final String TOM = "tom";
  static final long TOM_START_BALANCE = 1000;
  private static final int MAX_TRANSFERS = 20;

  private final Map<String, Accounts> learners = new ConcurrentHashMap<>();

  /** One recorded transfer, with the audience of the token that authorised it. */
  public record Transfer(String from, String to, long amount, String audience) {}

  public static final class Accounts {
    private long own;
    private long tom = TOM_START_BALANCE;
    private final List<Transfer> transfers = new ArrayList<>();

    public synchronized long balance(String account) {
      return TOM.equals(account) ? tom : own;
    }

    public synchronized List<Transfer> transfers() {
      return List.copyOf(transfers);
    }

    /** Moves money from {@code from} to the other account; false when the balance is too low. */
    synchronized boolean transfer(String from, long amount, String audience, String learner) {
      if (amount <= 0 || balance(from) < amount) {
        return false;
      }
      if (TOM.equals(from)) {
        tom -= amount;
        own += amount;
      } else {
        own -= amount;
        tom += amount;
      }
      if (transfers.size() >= MAX_TRANSFERS) {
        transfers.removeFirst();
      }
      transfers.add(new Transfer(from, TOM.equals(from) ? learner : TOM, amount, audience));
      return true;
    }
  }

  public Accounts forUser(String username) {
    return learners.computeIfAbsent(username, u -> new Accounts());
  }

  @Override
  public void initialize(WebGoatUser user) {
    learners.remove(user.getUsername());
  }
}
