/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.fileidentity;

/** JSON request bodies of the lesson. A JSON body keeps "." and ".." away from URL handling. */
final class FileIdentityRequests {

  private FileIdentityRequests() {}

  record OpenFile(String filename) {}

  record EditFile(String filename, String content) {}

  /** Only the server and action. A client "approved" field is not even read. */
  record Invoke(String server, String action) {}
}
