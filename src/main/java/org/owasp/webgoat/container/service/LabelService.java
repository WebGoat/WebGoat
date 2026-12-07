/*
 * SPDX-FileCopyrightText: Copyright © 2016 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.service;

import java.util.Properties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.owasp.webgoat.container.i18n.Messages;
import org.owasp.webgoat.container.i18n.PluginMessages;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.springframework.core.env.Environment;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Slf4j
@RequiredArgsConstructor
public class LabelService {

  public static final String URL_LABELS_MVC = "/service/labels.mvc";
  private final Messages messages;
  private final PluginMessages pluginMessages;
  private final Environment environment;

  /**
   * @return a map of all the labels
   */
  @GetMapping(path = URL_LABELS_MVC, produces = MediaType.APPLICATION_JSON_VALUE)
  @ResponseBody
  public ResponseEntity<Properties> fetchLabels(Authentication authentication) {
    var allProperties = new Properties();
    allProperties.putAll(messages.getMessages());
    allProperties.putAll(pluginMessages.getMessages());
    var placeholders =
        new LabelPlaceholders(
            environment.getProperty("webgoat.url"),
            environment.getProperty("webwolf.url"),
            username(authentication));
    allProperties.replaceAll((key, text) -> text instanceof String s ? placeholders.fill(s) : text);
    return ResponseEntity.ok()
        .cacheControl(CacheControl.noStore())
        .body(allProperties);
  }

  private static String username(Authentication authentication) {
    if (authentication == null) {
      return "";
    }
    return authentication.getPrincipal() instanceof WebGoatUser user
        ? user.getUsername()
        : authentication.getName();
  }
}
