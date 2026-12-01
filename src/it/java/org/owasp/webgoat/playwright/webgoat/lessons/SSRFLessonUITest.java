/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Route;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class SSRFLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("SSRF");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("another image address shows Jerry")
  void changeImageAddress() {
    lesson.goToPage(2);
    lesson.button("Steal the Cheese").click();
    assertImageIsLoaded("Tom");
    lesson.assertNotSolved(2);

    changeAddress("#url1", "images/jerry.png");
    lesson.button("Steal the Cheese").click();

    assertImageIsLoaded("Jerry");
    lesson.assertSolved(2);
  }

  @Test
  @DisplayName("the server requests another website")
  void requestOtherWebsite() throws Exception {
    lesson.goToPage(3);
    lesson.button("try this").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(3);

    changeAddress("#url2", "http://ifconfig.pro");
    // The lesson also succeeds when the website is down. Its HTML is not part of this test.
    var proxy = lesson
        .getPage()
        .route(
            "**/SSRF/task2",
            route -> {
              var response = route.fetch();
              assertThat(response.text()).contains("\"lessonCompleted\" : true");
              route.fulfill(
                  new Route.FulfillOptions()
                      .setResponse(response)
                      .setBody(response.text().replaceAll("\"output\" : \".*\"", "\"output\" : null")));
            });
    try (proxy) {
      lesson
          .getPage()
          .waitForResponse("**/SSRF/task2", () -> lesson.button("try this").click());
    }

    lesson.assertSolved(3);
  }

  private void changeAddress(String selector, String address) {
    lesson
        .getVisibleLessonPage()
        .locator(selector)
        .evaluate("(input, address) => { input.value = address; }", address);
  }

  private void assertImageIsLoaded(String name) {
    var image = lesson.output().getByAltText(name);
    assertThat(image).isVisible();
    lesson.getPage().waitForCondition(() -> (int) image.evaluate("i => i.naturalWidth") > 0);
  }
}
