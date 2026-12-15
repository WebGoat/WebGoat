/*
 * SPDX-FileCopyrightText: Copyright © 2014 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

@LessonTags(level = Level.BEGINNER, topics = {Topic.CRYPTOGRAPHY})
@Component
public class Cryptography extends Lesson {
  @Override
  public Category getDefaultCategory() {
    return Category.CRYPTOGRAPHIC_FAILURES;
  }

  @Override
  public String getTitle() {
    return "6.crypto.title"; // first lesson in general
  }
}
