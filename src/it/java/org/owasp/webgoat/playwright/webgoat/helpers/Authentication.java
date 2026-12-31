/*
 * SPDX-FileCopyrightText: Copyright © 2025 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.helpers;

import static org.owasp.webgoat.playwright.webgoat.PlaywrightTest.webGoatUrl;
import static org.owasp.webgoat.playwright.webgoat.PlaywrightTest.webWolfURL;

import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.owasp.webgoat.playwright.webgoat.demo.Demo;

/**
 * Helper class to authenticate users in WebGoat and WebWolf.
 *
 * <p>It provides two users: sylvester and tweety, one pair per thread. Every page it returns is in
 * a new browser context with its own session in WebGoat and WebWolf, so state that a lesson keeps
 * in the HTTP session does not carry over from one test to the next.
 *
 * <p>The helper posts the registration and login forms over HTTP instead of filling them in on a
 * page, which saves loading three pages per test. {@code RegistrationUITest} and the two {@code
 * LoginUITest} classes test those pages in the browser.
 */
public class Authentication {

  public record User(String name, String password) {}

  /**
   * Test classes can run in parallel (see pom.xml). Each thread has its own sylvester and tweety, so
   * classes running at the same time do not reset each other's lessons. The first thread keeps the
   * plain names, so a run on one thread uses the same users as before.
   */
  private static final AtomicInteger THREADS = new AtomicInteger();

  private static final ThreadLocal<Integer> THREAD_NUMBER =
      ThreadLocal.withInitial(THREADS::incrementAndGet);

  /** Users registered during this run. Each user is registered once, by the thread it belongs to. */
  private static final Set<String> REGISTERED = ConcurrentHashMap.newKeySet();

  private static String forThisThread(String name) {
    int number = THREAD_NUMBER.get();
    return number == 1 ? name : name + number;
  }

  public static User getSylvester() {
    return Demo.isEnabled()
        ? new User(Demo.USER, Demo.PASSWORD)
        : new User(forThisThread("sylvester"), "sylvester");
  }

  public static User getTweety() {
    return new User(forThisThread("tweety"), "tweety");
  }

  private static boolean demoUserRegistered;

  public static Page sylvester(Browser browser) {
    if (Demo.isEnabled()) {
      if (!demoUserRegistered) {
        newPage(browser, getSylvester()).context().close();
        demoUserRegistered = true;
        Demo.resetAllLessons(browser);
      }
      return Demo.openPage(browser);
    }
    return newPage(browser, getSylvester());
  }

  public static Page tweety(Browser browser) {
    return newPage(browser, getTweety());
  }

  /**
   * A page logged in as a user nobody else uses, for a test that changes settings of the user
   * itself, such as the track the menu follows.
   */
  public static Page newUser(Browser browser) {
    var name = "user-" + UUID.randomUUID().toString().substring(0, 8);
    return newPage(browser, new User(name, "password"), false);
  }

  private static Page newPage(Browser browser, User user) {
    return newPage(browser, user, true);
  }

  /**
   * A page in a new browser context, logged in to WebGoat and WebWolf with new sessions.
   *
   * @param everyLesson whether the user picks "every lesson", so the start page is the first
   *     lesson and the menu has every category, as before there were paths; a user who has not
   *     picked yet lands on the path picker
   */
  private static Page newPage(Browser browser, User user, boolean everyLesson) {
    var context = browser.newContext(new Browser.NewContextOptions().setLocale("en-US"));
    // The request context shares its cookies with the browser context, so the page that is
    // opened afterwards has the session cookies of both logins.
    var request = context.request();
    if (!REGISTERED.contains(user.name())) {
      register(request, user);
      REGISTERED.add(user.name());
    }
    logIn(request, webGoatUrl("login"), user);
    logIn(request, webWolfURL("login"), user);
    if (everyLesson) {
      chooseEveryLesson(request);
    }
    return context.newPage();
  }

  /**
   * Register the user. If the user already exists, for example on a server that an earlier run
   * used, WebGoat shows the form again with an error and the login that follows still works.
   */
  private static void register(APIRequestContext request, User user) {
    var form =
        FormData.create()
            .set("username", user.name())
            .set("password", user.password())
            .set("matchingPassword", user.password())
            .set("agree", "agree");
    var response = Navigation.request(
            () -> request.post(webGoatUrl("register.mvc"), RequestOptions.create().setForm(form)));
    if (!response.ok()) {
      throw new IllegalStateException(
          "Cannot register %s: HTTP %d".formatted(user.name(), response.status()));
    }
  }

  private static void chooseEveryLesson(APIRequestContext request) {
    var response =
        Navigation.request(
            () ->
                request.put(
                    webGoatUrl("service/tracks/current"),
                    RequestOptions.create()
                        .setHeader("Content-Type", "application/json")
                        .setData("{\"track\":null}")));
    if (!response.ok()) {
      throw new IllegalStateException("Cannot pick every lesson: HTTP " + response.status());
    }
  }

  /** Post the login form. A failed login redirects back to the login page. */
  private static void logIn(APIRequestContext request, String url, User user) {
    var form = FormData.create().set("username", user.name()).set("password", user.password());
    var response = Navigation.request(() -> request.post(url, RequestOptions.create().setForm(form)));
    if (!response.ok() || response.url().contains("/login")) {
      throw new IllegalStateException("Cannot log in as %s at %s".formatted(user.name(), url));
    }
  }
}
