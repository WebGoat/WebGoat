/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.encryptedcursor;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

/**
 * "The next page knows too much": a ticket search checks permissions after it fetched a page, so the
 * cursor for the next page contains the title of a ticket the learner may not read. An AI assistant
 * encrypts the cursor, which hides the leak without removing it.
 */
@LessonTags(
    level = Level.ADVANCED,
    topics = {Topic.ACCESS_CONTROL, Topic.CRYPTOGRAPHY, Topic.AI})
@Component
public class EncryptedCursor extends Lesson {

  @Override
  public Category getDefaultCategory() {
    return Category.BROKEN_ACCESS_CONTROL;
  }

  @Override
  public String getTitle() {
    return "encryptedcursor.title";
  }
}
