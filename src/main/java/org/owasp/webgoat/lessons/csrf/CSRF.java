/*
 * SPDX-FileCopyrightText: Copyright © 2014 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.csrf;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

/** Created by jason on 9/29/17. */
@LessonTags(level = Level.INTERMEDIATE, topics = {Topic.REQUEST_FORGERY})
@Component
public class CSRF extends Lesson {
  @Override
  public Category getDefaultCategory() {
    return Category.BROKEN_ACCESS_CONTROL;
  }

  @Override
  public String getTitle() {
    return "csrf.title";
  }
}
