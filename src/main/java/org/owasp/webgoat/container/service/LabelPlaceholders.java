/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.service;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.web.util.HtmlUtils;

/**
 * Fills in the placeholders that lesson texts, such as hints, may contain, so a learner sees the
 * addresses of their own WebGoat and WebWolf instead of an example that only fits the defaults.
 *
 * <ul>
 *   <li>{@code [[webgoat.url]]}: the WebGoat address with its context path, for example {@code
 *       http://127.0.0.1:8080/WebGoat}
 *   <li>{@code [[webwolf.url]]}: the WebWolf address with its context path
 *   <li>{@code [[webgoat.address]]} and {@code [[webwolf.address]]}: only the host and port, for
 *       example {@code 127.0.0.1:9090}, as in a Host header
 *   <li>{@code [[username]]}: the user who is logged in
 * </ul>
 *
 * The texts are shown as HTML, so the values are HTML-escaped. Other text stays as it is.
 */
public final class LabelPlaceholders {

  private final Map<String, String> values = new LinkedHashMap<>();

  public LabelPlaceholders(String webGoatUrl, String webWolfUrl, String username) {
    values.put("[[webgoat.url]]", webGoatUrl);
    values.put("[[webwolf.url]]", webWolfUrl);
    values.put("[[webgoat.address]]", address(webGoatUrl));
    values.put("[[webwolf.address]]", address(webWolfUrl));
    values.put("[[username]]", username);
    values.replaceAll((placeholder, value) -> HtmlUtils.htmlEscape(value == null ? "" : value));
  }

  public String fill(String text) {
    if (text == null || !text.contains("[[")) {
      return text;
    }
    var filled = text;
    for (var placeholder : values.entrySet()) {
      filled = filled.replace(placeholder.getKey(), placeholder.getValue());
    }
    return filled;
  }

  private static String address(String url) {
    if (url == null) {
      return "";
    }
    try {
      var uri = URI.create(url);
      return uri.getPort() == -1 ? uri.getHost() : uri.getHost() + ":" + uri.getPort();
    } catch (IllegalArgumentException e) {
      return url;
    }
  }
}
