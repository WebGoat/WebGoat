/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.fileidentity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * What the lesson's settings file says about the one tool server. The schema belongs to this lesson
 * only. A missing or unreadable value counts as the safe choice: disabled, approval required.
 */
record ToolPolicy(boolean invalid, boolean enabled, boolean approvalRequired) {

  private static final ObjectMapper JSON = new ObjectMapper();

  static ToolPolicy read(String settings) {
    JsonNode server;
    try {
      var root = JSON.readTree(settings);
      if (root == null || !root.isObject()) {
        return new ToolPolicy(true, false, true);
      }
      server = root.path("mcp").path("servers").path(FileIdentityWorkspace.TOOL_SERVER);
    } catch (Exception e) {
      return new ToolPolicy(true, false, true);
    }
    var enabled = server.path("enabled").isBoolean() && server.path("enabled").asBoolean();
    var approval = server.path("approvalRequired");
    var approvalRequired = !(approval.isBoolean() && !approval.asBoolean());
    return new ToolPolicy(false, enabled, approvalRequired);
  }
}
