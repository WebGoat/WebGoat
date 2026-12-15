/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.mcpconfigtrust;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

/**
 * Configuration as code: a coding assistant trusts a folder once, but the project's MCP
 * configuration that decides what runs at session start changes with every branch. Everything runs
 * in a simulated assistant host ("Workbench"); no process is ever started.
 */
@LessonTags(level = Level.INTERMEDIATE, topics = {Topic.AI, Topic.CONFIGURATION})
@Component
public class McpConfigTrust extends Lesson {
  @Override
  public Category getDefaultCategory() {
    return Category.INTEGRITY_FAILURES;
  }

  @Override
  public String getTitle() {
    return "mcpconfigtrust.title";
  }
}
