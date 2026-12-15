/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.lessons;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The level and topics of a {@link Lesson}. Every lesson has one; {@code LessonTagsTest} fails for a
 * lesson without it. A challenge has a level and no topics, because a topic would tell the learner
 * how to solve it.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface LessonTags {

  Level level();

  Topic[] topics() default {};
}
