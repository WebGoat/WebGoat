/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.mcpconfigtrust;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.springframework.stereotype.Component;

/**
 * Configuration as code: a coding assistant trusts a folder once, but the project's MCP
 * configuration that decides what runs at session start changes with every branch. Everything runs
 * in a simulated assistant host ("Workbench"); no process is ever started.
 */
@Component
public class McpConfigTrust extends Lesson {
  @Override
  public Category getDefaultCategory() {
    return Category.A8;
  }

  @Override
  public String getTitle() {
    return "mcpconfigtrust.title";
  }
}
