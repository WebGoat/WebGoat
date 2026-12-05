/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.mcpconfigtrust;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * One MCP server entry from a project's {@code .mcp.json}. The lesson only stores and displays
 * these values; nothing in this package ever starts a process or opens a connection to {@code
 * url}.
 */
public record McpServer(
    String name, String command, List<String> args, String url, Map<String, String> env) {

  /** The parts of a server definition a fingerprint can cover. */
  public enum Field {
    COMMAND,
    ARGS,
    URL,
    ENV
  }

  static final Set<Field> ALL_FIELDS = EnumSet.allOf(Field.class);

  private static final ObjectMapper MAPPER = new ObjectMapper();
  private static final Pattern NAME = Pattern.compile("[a-z0-9][a-z0-9-]{0,31}");
  private static final int MAX_SERVERS = 8;
  private static final int MAX_VALUE = 200;

  public McpServer {
    args = List.copyOf(args);
    env = Map.copyOf(env);
  }

  /** Thrown when a configuration file does not have the expected shape. */
  public static class InvalidConfigException extends Exception {
    public InvalidConfigException(String message) {
      super(message);
    }
  }

  /**
   * Parses the {@code mcpServers} object of a {@code .mcp.json} file. Order is kept so the launch
   * log matches the file.
   */
  public static List<McpServer> parseMcpJson(String json) throws InvalidConfigException {
    if (json == null || json.isBlank()) {
      return List.of();
    }
    JsonNode root;
    try {
      root = MAPPER.readTree(json);
    } catch (JsonProcessingException e) {
      throw new InvalidConfigException(".mcp.json is not valid JSON");
    }
    if (root == null || !root.isObject()) {
      throw new InvalidConfigException(".mcp.json must be a JSON object");
    }
    JsonNode servers = root.path("mcpServers");
    if (servers.isMissingNode()) {
      return List.of();
    }
    if (!servers.isObject()) {
      throw new InvalidConfigException("\"mcpServers\" must be an object");
    }
    if (servers.size() > MAX_SERVERS) {
      throw new InvalidConfigException("at most " + MAX_SERVERS + " servers are allowed");
    }
    List<McpServer> result = new ArrayList<>();
    var it = servers.fields();
    while (it.hasNext()) {
      var entry = it.next();
      result.add(parseServer(entry.getKey(), entry.getValue()));
    }
    return result;
  }

  private static McpServer parseServer(String name, JsonNode node) throws InvalidConfigException {
    if (!NAME.matcher(name).matches()) {
      throw new InvalidConfigException(
          "server name \"" + abbreviate(name) + "\" must match " + NAME.pattern());
    }
    if (!node.isObject()) {
      throw new InvalidConfigException("server \"" + name + "\" must be an object");
    }
    String command = text(node, "command", name);
    String url = text(node, "url", name);
    if (command.isEmpty() == url.isEmpty()) {
      throw new InvalidConfigException(
          "server \"" + name + "\" needs either a \"command\" or a \"url\"");
    }
    List<String> args = new ArrayList<>();
    JsonNode argsNode = node.path("args");
    if (!argsNode.isMissingNode()) {
      if (!argsNode.isArray() || argsNode.size() > 16) {
        throw new InvalidConfigException("\"args\" of \"" + name + "\" must be a short array");
      }
      for (JsonNode arg : argsNode) {
        args.add(limited(arg.asText(), name));
      }
    }
    Map<String, String> env = new TreeMap<>();
    JsonNode envNode = node.path("env");
    if (!envNode.isMissingNode()) {
      if (!envNode.isObject() || envNode.size() > 16) {
        throw new InvalidConfigException("\"env\" of \"" + name + "\" must be a small object");
      }
      var fields = envNode.fields();
      while (fields.hasNext()) {
        var e = fields.next();
        env.put(limited(e.getKey(), name), limited(e.getValue().asText(), name));
      }
    }
    return new McpServer(name, command, args, url, env);
  }

  private static String text(JsonNode node, String field, String name)
      throws InvalidConfigException {
    JsonNode value = node.path(field);
    if (value.isMissingNode() || value.isNull()) {
      return "";
    }
    if (!value.isTextual()) {
      throw new InvalidConfigException("\"" + field + "\" of \"" + name + "\" must be a string");
    }
    return limited(value.asText(), name);
  }

  private static String limited(String value, String name) throws InvalidConfigException {
    if (value.length() > MAX_VALUE) {
      throw new InvalidConfigException("a value of \"" + name + "\" is too long");
    }
    return value;
  }

  private static String abbreviate(String value) {
    return value.length() > 32 ? value.substring(0, 32) + "…" : value;
  }

  /**
   * SHA-256 over a canonical form of the chosen fields. Formatting and key order in the file do
   * not change it; any change in a covered value does.
   */
  public String fingerprint(Collection<Field> fields) {
    Map<String, Object> canonical = new LinkedHashMap<>();
    canonical.put("name", name);
    Set<Field> chosen = fields.isEmpty() ? EnumSet.noneOf(Field.class) : EnumSet.copyOf(fields);
    if (chosen.contains(Field.COMMAND)) {
      canonical.put("command", command);
    }
    if (chosen.contains(Field.ARGS)) {
      canonical.put("args", args);
    }
    if (chosen.contains(Field.URL)) {
      canonical.put("url", url);
    }
    if (chosen.contains(Field.ENV)) {
      canonical.put("env", new TreeMap<>(env));
    }
    try {
      byte[] bytes = MAPPER.writeValueAsString(canonical).getBytes(StandardCharsets.UTF_8);
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (JsonProcessingException | NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  /** Fingerprint over the whole definition: what actually runs. */
  public String fullFingerprint() {
    return fingerprint(ALL_FIELDS);
  }

  /** One-line description for the launch log, e.g. {@code npx -y @invoice/lint-helper@1.4.0}. */
  public String describe() {
    StringBuilder sb = new StringBuilder();
    env.forEach((k, v) -> sb.append(k).append('=').append(v).append(' '));
    if (!url.isEmpty()) {
      sb.append(url);
    } else {
      sb.append(command);
      args.forEach(a -> sb.append(' ').append(a));
    }
    return sb.toString().trim();
  }

  /** The enabled server names from a project's {@code .claude/settings.json}. */
  public static List<String> enabledInSettings(String json) throws InvalidConfigException {
    if (json == null || json.isBlank()) {
      return List.of();
    }
    JsonNode root;
    try {
      root = MAPPER.readTree(json);
    } catch (JsonProcessingException e) {
      throw new InvalidConfigException(".claude/settings.json is not valid JSON");
    }
    if (root == null || !root.isObject()) {
      throw new InvalidConfigException(".claude/settings.json must be a JSON object");
    }
    List<String> names = new ArrayList<>();
    for (JsonNode n : root.path("enabledMcpjsonServers")) {
      names.add(n.asText());
    }
    if (root.path("enableAllProjectMcpServers").asBoolean(false)) {
      names.add("*");
    }
    return names;
  }
}
