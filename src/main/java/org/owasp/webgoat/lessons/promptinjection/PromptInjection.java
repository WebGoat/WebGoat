/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.promptinjection;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

@LessonTags(level = Level.INTERMEDIATE, topics = {Topic.AI, Topic.INJECTION})
@Component
public class PromptInjection extends Lesson {
  @Override
  public Category getDefaultCategory() {
    return Category.INJECTION;
  }

  @Override
  public String getTitle() {
    return "promptinjection.title";
  }
}
