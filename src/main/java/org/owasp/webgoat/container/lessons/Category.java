/*
 * SPDX-FileCopyrightText: Copyright © 2008 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.lessons;

import lombok.Getter;

public enum Category {
  INTRODUCTION("category.introduction"),
  GENERAL("category.general"),

  // OWASP Top 10:2025, in its order. The number is only in the label key, e.g. "category.a5",
  // which the menu shows as the code, so a renumbering only changes the keys.
  BROKEN_ACCESS_CONTROL("category.a1"),
  SECURITY_MISCONFIGURATION("category.a2"),
  SUPPLY_CHAIN_FAILURES("category.a3"),
  CRYPTOGRAPHIC_FAILURES("category.a4"),
  INJECTION("category.a5"),
  INSECURE_DESIGN("category.a6"),
  AUTHENTICATION_FAILURES("category.a7"),
  INTEGRITY_FAILURES("category.a8"),
  LOGGING_FAILURES("category.a9"),
  EXCEPTIONAL_CONDITIONS("category.a10"),

  CHALLENGE("category.challenge");

  @Getter private String name;

  Category(String name) {
    this.name = name;
  }

  @Override
  public String toString() {
    return getName();
  }
}
