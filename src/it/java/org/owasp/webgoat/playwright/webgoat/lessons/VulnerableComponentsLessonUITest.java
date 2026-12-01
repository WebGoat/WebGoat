/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import java.util.ArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class VulnerableComponentsLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("VulnerableComponents");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("only the old jQuery UI runs the script in the close button")
  void compareDialogs() {
    var messages = new ArrayList<String>();
    lesson
        .getPage()
        .onDialog(
            dialog -> {
              messages.add(dialog.message());
              dialog.accept();
            });
    lesson.goToPage(5);
    var titles = lesson.getPage().locator(".ui-dialog-title:visible");

    lesson.button("Go!").last().click();
    assertThat(titles).hasText("jquery-ui-1.12.0");
    assertThat(messages).isEmpty();
    lesson.getPage().keyboard().press("Escape");
    assertThat(titles).hasCount(0);

    lesson.button("Go!").first().click();
    assertThat(titles).hasText("jquery-ui-1.10.4");
    lesson.getPage().waitForCondition(() -> !messages.isEmpty());
    assertThat(messages).allMatch("XSS"::equals);
  }

  @Test
  @DisplayName("the XML of a contact can start a program on the server")
  void startProgram() {
    // Needs the --add-opens options of the Docker image, which the test server also has.
    lesson.goToPage(12);
    lesson
        .field("payload")
        .fill("<contact><firstName>Bruce</firstName><lastName>Mayhew</lastName></contact>");
    lesson.button("Go!").click();
    assertThat(lesson.feedback()).containsText("You created contact");
    lesson.assertNotSolved(12);

    // The program does not exist, so nothing starts.
    lesson
        .field("payload")
        .fill(
            """
            <contact class='dynamic-proxy'>
            <interface>org.owasp.webgoat.lessons.vulnerablecomponents.Contact</interface>
            <handler class='java.beans.EventHandler'>
            <target class='java.lang.ProcessBuilder'>
            <command><string>webgoat-program-that-does-not-exist</string></command>
            </target>
            <action>start</action>
            </handler>
            </contact>
            """);
    lesson.button("Go!").click();

    assertThat(lesson.feedback()).containsText("CVE-2013-7285");
    lesson.assertSolved(12);
  }
}
