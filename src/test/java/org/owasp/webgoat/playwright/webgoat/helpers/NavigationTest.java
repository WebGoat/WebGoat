/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat.helpers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class NavigationTest {

  private static final String URL = "http://example.test/simulated";
  private final Page page = mock(Page.class);
  private final Response response = mock(Response.class);

  private static PlaywrightException error(String message) {
    return new PlaywrightException("Error {\n  message='" + message + " at " + URL);
  }

  @Test
  @DisplayName("opens the page again after net::ERR_NO_BUFFER_SPACE")
  void retriesNoBufferSpace() {
    when(page.navigate(URL))
        .thenThrow(error("net::ERR_NO_BUFFER_SPACE"))
        .thenReturn(response);

    assertThat(Navigation.navigate(page, URL)).isSameAs(response);
    verify(page, times(2)).navigate(URL);
    verify(page).waitForTimeout(anyDouble());
  }

  @Test
  @DisplayName("passes every other error on at once")
  void otherErrors() {
    when(page.navigate(URL)).thenThrow(error("net::ERR_CONNECTION_REFUSED"));

    assertThatThrownBy(() -> Navigation.navigate(page, URL))
        .hasMessageContaining("ERR_CONNECTION_REFUSED");
    verify(page, times(1)).navigate(URL);
    verify(page, never()).waitForTimeout(anyDouble());
  }

  @Test
  @DisplayName("gives up after three attempts")
  void givesUp() {
    when(page.navigate(URL)).thenThrow(error("net::ERR_NO_BUFFER_SPACE"));

    assertThatThrownBy(() -> Navigation.navigate(page, URL))
        .hasMessageContaining("ERR_NO_BUFFER_SPACE");
    verify(page, times(3)).navigate(URL);
  }

  @Test
  @DisplayName("keeps the navigate options")
  void options() {
    var options = new Page.NavigateOptions().setTimeout(1000);
    when(page.navigate(URL, options))
        .thenThrow(error("net::ERR_NO_BUFFER_SPACE"))
        .thenReturn(response);

    assertThat(Navigation.navigate(page, URL, options)).isSameAs(response);
    verify(page, times(2)).navigate(URL, options);
  }
}
