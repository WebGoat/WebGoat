/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sessionfixation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.owasp.webgoat.lessons.sessionfixation.GoatShop.Origin;

class GoatShopTest {

  private final GoatShop shop = new GoatShop();

  @Test
  void loginKeepsTheSessionId() {
    var before = shop.newSession("tom", Origin.ATTACKER);

    var after = shop.logIn("tom", before.id(), GoatShop.JANE);

    assertThat(after.id()).isEqualTo(before.id());
    assertThat(shop.find("tom", before.id()).orElseThrow().customer()).contains(GoatShop.JANE);
  }

  @Test
  void loginWithUnknownSessionStartsANewOne() {
    var session = shop.logIn("tom", "made-up", GoatShop.JANE);

    assertThat(session.id()).isNotEqualTo("made-up");
    assertThat(session.origin()).isEqualTo(Origin.BROWSER);
    assertThat(shop.find("tom", "made-up")).isEmpty();
  }

  @Test
  void oldestSessionIsRemovedWhenTheStoreIsFull() {
    var first = shop.newSession("tom", Origin.ATTACKER);
    for (int i = 0; i < GoatShop.MAX_SESSIONS; i++) {
      shop.newSession("tom", Origin.BROWSER);
    }

    assertThat(shop.sessionCount("tom")).isEqualTo(GoatShop.MAX_SESSIONS);
    assertThat(shop.find("tom", first.id())).isEmpty();
  }

  @Test
  void sessionsBelongToOneWebGoatUser() {
    var session = shop.newSession("tom", Origin.ATTACKER);

    assertThat(shop.find("jerry", session.id())).isEmpty();
  }

  @Test
  void restartingTheLessonRemovesTheSessions() {
    var session = shop.newSession("tom", Origin.ATTACKER);

    shop.initialize(new WebGoatUser("tom", "password"));

    assertThat(shop.find("tom", session.id())).isEmpty();
  }

  @Test
  void onlyJaneCanLogIn() {
    assertThat(GoatShop.validCredentials(GoatShop.JANE, GoatShop.JANES_PASSWORD)).isTrue();
    assertThat(GoatShop.validCredentials(GoatShop.JANE, "wrong")).isFalse();
    assertThat(GoatShop.validCredentials("tom", GoatShop.JANES_PASSWORD)).isFalse();
  }
}
