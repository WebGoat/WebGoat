/*
 * SPDX-FileCopyrightText: Copyright © 2014 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.bypassrestrictions;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

@LessonTags(level = Level.BEGINNER, topics = {Topic.CLIENT_SIDE})
@Component
public class BypassRestrictions extends Lesson {
  @Override
  public Category getDefaultCategory() {
    return Category.INSECURE_DESIGN;
  }

  @Override
  public String getTitle() {
    return "bypass-restrictions.title";
  }
}
