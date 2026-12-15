/*
 * SPDX-FileCopyrightText: Copyright © 2014 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.xss.stored;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

@LessonTags(level = Level.INTERMEDIATE, topics = {Topic.XSS})
@Component
public class CrossSiteScriptingStored extends Lesson {
  @Override
  public Category getDefaultCategory() {
    return Category.INJECTION;
  }

  @Override
  public String getTitle() {
    return "5.xss-stored.title";
  }
}
