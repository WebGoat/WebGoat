/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.ShellPage;
import org.owasp.webgoat.playwright.webgoat.pages.WebGoatLoginPage;

/**
 * Behaviour of the shell around the lessons. These tests guard the contract between the shell
 * and the lessons while the shell is rewritten.
 */
class ShellUITest extends PlaywrightTest {

  private static final LessonName HTTP_BASICS = new LessonName("HttpBasics");
  private static final LessonName INSECURE_LOGIN = new LessonName("InsecureLogin");

  @Nested
  @DisplayName("Navigation")
  class Navigation {

    @Test
    @DisplayName("choosing a lesson in the menu opens its first page")
    void openLessonFromMenu(Browser browser) {
      var shell = new ShellPage(Authentication.sylvester(browser));
      shell.openHash("lesson/WebGoatIntroduction.lesson");
      assertThat(shell.getLessonTitle()).hasText("WebGoat");

      shell.openCategory("General");
      shell.menuLesson("HTTP Basics").click();

      assertThat(shell.getLessonTitle()).hasText("HTTP Basics");
      assertThat(shell.getPage()).hasURL(Pattern.compile("#lesson/HttpBasics\\.lesson$"));
      assertThat(shell.currentPageLink()).hasText("1");
      assertThat(shell.getVisibleLessonPage()).hasCount(1);
    }

    @Test
    @DisplayName("the arrows and page links move through the pages of a lesson")
    void pageThroughLesson(Browser browser) {
      var shell = new ShellPage(Authentication.sylvester(browser));
      shell.open(HTTP_BASICS);
      assertThat(shell.previousPageArrow()).isHidden();

      shell.nextPageArrow().click();
      assertThat(shell.currentPageLink()).hasText("2");
      assertThat(shell.getPage()).hasURL(Pattern.compile("#lesson/HttpBasics(\\.lesson)?/1$"));

      shell.navigateTo(5);
      assertThat(shell.currentPageLink()).hasText("5");

      shell.previousPageArrow().click();
      assertThat(shell.currentPageLink()).hasText("4");
      assertThat(shell.getVisibleLessonPage()).hasCount(1);
    }

    @Test
    @DisplayName("a link to a page opens that page directly")
    void deepLinkToPage(Browser browser) {
      var shell = new ShellPage(Authentication.sylvester(browser));
      shell.openHash("lesson/HttpBasics.lesson/3");

      assertThat(shell.getLessonTitle()).hasText("HTTP Basics");
      assertThat(shell.currentPageLink()).hasText("4");
      assertThat(shell.getVisibleLessonPage()).hasCount(1);
      assertThat(shell.getVisibleLessonPage().locator("input[name='magic_answer']")).isVisible();
    }
  }

  @Nested
  @DisplayName("Assignments")
  class Assignments {

    @Test
    @DisplayName("solving an assignment shows feedback, the check mark, a green page link and a solved lesson in the menu")
    void solveAssignment(Browser browser) {
      var shell = new ShellPage(Authentication.tweety(browser));
      shell.resetLesson(INSECURE_LOGIN);
      shell.open(INSECURE_LOGIN);
      shell.navigateTo(2);

      var page = shell.getVisibleLessonPage();
      page.getByPlaceholder("username").fill("CaptainJack");
      page.getByPlaceholder("password").fill("BlackPearl");
      page.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Submit")).click();

      assertThat(page.locator(".attack-feedback")).containsText("Congratulations");
      assertThat(page.locator(".assignment-success i")).not().hasClass(Pattern.compile("\\bhidden\\b"));
      assertThat(shell.getPage().locator(".attack-link.solved-true")).hasText("2");

      shell.openCategory("(A7) Identity & Auth Failure");
      assertThat(shell.menuEntry("Insecure Login").locator(".lesson-complete")).isVisible();
    }

    @Test
    @DisplayName("resetting a lesson clears feedback, output and progress")
    void resetLesson(Browser browser) {
      var shell = new ShellPage(Authentication.tweety(browser));
      shell.open(INSECURE_LOGIN);
      shell.navigateTo(2);
      var page = shell.getVisibleLessonPage();
      page.getByPlaceholder("username").fill("CaptainJack");
      page.getByPlaceholder("password").fill("wrong");
      page.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Submit")).click();
      assertThat(page.locator(".attack-feedback")).isVisible();

      shell.resetLessonButton().click();

      assertThat(shell.visibleFeedback()).hasCount(0);
      assertThat(shell.getPage().locator(".attack-link.solved-true")).hasCount(0);
      assertThat(shell.getPage().locator(".attack-link.solved-false")).hasCount(1);
    }
  }

  @Test
  @DisplayName("hints of the current page can be shown and browsed")
  void hints(Browser browser) {
    var shell = new ShellPage(Authentication.sylvester(browser));
    shell.openHash("lesson/HttpBasics.lesson/3");

    shell.showHintsButton().click();
    assertThat(shell.getHintContent()).hasText("You can use developer tools in your browser to inspect the HTML source");
    assertThat(shell.previousHint()).not().isVisible();

    shell.nextHint().click();
    assertThat(shell.getHintContent()).hasText("Search for the form tag in the HTML source");

    shell.previousHint().click();
    assertThat(shell.getHintContent()).hasText("You can use developer tools in your browser to inspect the HTML source");
  }

  @Nested
  @DisplayName("Deliberately vulnerable shell features stay in place")
  class VulnerableFeatures {

    @Test
    @DisplayName("the test route renders its parameter as HTML (DOM-based XSS lesson)")
    void testRouteExecutesScript(Browser browser) {
      var shell = new ShellPage(Authentication.sylvester(browser));
      shell.open(HTTP_BASICS);
      assertThat(shell.getLessonTitle()).hasText("HTTP Basics");

      shell.openHash("test/%3Cscript%3Ewindow.shellTestRoute%3D42%3C%2Fscript%3E");

      shell.getPage().waitForFunction("() => window.shellTestRoute === 42");
      assertThat(shell.getPage().locator(".lesson-content")).containsText("test:");
    }

    @Test
    @DisplayName("lessons find phoneHome and the outdated jQuery on webgoat.customjs")
    void customJsGlobals(Browser browser) {
      var shell = new ShellPage(Authentication.sylvester(browser));
      shell.open(HTTP_BASICS);
      assertThat(shell.getLessonTitle()).hasText("HTTP Basics");

      Page page = shell.getPage();
      assertThat(page.evaluate("() => typeof webgoat.customjs.phoneHome")).isEqualTo("function");
      assertThat(page.evaluate("() => webgoat.customjs.jqueryVuln.fn.jquery")).isEqualTo("2.1.4");
      assertThat(page.evaluate("() => typeof webgoat.customjs.jqueryVuln.ui.dialog")).isEqualTo("function");
      assertThat(page.evaluate("() => webgoat.customjs.jquery === window.$")).isEqualTo(true);
    }
  }

  @Nested
  @DisplayName("Overviews")
  class Overviews {

    @Test
    @DisplayName("the report card lists the lessons")
    void reportCard(Browser browser) {
      var shell = new ShellPage(Authentication.sylvester(browser));
      shell.openHash("reportCard");

      assertThat(shell.getLessonTitle()).hasText("Report card");
      var report = shell.getPage().locator("#report-card-page");
      assertThat(report).containsText("Total number of lessons");
      assertThat(report.getByRole(AriaRole.CELL, new Locator.GetByRoleOptions().setName("HTTP Basics").setExact(true))).isVisible();
    }

    @Test
    @DisplayName("the administration panel lists the users")
    void adminPanel(Browser browser) {
      var page = browser.newContext(new Browser.NewContextOptions().setLocale("en-US")).newPage();
      var loginPage = new WebGoatLoginPage(page);
      loginPage.open();
      loginPage.login("webgoat-admin", "webgoat");
      assertThat(loginPage.getSignInButton()).not().isVisible();

      var shell = new ShellPage(page);
      shell.openHash("adminPanel");

      assertThat(shell.getLessonTitle()).hasText("Administration");
      var users = page.locator("#admin-user-table");
      assertThat(users).containsText("webgoat-admin");
      users.getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("webgoat-admin")).click();
      assertThat(page.locator("#admin-detail-table")).containsText("HTTP Basics");
    }
  }
}
