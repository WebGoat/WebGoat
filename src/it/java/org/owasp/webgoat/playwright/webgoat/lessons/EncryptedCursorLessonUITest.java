/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.EncryptedCursorLessonPage;

public class EncryptedCursorLessonUITest extends PlaywrightTest {

  private static final String OWN_TITLE = "My own ticket ".repeat(6).trim();

  private EncryptedCursorLessonPage lessonPage;

  @BeforeEach
  void navigateToLesson(Browser browser) {
    var lessonName = new LessonName("EncryptedCursor");
    this.lessonPage = new EncryptedCursorLessonPage(Authentication.sylvester(browser));
    lessonPage.resetLesson(lessonName);
    lessonPage.open(lessonName);
  }

  @Test
  @DisplayName("Decode the cursor, repeat a nonce, guess the title and fix the search")
  void shouldSolveTheLesson() {
    // Assignment 1 (page 2)
    lessonPage.navigateTo(2);
    String answer = lessonPage.search("plain", "", 3);
    assertThat(lessonPage.results("plain")).containsText("Birdcage arrived damaged");
    var cursor = Pattern.compile("\"next\" ?: ?\"([\\w-]+)\"").matcher(answer);
    cursor.find();
    String text =
        new String(Base64.getUrlDecoder().decode(cursor.group(1)), StandardCharsets.UTF_8);
    lessonPage.nextPage("plain");
    assertThat(lessonPage.results("plain")).containsText("Dog food subscription question");
    lessonPage.submitTitle("plain", text.replaceAll(".*\"after\":\"([^\"]*)\".*", "$1"));
    assertThat(lessonPage.feedback("plain")).containsText("its title was in the cursor");

    // Assignment 2 (page 6), with the script that the page shows
    lessonPage.navigateTo(6);
    lessonPage.saveOwnTicket(OWN_TITLE);
    assertThat(lessonPage.ownTicketMessage()).containsText("Saved as ticket 9");
    String title =
        lessonPage.runScriptOnPage(
            "the title of your own ticket",
            OWN_TITLE,
            """
            const own = new TextEncoder().encode(JSON.stringify({after: myTitle, id: 9}));
            const keystream = xor(own, pair.mine.slice(12));
            const text = new TextDecoder().decode(xor(keystream, pair.hidden.slice(12)));
            return text.match(/"after":"([^"]*)"/)[1];
            """);
    lessonPage.submitTitle("nonce", title);
    assertThat(lessonPage.feedback("nonce")).containsText("same keystream");

    // Assignment 3 (page 7), with the function that the page shows
    lessonPage.navigateTo(7);
    lessonPage.search("sealed", "Confidential", 1);
    assertThat(lessonPage.results("sealed")).containsText("No tickets match your search");
    assertThat(lessonPage.nextPageButton("sealed")).isEnabled();
    title =
        lessonPage.runScriptOnPage(
            "",
            "",
            """
            let known = 'confidential: ';
            for (let found = true; found;) {
              found = false;
              for (const c of 'abcdefghijklmnopqrstuvwxyz0123456789 :') {
                if (await hasNext(known + c)) {
                  known += c;
                  found = true;
                  break;
                }
              }
            }
            return known;
            """);
    lessonPage.submitTitle("sealed", title);
    assertThat(lessonPage.feedback("sealed")).containsText("you did not touch it");

    // Assignment 4 (page 8)
    lessonPage.navigateTo(8);
    lessonPage.fix("AFTER_PAGE", "KEY_PER_CURSOR", "YES");
    assertThat(lessonPage.feedback("fix")).containsText("still checks permissions after");
    lessonPage.fix("IN_QUERY", "KEY_PER_CURSOR", "YES");
    assertThat(lessonPage.feedback("fix")).containsText("All test cases pass");
    assertThat(lessonPage.output("fix")).containsText("Tom cannot use your cursor");

    // Quiz (page 10)
    lessonPage.navigateTo(10);
    lessonPage.solveQuiz();
  }

  @Test
  @DisplayName("Explain the report of the learner's own assistant")
  void shouldExplainTheReport() {
    lessonPage.navigateTo(3);
    lessonPage.explainReport("something else", "UNKNOWN");
    assertThat(lessonPage.reportExplanation()).containsText("not a complete report");

    lessonPage.explainReport(
        """
        hiddenTitleInCursor=no
        hiddenTitleCanBeGuessed=yes
        pageIsFull=no
        cursorReadable=no
        cursorStart=always different
        """,
        "ONE_KEY");
    assertThat(lessonPage.reportExplanation()).containsText("the cause is still there");
    assertThat(lessonPage.reportExplanation()).containsText("One key makes all cursors");
  }
}
