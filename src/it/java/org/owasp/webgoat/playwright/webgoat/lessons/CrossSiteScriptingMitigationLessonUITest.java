/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class CrossSiteScriptingMitigationLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("CrossSiteScriptingMitigation");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  @Test
  @DisplayName("the page encodes the parameters")
  void encodeParameters() {
    lesson.goToPage(5);
    lesson.button("Submit").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(5);

    lesson.typeCode(
        "editor",
        """
        <%@ taglib uri="https://www.owasp.org/index.php/OWASP_Java_Encoder_Project" %>
        <html><body><table><tbody>
        <tr><td>First Name:</td><td>${e:forHtml(param.first_name)}</td></tr>
        <tr><td>Last Name:</td><td>${e:forHtml(param.last_name)}</td></tr>
        </tbody></table></body></html>""");
    // The editor highlights the code as HTML; Ace loads mode-html.js for that.
    Assertions.assertThat(
            lesson.getPage().evaluate("() => ace.edit('editor').session.getMode().$id"))
        .isEqualTo("ace/mode/html");
    assertThat(lesson.getVisibleLessonPage().locator("#editor .ace_tag-name").first()).isVisible();
    lesson.button("Submit").click();

    lesson.assertSolved(5);
  }

  @Test
  @DisplayName("the code cleans the comment")
  void cleanComment() {
    lesson.goToPage(6);
    lesson.button("Submit").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(6);

    lesson.typeCode(
        "editor2",
        """
        Policy p = Policy.getInstance("antisamy-slashdot.xml");
        AntiSamy as = new AntiSamy();
        CleanResults cr = as.scan(newComment, p);
        MyCommentDAO.addComment(threadID, userID, cr.getCleanHTML());""");
    lesson.button("Submit").click();

    lesson.assertSolved(6);
  }
}
