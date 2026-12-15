/*
 * SPDX-FileCopyrightText: Copyright © 2025 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.commandinjection;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

/** Entry point for the Command Injection lesson. */
@LessonTags(level = Level.INTERMEDIATE, topics = {Topic.INJECTION})
@Component
public class CommandInjection extends Lesson {

  @Override
  public Category getDefaultCategory() {
    return Category.INJECTION;
  }

  @Override
  public String getTitle() {
    return "commandinjection.title";
  }
}
