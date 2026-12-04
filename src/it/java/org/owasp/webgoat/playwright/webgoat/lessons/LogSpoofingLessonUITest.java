/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class LogSpoofingLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("LogSpoofing");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("a line break in the username adds a line to the log")
  void spoofLogLine() {
    lesson.goToPage(2);
    lesson.field("username").fill("<p>admin");
    lesson.field("password").fill("secret");
    lesson.button("Log in").click();
    assertThat(lesson.output()).containsText("something simple");
    lesson.assertNotSolved(2);

    lesson.field("username").fill("Smith<br/>Login succeeded for username: admin");
    lesson.button("Log in").click();

    assertThat(lesson.output().locator("br")).hasCount(1);
    assertThat(lesson.output()).containsText("Login succeeded for username: admin");
    lesson.assertSolved(2);

    // The new line starts below the real line, at the same position.
    var offset =
        (List<?>)
            lesson
                .getVisibleLessonPage()
                .locator(".lesson-log-lines")
                .evaluate(
                    """
                    log => {
                      const start = node => {
                        const range = document.createRange();
                        range.setStart(node, 0);
                        range.setEnd(node, 1);
                        return range.getBoundingClientRect();
                      };
                      const real = start(log.firstChild);
                      const spoofed = start(log.querySelector('br').nextSibling);
                      return [Math.round(spoofed.x - real.x), Math.round(spoofed.y - real.y)];
                    }
                    """);
    assertThat(((Number) offset.get(0)).intValue()).isZero();
    assertThat(((Number) offset.get(1)).intValue()).isPositive();
  }

  @Test
  @DisplayName("a script in the username runs in the log")
  void addScriptToLog() {
    lesson.goToPage(2);
    lesson.field("username").fill("Smith<script>window.scriptInLog = true</script>");
    lesson.button("Log in").click();

    lesson.getPage().waitForFunction("() => window.scriptInLog === true");
  }

  @Test
  @DisplayName("the server log contains the password of the administrator")
  void readPasswordInLog() throws Exception {
    var log = Path.of(System.getProperty("webgoat.log.file"));
    var passwords =
        Pattern.compile("Password for Admin: ([\\w+/=]+)").matcher(Files.readString(log));
    String encoded = null;
    while (passwords.find()) {
      encoded = passwords.group(1); // the log can also have older starts of the server
    }
    assertThat(encoded).as("password in %s", log).isNotNull();

    lesson.goToPage(4);
    lesson.field("username").fill("Admin");
    lesson.field("password").fill(encoded);
    lesson.button("Log in").click();
    assertThat(lesson.feedback()).containsText("not correct");
    lesson.assertNotSolved(4);

    var password = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
    lesson.field("password").fill(password);
    lesson.button("Log in").click();

    lesson.assertSolved(4);
  }
}
