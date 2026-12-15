/*
 * SPDX-FileCopyrightText: Copyright © 2025 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.securitymisconfiguration;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

/** Lesson entry point for Security Misconfiguration. */
@LessonTags(level = Level.INTERMEDIATE, topics = {Topic.CONFIGURATION})
@Component
public class SecurityMisconfiguration extends Lesson {

  @Override
  public Category getDefaultCategory() {
    return Category.SECURITY_MISCONFIGURATION;
  }

  @Override
  public String getTitle() {
    return "securitymisconfiguration.title";
  }
}
