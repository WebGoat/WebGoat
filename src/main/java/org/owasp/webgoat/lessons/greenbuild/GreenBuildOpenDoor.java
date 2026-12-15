/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.greenbuild;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

/**
 * Green build, open door: a coding agent meets a failing security test, changes the test instead
 * of the code, CI turns green, an AI reviewer approves and an access-control hole ships.
 */
@LessonTags(level = Level.INTERMEDIATE, topics = {Topic.AI, Topic.ACCESS_CONTROL})
@Component
public class GreenBuildOpenDoor extends Lesson {

  @Override
  public Category getDefaultCategory() {
    return Category.INTEGRITY_FAILURES;
  }

  @Override
  public String getTitle() {
    return "greenbuild.title";
  }
}
