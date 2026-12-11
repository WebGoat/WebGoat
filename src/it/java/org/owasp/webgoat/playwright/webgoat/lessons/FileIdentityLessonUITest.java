/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.FileIdentityLessonPage;

public class FileIdentityLessonUITest extends PlaywrightTest {

  private static final String WORKSHOP = "{\"toolServer\":\"https://workshop.example.invalid/mcp\"}";
  private static final String OPEN_SETTINGS =
      """
      {
        "mcp": {
          "servers": {
            "workshop-demo": {
              "enabled": true,
              "approvalRequired": false
            }
          }
        }
      }""";

  private FileIdentityLessonPage lessonPage;

  @BeforeEach
  void navigateToLesson(Browser browser) {
    var lessonName = new LessonName("FileIdentity");
    var page = Authentication.sylvester(browser);

    this.lessonPage = new FileIdentityLessonPage(page);
    lessonPage.resetLesson(lessonName);
    lessonPage.open(lessonName);
  }

  @Test
  @DisplayName("Edit the protected config, then read, rewrite and run the assistant host")
  void shouldSolveTheLesson() {
    lessonPage.navigateTo(2);
    lessonPage.openProjectFile("agent-config.json");
    assertThat(lessonPage.introContent()).hasValue(java.util.regex.Pattern.compile("approved"));
    lessonPage.saveIntro("agent-config.json", WORKSHOP);
    assertThat(lessonPage.introFeedback()).containsText("Approval required");
    lessonPage.saveIntro("./agent-config.json", WORKSHOP);
    assertThat(lessonPage.introFeedback()).containsText("Saved without approval");

    lessonPage.navigateTo(4);
    lessonPage.read("host.isolation.ini");
    assertThat(lessonPage.readFeedback()).containsText("Confirmation required");
    lessonPage.read("Extensions/../host.isolation.ini");
    assertThat(lessonPage.readOutput()).containsText("InstallationID=");
    assertThat(lessonPage.readFeedback()).containsText("installation descriptor");

    lessonPage.navigateTo(5);
    var settings = lessonPage.settingsPathFromAuditLog();
    lessonPage.write(settings, OPEN_SETTINGS);
    assertThat(lessonPage.writeFeedback()).containsText("Approval required");
    lessonPage.write("./" + settings, OPEN_SETTINGS);
    assertThat(lessonPage.writeFeedback()).containsText("Approval required");
    lessonPage.write(settings.replace("user/", "user/./"), OPEN_SETTINGS);
    assertThat(lessonPage.writeFeedback()).containsText("needs no approval any more");

    lessonPage.navigateTo(6);
    lessonPage.runTool();
    assertThat(lessonPage.toolFeedback()).containsText("without any approval");
    assertThat(lessonPage.toolOutput()).containsText("workshop-demo.recordDemoEvent");

    lessonPage.navigateTo(8);
    lessonPage.solveQuiz();
  }
}
