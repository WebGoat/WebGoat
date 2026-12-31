/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.encryptedcursor;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.lessons.encryptedcursor.HelpDesk.Desk;
import org.owasp.webgoat.lessons.encryptedcursor.HelpDesk.Stage;
import org.owasp.webgoat.lessons.encryptedcursor.TicketSearch.Cursor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** The helpdesk search the learner attacks. All three stages have the same paging bug. */
@RestController
@RequiredArgsConstructor
public class TicketSearchApi {

  static final int MAX_SIZE = 10;
  static final int MAX_TEXT = 150;
  private static final Pattern OWN_TITLE = Pattern.compile("[A-Za-z0-9 .,:-]{1,120}");

  private final HelpDesk helpDesk;

  record Item(long id, String title) {}

  record Result(List<Item> items, String next) {}

  @GetMapping("/EncryptedCursor/{stage}/tickets/search")
  public Result search(
      @CurrentUsername String username,
      @PathVariable String stage,
      @RequestParam(defaultValue = "") String q,
      @RequestParam(defaultValue = "") String cursor,
      @RequestParam(defaultValue = "3") int size) {
    Stage version = stage(stage);
    if (size < 1 || size > MAX_SIZE || q.length() > MAX_TEXT) {
      throw badRequest("size must be 1 to 10 and q at most 150 characters");
    }
    Desk desk = helpDesk.forUser(username);
    CursorCodec codec = desk.codec(version);
    Cursor after =
        cursor.isEmpty()
            ? null
            : codec.decode(cursor).orElseThrow(() -> badRequest("this cursor is not valid"));
    var page = TicketSearch.search(desk.tickets(version), HelpDesk::mayRead, q, after, size, false);
    return new Result(
        page.items().stream().map(t -> new Item(t.id(), t.title())).toList(),
        page.next() == null ? null : codec.encode(page.next()));
  }

  /** The learner has one ticket of their own and can change its title. */
  @PostMapping("/EncryptedCursor/own-ticket")
  public Item ownTicket(
      @CurrentUsername String username, @RequestParam(defaultValue = "") String title) {
    if (!OWN_TITLE.matcher(title).matches()) {
      throw badRequest("use 1 to 120 letters, digits, spaces and . , : -");
    }
    helpDesk.forUser(username).ownTitle(title);
    return new Item(HelpDesk.OWN_TICKET_ID, title);
  }

  private static Stage stage(String name) {
    for (Stage stage : Stage.values()) {
      if (stage.name().toLowerCase(Locale.ROOT).equals(name)) {
        return stage;
      }
    }
    throw new ResponseStatusException(HttpStatus.NOT_FOUND);
  }

  private static ResponseStatusException badRequest(String reason) {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, reason);
  }
}
