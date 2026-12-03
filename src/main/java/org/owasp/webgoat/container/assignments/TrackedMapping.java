/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.assignments;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks the mapping whose path identifies an assignment, when the assignment has more than one
 * mapping that returns an {@link AttackResult}. The lesson page links its progress to the form that
 * posts to this path, and hints use it too.
 *
 * <p>Java does not define the order of a class's methods, so without this mark the path could differ
 * per platform or JDK. WebGoat does not start when such an assignment has no mark, or more than one.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface TrackedMapping {}
