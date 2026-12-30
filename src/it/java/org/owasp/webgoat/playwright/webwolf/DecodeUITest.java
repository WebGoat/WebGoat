/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webwolf;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import com.microsoft.playwright.Browser;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.playwright.webgoat.PlaywrightTest;
import org.owasp.webgoat.playwright.webgoat.helpers.Authentication;
import org.owasp.webgoat.playwright.webgoat.helpers.Navigation;

class DecodeUITest extends PlaywrightTest {

  @Test
  void decodesBase64urlWithoutPadding(Browser browser) {
    var page = Authentication.sylvester(browser);
    Navigation.navigate(page, webWolfURL("decode"));

    page.locator("#encoded").fill("eyJpZCI6M30");

    assertThat(page.locator("#decoded")).hasValue("{\"id\":3}");
    assertThat(page.locator("#hex")).hasValue("7b 22 69 64 22 3a 33 7d");
  }

  @Test
  void encodesTextAsBase64url(Browser browser) {
    var page = Authentication.sylvester(browser);
    Navigation.navigate(page, webWolfURL("decode"));

    page.locator("#decoded").fill("??>");
    assertThat(page.locator("#encoded")).hasValue("Pz8-");

    page.getByLabel("Encode as Base64url without padding").uncheck();
    assertThat(page.locator("#encoded")).hasValue("Pz8+");
  }

  @Test
  void showsWhenTheInputIsNotBase64(Browser browser) {
    var page = Authentication.sylvester(browser);
    Navigation.navigate(page, webWolfURL("decode"));

    page.locator("#encoded").fill("not base64!");

    assertThat(page.locator("#encodedStatus")).hasText("This is not valid Base64 or Base64url.");
  }
}
