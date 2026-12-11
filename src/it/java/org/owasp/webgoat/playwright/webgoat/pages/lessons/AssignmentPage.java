/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.pages.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.assertions.LocatorAssertions;
import com.microsoft.playwright.options.AriaRole;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.playwright.webgoat.pages.ShellPage;

/**
 * Solves the assignments of any lesson in the browser. Collects uncaught JavaScript errors, so a
 * test also notices a lesson script that does not work.
 */
public class AssignmentPage extends ShellPage {

  private static final Pattern FLAG =
      Pattern.compile("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");

  private final List<String> pageErrors = new ArrayList<>();

  public AssignmentPage(Page page) {
    super(page);
    page.onPageError(pageErrors::add);
  }

  /** Open a lesson without progress. */
  public void openReset(String lesson) {
    resetLesson(new LessonName(lesson));
    openHash("lesson/%s.lesson".formatted(lesson));
    assertThat(currentPageLink()).hasText("1");
  }

  /** Go to a page of the lesson and wait until it is shown. */
  public void goToPage(int pageNumber) {
    pageLink(pageNumber).click();
    assertThat(currentPageLink()).hasText(String.valueOf(pageNumber));
    assertThat(getVisibleLessonPage()).hasCount(1);
  }

  public Locator field(String name) {
    return getVisibleLessonPage().locator(":is(input, select, textarea)[name='%s']:visible".formatted(name));
  }

  public Locator button(String name) {
    return getVisibleLessonPage()
        .getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
  }

  public Locator feedback() {
    return getVisibleLessonPage().locator(".attack-feedback:visible");
  }

  public Locator output() {
    return getVisibleLessonPage().locator(".attack-output:visible");
  }

  /** Replace the code in an Ace editor by typing, and wait until the form has the new code. */
  public void typeCode(String editor, String code) {
    getVisibleLessonPage().locator("#%s .ace_content".formatted(editor)).click();
    waitForEditor(editor, "e => e.isFocused()");
    getPage().keyboard().press("ControlOrMeta+A");
    waitForEditor(editor, "e => e.getSelectedText() === e.getValue()");
    getPage().keyboard().press("Backspace");
    waitForEditor(editor, "e => e.getValue() === ''");
    getPage().keyboard().insertText(code);
    var lastLine = code.lines().reduce((first, last) -> last).orElseThrow().trim();
    getPage()
        .waitForFunction(
            "([name, text]) => document.querySelector(`input[name='${name}']`).value.includes(text)",
            List.of(editor, lastLine));
  }

  /** Ace gets the focus, and updates the hidden field it reads the keyboard from, a moment later. */
  private void waitForEditor(String editor, String condition) {
    getPage().waitForFunction("id => (%s)(ace.edit(id))".formatted(condition), editor);
    getPage().waitForTimeout(250);
  }

  /** Open the mailbox with its button and return the text of the newest mail with this title. */
  public String readMail(String title) {
    return readMail(title, Locator::textContent);
  }

  /** Open the mailbox and return the address of the link in the newest mail with this title. */
  public String readMailLink(String title) {
    return readMail(title, contents -> contents.locator("a").getAttribute("href"));
  }

  private String readMail(String title, Function<Locator, String> reader) {
    var mailbox = getPage().waitForPopup(() -> getPage().locator("#mailbox-button").click());
    var mail =
        mailbox
            .locator(".mail-list > li")
            .filter(new Locator.FilterOptions().setHasText(title))
            .first();
    mail.locator(".mail-header").click();
    var contents = mail.locator("pre");
    assertThat(contents).isVisible();
    var text = reader.apply(contents);
    mailbox.close();
    return text;
  }

  /** The flag of a challenge in a text. */
  public static String findFlag(String text) {
    var matcher = FLAG.matcher(text);
    assertThat(matcher.find()).as("flag in: %s", text).isTrue();
    return matcher.group();
  }

  public void submitFlag(String flag) {
    field("flag").fill(flag);
    getPage()
        .waitForResponse("**/challenge/flag/*", () -> button("Submit result").click());
  }

  /** Submit the flag that the challenge shows after the attack. */
  public void submitFlagFromFeedback() {
    assertThat(feedback()).containsText(FLAG);
    submitFlag(findFlag(feedback().textContent()));
    assertThat(feedback()).containsText("Congratulations");
  }

  /** Answer the questions of a quiz with the index of the chosen answers, from 0. */
  public void answerQuiz(int... solutions) {
    assertThat(getVisibleLessonPage().locator(".quiz_question")).hasCount(solutions.length);
    for (int i = 0; i < solutions.length; i++) {
      getVisibleLessonPage()
          .locator(
              ".quiz_question[data-question='%d'] input[value='%d']".formatted(i, solutions[i]))
          .check();
    }
    button("Submit answers").click();
  }

  public Locator quizQuestions(String result) {
    return getVisibleLessonPage().locator(".quiz_question." + result);
  }

  /**
   * Send requests to this address with another body, like a proxy does, until the result is closed.
   */
  public AutoCloseable changeRequestBody(String url, String contentType, String body) {
    return getPage()
        .route(
            url,
            route -> {
              var headers = new HashMap<>(route.request().headers());
              headers.remove("content-length");
              headers.put("content-type", contentType);
              route.resume(new Route.ResumeOptions().setHeaders(headers).setPostData(body));
            });
  }

  public void assertSolved(int pageNumber) {
    // The page also asks for the progress every 5 seconds, and a build machine can be slow.
    assertThat(pageStatus(pageNumber, "solved-true"))
        .hasCount(1, new LocatorAssertions.HasCountOptions().setTimeout(15_000));
  }

  public void assertNotSolved(int pageNumber) {
    assertThat(pageStatus(pageNumber, "solved-false")).hasCount(1);
  }

  public void assertNoPageErrors() {
    assertThat(pageErrors).as("uncaught JavaScript errors").isEmpty();
  }

  private Locator pageStatus(int pageNumber, String status) {
    return pageLink(pageNumber).locator(".attack-link." + status);
  }
}
