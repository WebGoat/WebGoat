/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.fileidentity;

/** A request the containment layer refused. The message is an i18n key, never a host path. */
public class FileIdentityException extends RuntimeException {

  public FileIdentityException(String feedbackKey) {
    super(feedbackKey, null, false, false);
  }

  public String feedbackKey() {
    return getMessage();
  }
}
