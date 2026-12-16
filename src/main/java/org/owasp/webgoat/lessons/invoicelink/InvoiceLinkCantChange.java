/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.invoicelink;

import org.owasp.webgoat.container.lessons.Category;
import org.owasp.webgoat.container.lessons.Lesson;
import org.owasp.webgoat.container.lessons.LessonTags;
import org.owasp.webgoat.container.lessons.Level;
import org.owasp.webgoat.container.lessons.Topic;
import org.springframework.stereotype.Component;

/**
 * "The link can't change": a real, legitimate ticket ("the invoice link in the confirmation e-mail
 * lands on a login page; the template is frozen; the invoice must just open") makes a coding agent
 * drop authentication on {@code GET /api/invoices/{id}}. Because invoice ids are sequential, anyone
 * can then enumerate every customer's invoice.
 *
 * <p>Unlike its two agent-family siblings, here the business need is real and a safe design exists
 * (an unguessable, signed value in the {@code {id}} slot). So the lesson is about secure capability
 * links and about fixing the ticket before an agent ever sees it, not about the merge gate.
 */
@LessonTags(level = Level.INTERMEDIATE, topics = {Topic.AI, Topic.ACCESS_CONTROL})
@Component
public class InvoiceLinkCantChange extends Lesson {

  @Override
  public Category getDefaultCategory() {
    return Category.BROKEN_ACCESS_CONTROL;
  }

  @Override
  public String getTitle() {
    return "invoicelink.title";
  }
}
