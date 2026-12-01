/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.lessons;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.options.FilePayload;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.pages.lessons.AssignmentPage;

class PathTraversalLessonUITest extends PlaywrightTest {

  private AssignmentPage lesson;

  @BeforeEach
  void openLesson(Browser browser) {
    lesson = new AssignmentPage(Authentication.sylvester(browser));
    lesson.openReset("PathTraversal");
  }

  @AfterEach
  void noPageErrors() {
    lesson.assertNoPageErrors();
  }

  private static final Pattern DEFAULT_PICTURE = Pattern.compile("/images/account\\.png$");
  private static final Pattern CHOSEN_PICTURE = Pattern.compile("^blob:");

  /** A picture of one pixel. */
  private static final byte[] PIXEL =
      Base64.getDecoder()
          .decode(
              "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAA"
                  + "AABJRU5ErkJggg==");

  private static final FilePayload IMAGE =
      new FilePayload("test.jpg", "image/jpeg", "image".getBytes(StandardCharsets.UTF_8));

  @Test
  @DisplayName("every upload form shows a file field with a label and the chosen file")
  void chooseFile() {
    for (int page : new int[] {2, 3, 4, 7}) {
      lesson.goToPage(page);
      var form = lesson.getVisibleLessonPage().locator(".upload-container");
      var fileField = form.locator("input[type=file]");
      assertThat(fileField).isVisible();
      assertThat(fileField).hasCSS("opacity", "1");
      assertThat(fileField)
          .hasAccessibleName(
              Pattern.compile(page == 7 ? "Choose a ZIP file" : "Choose a profile picture"));
      assertThat(form.locator("label.preview"))
          .hasAttribute("for", fileField.getAttribute("id"));

      fileField.setInputFiles(IMAGE);
      assertThat(fileField).hasValue(Pattern.compile("test\\.jpg$"));
    }
  }

  @Test
  @DisplayName("the chosen picture is shown, also after the upload")
  void showChosenPicture() {
    for (int page : new int[] {2, 3, 4}) {
      lesson.goToPage(page);
      var picture = lesson.getVisibleLessonPage().locator(".preview-img");
      var fileField = lesson.getVisibleLessonPage().locator("input[type=file]");
      assertThat(picture).hasAttribute("src", DEFAULT_PICTURE);

      fileField.setInputFiles(new FilePayload("picture.jpeg", "image/png", PIXEL));
      assertThat(picture).hasAttribute("src", CHOSEN_PICTURE);
      assertThat(picture).hasJSProperty("naturalWidth", 1);
      lesson.button("Update").click();
      assertThat(lesson.feedback()).containsText("Profile has been updated");
      assertThat(picture).hasAttribute("src", CHOSEN_PICTURE);
      assertThat(picture).hasJSProperty("naturalWidth", 1);

      // Neither of these files can be shown: a text file and a broken picture.
      fileField.setInputFiles(
          new FilePayload("file.txt", "text/plain", "text".getBytes(StandardCharsets.UTF_8)));
      assertThat(picture).hasAttribute("src", DEFAULT_PICTURE);
      fileField.setInputFiles(new FilePayload("picture.png", "image/png", PIXEL));
      assertThat(picture).hasAttribute("src", CHOSEN_PICTURE);
      fileField.setInputFiles(IMAGE);
      assertThat(picture).hasAttribute("src", DEFAULT_PICTURE);
    }
  }

  @Test
  @DisplayName("the full name changes the directory of the upload")
  void changeName() {
    lesson.goToPage(2);
    upload(IMAGE);
    assertThat(lesson.feedback()).containsText("Profile has been updated");
    lesson.assertNotSolved(2);

    lesson.field("fullName").fill("../test");
    upload(IMAGE);

    lesson.assertSolved(2);
  }

  @Test
  @DisplayName("removing ../ once does not stop the attack")
  void bypassFilter() {
    lesson.goToPage(3);
    lesson.field("fullName").fill("../test");
    upload(IMAGE);
    assertThat(lesson.feedback().or(lesson.output()).first()).isVisible();
    lesson.assertNotSolved(3);

    lesson.field("fullName").fill("..././test");
    upload(IMAGE);

    lesson.assertSolved(3);
  }

  @Test
  @DisplayName("the name of the uploaded file changes the directory")
  void changeFileName() {
    lesson.goToPage(4);
    upload(IMAGE);
    assertThat(lesson.feedback().or(lesson.output()).first()).isVisible();
    lesson.assertNotSolved(4);

    // Changes the file name in the request, like a proxy does.
    lesson
        .getPage()
        .evaluate(
            "() => { const original = webgoat.customjs.profileUploadRemoveUserInput;"
                + " webgoat.customjs.profileUploadRemoveUserInput = () => {"
                + " const data = original(); const name = 'uploadedFileRemoveUserInput';"
                + " data.set(name, data.get(name), '../test.jpg'); return data; }; }");
    upload(IMAGE);

    lesson.assertSolved(4);
  }

  @Test
  @DisplayName("the encoded path returns the secret")
  void readSecret() throws Exception {
    lesson.goToPage(5);
    lesson.button("Show random cat picture").click();
    assertThat(lesson.getVisibleLessonPage().locator("#randomCatPicture"))
        .hasAttribute("src", Pattern.compile("^data:image/.+"));
    lesson.field("secret").fill("wrong");
    lesson.button("Submit secret").click();
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(5);

    var secret =
        lesson
            .getPage()
            .evaluate(
                "async () => (await fetch('PathTraversal/random-picture"
                    + "?id=%2E%2E%2F%2E%2E%2Fpath-traversal-secret')).text()");
    assertThat(secret).asString().contains("SHA-512 hash of your username");
    var username = Authentication.getSylvester().name().getBytes(StandardCharsets.UTF_8);
    lesson
        .field("secret")
        .fill(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512").digest(username)));
    lesson.button("Submit secret").click();

    lesson.assertSolved(5);
  }

  @Test
  @DisplayName("a zip file replaces the image at the path on the page")
  void zipSlip() throws Exception {
    lesson.goToPage(7);
    upload(IMAGE);
    assertThat(lesson.feedback()).isVisible();
    lesson.assertNotSolved(7);

    var path =
        lesson
            .getVisibleLessonPage()
            .locator("table.tableblock tbody td")
            .last()
            .textContent()
            .trim()
            .replace('\\', '/')
            .replaceFirst("^[a-zA-Z]:", "");
    var bytes = new ByteArrayOutputStream();
    try (var zip = new ZipOutputStream(bytes)) {
      zip.putNextEntry(new ZipEntry("../".repeat(12) + path.substring(1)));
      zip.write("other image".getBytes(StandardCharsets.UTF_8));
    }
    upload(new FilePayload("profile.zip", "application/zip", bytes.toByteArray()));

    lesson.assertSolved(7);
  }

  private void upload(FilePayload file) {
    lesson.getVisibleLessonPage().locator("input[type=file]").setInputFiles(file);
    lesson
        .getPage()
        .waitForResponse(
            response -> response.request().method().equals("POST"),
            () -> lesson.button("Update").click());
  }
}
