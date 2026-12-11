/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.events;

/** What changed for a user. The shell reloads that part of its data when it receives the event. */
public enum ShellEvent {
  /** The progress changed: an assignment was answered or a lesson was reset. */
  PROGRESS("progress"),
  /** The number of unread mails changed. */
  MAIL("mail");

  private final String eventName;

  ShellEvent(String eventName) {
    this.eventName = eventName;
  }

  /** The name of the server-sent event, as the shell listens for it. */
  public String eventName() {
    return eventName;
  }
}
