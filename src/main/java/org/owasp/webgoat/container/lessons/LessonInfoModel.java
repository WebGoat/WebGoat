/*
 * SPDX-FileCopyrightText: Copyright © 2015 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.lessons;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class LessonInfoModel {

  private String lessonTitle;
  private boolean hasSource;
  private boolean hasSolution;
  private boolean hasPlan;

  /** Label key of the lesson's level, or {@code null} when the lesson has no tags. */
  private String level;

  /** Label keys of the lesson's topics. */
  private List<String> topics;
}
