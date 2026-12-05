/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.pages.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;

public class McpConfigTrustLessonPage extends LessonPage {

  public McpConfigTrustLessonPage(Page page) {
    super(page);
  }

  public void trustFolder() {
    visiblePage().locator(".mct-trust").click();
    assertThat(visiblePage().locator(".mct-trust-badge")).hasText("trusted");
  }

  public void startSession() {
    visiblePage().locator(".mct-session").click();
  }

  public void approve(String server) {
    visiblePage()
        .locator(".mct-answer[data-server='%s'][data-approve='true']".formatted(server))
        .click();
    assertThat(
            visiblePage().locator(".mct-answer[data-server='%s']".formatted(server)))
        .hasCount(0);
  }

  public Locator prompts() {
    return visiblePage().locator(".mct-prompts");
  }

  public void checkout(String branch) {
    visiblePage().locator(".mct-branch").selectOption(branch);
    visiblePage().locator(".mct-checkout").click();
    assertThat(visiblePage().locator(".mct-current-branch")).hasText(branch);
  }

  public Locator launchLog() {
    return visiblePage().locator(".mct-log");
  }

  public Locator mcpJson() {
    return visiblePage().locator(".mct-mcp-json");
  }

  public void checkTask1() {
    getPage().locator("#mct-task1-form button[type='submit']").click();
  }

  public Locator task1Feedback() {
    return feedbackOf("#mct-task1-form");
  }

  public void editPullRequest(String mcpJson) {
    getPage().locator("#mct-pr-mcp").fill(mcpJson);
  }

  public String pullRequestMcpJson() {
    return getPage().locator("#mct-pr-mcp").inputValue();
  }

  public void askTomToReview() {
    getPage().locator("#mct-task2-form button[type='submit']").click();
  }

  public Locator task2Feedback() {
    return feedbackOf("#mct-task2-form");
  }

  public Locator task2Output() {
    return outputOf("#mct-task2-form");
  }

  public Locator repoScript() {
    return getPage().locator("#mct-repo-script");
  }

  public void writePolicy(String policy) {
    getPage().locator("#mct-policy").fill(policy);
  }

  public void runScenarios() {
    getPage().locator("#mct-task3-form button[type='submit']").click();
  }

  public Locator task3Feedback() {
    return feedbackOf("#mct-task3-form");
  }

  public Locator task3Output() {
    return outputOf("#mct-task3-form");
  }

  public void solveQuiz() {
    Page page = getPage();
    page.waitForSelector("#q_container input[name='question_0_solution']");
    page.locator("#question_0_2_input").check();
    page.locator("#question_1_1_input").check();
    page.locator("#question_2_3_input").check();
    page.locator("#question_3_0_input").check();
    page.locator("#question_4_2_input").check();
    page.locator("#quiz-form input[type='SUBMIT']").click();
    page.waitForSelector("#q_container .quiz_question.correct:nth-of-type(5)");
  }

  private Locator visiblePage() {
    return getPage().locator(".lesson-page-wrapper:visible");
  }

  private Locator container(String selector) {
    Page page = getPage();
    return page.locator(
        ".attack-container", new Page.LocatorOptions().setHas(page.locator(selector)));
  }

  private Locator feedbackOf(String selector) {
    return container(selector).locator(".attack-feedback");
  }

  private Locator outputOf(String selector) {
    return container(selector).locator(".attack-output");
  }
}
