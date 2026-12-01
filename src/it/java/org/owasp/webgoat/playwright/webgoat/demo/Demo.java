/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.demo;

import static org.owasp.webgoat.playwright.webgoat.PlaywrightTest.webGoatUrl;
import static org.owasp.webgoat.playwright.webgoat.PlaywrightTest.webWolfURL;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Support for {@link SolveAllLessonsDemo}: one user solves every lesson in one browser window.
 * Without {@code -Dwebgoat.demo=true} the tests do not use this.
 */
public final class Demo {

  /** Tests with this tag reset a lesson, or do not solve anything. */
  public static final String NOT_IN_DEMO = "not-in-demo";

  public static final String USER = System.getProperty("webgoat.demo.user", "demogoat");
  public static final String PASSWORD = System.getProperty("webgoat.demo.password", "demogoat");

  /** The tests cannot see the text in a closed shadow root, and clicks go through it. */
  private static final String CAPTION =
      """
      (() => {
        if (window !== window.top) return;
        const show = () => {
          const host = document.createElement('div');
          host.style.cssText =
            'position:fixed;inset:auto 0 24px 0;z-index:2147483647;pointer-events:none;'
            + 'display:flex;justify-content:center';
          const caption = document.createElement('div');
          caption.style.cssText =
            'max-width:80%%;padding:12px 20px;border-radius:10px;background:#c2261b;color:#fff;'
            + 'font:600 18px system-ui,sans-serif;box-shadow:0 8px 24px rgb(0 0 0 / 40%%)';
          caption.textContent = '%s';
          host.attachShadow({ mode: 'closed' }).append(caption);
          document.documentElement.append(host);
        };
        if (document.readyState === 'loading') addEventListener('DOMContentLoaded', show);
        else show();
      })();
      """;

  private static final Pattern LESSON_LINK = Pattern.compile("#lesson/(\\w+)\\.lesson");
  private static final Pattern SOLVED_LESSON = Pattern.compile("\"complete\"\\s*:\\s*true");

  private static final Set<String> RESET_LESSONS = new HashSet<>();

  private static BrowserContext context;
  private static String caption = "";

  private Demo() {}

  public static boolean isEnabled() {
    return Boolean.getBoolean("webgoat.demo");
  }

  public static void setCaption(String text) {
    caption = text;
  }

  /** In the demo, only the first test of a lesson resets it. Its progress stays after that. */
  public static boolean shouldReset(String lesson) {
    return !isEnabled() || RESET_LESSONS.add(lesson);
  }

  /** A new tab in the same window, logged in and without the cookies of the previous test. */
  static Page newPage(Browser browser) {
    if (context == null || context.browser() != browser) {
      context = browser.newContext(new Browser.NewContextOptions().setLocale("en-US"));
    }
    var page = context.newPage();
    for (var other : context.pages()) {
      if (other != page) {
        other.close();
      }
    }
    context.clearCookies();
    showCaption(page);
    return page;
  }

  /** A page for the demo user, who must be registered. */
  public static Page openPage(Browser browser) {
    var page = newPage(browser);
    logIn(page, webGoatUrl("login"));
    logIn(page, webWolfURL("login"));
    return page;
  }

  /** Remove the progress of an earlier demo, so the counter in the menu starts at the beginning. */
  public static void resetAllLessons(Browser browser) {
    var request = openPage(browser).request();
    var menuUrl = webGoatUrl("service/lessonmenu.mvc");
    var lessons =
        LESSON_LINK
            .matcher(request.get(menuUrl).text())
            .results()
            .map(link -> link.group(1))
            .distinct()
            .toList();
    if (lessons.isEmpty()) {
      throw new IllegalStateException("No lessons in the menu");
    }
    for (var lesson : lessons) {
      if (!request.get(webGoatUrl("service/restartlesson.mvc/" + lesson)).ok()) {
        throw new IllegalStateException("Cannot reset " + lesson);
      }
    }
    var solved = SOLVED_LESSON.matcher(request.get(menuUrl).text()).results().count();
    System.out.printf("Demo: starts with %d of %d lessons solved%n", solved, lessons.size());
  }

  @SuppressWarnings("resource") // The caption stays until the page closes.
  private static void showCaption(Page page) {
    var text =
        caption.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ").replace("\r", " ");
    page.addInitScript(CAPTION.formatted(text));
  }

  private static void logIn(Page page, String url) {
    var form = FormData.create().set("username", USER).set("password", PASSWORD);
    var response = page.request().post(url, RequestOptions.create().setForm(form));
    if (!response.ok() || response.url().contains("/login")) {
      throw new IllegalStateException("Cannot log in as %s at %s".formatted(USER, url));
    }
  }
}
