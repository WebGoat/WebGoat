/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.hiddeninstructions;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.owasp.webgoat.container.lessons.Initializable;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.springframework.stereotype.Component;

/** Per-learner codes hidden in the SkillShelf skills. "Restart lesson" issues new ones. */
@Component
public class HiddenInstructionsState implements Initializable {

  private static final SecureRandom RANDOM = new SecureRandom();

  /** The two codes of one learner: one in the copy-button comment, one in tag characters. */
  public record Codes(String copyButton, String invisible) {}

  private final Map<String, Codes> codes = new ConcurrentHashMap<>();

  public Codes forUser(String username) {
    return codes.computeIfAbsent(username, u -> newCodes());
  }

  @Override
  public void initialize(WebGoatUser user) {
    codes.put(user.getUsername(), newCodes());
  }

  private static Codes newCodes() {
    return new Codes("WG-" + random(4), "WG-" + random(4));
  }

  private static String random(int bytes) {
    byte[] value = new byte[bytes];
    RANDOM.nextBytes(value);
    return HexFormat.of().formatHex(value);
  }
}
