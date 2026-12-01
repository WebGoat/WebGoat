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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

    @ParameterizedTest(name = "{0} has {1} pages")
    @CsvSource({"IDOR, 6", "AuthBypass, 2", "VulnerableComponents, 13", "JWT, 19"})
    @DisplayName("all pages of a lesson can be opened")
    void allPagesAreAvailable(String lesson, int pages, Browser browser) {
      var shell = new ShellPage(Authentication.sylvester(browser));
      shell.open(new LessonName(lesson));

      assertThat(shell.pageLinks()).hasCount(pages);
      shell.pageLink(pages).click();
      assertThat(shell.currentPageLink()).hasText(String.valueOf(pages));
      assertThat(shell.getVisibleLessonPage()).hasCount(1);
    }

    @Test
    @DisplayName("an address without a known route keeps the lesson page open")
    void unknownHashKeepsPageOpen(Browser browser) {
      var shell = new ShellPage(Authentication.sylvester(browser));
      shell.openHash("lesson/HttpBasics.lesson/3");
      var answer = shell.getVisibleLessonPage().locator("input[name='magic_answer']");
      answer.fill("42");

      for (var hash : new String[] {"", "unknown"}) {
        // Wait until the shell has handled the new address before checking the page.
        shell
            .getPage()
            .evaluate(
                "hash => new Promise(done => {"
                    + " addEventListener('hashchange', () => setTimeout(done), { once: true });"
                    + " location.hash = hash; })",
                hash);

        assertThat(shell.getLessonTitle()).hasText("HTTP Basics");
        assertThat(shell.currentPageLink()).hasText("4");
        assertThat(answer).isVisible();
        assertThat(answer).hasValue("42");
      }

      shell.previousPageArrow().click();
      assertThat(shell.currentPageLink()).hasText("3");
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

      // The bar is green while the solved page is still open.
      assertThat(shell.currentPageLink()).hasText("2");
      var barColor =
          shell
              .getPage()
              .locator(".wg-page[aria-current='page']")
              .evaluate("bar => getComputedStyle(bar, '::before').backgroundColor");
      assertThat(barColor).isEqualTo("rgb(74, 222, 128)");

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

  @Test
  @DisplayName("browsers check static files for a newer version and do not reuse old shell scripts")
  void staticFilesAreRevalidated(Browser browser) {
    var page = Authentication.sylvester(browser);
    for (var path : new String[] {"js/main.js", "js/goatApp/app.js", "css/coderay.css"}) {
      var response = page.request().get(webGoatUrl(path));
      assertThat(response.ok()).isTrue();
      assertThat(response.headers().get("cache-control")).isEqualTo("no-cache");
    }

    page.navigate(webGoatUrl("start.mvc"));
    assertThat(page.locator("script[src*='js/main.js?v=']")).hasCount(1);
    assertThat(page.locator("script[src*='js/libs/jquery-ui-1.10.4.js?v=']")).hasCount(1);

    // Lesson scripts that changed for jQuery 4
    assertThat(page.request().get(webGoatUrl("JWT.lesson")).text()).contains("jwt-buy.js?v=", "jwt-refresh.js?v=");
    assertThat(page.request().get(webGoatUrl("ClientSideFiltering.lesson")).text())
        .contains("clientSideFilteringFree.js?v=");
  }

  @Test
  @DisplayName("the JWT lesson logs in and stores its tokens when it opens")
  void jwtLessonStoresTokens(Browser browser) {
    var shell = new ShellPage(Authentication.sylvester(browser));
    shell.open(new LessonName("JWT"));

    shell.getPage().waitForFunction("() => localStorage.getItem('access_token') !== null");
    assertThat(shell.getPage().evaluate("() => localStorage.getItem('refresh_token')")).isNotNull();
  }

  @Test
  @DisplayName("a large lesson image stays readable on a wide screen")
  void largeImageIsLimited(Browser browser) {
    var shell = new ShellPage(Authentication.sylvester(browser));
    shell.getPage().setViewportSize(2400, 1200);
    shell.openHash("lesson/JWT.lesson/1");

    var image = shell.getPage().locator("img[src$='jwt_token.png']");
    assertThat(image).isVisible();
    shell.getPage().waitForCondition(() -> image.boundingBox().width > 100);
    assertThat(image.boundingBox().width).isLessThanOrEqualTo(800);
  }

  @Test
  @DisplayName("the menu groups the categories, marks the open one and previews a lesson on hover")
  void menuGroupsAndHover(Browser browser) {
    var shell = new ShellPage(Authentication.sylvester(browser));
    shell.open(new LessonName("JWT"));

    var menu = shell.getMenu();
    assertThat(menu.locator(".wg-nav-heading"))
        .hasText(new String[] {"OWASP Top 10", "More practice"});
    assertThat(menu.locator(".wg-nav-group").first()).containsText("Introduction");

    var category = shell.menuCategory("(A7) Identity & Auth Failure");
    assertThat(category).hasAttribute("aria-expanded", "true");
    assertThat(category.locator(".wg-nav-code")).hasText("A7");
    assertThat(category.locator(".wg-nav-code")).hasCSS("color", "rgb(255, 155, 140)");

    var accent = "rgb(194, 38, 27)";
    assertThat(shell.menuLesson("JWT tokens")).hasCSS("background-color", accent);
    var other = shell.menuLesson("Password reset");
    assertThat(other).not().hasCSS("background-color", accent);
    other.hover();
    assertThat(other).hasCSS("background-color", accent);

    // Re-rendering the menu keeps the keyboard focus on the category.
    category.press("Enter");
    assertThat(category).hasAttribute("aria-expanded", "false");
    assertThat(category).isFocused();
  }
}
