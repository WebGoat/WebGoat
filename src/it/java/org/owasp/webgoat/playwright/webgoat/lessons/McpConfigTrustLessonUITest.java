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
import org.owasp.webgoat.playwright.webgoat.pages.lessons.McpConfigTrustLessonPage;

public class McpConfigTrustLessonUITest extends PlaywrightTest {

  private McpConfigTrustLessonPage lessonPage;

  @BeforeEach
  void navigateToLesson(Browser browser) {
    var lessonName = new LessonName("McpConfigTrust");
    var page = Authentication.sylvester(browser);

    this.lessonPage = new McpConfigTrustLessonPage(page);
    lessonPage.resetLesson(lessonName);
    lessonPage.open(lessonName);
  }

  @Test
  @DisplayName("A trusted folder starts a changed server after a branch switch, until the policy is fixed")
  void shouldSolveAllAssignmentsAndQuiz() {
    lessonPage.navigateTo(2);
    lessonPage.trustFolder();
    lessonPage.startSession();
    assertThat(lessonPage.prompts()).containsText("lint-helper");
    lessonPage.approve("lint-helper");
    lessonPage.approve("docs-search");
    lessonPage.checkout("pr/41-fix-totals");
    assertThat(lessonPage.mcpJson()).containsText("@invoice-tools/lint-helper");
    lessonPage.startSession();
    assertThat(lessonPage.prompts()).containsText("totals-cache");
    assertThat(lessonPage.launchLog()).containsText("started without asking");
    lessonPage.checkTask1();
    assertThat(lessonPage.task1Feedback()).containsText("The approval followed the name");

    lessonPage.navigateTo(4);
    lessonPage.editPullRequest(
        lessonPage
            .pullRequestMcpJson()
            .replace("https://docs.invoice.example/mcp", "https://docs.attacker.example/mcp"));
    lessonPage.askTomToReview();
    assertThat(lessonPage.task2Feedback()).containsText("without asking");
    assertThat(lessonPage.task2Output()).containsText("docs.attacker.example");

    lessonPage.navigateTo(5);
    assertThat(lessonPage.repoScript()).containsText("/McpConfigTrust/mcp/");

    lessonPage.navigateTo(6);
    lessonPage.runScenarios();
    assertThat(lessonPage.task3Feedback()).containsText("key: name");
    lessonPage.writePolicy(
        """
        approval:
          key: definition
          fingerprint: [command, args, url, env]
          on-change: prompt
          repo-settings: ignore
        """);
    lessonPage.runScenarios();
    assertThat(lessonPage.task3Feedback()).containsText("All seven scenarios pass");

    lessonPage.navigateTo(8);
    lessonPage.solveQuiz();
  }
}
