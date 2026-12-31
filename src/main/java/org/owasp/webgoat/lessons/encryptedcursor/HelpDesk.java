/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.encryptedcursor;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.random.RandomGenerator;
import org.owasp.webgoat.container.lessons.Initializable;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.owasp.webgoat.lessons.encryptedcursor.TicketSearch.Ticket;
import org.springframework.stereotype.Component;

/** In-memory tickets and keys, per learner. Every stage has its own random hidden title. */
@Component
public class HelpDesk implements Initializable {

  /** The versions of the search the learner attacks, one for each assignment. */
  enum Stage {
    PLAIN,
    NONCE,
    SEALED
  }

  static final String LEARNER_TEAM = "support";
  static final long OWN_TICKET_ID = 9;

  private static final List<String> TEAMS =
      List.of(
          "warehouse", "grooming", "catering", "delivery", "training", "purchasing", "marketing",
          "veterinary");
  private static final List<String> CITIES =
      List.of(
          "Antwerp", "Bristol", "Cologne", "Dresden", "Eindhoven", "Florence", "Grenoble",
          "Helsinki");
  private static final List<String> MONTHS =
      List.of(
          "January", "February", "March", "April", "May", "June", "July", "August", "September",
          "October", "November", "December");

  private final Map<String, Desk> desks = new ConcurrentHashMap<>();

  static final class Desk {
    private final Map<Stage, String> hiddenTitles = new EnumMap<>(Stage.class);
    private final Map<Stage, CursorCodec> codecs = new EnumMap<>(Stage.class);
    private volatile String ownTitle = "Zebra finch cage";

    private Desk(String username) {
      for (Stage stage : Stage.values()) {
        String title;
        do {
          title = randomTitle();
        } while (hiddenTitles.containsValue(title));
        hiddenTitles.put(stage, title);
      }
      codecs.put(Stage.PLAIN, CursorCodec.plain());
      codecs.put(
          Stage.NONCE, CursorCodec.shortNonce(CursorCodec.randomBytes(CursorCodec.KEY_BYTES)));
      codecs.put(
          Stage.SEALED,
          CursorCodec.keyPerCursor(CursorCodec.randomBytes(CursorCodec.KEY_BYTES), username));
    }

    String hiddenTitle(Stage stage) {
      return hiddenTitles.get(stage);
    }

    CursorCodec codec(Stage stage) {
      return codecs.get(stage);
    }

    void ownTitle(String title) {
      ownTitle = title;
    }

    List<Ticket> tickets(Stage stage) {
      List<Ticket> tickets = new ArrayList<>(sampleTickets(hiddenTitle(stage)));
      tickets.add(new Ticket(OWN_TICKET_ID, ownTitle, LEARNER_TEAM));
      return tickets;
    }
  }

  static List<Ticket> sampleTickets(String hiddenTitle) {
    return List.of(
        new Ticket(1, "Aquarium pump order missing", LEARNER_TEAM),
        new Ticket(2, "Birdcage arrived damaged", LEARNER_TEAM),
        new Ticket(3, hiddenTitle, "hr"),
        new Ticket(4, "Dog food subscription question", LEARNER_TEAM),
        new Ticket(5, "Exchange for smaller leash", LEARNER_TEAM),
        new Ticket(6, "Fish tank refund", LEARNER_TEAM),
        new Ticket(7, "Guinea pig hay delivery late", LEARNER_TEAM));
  }

  static boolean mayRead(Ticket ticket) {
    return LEARNER_TEAM.equals(ticket.team());
  }

  Desk forUser(String username) {
    return desks.computeIfAbsent(username, Desk::new);
  }

  @Override
  public void initialize(WebGoatUser user) {
    desks.remove(user.getUsername());
  }

  private static String randomTitle() {
    return "Confidential: %s team moves to %s on %d %s"
        .formatted(
            pick(TEAMS), pick(CITIES), 1 + CursorCodec.RANDOM.nextInt(28), pick(MONTHS));
  }

  private static String pick(List<String> values) {
    RandomGenerator random = CursorCodec.RANDOM;
    return values.get(random.nextInt(values.size()));
  }
}
