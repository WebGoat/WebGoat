/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.massassignment;

import static org.springframework.web.util.HtmlUtils.htmlEscape;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.util.List;

/** Renders the stored account and what the binder did with the parameters, for the output pane. */
final class AccountView {

  private static final ObjectMapper JSON =
      new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

  private AccountView() {}

  static String render(PetBuddyAccount account, List<String> bound, List<String> dropped) {
    var html = new StringBuilder();
    if (!dropped.isEmpty()) {
      html.append("<p>Not bound: <code>").append(htmlEscape(String.join(", ", dropped))).append("</code></p>");
    }
    if (!bound.isEmpty()) {
      html.append("<p>Bound: <code>").append(htmlEscape(String.join(", ", bound))).append("</code></p>");
    }
    html.append("<p>Stored account:</p><pre class=\"ma-account\">")
        .append(htmlEscape(json(account)))
        .append("</pre>");
    return html.toString();
  }

  static String json(PetBuddyAccount account) {
    try {
      return JSON.writeValueAsString(account);
    } catch (JsonProcessingException e) {
      throw new IllegalStateException(e);
    }
  }
}
