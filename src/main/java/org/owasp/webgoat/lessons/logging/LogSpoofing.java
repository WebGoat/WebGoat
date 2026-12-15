/*
 * SPDX-FileCopyrightText: Copyright © 2014 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.logging;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;


@LessonTags(level = Level.BEGINNER, topics = {Topic.INJECTION})
@Component
public class LogSpoofing extends Lesson {
  @Override
  public Category getDefaultCategory() {
    return Category.LOGGING_FAILURES;
  }

  @Override
  public String getTitle() {
    return "logging.title";
  }
}
