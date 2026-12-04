/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.pages.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.owasp.webgoat.playwright.webgoat.pages.ShellPage;

public class MissingFunctionACLessonPage extends ShellPage {

  public static final String TITLE = "Missing Function Level Access Control";

  public MissingFunctionACLessonPage(Page page) {
    super(page);
  }

  /** Open the lesson like a student does, through the lesson menu. */
  public void openFromMenu() {
    openHash("lesson/WebGoatIntroduction.lesson");
    assertThat(getLessonTitle()).hasText("WebGoat");
    openCategory("(A1) Broken Access Control");
    menuLesson(TITLE).click();
    assertThat(getLessonTitle()).hasText(TITLE);
  }

  /** Go to a page of the lesson and wait until it is shown. */
  public void goToPage(int pageNumber) {
    pageLink(pageNumber).click();
    assertThat(getPage()).hasURL(lessonUrl(pageNumber));
    assertPageIsOpen(pageNumber);
  }

  public Pattern lessonUrl(int pageNumber) {
    return Pattern.compile("#lesson/MissingFunctionAC(\\.lesson)?/%d$".formatted(pageNumber - 1));
  }

  public void assertPageIsOpen(int pageNumber) {
    assertThat(getLessonTitle()).hasText(TITLE);
    assertThat(currentPageLink()).hasText(String.valueOf(pageNumber));
    assertThat(getVisibleLessonPage()).hasCount(1);
    assertThat(getVisibleLessonPage().locator(".attack-container")).isVisible();
  }

  /** Click a link with {@code href="#"} and wait until the shell has handled the new address. */
  public void clickPlaceholderLink(Locator link) {
    link.click();
    assertThat(getPage()).hasURL(Pattern.compile("start\\.mvc[^#]*#$"));
    getPage().evaluate("() => new Promise(done => setTimeout(done, 50))");
  }

  public Locator link(String name) {
    return getVisibleLessonPage()
        .getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName(name).setExact(true));
  }

  public Locator menuButton(String name) {
    return getVisibleLessonPage()
        .getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
  }

  public Locator hiddenMenu() {
    return getVisibleLessonPage().locator(".hidden-menu-item");
  }

  public Locator hiddenMenuLinks() {
    return hiddenMenu().locator(".dropdown-menu a");
  }

  public void submitHiddenItems(String first, String second) {
    getVisibleLessonPage().locator("input[name='hiddenMenu1']").fill(first);
    getVisibleLessonPage().locator("input[name='hiddenMenu2']").fill(second);
    submit();
  }

  public void submitHash(String hash) {
    getVisibleLessonPage().locator("input[name='userHash']").fill(hash);
    submit();
  }

  private void submit() {
    menuButton("Submit").click();
  }

  public Locator feedback() {
    return getVisibleLessonPage().locator(".attack-feedback");
  }

  public Locator solvedMark() {
    return getVisibleLessonPage().locator(".assignment-success i");
  }

  public Locator solvedPages() {
    return getPage().locator(".attack-link.solved-true");
  }

  /** Status of a JSON request sent from the page, as a student does in the browser console. */
  public int getStatus(String path) {
    return (int)
        getPage()
            .evaluate(
                "async path => (await fetch(path,"
                    + " { headers: { 'Content-Type': 'application/json' } })).status",
                path);
  }

  /** The hash of a user in the JSON list of users, requested from the page. */
  public String findUserHash(String path, String username) {
    return (String)
        getPage()
            .evaluate(
                "async ([path, username]) => {"
                    + " const response = await fetch(path,"
                    + " { headers: { 'Content-Type': 'application/json' } });"
                    + " const users = await response.json();"
                    + " return users.find(user => user.username === username).userHash; }",
                List.of(path, username));
  }

  /** Add an administrator through the unprotected endpoint and return the response status. */
  public int addAdmin(String path, String username) {
    return (int)
        getPage()
            .evaluate(
                "async ([path, user]) => (await fetch(path, { method: 'POST',"
                    + " headers: { 'Content-Type': 'application/json' },"
                    + " body: JSON.stringify(user) })).status",
                List.of(path, Map.of("username", username, "password", "", "admin", "true")));
  }
}
