/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.encryptedcursor;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/** The ticket search of the lesson's helpdesk. Results are sorted by title. */
final class TicketSearch {

  private static final Comparator<Ticket> BY_TITLE =
      Comparator.comparing((Ticket t) -> t.title().toLowerCase(Locale.ROOT))
          .thenComparingLong(Ticket::id);

  record Ticket(long id, String title, String team) {}

  /** Position of the last row of a page. The next page starts after it. */
  record Cursor(String after, long id) {}

  record Page(List<Ticket> items, Cursor next) {}

  private TicketSearch() {}

  /**
   * @param checkInQuery true applies the permission check before the page is cut off, as a condition
   *     in the query does. False is the bug of this lesson: a page is fetched first and forbidden
   *     rows are removed from it, but the cursor still points at the last fetched row.
   */
  static Page search(
      List<Ticket> tickets,
      Predicate<Ticket> mayRead,
      String text,
      Cursor after,
      int size,
      boolean checkInQuery) {
    String needle = text.toLowerCase(Locale.ROOT);
    List<Ticket> fetched =
        tickets.stream()
            .filter(t -> t.title().toLowerCase(Locale.ROOT).contains(needle))
            .filter(t -> !checkInQuery || mayRead.test(t))
            .filter(
                t -> after == null || BY_TITLE.compare(t, new Ticket(after.id(), after.after(), "")) > 0)
            .sorted(BY_TITLE)
            .limit(size)
            .toList();
    Cursor next = null;
    if (fetched.size() == size) {
      Ticket last = fetched.getLast();
      next = new Cursor(last.title(), last.id());
    }
    return new Page(fetched.stream().filter(mayRead).toList(), next);
  }
}
