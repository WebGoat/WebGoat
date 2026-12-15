/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography.postquantum;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

@LessonTags(level = Level.ADVANCED, topics = {Topic.CRYPTOGRAPHY})
@Component
public class PostQuantumMigrations extends Lesson {

  @Override
  public Category getDefaultCategory() {
    return Category.CRYPTOGRAPHIC_FAILURES;
  }

  @Override
  public String getTitle() {
    return "pq-migrations.title";
  }
}
