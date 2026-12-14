/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.lessons;

import lombok.Getter;

/**
 * What a lesson is about. Unlike {@link Category}, which places a lesson in one OWASP Top 10 slot, a
 * lesson can have several topics, so one topic can gather lessons from different categories.
 */
public enum Topic {
  /** How WebGoat and the web work: HTTP, the CIA triad, the introductions. */
  BASICS("topic.basics"),
  /** Tools a learner uses to attack: proxies, browser developer tools, WebWolf. */
  TOOLS("topic.tools"),
  /** Input that ends up as code or a command: SQL, OS commands, XML, paths, logs, objects. */
  INJECTION("topic.injection"),
  XSS("topic.xss"),
  ACCESS_CONTROL("topic.access.control"),
  AUTHENTICATION("topic.authentication"),
  CRYPTOGRAPHY("topic.cryptography"),
  /** Controls and data that live in the browser, where the user can change them. */
  CLIENT_SIDE("topic.client.side"),
  /** Making a server or a browser send a request the attacker chose. */
  REQUEST_FORGERY("topic.request.forgery"),
  /** Insecure settings and outdated or vulnerable dependencies. */
  CONFIGURATION("topic.configuration"),
  /** Attacks on AI systems, and vulnerabilities in code an AI wrote. */
  AI("topic.ai");

  /** Label key of the topic's name. */
  @Getter private final String label;

  Topic(String label) {
    this.label = label;
  }
}
