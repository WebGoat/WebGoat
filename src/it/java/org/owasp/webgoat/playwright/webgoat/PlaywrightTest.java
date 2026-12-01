/*
 * SPDX-FileCopyrightText: Copyright © 2025 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.playwright.webgoat;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.junit.Options;
import com.microsoft.playwright.junit.OptionsFactory;
import com.microsoft.playwright.junit.UsePlaywright;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInfo;
import org.owasp.webgoat.ServerUrlConfig;
import org.owasp.webgoat.playwright.webgoat.demo.Demo;

/** Use {@code -Dplaywright.browser=firefox} or {@code webkit} to run the tests in another browser. */
@UsePlaywright(PlaywrightTest.WebGoatOptions.class)
public class PlaywrightTest {

  private static final ServerUrlConfig webGoatUrlConfig = ServerUrlConfig.webGoat();
  private static final ServerUrlConfig webWolfUrlConfig = ServerUrlConfig.webWolf();

  public static class WebGoatOptions implements OptionsFactory {
    @Override
    public Options getOptions() {
      return new Options()
              .setBrowserName(System.getProperty("playwright.browser", "chromium"))
              .setHeadless(!Boolean.getBoolean("playwright.headed"))
              .setLaunchOptions(
                      new BrowserType.LaunchOptions()
                              .setSlowMo(Integer.getInteger("playwright.slowmo", 0)))
              .setContextOptions(getContextOptions());
    }
  }

  @BeforeEach
  void setDemoCaption(TestInfo test) {
    var lesson = test.getTestClass().orElseThrow().getSimpleName().replaceAll("(Lesson)?UITest$", "");
    Demo.setCaption(lesson + ": " + test.getDisplayName());
  }

  protected static Browser.NewContextOptions getContextOptions() {
    return new Browser.NewContextOptions()
            .setLocale("en-US")
            .setBaseURL(webGoatUrlConfig.getBaseUrl());
  }

  public static String webGoatUrl(String path) {
    return webGoatUrlConfig.url(path);
  }

  public static String webWolfURL(String path) {
    return webWolfUrlConfig.url(path);
  }
}
