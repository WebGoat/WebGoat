/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.lessons;

import lombok.Getter;

/** How much a learner should know before starting a lesson. */
public enum Level {
  BEGINNER("level.beginner"),
  INTERMEDIATE("level.intermediate"),
  ADVANCED("level.advanced");

  /** Label key of the level's name. */
  @Getter private final String label;

  Level(String label) {
    this.label = label;
  }
}
