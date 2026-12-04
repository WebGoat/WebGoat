/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.helpers;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.Response;

/**
 * Opens a page, and opens it again when Windows reports {@code net::ERR_NO_BUFFER_SPACE}.
 *
 * <p>On the Windows runner of GitHub Actions, opening a page sometimes fails with that error, about
 * once in every three or four builds, also with few open connections. Only that error is retried;
 * every other error reaches the test.
 */
public final class Navigation {

  private static final String NO_BUFFER_SPACE = "net::ERR_NO_BUFFER_SPACE";
  private static final int ATTEMPTS = 3;

  private Navigation() {}

  public static Response navigate(Page page, String url) {
    return navigate(page, url, null);
  }

  public static Response navigate(Page page, String url, Page.NavigateOptions options) {
    for (int attempt = 1; ; attempt++) {
      try {
        return options == null ? page.navigate(url) : page.navigate(url, options);
      } catch (PlaywrightException e) {
        if (attempt == ATTEMPTS || e.getMessage() == null || !e.getMessage().contains(NO_BUFFER_SPACE)) {
          throw e;
        }
        System.out.printf("%s while opening %s, attempt %d of %d%n", NO_BUFFER_SPACE, url, attempt, ATTEMPTS);
        page.waitForTimeout(500L * attempt);
      }
    }
  }
}
