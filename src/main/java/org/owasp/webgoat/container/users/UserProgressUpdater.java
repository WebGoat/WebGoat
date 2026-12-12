/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.users;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import org.springframework.stereotype.Component;

/**
 * Reads, changes and saves a user's progress, one change at a time per user.
 *
 * <p>Answering an assignment and resetting a lesson both load the user's progress, change it and
 * save it. Two such requests for the same user at the same time (two tabs, a double click, a test
 * that posts while the page also posts) both load the same version; the second save then fails
 * with an optimistic-locking or serialization error and the request returns HTTP 500. Running the
 * whole read-change-save per user under one lock makes the second request load the first one's
 * result instead.
 */
@Component
public class UserProgressUpdater {

  private final UserProgressRepository repository;
  private final ConcurrentHashMap<String, Object> locks = new ConcurrentHashMap<>();

  public UserProgressUpdater(UserProgressRepository repository) {
    this.repository = repository;
  }

  /** Applies {@code change} to the user's progress and saves it; creates the progress if absent. */
  public void update(String username, Consumer<UserProgress> change) {
    synchronized (locks.computeIfAbsent(username, u -> new Object())) {
      var progress = repository.findByUser(username);
      if (progress == null) {
        progress = new UserProgress(username);
      }
      change.accept(progress);
      repository.save(progress);
    }
  }
}
