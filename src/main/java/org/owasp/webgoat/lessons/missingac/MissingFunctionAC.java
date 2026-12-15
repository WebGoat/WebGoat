/*
 * SPDX-FileCopyrightText: Copyright © 2014 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.missingac;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

@LessonTags(level = Level.INTERMEDIATE, topics = {Topic.ACCESS_CONTROL})
@Component
public class MissingFunctionAC extends Lesson {

  public static final String PASSWORD_SALT_SIMPLE = "DeliberatelyInsecure1234";
  public static final String PASSWORD_SALT_ADMIN = "DeliberatelyInsecure1235";

  @Override
  public Category getDefaultCategory() {
    return Category.BROKEN_ACCESS_CONTROL;
  }

  @Override
  public String getTitle() {
    return "missing-function-access-control.title";
  }
}
