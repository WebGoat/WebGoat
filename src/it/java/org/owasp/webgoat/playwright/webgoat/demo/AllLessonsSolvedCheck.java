/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.demo;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Page;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Navigation;

/** The last step of {@link SolveAllLessonsDemo}. */
class AllLessonsSolvedCheck extends PlaywrightTest {

  private static final String UNSOLVED_LESSONS =
      """
      async () => (await (await fetch('service/lessonmenu.mvc')).json())
        .flatMap((category) => category.children)
        .filter((lesson) => !lesson.complete)
        .map((lesson) => lesson.name)
      """;

  @Test
  @DisplayName("every lesson is solved")
  void everyLessonIsSolved(Browser browser) {
    var page = Demo.openPage(browser);
    Navigation.navigate(page, webGoatUrl("start.mvc#reportCard"));
    assertThat(page.locator("#lesson-title")).hasText("Report card");
    @SuppressWarnings("unchecked")
    var unsolved = (List<String>) page.evaluate(UNSOLVED_LESSONS);

    if (Boolean.getBoolean("playwright.headed")) {
      System.out.printf(
          "%nOpen %s and log in as %s / %s.%nClose the browser window to stop WebGoat.%n%n",
          webGoatUrl("login"), Demo.USER, Demo.PASSWORD);
      page.waitForClose(new Page.WaitForCloseOptions().setTimeout(0), () -> {});
    } else {
      var progress = page.locator("#overall-progress").textContent().trim();
      System.out.println("Progress in the menu: " + progress);
    }
    assertThat(unsolved).as("lessons that are not solved").isEmpty();
  }
}
