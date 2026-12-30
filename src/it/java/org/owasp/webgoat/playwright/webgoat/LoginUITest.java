/*
 * SPDX-FileCopyrightText: Copyright © 2025 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.ShellPage;
import org.owasp.webgoat.playwright.webgoat.pages.WebGoatLoginPage;
import org.owasp.webgoat.playwright.webgoat.helpers.Navigation;

class LoginUITest extends PlaywrightTest {

  @Test
  void loginLogout(Browser browser) {
    var page = Authentication.tweety(browser);
    var loginPage = new WebGoatLoginPage(page);
    loginPage.open();
    loginPage.login(Authentication.getTweety().name(), Authentication.getTweety().password());
    // The shell puts the first lesson in the address when it starts. In WebKit that change cancels
    // a logout that was already under way, so log out after it.
    assertThat(page).hasURL(Pattern.compile("#lesson/"));

    // logout
    page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("User menu")).click();
    page.getByRole(AriaRole.MENUITEM, new Page.GetByRoleOptions().setName("Logout")).click();

    assertThat(loginPage.getSignInButton()).isVisible();
  }

  @Test
  @DisplayName("after login the requested lesson page opens, also after a wrong password")
  void loginOpensRequestedPage(Browser browser) {
    var page = openLoggedOut(browser, "start.mvc?username=test1234#lesson/JWT.lesson/12");
    var loginPage = new WebGoatLoginPage(page);
    assertThat(loginPage.getSignInButton()).isVisible();

    loginPage.login(Authentication.getTweety().name(), "wrong");
    assertThat(page.getByRole(AriaRole.ALERT)).isVisible();
    loginPage.login(Authentication.getTweety().name(), Authentication.getTweety().password());

    var shell = new ShellPage(page);
    assertThat(shell.getLessonTitle()).hasText("JWT tokens");
    assertThat(shell.currentPageLink()).hasText("13");
  }

  @ParameterizedTest
  @ValueSource(strings = {"login", "start.mvc", "start.mvc#unknown"})
  @DisplayName("without a requested page the first lesson opens after login")
  void loginOpensFirstLesson(String path, Browser browser) {
    var page = openLoggedOut(browser, path);
    new WebGoatLoginPage(page)
        .login(Authentication.getTweety().name(), Authentication.getTweety().password());

    assertThat(new ShellPage(page).getLessonTitle()).hasText("WebGoat");
    assertThat(page).hasURL(Pattern.compile("#lesson/WebGoatIntroduction\\.lesson$"));
  }

  @Test
  @DisplayName("the root path opens the lessons for a logged-in user")
  void rootOpensLessons(Browser browser) {
    var page = Authentication.tweety(browser);
    Navigation.navigate(page, webGoatUrl(""));

    assertThat(page).hasURL(Pattern.compile("/start\\.mvc"));
    assertThat(new ShellPage(page).getLessonTitle()).isVisible();
  }

  @Test
  @DisplayName("the vulnerable test route is not opened by logging in")
  void loginDoesNotOpenTestRoute(Browser browser) {
    var page =
        openLoggedOut(browser, "start.mvc#test/%3Cscript%3Ewindow.afterLogin%3D1%3C%2Fscript%3E");
    new WebGoatLoginPage(page)
        .login(Authentication.getTweety().name(), Authentication.getTweety().password());

    assertThat(new ShellPage(page).getLessonTitle()).hasText("WebGoat");
    assertThat(page.evaluate("() => window.afterLogin === undefined")).isEqualTo(true);
  }

  private Page openLoggedOut(Browser browser, String path) {
    Authentication.tweety(browser).context().close(); // makes sure the user exists
    var page = browser.newContext(new Browser.NewContextOptions().setLocale("en-US")).newPage();
    Navigation.navigate(page, webGoatUrl(path));
    return page;
  }
}
