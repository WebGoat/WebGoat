/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.audienceconfusion;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

/**
 * Token audience confusion: one identity provider signs tokens for several APIs, and the Bank API
 * accepts any token the IdP signed because it never checks the {@code aud} claim.
 */
@LessonTags(level = Level.INTERMEDIATE, topics = Topic.AUTHENTICATION)
@Component
public class AudienceConfusion extends Lesson {

  @Override
  public Category getDefaultCategory() {
    return Category.AUTHENTICATION_FAILURES;
  }

  @Override
  public String getTitle() {
    return "audienceconfusion.title";
  }
}
