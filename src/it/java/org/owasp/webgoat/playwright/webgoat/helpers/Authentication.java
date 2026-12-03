/*
 * SPDX-FileCopyrightText: Copyright © 2025 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.helpers;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import java.util.concurrent.atomic.AtomicInteger;
import org.owasp.webgoat.playwright.webgoat.demo.Demo;
import org.owasp.webgoat.playwright.webgoat.pages.RegistrationPage;
import org.owasp.webgoat.playwright.webgoat.pages.WebGoatLoginPage;
import org.owasp.webgoat.playwright.webwolf.pages.WebWolfLoginPage;

/**
 * Helper class to authenticate users in WebGoat and WebWolf.
 *
 * <p>It provides two users: sylvester and tweety, one pair per thread. The users are authenticated by logging in to
 * WebGoat and WebWolf. Once authenticated, the user's authentication token is stored in the browser
 * and reused for subsequent requests.
 */
public class Authentication {

  public record User(String name, String password, String auth) {
    boolean loggedIn() {
      return auth != null;
    }
  }

  /**
   * Test classes can run in parallel (see pom.xml). Each thread has its own sylvester and tweety, so
   * classes running at the same time do not reset each other's lessons. The first thread keeps the
   * plain names, so a run on one thread uses the same users as before.
   */
  private static final AtomicInteger THREADS = new AtomicInteger();

  private static final ThreadLocal<Integer> THREAD_NUMBER =
      ThreadLocal.withInitial(THREADS::incrementAndGet);

  private static String forThisThread(String name) {
    int number = THREAD_NUMBER.get();
    return number == 1 ? name : name + number;
  }

  public static User getSylvester() {
    return Demo.isEnabled()
        ? new User(Demo.USER, Demo.PASSWORD, null)
        : new User(forThisThread("sylvester"), "sylvester", null);
  }

  public static User getTweety() {
    return new User(forThisThread("tweety"), "tweety", null);
  }

  private static boolean demoUserRegistered;

  public static Page sylvester(Browser browser) {
    if (Demo.isEnabled()) {
      if (!demoUserRegistered) {
        login(browser, getSylvester());
        demoUserRegistered = true;
        Demo.resetAllLessons(browser);
      }
      return Demo.openPage(browser);
    }
    User user = login(browser, getSylvester());
    return browser.newContext(new Browser.NewContextOptions().setLocale("en-US").setStorageState(user.auth)).newPage();
  }

  public static Page tweety(Browser browser) {
    User user = login(browser, getTweety());
    return browser.newContext(new Browser.NewContextOptions().setLocale("en-US").setStorageState(user.auth)).newPage();
  }

  private static User login(Browser browser, User user) {
    if (user.loggedIn()) {
      return user;
    }
    var page = browser.newContext(new Browser.NewContextOptions().setLocale("en-US")).newPage();
    RegistrationPage registrationPage = new RegistrationPage(page);
    registrationPage.open();
    registrationPage.register(user.name, user.password);

    WebGoatLoginPage loginPage = new WebGoatLoginPage(page);
    loginPage.open();
    loginPage.login(user.name, user.password);
    assertThat(loginPage.getSignInButton()).not().isVisible();

    WebWolfLoginPage webWolfLoginPage = new WebWolfLoginPage(page);
    webWolfLoginPage.open();
    webWolfLoginPage.login(user.name, user.password);
    assertThat(loginPage.getSignInButton()).not().isVisible();

    var auth = page.context().storageState();
    page.context().close();
    return new User(user.name, user.password, auth);
  }
}
