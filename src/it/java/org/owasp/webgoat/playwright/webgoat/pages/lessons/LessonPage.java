/*
 * SPDX-FileCopyrightText: Copyright © 2025 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.pages.lessons;

import static org.owasp.webgoat.playwright.webgoat.PlaywrightTest.webGoatUrl;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.TimeoutError;
import com.microsoft.playwright.options.AriaRole;
import java.util.regex.Pattern;
import lombok.Getter;
import org.assertj.core.api.Assertions;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.playwright.webgoat.demo.Demo;
import org.owasp.webgoat.playwright.webgoat.helpers.Navigation;

@Getter
public class LessonPage {

  private final Page page;

  public LessonPage(Page page) {
    this.page = page;
  }

  public void navigateTo(int pageNumber) {
    pageLink(pageNumber).click();
  }

  /** The link in the page bar. The text of a lesson can also have links with this number. */
  public Locator pageLink(int pageNumber) {
    return getPage()
        .locator("#lesson-page-controls")
        .getByRole(
            AriaRole.LINK,
            new Locator.GetByRoleOptions()
                .setName(Pattern.compile("\\b%d\\b".formatted(pageNumber))));
  }

  public void open(LessonName lessonName) {
    Navigation.navigate(page, webGoatUrl("start.mvc#lesson/%s".formatted(lessonName.lessonName())));
  }

  /**
   * Force a reload for the UI to response, this is normally done by a JavaScript reloading every 5
   * seconds
   */
  public void refreshPage() {
    page.reload();
  }

  public void resetLesson(LessonName lessonName) {
    if (Demo.shouldReset(lessonName.lessonName())) {
      Assertions.assertThat(
              page.request()
                  .get(webGoatUrl("service/restartlesson.mvc/%s".formatted(lessonName)))
                  .ok())
          .isTrue();
    }
    refreshPage();
  }

  public int numberOfAssignments() {
    return page.locator(".attack-link.solved-false").count()
        + page.locator(".attack-link.solved-true").count();
  }

  public boolean isAssignmentSolved(int pageNumber) {
    try {
      page.locator(".attack-link.solved-true")
          .getByText("" + pageNumber, new Locator.GetByTextOptions().setExact(true))
          .or(page.locator(".attack-link.solved-true:text-is('%d')".formatted(pageNumber)))
          .first()
          .waitFor();
      return true;
    } catch (TimeoutError e) {
      return false;
    }
  }

  public boolean noAssignmentsCompleted() {
    return page.locator(".attack-link.solved-true").count() == 0;
  }

  public Locator getAssignmentOutput() {
    return page.locator("#lesson-content-wrapper");
  }

  public Locator getHintsOutput() {
    return page.locator("#lesson-hint");
  }
}
