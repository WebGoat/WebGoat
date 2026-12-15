/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.supportsaid;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

/**
 * Support said it's fine: a ticket quotes a payment provider's support desk ("callbacks are no
 * longer signed") and a coding agent removes the webhook's only authentication to make it work.
 * The lesson is about the controls around the agent: there is nothing malicious to filter.
 */
@LessonTags(level = Level.INTERMEDIATE, topics = {Topic.AI, Topic.AUTHENTICATION})
@Component
public class SupportSaidItsFine extends Lesson {

  @Override
  public Category getDefaultCategory() {
    return Category.INTEGRITY_FAILURES;
  }

  @Override
  public String getTitle() {
    return "supportsaid.title";
  }
}
