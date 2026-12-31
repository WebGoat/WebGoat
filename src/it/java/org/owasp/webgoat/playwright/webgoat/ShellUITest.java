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
import com.microsoft.playwright.Route;
import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.FilePayload;
import com.microsoft.playwright.options.RequestOptions;
import com.microsoft.playwright.options.SelectOption;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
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

  private static void json(Route route, String body) {
    route.fulfill(new Route.FulfillOptions().setContentType("application/json").setBody(body));
  }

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
    @CsvSource({"IDOR, 6", "AuthBypass, 2", "VulnerableComponents, 13", "JWT, 20"})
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
  @DisplayName("Lesson tags")
  class Tags {

    @Test
    @DisplayName("a lesson shows its level, then its topics, under the title")
    void lessonShowsLevelAndTopics(Browser browser) {
      var shell = new ShellPage(Authentication.sylvester(browser));
      shell.open(new LessonName("PromptInjection"));

      assertThat(shell.lessonTags()).hasText(new String[] {"Intermediate", "AI", "Injection"});
    }

    @Test
    @DisplayName("a challenge shows only its level, so the badges do not give the solution away")
    void challengeShowsOnlyItsLevel(Browser browser) {
      var shell = new ShellPage(Authentication.sylvester(browser));
      shell.open(new LessonName("Challenge5"));

      assertThat(shell.lessonTags()).hasText(new String[] {"Advanced"});
    }

    @Test
    @DisplayName("the overviews have no badges")
    void overviewsHaveNoTags(Browser browser) {
      var shell = new ShellPage(Authentication.sylvester(browser));
      shell.open(HTTP_BASICS);
      assertThat(shell.lessonTags()).hasText(new String[] {"Beginner", "Basics"});

      shell.openHash("reportCard");

      assertThat(shell.lessonTags()).hasCount(0);
    }
  }

  @Nested
  @DisplayName("Paths")
  class Paths {

    @Test
    @DisplayName("a new user sees every lesson, grouped by category")
    void everyLessonByDefault(Browser browser) {
      var shell = new ShellPage(Authentication.newUser(browser));
      shell.open(HTTP_BASICS);

      assertThat(shell.pathSwitcher()).containsText("Every lesson");
      assertThat(shell.menuCategory("General")).isVisible();
    }

    @Test
    @DisplayName("choosing a path shows only its lessons, in order, and stays after a reload")
    void choosePath(Browser browser) {
      var shell = new ShellPage(Authentication.newUser(browser));
      shell.open(HTTP_BASICS);

      shell.choosePath("New to web security");

      assertThat(shell.pathSwitcher()).containsText("New to web security");
      assertThat(shell.pathLessons().first()).hasText("WebGoat");
      assertThat(shell.pathLessons()).hasCount(9);
      assertThat(shell.menuCategory("General")).hasCount(0);
      assertThat(shell.getPage().locator("#path-HttpBasics")).hasAttribute("aria-current", "page");

      shell.getPage().reload();

      assertThat(shell.pathSwitcher()).containsText("New to web security");
      assertThat(shell.pathLessons()).hasCount(9);
    }

    @Test
    @DisplayName("a lesson of the path opens from the menu, and 'Every lesson' in the switcher brings the categories back")
    void openLessonAndGoBack(Browser browser) {
      var shell = new ShellPage(Authentication.newUser(browser));
      shell.open(HTTP_BASICS);
      shell.choosePath("Show me the AI attacks");

      shell.getPage().locator("#path-PromptInjection").click();

      assertThat(shell.getPage()).hasURL(Pattern.compile("#lesson/PromptInjection\\.lesson$"));
      shell.choosePath("Every lesson");
      assertThat(shell.pathSwitcher()).containsText("Every lesson");
      assertThat(shell.menuCategory("General")).isVisible();
    }
  }

  @Nested
  @DisplayName("Path picker")
  class PathPicker {

    private ShellPage startPage(Browser browser) {
      var page = Authentication.newUser(browser);
      org.owasp.webgoat.playwright.webgoat.helpers.Navigation.navigate(
          page, webGoatUrl("start.mvc"));
      return new ShellPage(page);
    }

    @Test
    @DisplayName("a new user lands on the path picker, without the menu")
    void newUserSeesPicker(Browser browser) {
      var shell = startPage(browser);

      assertThat(shell.getPage()).hasURL(Pattern.compile("#choosePath$"));
      assertThat(shell.getPage().locator("#choose-path-title"))
          .hasText("Where do you want to start?");
      assertThat(shell.getPage().locator("#sidebar")).isHidden();
      assertThat(shell.getPage().locator("#pick-first-steps"))
          .hasAttribute("aria-pressed", "true");
      assertThat(shell.getPage().locator(".wg-pick")).hasCount(4);
      assertThat(shell.getPage().locator("#pick-everything .wg-tag"))
          .hasText(Pattern.compile("^\\d+ lessons$"));
    }

    @Test
    @DisplayName("starting a path opens its first lesson, and the next visit skips the picker")
    void startPath(Browser browser) {
      var shell = startPage(browser);

      shell.getPage().locator("#pick-developer").click();
      assertThat(shell.getPage().locator("#choose-path-picked")).hasText("I build web apps");
      assertThat(shell.getPage().locator(".wg-choose-lessons li").first())
          .containsText("SQL Injection (intro)");
      shell.getPage().locator("#choose-path-start").click();

      assertThat(shell.getPage()).hasURL(Pattern.compile("#lesson/SqlInjection\\.lesson$"));
      assertThat(shell.getPage().locator("#sidebar")).isVisible();
      assertThat(shell.pathSwitcher()).containsText("I build web apps");

      org.owasp.webgoat.playwright.webgoat.helpers.Navigation.navigate(
          shell.getPage(), webGoatUrl("start.mvc"));
      assertThat(shell.getPage())
          .hasURL(Pattern.compile("#lesson/WebGoatIntroduction\\.lesson$"));
    }

    @Test
    @DisplayName("skipping shows every lesson")
    void skip(Browser browser) {
      var shell = startPage(browser);

      shell.getPage().locator("#choose-path-skip").click();

      assertThat(shell.getLessonTitle()).hasText("WebGoat");
      assertThat(shell.pathSwitcher()).containsText("Every lesson");
      assertThat(shell.menuCategory("General")).isVisible();
    }

    private void importPathFile(ShellPage shell, String yaml) {
      shell
          .getPage()
          .locator("#choose-path-file")
          .setInputFiles(
              new FilePayload(
                  "workshop.yaml", "application/yaml", yaml.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    @DisplayName("a path file from a teacher becomes a card, and starting it follows that path")
    void importPathFile(Browser browser) {
      var shell = startPage(browser);

      importPathFile(
          shell,
          """
          title: Team workshop
          description: The lessons we go through together.
          lessons:
            - SqlInjection
            - LessonFromTheFuture
            - PromptInjection
          """);

      assertThat(shell.getPage().locator("#choose-path-import-message"))
          .containsText("Imported: Team workshop.");
      assertThat(shell.getPage().locator("#choose-path-import-message"))
          .containsText("LessonFromTheFuture");
      assertThat(shell.getPage().locator(".wg-pick.selected")).containsText("Team workshop");
      assertThat(shell.getPage().locator("#choose-path-picked")).hasText("Team workshop");

      shell.getPage().locator("#choose-path-start").click();

      assertThat(shell.getPage()).hasURL(Pattern.compile("#lesson/SqlInjection\\.lesson$"));
      assertThat(shell.pathSwitcher()).containsText("Team workshop");
      assertThat(shell.pathLessons()).hasText(new String[] {"SQL Injection (intro)", "Indirect Prompt Injection (MCP)"});
    }

    @Test
    @DisplayName("a file that is not a path file is refused with the reason")
    void importInvalidFile(Browser browser) {
      var shell = startPage(browser);

      importPathFile(shell, "lessons: [SqlInjection]");

      assertThat(shell.getPage().locator("#choose-path-import-message"))
          .hasText("The file has no title.");
      assertThat(shell.getPage().locator(".wg-pick")).hasCount(4);
    }

    @Test
    @DisplayName("'Help me choose' in the path switcher opens the picker on the current path")
    void reopenFromMenu(Browser browser) {
      var shell = new ShellPage(Authentication.newUser(browser));
      shell.open(HTTP_BASICS);
      shell.choosePath("Show me the AI attacks");

      shell.pathSwitcher().click();
      shell.getPage().locator("#path-option-guide").click();

      assertThat(shell.getPage().locator("#pick-ai")).hasAttribute("aria-pressed", "true");
    }
  }

  @Nested
  @DisplayName("Narrow menu")
  class NarrowMenu {

    private static final String LESSON = "Missing Function Level Access Control";

    private ShellPage openLesson(Browser browser) {
      var shell = new ShellPage(Authentication.tweety(browser));
      shell.openHash("lesson/MissingFunctionAC.lesson");
      assertThat(shell.getLessonTitle()).hasText(LESSON);
      return shell;
    }

    private static int width(Locator element) {
      return ((Number) element.evaluate("e => Math.round(e.getBoundingClientRect().width)")).intValue();
    }

    @Test
    @DisplayName("the menu button narrows the menu to a rail, shows where you are and remembers it")
    void collapseAndExpand(Browser browser) {
      var shell = openLesson(browser);
      var page = shell.getPage();
      var toggle = page.locator("#menu-toggle");
      var location = page.locator("#lesson-location");
      assertThat(toggle).hasAttribute("aria-expanded", "true");
      assertThat(location).isHidden();
      int lessonWidth = width(page.locator(".wg-main"));

      toggle.click();

      assertThat(toggle).hasAttribute("aria-expanded", "false");
      assertThat(width(page.locator("#sidebar"))).isEqualTo(72);
      assertThat(width(page.locator(".wg-main"))).isEqualTo(lessonWidth + 208);
      assertThat(shell.menuCategory("(A1) Broken Access Control").locator(".wg-nav-short")).hasText("A1");
      assertThat(shell.menuLesson(LESSON)).isHidden();
      assertThat(location)
          .hasText(Pattern.compile("^A1\\s*Broken Access Control.*0 of \\d+ lessons solved.*page 1 of 4$"));
      assertThat(page.locator("#lesson-breadcrumb")).isHidden();

      page.reload();
      assertThat(shell.getLessonTitle()).hasText(LESSON);
      assertThat(toggle).hasAttribute("aria-expanded", "false");
      assertThat(location).isVisible();

      toggle.click();
      assertThat(toggle).hasAttribute("aria-expanded", "true");
      assertThat(width(page.locator("#sidebar"))).isEqualTo(280);
      assertThat(location).isHidden();
      assertThat(shell.menuLesson(LESSON)).isVisible();
    }

    @Test
    @DisplayName("hovering or focusing a category in the rail shows its lessons, which can be opened")
    void flyout(Browser browser) {
      var shell = openLesson(browser);
      var page = shell.getPage();
      page.locator("#menu-toggle").click();

      shell.menuCategory("(A4) Cryptographic Failures").hover();
      assertThat(shell.menuLesson("Cryptographic Basics")).isVisible();
      shell.menuLesson("Cryptographic Basics").click();
      assertThat(shell.getLessonTitle()).hasText("Cryptographic Basics");
      assertThat(page.locator("#lesson-location")).containsText("Cryptographic Failures");

      // The lessons cover the page below them, such as the page bar next to General.
      shell.menuCategory("General").hover();
      var general = shell.getMenu().locator(".wg-nav-item:has([aria-label^='General']) .wg-nav-lessons");
      assertThat(general).isVisible();
      assertThat(
              general.evaluate(
                  """
                  list => {
                    const r = list.getBoundingClientRect();
                    const covered = [];
                    for (let x = r.left + 4; x < r.right - 4; x += 8) {
                      for (let y = r.top + 4; y < r.bottom - 4; y += 8) {
                        const hit = document.elementFromPoint(x, y);
                        if (!list.contains(hit)) covered.push(hit?.outerHTML.slice(0, 60));
                      }
                    }
                    return covered;
                  }
                  """))
          .asList()
          .isEmpty();

      // A category at the bottom opens its lessons above, inside the window.
      page.setViewportSize(1280, 620);
      var last = shell.getMenu().locator(".wg-nav-category").last();
      last.scrollIntoViewIfNeeded();
      last.hover();
      var lessons = shell.getMenu().locator(".wg-nav-item").last().locator(".wg-nav-lessons");
      assertThat(lessons).isVisible();
      var bottom = ((Number) lessons.evaluate("e => e.getBoundingClientRect().bottom")).doubleValue();
      assertThat(bottom).isLessThanOrEqualTo(620);
      assertThat(lessons.getByRole(AriaRole.LINK).last()).isInViewport();

      page.mouse().move(900, 500);
      assertThat(shell.menuLesson("SQL Injection (intro)")).isHidden();
      shell.menuCategory("(A5) Injection").focus();
      assertThat(shell.menuLesson("SQL Injection (intro)")).isVisible();
    }

    @Test
    @DisplayName("the [ key switches the menu, but not while typing")
    void keyboardShortcut(Browser browser) {
      var shell = openLesson(browser);
      var page = shell.getPage();
      var toggle = page.locator("#menu-toggle");

      page.keyboard().press("[");
      assertThat(toggle).hasAttribute("aria-expanded", "false");

      var search = page.locator("#search");
      search.press("[");
      assertThat(search).hasValue("[");
      assertThat(toggle).hasAttribute("aria-expanded", "false");

      search.fill("");
      shell.getLessonTitle().click();
      page.keyboard().press("[");
      assertThat(toggle).hasAttribute("aria-expanded", "true");
    }

    @Test
    @DisplayName("on a small screen the menu button still opens the full menu as a drawer")
    void smallScreen(Browser browser) {
      var shell = openLesson(browser);
      var page = shell.getPage();
      var toggle = page.locator("#menu-toggle");
      toggle.click();
      assertThat(toggle).hasAttribute("aria-expanded", "false");

      page.setViewportSize(390, 800);
      assertThat(page.locator("#lesson-location")).isHidden();
      assertThat(toggle).hasAttribute("aria-expanded", "false");

      toggle.click();
      assertThat(toggle).hasAttribute("aria-expanded", "true");
      assertThat(shell.menuLesson(LESSON)).isVisible();
      assertThat(width(page.locator("#sidebar"))).isEqualTo(280);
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

      shell.openCategory("(A7) Authentication Failures");
      assertThat(shell.menuEntry("Insecure Login").locator(".lesson-complete")).isVisible();
    }

    @Test
    @DisplayName("the feedback lights up after every answer, also when the text is the same")
    void repeatedFeedback(Browser browser) {
      var shell = new ShellPage(Authentication.tweety(browser));
      shell.open(new LessonName("TimingAttacks"));
      shell.navigateTo(8);
      var page = shell.getVisibleLessonPage();
      var feedback = page.locator(".attack-feedback");
      page.locator("input[value='early-exit']").check();

      // Two wrong answers with the same feedback, then the correct one.
      for (var repair : new String[] {"string-equals", "string-equals", "message-digest"}) {
        var solved = repair.equals("message-digest");
        page.locator("input[value='%s']".formatted(repair)).check();
        page.getByRole(
                AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Review the repair"))
            .click();
        shell
            .getPage()
            .waitForFunction(
                "([el, color]) => el.getAnimations().some(a =>"
                    + " a.effect.getKeyframes()[0].backgroundColor.includes(color))",
                Arrays.asList(
                    feedback.elementHandle(), solved ? "--wg-ok" : "--wg-accent-text"));
        assertThat(feedback)
            .containsText(solved ? "Correct." : "merely makes measurement harder");
        shell
            .getPage()
            .waitForFunction("el => el.getAnimations().length === 0", feedback.elementHandle());
      }
    }

    @ParameterizedTest
    @ValueSource(
        strings = {
          "CIA",
          "CrossSiteScripting",
          "HiddenInstructions",
          "HttpBasics",
          "JWT",
          "McpConfigTrust",
          "OpenRedirect",
          "PromptInjection",
          "SqlInjectionAdvanced",
          "WebAuthn"
        })
    @DisplayName("all quizzes look the same, drawn by the shell without a stylesheet or script of their own")
    void quizzes(String lesson, Browser browser) {
      var shell = new ShellPage(Authentication.tweety(browser));
      shell.open(new LessonName(lesson));

      var page = shell.getPage();
      assertThat(page.locator("link[href*='/css/quiz.css'], script[src*='/js/quiz.js']"))
          .hasCount(0);
      assertThat(page.locator(".attack-container.quiz .attack-feedback")).hasCount(1);
      var question = page.locator(".quiz_question.lesson-question").first();
      assertThat(question.locator("legend")).hasText(Pattern.compile("^1\\."));
      assertThat(question.locator(".form-check > .form-check-input + .form-check-label"))
          .not()
          .hasCount(0);
      assertThat(question).hasCSS("border-top-width", "1px");
      assertThat(question).not().hasCSS("border-top-color", "rgb(255, 255, 255)");
    }

    @Test
    @DisplayName("a click on a page link still works when the progress changes during the click")
    void progressChangesDuringClick(Browser browser) {
      var shell = new ShellPage(Authentication.tweety(browser));
      shell.resetLesson(HTTP_BASICS);
      shell.open(HTTP_BASICS);
      shell.navigateTo(2);
      var page = shell.getPage();
      assertThat(page).hasURL(Pattern.compile("HttpBasics\\.lesson/1$"));
      assertThat(page.locator(".attack-link.solved-true")).hasCount(0);

      shell.pageLink(3).hover();
      page.mouse().down();
      var answer = RequestOptions.create().setForm(FormData.create().set("person", "goat"));
      assertThat(page.request().post(webGoatUrl("HttpBasics/attack1"), answer)).isOK();
      // The server tells the page that the progress changed.
      assertThat(page.locator(".attack-link.solved-true")).hasCount(1);
      page.mouse().up();

      assertThat(page).hasURL(Pattern.compile("HttpBasics\\.lesson/2$"));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"/WebGoat/csrf/feedback", "/WebGoat/csrf/feedback/message"})
    @DisplayName("a page follows its assignment, whichever of the assignment's paths the server tracks")
    void pathOfTrackedAssignment(String path, Browser browser) {
      // An assignment with several mappings is tracked under one of them. Java does not define
      // which one, and on some computers CSRF page 7 is tracked under its example form.
      var shell = new ShellPage(Authentication.tweety(browser));
      var page = shell.getPage();
      var progress = "[{\"assignment\":{\"name\":\"CSRFFeedback\",\"path\":\"%s\"},\"solved\":true}]";
      var hints = "[{\"hint\":\"Look at the content type\",\"assignmentPath\":\"%s\"}]";
      page.route("**/service/lessonoverview.mvc/CSRF", route -> json(route, progress.formatted(path)));
      page.route("**/service/hint.mvc", route -> json(route, hints.formatted(path)));

      shell.openHash("lesson/CSRF.lesson/6");
      assertThat(shell.currentPageLink()).hasText("7");
      assertThat(page.locator(".attack-link.solved-true")).hasText("7");

      shell.showHintsButton().click();
      assertThat(shell.getHintContent()).hasText("Look at the content type");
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

  @Test
  @DisplayName("hints show the addresses of this WebGoat and WebWolf and the user's name")
  void hintsWithAddresses(Browser browser) {
    var shell = new ShellPage(Authentication.sylvester(browser));
    shell.openHash("lesson/XXE.lesson/10");
    shell.showHintsButton().click();
    for (int hint = 1; hint < 4; hint++) {
      shell.nextHint().click();
    }

    assertThat(shell.getHintContent())
        .containsText(Pattern.compile("https?://[^/\\s]+:\\d+/WebGoat/xxe/sampledtd"));
    shell.nextHint().click();
    assertThat(shell.getHintContent())
        .containsText(
            Pattern.compile(
                "https?://[^/\\s]+:\\d+/WebWolf/files/%s/test\\.dtd"
                    .formatted(Authentication.getSylvester().name())));
    assertThat(shell.getHintContent()).not().containsText("[[");
  }

  @Nested
  @DisplayName("Live updates")
  class LiveUpdates {

    // What the old shell asked for every few seconds.
    private static final Pattern POLLED =
        Pattern.compile(".*/(service/lessonmenu\\.mvc|service/lessonoverview\\.mvc/.*|mail/count)$");

    private static final RequestOptions ANSWER =
        RequestOptions.create().setForm(FormData.create().set("person", "goat"));

    @Test
    @DisplayName("the page does not ask for changes, and the server tells it about an answer from elsewhere")
    void answerFromElsewhere(Browser browser) {
      var shell = new ShellPage(Authentication.tweety(browser));
      shell.resetLesson(HTTP_BASICS);
      shell.open(HTTP_BASICS);
      var page = shell.getPage();
      List<String> requests = new CopyOnWriteArrayList<>();
      page.onRequest(
          request -> {
            if (POLLED.matcher(request.url()).matches()) requests.add(request.url());
          });
      waitUntilQuiet(page, requests);
      requests.clear();
      page.reload();
      // The mail count is loaded when the page starts, and again when the event stream is ready.
      page.waitForCondition(
          () -> requests.stream().filter(url -> url.endsWith("/mail/count")).count() >= 2);
      waitUntilQuiet(page, requests);
      assertThat(page.locator(".attack-link.solved-true")).hasCount(0);

      // Longer than the 5 seconds the old shell waited between two questions.
      var asked = requests.size();
      page.waitForTimeout(6_000);
      assertThat(requests).hasSize(asked);

      // Answered outside the page, as with curl or ZAP.
      assertThat(page.request().post(webGoatUrl("HttpBasics/attack1"), ANSWER)).isOK();
      assertThat(page.locator(".attack-link.solved-true")).hasText("2");
    }

    @Test
    @DisplayName("an old answer that arrives late does not undo a newer one")
    void lateAnswer(Browser browser) {
      var shell = new ShellPage(Authentication.tweety(browser));
      shell.resetLesson(HTTP_BASICS);
      var page = shell.getPage();
      List<String> requests = new CopyOnWriteArrayList<>();
      page.onRequest(
          request -> {
            if (POLLED.matcher(request.url()).matches()) requests.add(request.url());
          });
      shell.open(HTTP_BASICS);
      waitUntilQuiet(page, requests);

      // Hold the first question about the progress; its answer is from before the assignment was solved.
      var overview = Pattern.compile(".*/service/lessonoverview\\.mvc/.*");
      var notSolved =
          page.request().get(webGoatUrl("service/lessonoverview.mvc/HttpBasics")).text();
      List<Route> held = new CopyOnWriteArrayList<>();
      page.route(
          overview,
          route -> {
            if (held.isEmpty()) held.add(route);
            else route.resume();
          });
      var wrong = RequestOptions.create().setForm(FormData.create().set("person", ""));
      assertThat(page.request().post(webGoatUrl("HttpBasics/attack1"), wrong)).isOK();
      page.waitForCondition(() -> held.size() == 1);

      assertThat(page.request().post(webGoatUrl("HttpBasics/attack1"), ANSWER)).isOK();
      assertThat(page.locator(".attack-link.solved-true")).hasText("2");

      page.waitForResponse(overview, () -> json(held.getFirst(), notSolved));
      // Give the page time to use the answer.
      page.waitForTimeout(500);
      assertThat(page.locator(".attack-link.solved-true")).hasText("2");
    }

    /** Waits until the page has asked nothing for a while, at most about 15 seconds. */
    private static void waitUntilQuiet(Page page, List<String> requests) {
      for (int i = 0; i < 10; i++) {
        var asked = requests.size();
        page.waitForTimeout(1_500);
        if (requests.size() == asked) return;
      }
    }

    @Test
    @DisplayName("a tab in the background closes its stream and catches up when it is shown again")
    void backgroundTab(Browser browser) {
      var shell = new ShellPage(Authentication.tweety(browser));
      shell.resetLesson(HTTP_BASICS);
      shell.open(HTTP_BASICS);
      var page = shell.getPage();
      List<String> streams = new CopyOnWriteArrayList<>();
      List<String> requests = new CopyOnWriteArrayList<>();
      page.onRequest(
          request -> {
            if (request.url().endsWith("/service/events")) streams.add(request.url());
            if (POLLED.matcher(request.url()).matches()) requests.add(request.url());
          });
      waitUntilQuiet(page, requests);
      streams.clear();
      page.reload();
      page.waitForCondition(() -> streams.size() == 1);
      // The lesson has loaded and the stream is ready.
      waitUntilQuiet(page, requests);
      assertThat(page.locator(".attack-link.solved-true")).hasCount(0);

      setHidden(page, true);
      assertThat(page.request().post(webGoatUrl("HttpBasics/attack1"), ANSWER)).isOK();
      // The page no longer listens, so it does not hear about the answer.
      page.waitForTimeout(2_000);
      assertThat(page.locator(".attack-link.solved-true")).hasCount(0);

      setHidden(page, false);
      page.waitForCondition(() -> streams.size() == 2);
      assertThat(page.locator(".attack-link.solved-true")).hasText("2");
    }

    private static void setHidden(Page page, boolean hidden) {
      page.evaluate(
          """
          hidden => {
            Object.defineProperty(document, 'hidden', { configurable: true, get: () => hidden });
            document.dispatchEvent(new Event('visibilitychange'));
          }""",
          hidden);
    }

    @Test
    @DisplayName("new mail and reading it update the mailbox button")
    void mail(Browser browser) {
      var shell = new ShellPage(Authentication.tweety(browser));
      shell.open(HTTP_BASICS);
      var page = shell.getPage();
      var badge = page.locator("#mailbox-count");

      // Opening the mailbox marks all mail as read.
      assertThat(page.request().get(webGoatUrl("mail"))).isOK();
      assertThat(badge).isHidden();

      var mail =
          RequestOptions.create()
              .setData(
                  Map.of(
                      "recipient", Authentication.getTweety().name(),
                      "sender", "webgoat@webgoat.org",
                      "title", "Live updates",
                      "contents", "Hello"));
      assertThat(page.request().post(webGoatUrl("mail"), mail)).isOK();
      assertThat(badge).hasText("1");

      assertThat(page.request().get(webGoatUrl("mail"))).isOK();
      assertThat(badge).isHidden();
    }

    @Test
    @DisplayName("without server-sent events, for example behind a proxy, the page asks every few seconds")
    void fallBackToPolling(Browser browser) {
      var shell = new ShellPage(Authentication.tweety(browser));
      shell.resetLesson(HTTP_BASICS);
      var page = shell.getPage();
      page.route(
          "**/service/events", route -> route.fulfill(new Route.FulfillOptions().setStatus(404)));
      shell.open(HTTP_BASICS);
      page.reload();
      assertThat(page.locator(".attack-link.solved-true")).hasCount(0);

      assertThat(page.request().post(webGoatUrl("HttpBasics/attack1"), ANSWER)).isOK();

      assertThat(page.locator(".attack-link.solved-true"))
          .hasText("2", new LocatorAssertions.HasTextOptions().setTimeout(15_000));
    }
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

    @ParameterizedTest(name = "{0} of 46 lessons and {1} of 130 assignments")
    @CsvSource({"0, 0, 0, 0", "0, 6, 1, 0", "23, 65, 2, 0", "46, 130, 2, 2"})
    @DisplayName("the totals of solved lessons and assignments turn green")
    void solvedTotals(int lessons, int assignments, int green, int complete, Browser browser)
        throws Exception {
      var shell = new ShellPage(Authentication.sylvester(browser));
      var report =
          """
          {"totalNumberOfLessons":46,"numberOfLessonsSolved":%d,
          "totalNumberOfAssignments":130,"numberOfAssignmentsSolved":%d,"lessonStatistics":[]}
          """
              .formatted(lessons, assignments);
      try (var response =
          shell
              .getPage()
              .route(
                  "**/service/reportcard.mvc",
                  route ->
                      route.fulfill(
                          new Route.FulfillOptions()
                              .setContentType("application/json")
                              .setBody(report)))) {
        shell.openHash("reportCard");
        var totals = shell.getPage().locator(".wg-stat");
        assertThat(totals).hasCount(4);
        assertThat(totals.locator(".wg-stat-value"))
            .hasText(
                new String[] {"46", String.valueOf(lessons), "130", String.valueOf(assignments)});
        assertThat(shell.getPage().locator(".wg-stat-solved")).hasCount(green);
        assertThat(shell.getPage().locator(".wg-stat-complete")).hasCount(complete);
        assertThat(totals.nth(0)).not().hasClass(Pattern.compile("wg-stat-solved"));
        assertThat(totals.nth(2)).not().hasClass(Pattern.compile("wg-stat-solved"));
      }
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

    @Test
    @DisplayName("an admin downloads a path file that a student then imports")
    void adminExportsPathFile(Browser browser) throws Exception {
      var page = browser.newContext(new Browser.NewContextOptions().setLocale("en-US")).newPage();
      var loginPage = new WebGoatLoginPage(page);
      loginPage.open();
      loginPage.login("webgoat-admin", "webgoat");
      var shell = new ShellPage(page);
      shell.openHash("adminPanel");

      page.locator("#admin-tab-paths").click();
      page.locator("#admin-path-start").selectOption(new SelectOption().setLabel("I build web apps"));
      assertThat(page.locator("#admin-path-title")).hasValue("I build web apps");
      page.locator("#admin-path-title").fill("Team workshop");
      page.getByRole(
              AriaRole.BUTTON,
              new Page.GetByRoleOptions().setName("Remove SQL Injection (intro)").setExact(true))
          .click();
      page.locator("#admin-path-search").fill("XXE");
      page.locator("#admin-path-results [data-lesson='XXE']").click();
      assertThat(page.locator("#admin-path-lessons .wg-builder-title").last()).hasText("XXE");

      var download = page.waitForDownload(() -> page.locator("#admin-path-download").click());

      assertThat(download.suggestedFilename()).isEqualTo("team-workshop.yaml");
      var yaml = Files.readString(download.path(), StandardCharsets.UTF_8);
      assertThat(yaml)
          .contains("title: Team workshop")
          .contains("lessons:\n  - SqlInjectionMitigations")
          .endsWith("  - XXE\n")
          .doesNotContain("- SqlInjection\n");
      assertThat(page.locator("#admin-path-message")).containsText("team-workshop.yaml");
    }

    @Test
    @DisplayName("a path the admin builds from scratch is what a student follows after importing it")
    void adminPathReachesStudent(Browser browser) {
      var page = browser.newContext(new Browser.NewContextOptions().setLocale("en-US")).newPage();
      var loginPage = new WebGoatLoginPage(page);
      loginPage.open();
      loginPage.login("webgoat-admin", "webgoat");
      new ShellPage(page).openHash("adminPanel");
      page.locator("#admin-tab-paths").click();

      page.locator("#admin-path-title").fill("Friday workshop");
      page.locator("#admin-path-description").fill("Tokens first, then the AI lesson.");
      // The search matches lesson titles: lesson id -> what the admin types.
      var searches =
          new String[][] {
            {"JWT", "JWT"}, {"IDOR", "Direct Object"}, {"PromptInjection", "Prompt Injection (MCP)"}
          };
      for (var search : searches) {
        page.locator("#admin-path-search").fill(search[1]);
        page.locator("#admin-path-results [data-lesson='" + search[0] + "']").click();
      }
      page.getByRole(
              AriaRole.BUTTON,
              new Page.GetByRoleOptions()
                  .setName("Move Indirect Prompt Injection (MCP) up")
                  .setExact(true))
          .click();
      var order =
          new String[] {"JWT tokens", "Indirect Prompt Injection (MCP)", "Insecure Direct Object References"};
      assertThat(page.locator("#admin-path-lessons .wg-builder-title")).hasText(order);

      var download = page.waitForDownload(() -> page.locator("#admin-path-download").click());
      assertThat(download.suggestedFilename()).isEqualTo("friday-workshop.yaml");

      var student = new ShellPage(Authentication.newUser(browser));
      org.owasp.webgoat.playwright.webgoat.helpers.Navigation.navigate(
          student.getPage(), webGoatUrl("start.mvc"));
      student.getPage().locator("#choose-path-file").setInputFiles(download.path());

      var card = student.getPage().locator(".wg-pick.selected");
      assertThat(card).containsText("Friday workshop");
      assertThat(card).containsText("Tokens first, then the AI lesson.");
      assertThat(card).containsText("3 lessons");
      student.getPage().locator("#choose-path-start").click();

      assertThat(student.getPage()).hasURL(Pattern.compile("#lesson/JWT\\.lesson$"));
      assertThat(student.pathSwitcher()).containsText("Friday workshop");
      assertThat(student.pathLessons()).hasText(order);

      // The path is stored for the student, so it is still there after a reload.
      student.getPage().reload();
      assertThat(student.pathSwitcher()).containsText("Friday workshop");
      assertThat(student.pathLessons()).hasText(order);
    }

    @Test
    @DisplayName("the admin, who has no progress yet, gets the path picker with every lesson")
    void adminLogsIn(Browser browser) {
      var page = browser.newContext(new Browser.NewContextOptions().setLocale("en-US")).newPage();
      var loginPage = new WebGoatLoginPage(page);
      loginPage.open();
      loginPage.login("webgoat-admin", "webgoat");

      // No test picks a path for the admin, so the start page is the path picker.
      assertThat(page).hasURL(Pattern.compile("#choosePath$"));
      assertThat(page.locator("#pick-first-steps")).containsText("9 lessons");
      assertThat(page.locator("#pick-developer")).containsText("12 lessons");
    }

    @Test
    @DisplayName("when the session has ended, for example after a restart, the shell goes to login")
    void endedSessionGoesToLogin(Browser browser) {
      var shell = new ShellPage(Authentication.newUser(browser));
      shell.open(HTTP_BASICS);
      assertThat(shell.getLessonTitle()).hasText("HTTP Basics");

      shell.getPage().context().clearCookies();
      // Only the hash changes, so the page stays and its next request finds the session gone.
      shell.getPage().evaluate("() => { location.hash = '#reportCard'; }");

      assertThat(shell.getPage()).hasURL(Pattern.compile("/login$"));
    }

    @Test
    @DisplayName("only an admin can make a path file")
    void exportNeedsAdmin(Browser browser) {
      var page = Authentication.tweety(browser);

      assertThat(page.request().get(webGoatUrl("service/admin/lessons")).status()).isEqualTo(403);
      var export =
          page.request()
              .post(
                  webGoatUrl("service/admin/tracks/export"),
                  RequestOptions.create()
                      .setHeader("Content-Type", "application/json")
                      .setData("{\"title\":\"x\",\"lessons\":[\"XXE\"]}"));
      assertThat(export.status()).isEqualTo(403);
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

    org.owasp.webgoat.playwright.webgoat.helpers.Navigation.navigate(page, webGoatUrl("start.mvc"));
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
        .hasText(new String[] {"OWASP Top 10:2025", "More practice"});
    assertThat(menu.locator(".wg-nav-group").first()).containsText("Introduction");

    var category = shell.menuCategory("(A7) Authentication Failures");
    assertThat(category).hasAttribute("aria-expanded", "true");
    assertThat(category.locator(".wg-nav-code")).hasText("A7");
    assertThat(category.locator(".wg-nav-code")).hasCSS("color", "rgb(255, 155, 140)");

    var accent = "rgb(194, 38, 27)";
    assertThat(shell.menuLesson("JWT tokens")).hasCSS("background-color", accent);
    var other = shell.menuLesson("Password reset");
    assertThat(other).not().hasCSS("background-color", accent);
    other.hover();
    assertThat(other).hasCSS("background-color", accent);

    // Re-rendering the menu keeps the keyboard focus on the category. Wait until the lesson has
    // loaded first: its scripts load synchronously, and Firefox drops a key press meanwhile.
    assertThat(shell.currentPageLink()).hasText("1");
    category.press("Enter");
    assertThat(category).hasAttribute("aria-expanded", "false");
    assertThat(category).isFocused();
  }

  @Test
  @DisplayName("the lessons about trusting the browser sit in their OWASP Top 10 category")
  void clientSideLessonsInTopTen(Browser browser) {
    var shell = new ShellPage(Authentication.sylvester(browser));
    shell.open(HTTP_BASICS);

    assertThat(shell.menuCategory("Client side")).hasCount(0);

    shell.openCategory("(A6) Insecure Design");
    assertThat(shell.menuCategory("(A6) Insecure Design").locator(".wg-nav-code")).hasText("A6");
    assertThat(shell.menuLesson("Bypass front-end restrictions")).isVisible();
    assertThat(shell.menuLesson("HTML tampering")).isVisible();

    shell.openCategory("(A1) Broken Access Control");
    assertThat(shell.menuLesson("Client side filtering")).isVisible();
  }

  @Test
  @DisplayName("lessons sit where the OWASP Top 10:2025 puts their weakness")
  void owaspTop10Of2025(Browser browser) {
    var shell = new ShellPage(Authentication.sylvester(browser));
    shell.open(HTTP_BASICS);

    // 2025 merges SSRF into Broken Access Control and lists CSRF, path traversal and open
    // redirect there as well.
    shell.openCategory("(A1) Broken Access Control");
    for (var lesson :
        List.of(
            "Server-Side Request Forgery",
            "Cross-Site Request Forgeries",
            "Path traversal",
            "Open Redirect Vulnerabilities")) {
      assertThat(shell.menuLesson(lesson)).isVisible();
    }

    shell.openCategory("(A3) Software Supply Chain Failures");
    assertThat(shell.menuLesson("Vulnerable Components")).isVisible();

    shell.openCategory("(A7) Authentication Failures");
    assertThat(shell.menuLesson("Hijack a session")).isVisible();
    assertThat(shell.menuLesson("Spoofing an Authentication Cookie")).isVisible();

    shell.openCategory("(A10) Mishandling of Exceptional Conditions");
    assertThat(shell.menuCategory("(A10) Mishandling of Exceptional Conditions").locator(".wg-nav-code"))
        .hasText("A10");
    assertThat(shell.menuLesson("HTTP Parameter Pollution")).isVisible();
  }
}
