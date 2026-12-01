/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.ShellPage;

class ClientSideFilteringLessonUITest extends PlaywrightTest {

  @Test
  @DisplayName("the hidden table contains the salary that the page does not show")
  void findHiddenSalary(Browser browser) {
    var shell = new ShellPage(Authentication.sylvester(browser));
    shell.resetLesson(new LessonName("ClientSideFiltering"));
    shell.openHash("lesson/ClientSideFiltering.lesson/1");
    assertThat(shell.currentPageLink()).hasText("2");
    var assignment = shell.getVisibleLessonPage().locator(".attack-container");

    // The employee data is loaded when the list gets the focus.
    var employees = assignment.getByLabel("Select user:");
    assertThat(employees.locator("option")).hasCount(10);
    assertThat(employees).not().containsText("Neville");
    employees.focus();
    var hiddenTable = assignment.locator("#hiddenEmployeeRecords");
    var lastHiddenRow = hiddenTable.locator("tr").last();
    assertThat(lastHiddenRow).containsText("Neville");

    employees.selectOption("103");
    var shownCells = assignment.locator("#employeeRecord td");
    assertThat(shownCells)
        .hasText(new String[] {"103", "Curly", "Stooge", "961-08-0047", "50000"});
    assertThat(shownCells.first()).isVisible();
    assertThat(hiddenTable).isHidden();

    submit(assignment, "50000");
    assertThat(assignment.locator(".attack-feedback")).containsText("not the salary");

    submit(assignment, lastHiddenRow.locator("td").last().textContent());
    assertThat(assignment.locator(".attack-feedback")).containsText("Congratulations");
    assertThat(shell.getPage().locator(".attack-link.solved-true")).hasText("2");
  }

  private void submit(Locator assignment, String answer) {
    assignment.getByLabel("What is Neville Bartholomew's salary?").fill(answer);
    assignment
        .getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Submit Answer"))
        .click();
  }
}
