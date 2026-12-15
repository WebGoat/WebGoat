/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.fileidentity;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

/**
 * Different name, same file: an authorization check compares the path string the user typed, but
 * the write goes to the file that string resolves to.
 */
@LessonTags(level = Level.INTERMEDIATE, topics = {Topic.AI, Topic.ACCESS_CONTROL})
@Component
public class FileIdentity extends Lesson {

  @Override
  public Category getDefaultCategory() {
    return Category.BROKEN_ACCESS_CONTROL;
  }

  @Override
  public String getTitle() {
    return "fileidentity.title";
  }
}
