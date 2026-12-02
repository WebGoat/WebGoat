/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.demo.Demo;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.MissingFunctionACLessonPage;

class MissingFunctionACLessonUITest extends PlaywrightTest {

  private static final LessonName LESSON = new LessonName("MissingFunctionAC");
  private static final Map<String, List<String>> MENUS =
      Map.of(
          "Account", List.of("My Profile", "Privacy/Security", "Log Out"),
          "Messages", List.of("Unread Messages (3)", "Compose Message"));

  private MissingFunctionACLessonPage lessonPage;

  @BeforeEach
  void openLesson(Browser browser) {
    lessonPage = new MissingFunctionACLessonPage(Authentication.sylvester(browser));
    lessonPage.resetLesson(LESSON);
    lessonPage.openFromMenu();
  }

  @Test
  @DisplayName("Walk through the Missing Function Level Access Control lesson")
  void shouldCompleteLesson() {
    assertThat(lessonPage.solvedPages()).hasCount(0);

    // Page 2 - find the hidden menu items in the page source
    lessonPage.goToPage(2);
    assertThat(lessonPage.hiddenMenu()).isHidden();
    assertThat(lessonPage.hiddenMenuLinks()).hasText(new String[] {"Users", "Config"});
    var items = lessonPage.hiddenMenuLinks().allTextContents();
    var usersPath = lessonPage.hiddenMenuLinks().first().getAttribute("href");

    lessonPage.submitHiddenItems("Account", "Messages");
    assertThat(lessonPage.feedback()).containsText("Please try again");
    lessonPage.submitHiddenItems(items.get(1), items.get(0));
    assertThat(lessonPage.feedback()).containsText("Close.");
    lessonPage.submitHiddenItems(items.get(0), items.get(1));
    assertThat(lessonPage.feedback()).containsText("Correct!");
    assertSolved("2");

    // Page 3 - the hidden users link returns the hashes when it is requested as JSON
    lessonPage.goToPage(3);
    lessonPage.submitHash("wrong");
    assertThat(lessonPage.feedback()).containsText("not correct");
    lessonPage.submitHash(lessonPage.findUserHash(usersPath, "Jerry"));
    assertThat(lessonPage.feedback()).containsText("Congrats!");
    assertSolved("2", "3");

    // Page 4 - the fixed endpoint is for administrators, but anyone can add an administrator
    lessonPage.goToPage(4);
    assertThat(lessonPage.hiddenMenu()).isHidden();
    var fixedPath = lessonPage.hiddenMenuLinks().first().getAttribute("href");
    assertThat(lessonPage.getStatus(fixedPath)).isEqualTo(403);
    lessonPage.submitHash(lessonPage.findUserHash(usersPath, "Jerry"));
    assertThat(lessonPage.feedback()).containsText("Keep trying");

    assertThat(lessonPage.addAdmin(usersPath, Authentication.getSylvester().name())).isEqualTo(200);
    lessonPage.submitHash(lessonPage.findUserHash(fixedPath, "Jerry"));
    assertThat(lessonPage.feedback()).containsText("Congrats!");
    assertSolved("2", "3", "4");

    assertThat(
            lessonPage
                .menuEntry(MissingFunctionACLessonPage.TITLE)
                .locator(".lesson-complete"))
        .isVisible();
  }

  @Tag(Demo.NOT_IN_DEMO)
  @ParameterizedTest(name = "page {0}")
  @ValueSource(ints = {2, 4})
  @DisplayName("the example menus open and their links keep the lesson page open")
  void exampleMenusKeepThePageOpen(int pageNumber) {
    lessonPage.goToPage(pageNumber);
    checkExampleMenus(pageNumber);
  }

  @Tag(Demo.NOT_IN_DEMO)
  @Test
  @DisplayName("the example menus still work after a reset")
  void exampleMenusWorkAfterReset() {
    lessonPage.goToPage(2);
    lessonPage
        .getPage()
        .waitForResponse(
            response -> response.url().contains("service/restartlesson.mvc"),
            () ->
                lessonPage
                    .getPage()
                    .waitForResponse(
                        response -> response.url().endsWith("MissingFunctionAC.lesson"),
                        () -> lessonPage.resetLessonButton().click())
                    .finished());

    checkExampleMenus(2);
  }

  private void checkExampleMenus(int pageNumber) {
    lessonPage.clickPlaceholderLink(lessonPage.link("WebGoat"));
    lessonPage.assertPageIsOpen(pageNumber);

    MENUS.forEach(
        (menu, items) ->
            items.forEach(
                item -> {
                  // Start at the lesson address, so that the link changes the address again.
                  lessonPage.goToPage(pageNumber);
                  assertThat(lessonPage.link(item)).isHidden();

                  lessonPage.menuButton(menu).click();
                  assertThat(lessonPage.link(item)).isVisible();
                  assertThat(lessonPage.getPage()).hasURL(lessonPage.lessonUrl(pageNumber));

                  lessonPage.clickPlaceholderLink(lessonPage.link(item));
                  lessonPage.assertPageIsOpen(pageNumber);
                }));
  }

  private void assertSolved(String... pages) {
    assertThat(lessonPage.solvedMark()).not().hasClass(Pattern.compile("\\bhidden\\b"));
    assertThat(lessonPage.solvedPages()).hasText(pages);
  }
}
