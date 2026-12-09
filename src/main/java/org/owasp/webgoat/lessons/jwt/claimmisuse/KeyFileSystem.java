/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.jwt.claimmisuse;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;

/**
 * A small, read-only, in-memory stand-in for the disk of a Linux server that keeps its JWT keys in
 * {@value #KEYS_DIRECTORY}. Paths are resolved like POSIX paths, so a {@code kid} with {@code ../}
 * can leave the keys directory. The lesson never touches the real filesystem: only the files below
 * exist, on every operating system.
 */
class KeyFileSystem {

  static final String KEYS_DIRECTORY = "/opt/webgoat/keys";

  /** The secret that signs Jerry's token. Nobody is meant to read it, only to go around it. */
  static final String WEBGOAT_KEY = "wQ6uhLQ3VZ7rjp8sv5yMknB2tE9cXgaF";

  private static final Map<String, String> FILES =
      Map.of(
          KEYS_DIRECTORY + "/webgoat_key", WEBGOAT_KEY + "\n",
          "/dev/null", "",
          "/proc/sys/kernel/randomize_va_space", "2\n",
          "/etc/hostname", "webgoat-api-7f9c\n");

  private KeyFileSystem() {}

  /** Reads the key file named by {@code kid}, the way {@code Files.readString(keys.resolve(kid))} would. */
  static String readKey(String kid) throws IOException {
    String path = resolve(KEYS_DIRECTORY, kid);
    String content = FILES.get(path);
    if (content != null) {
      return content;
    }
    if (isDirectory(path)) {
      throw new IOException(path + ": Is a directory");
    }
    throw new NoSuchFileException(path);
  }

  /**
   * Resolves {@code other} against the absolute {@code directory}. An absolute {@code other}
   * replaces the directory, {@code .} is skipped and {@code ..} goes one directory up, but never
   * above {@code /}.
   */
  static String resolve(String directory, String other) {
    String path = other.startsWith("/") ? other : directory + "/" + other;
    Deque<String> names = new ArrayDeque<>();
    for (String name : path.split("/")) {
      if (name.isEmpty() || name.equals(".")) {
        continue;
      }
      if (name.equals("..")) {
        names.pollLast();
      } else {
        names.addLast(name);
      }
    }
    return "/" + String.join("/", names);
  }

  private static boolean isDirectory(String path) {
    String prefix = path.equals("/") ? "/" : path + "/";
    return FILES.keySet().stream().anyMatch(file -> file.startsWith(prefix));
  }
}
