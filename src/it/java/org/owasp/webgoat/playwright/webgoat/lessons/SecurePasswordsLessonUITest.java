/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.demo.Demo;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.ShellPage;

class SecurePasswordsLessonUITest extends PlaywrightTest {

  private ShellPage shell;
  private Locator assignment;
  private Locator password;

  @BeforeEach
  void openAssignment(Browser browser) {
    shell = new ShellPage(Authentication.sylvester(browser));
    shell.resetLesson(new LessonName("SecurePasswords"));
    shell.openHash("lesson/SecurePasswords.lesson/3");
    assertThat(shell.currentPageLink()).hasText("4");

    assignment = shell.getVisibleLessonPage().locator(".attack-container");
    password = assignment.getByPlaceholder("Enter a secure password...");
  }

  @Test
  @DisplayName("a weak password fails and a strong password solves the assignment")
  void shouldCompleteAssignment() {
    var solvedMark = assignment.locator(".assignment-success i");
    var feedback = assignment.locator(".attack-feedback");
    var output = assignment.locator(".attack-output");

    submit("password");
    assertThat(feedback).hasText("You have failed! Try to enter a secure password.");
    assertThat(output).containsText("Length: 8");
    assertThat(output).containsText("Score: 0/4");
    assertThat(output).containsText("Suggestions:");
    assertThat(solvedMark).hasClass(Pattern.compile("\\bhidden\\b"));

    submit("ajnaeliclm^&&@kjn.");
    assertThat(feedback).hasText("You have succeeded! The password is secure enough.");
    assertThat(output).containsText("Score: 4/4");
    assertThat(output).not().containsText("ajnaeliclm");
    assertThat(solvedMark).not().hasClass(Pattern.compile("\\bhidden\\b"));
    assertThat(shell.getPage().locator(".attack-link.solved-true")).hasText("4");
  }

  @Tag(Demo.NOT_IN_DEMO)
  @Test
  @DisplayName("the password can be shown and hidden, also on a wide screen")
  void showAndHidePassword() {
    shell.getPage().setViewportSize(2400, 1200);
    var showPassword = assignment.getByRole(AriaRole.CHECKBOX);

    password.fill("secret");
    assertThat(password).hasAttribute("type", "password");
    showPassword.check();
    assertThat(password).hasAttribute("type", "text");
    assertThat(password).hasValue("secret");
    showPassword.uncheck();
    assertThat(password).hasAttribute("type", "password");

    // The checkbox stays close to the start of the field.
    var checkbox = showPassword.boundingBox();
    assertThat(checkbox.x + checkbox.width - password.boundingBox().x).isLessThan(560);
  }

  private void submit(String value) {
    password.fill(value);
    assignment
        .getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Submit"))
        .click();
  }
}
