/*
 * SPDX-FileCopyrightText: Copyright © 2014 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.assignments;

import static org.apache.commons.text.StringEscapeUtils.escapeJson;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lombok.Getter;
import org.owasp.webgoat.container.i18n.PluginMessages;

@Getter
public class AttackResult {

  private final boolean lessonCompleted;
  private final String feedback;
  private Object[] feedbackArgs;
  private final String output;
  private Object[] outputArgs;
  private final String assignment;
  private final boolean attemptWasMade;

  /** For a quiz: per question whether the answer was right, in the order of the questions. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  private List<Boolean> marks;

  private AttackResult(
      boolean lessonCompleted,
      String feedback,
      String output,
      String assignment,
      boolean attemptWasMade) {
    this.lessonCompleted = lessonCompleted;
    this.feedback = escapeJson(feedback);
    this.output = escapeJson(output);
    this.assignment = assignment;
    this.attemptWasMade = attemptWasMade;
  }

  public AttackResult(
      boolean lessonCompleted,
      String feedback,
      Object[] feedbackArgs,
      String output,
      Object[] outputArgs,
      String assignment,
      boolean attemptWasMade) {
    this.lessonCompleted = lessonCompleted;
    this.feedback = feedback;
    this.feedbackArgs = feedbackArgs;
    this.output = output;
    this.outputArgs = outputArgs;
    this.assignment = assignment;
    this.attemptWasMade = attemptWasMade;
  }

  public boolean assignmentSolved() {
    return lessonCompleted;
  }

  AttackResult withMarks(List<Boolean> marks) {
    this.marks = marks == null ? null : List.copyOf(marks);
    return this;
  }

  public AttackResult apply(PluginMessages pluginMessages) {
    return new AttackResult(
            lessonCompleted,
            pluginMessages.getMessage(feedback, feedback, feedbackArgs),
            pluginMessages.getMessage(output, output, outputArgs),
            assignment,
            attemptWasMade)
        .withMarks(marks);
  }
}
