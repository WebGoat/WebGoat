/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Route;
import java.util.HashMap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.demo.Demo;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class HttpProxiesLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("HttpProxies");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @ParameterizedTest(name = "page {0}")
  @ValueSource(ints = {3, 6})
  @DisplayName("an intercepted and changed request solves the assignment")
  void changeInterceptedRequest(int pageNumber) throws Exception {
    // Both pages have the same assignment, so in the demo page 3 also solves page 6.
    assumeFalse(Demo.isEnabled() && pageNumber == 6);
    lesson.goToPage(pageNumber);
    lesson.button("Submit").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(pageNumber);

    // Plays the role of the proxy: POST becomes GET, with another value and an extra header.
    var proxy = lesson
        .getPage()
        .route(
            "**/HttpProxies/intercept-request",
            route -> {
              var headers = new HashMap<>(route.request().headers());
              headers.put("x-request-intercepted", "true");
              headers.remove("content-length");
              headers.remove("content-type");
              var response =
                  route.fetch(
                      new Route.FetchOptions()
                          .setMethod("GET")
                          .setPostData("")
                          .setHeaders(headers)
                          .setUrl(
                              route.request().url()
                                  + "?changeMe=Requests%20are%20tampered%20easily"));
              route.fulfill(new Route.FulfillOptions().setResponse(response));
            });
    try (proxy) {
      lesson
          .getPage()
          .waitForResponse(
              "**/HttpProxies/intercept-request", () -> lesson.button("Submit").click());
    }

    lesson.assertSolved(pageNumber);
  }
}
