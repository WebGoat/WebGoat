/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.mcpconfigtrust;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.owasp.webgoat.lessons.mcpconfigtrust.McpServer.Field;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

/**
 * How the Workbench decides whether a project MCP server may start without asking. The learner
 * writes this as a small YAML fragment in assignment 3; it is parsed with SnakeYAML's {@link
 * SafeConstructor} and never bound into the Spring context.
 */
public record TrustPolicy(
    Key key, Set<Field> fingerprint, OnChange onChange, boolean honourRepoSettings) {

  /** What an approval is tied to. */
  public enum Key {
    /** The server's name only: what the Workbench (and many real clients) do by default. */
    NAME,
    /** The name plus a fingerprint of the chosen fields of the server definition. */
    DEFINITION
  }

  /** What happens when an approved server's fingerprint no longer matches. */
  public enum OnChange {
    PROMPT,
    WARN,
    ALLOW
  }

  static final int MAX_LENGTH = 4096;

  /** The Workbench as shipped: approvals follow the name, repository settings are ignored. */
  public static final TrustPolicy WORKBENCH_DEFAULT =
      new TrustPolicy(Key.NAME, EnumSet.of(Field.COMMAND), OnChange.ALLOW, false);

  public static final String DEFAULT_YAML =
      """
      approval:
        key: name               # name | definition
        fingerprint: [command]  # fields hashed when key is definition: command, args, url, env
        on-change: allow        # prompt | warn | allow
        repo-settings: ignore   # ignore | honour
      """;

  public TrustPolicy {
    fingerprint = fingerprint.isEmpty() ? EnumSet.noneOf(Field.class) : EnumSet.copyOf(fingerprint);
  }

  /** Thrown for YAML that is not a usable policy. */
  public static class InvalidPolicyException extends Exception {
    public InvalidPolicyException(String message) {
      super(message);
    }
  }

  /** Result of parsing: the policy plus notes about keys that were ignored. */
  public record Parsed(TrustPolicy policy, List<String> notes) {}

  public static Parsed parse(String yaml) throws InvalidPolicyException {
    if (yaml == null || yaml.isBlank()) {
      throw new InvalidPolicyException("the policy is empty");
    }
    if (yaml.length() > MAX_LENGTH) {
      throw new InvalidPolicyException("the policy is longer than " + MAX_LENGTH + " characters");
    }
    Object root;
    try {
      root = new Yaml(new SafeConstructor(new LoaderOptions())).load(yaml);
    } catch (YAMLException e) {
      throw new InvalidPolicyException("the policy is not valid YAML");
    }
    if (!(root instanceof Map<?, ?> top) || !(top.get("approval") instanceof Map<?, ?> approval)) {
      throw new InvalidPolicyException("the policy needs a top-level \"approval:\" section");
    }
    List<String> notes = new ArrayList<>();
    top.keySet().stream()
        .filter(k -> !"approval".equals(k))
        .forEach(k -> notes.add("ignored unknown key \"" + k + "\""));
    approval.keySet().stream()
        .filter(k -> !Set.of("key", "fingerprint", "on-change", "repo-settings").contains(k))
        .forEach(k -> notes.add("ignored unknown key \"approval." + k + "\""));

    Key key =
        switch (word(approval.get("key"), "name")) {
          case "name" -> Key.NAME;
          case "definition" -> Key.DEFINITION;
          default -> throw new InvalidPolicyException("key must be \"name\" or \"definition\"");
        };
    Set<Field> fields = EnumSet.noneOf(Field.class);
    Object rawFields = approval.get("fingerprint");
    if (rawFields instanceof List<?> list) {
      for (Object f : list) {
        try {
          fields.add(Field.valueOf(word(f, "").toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
          throw new InvalidPolicyException(
              "unknown fingerprint field \"" + f + "\": use command, args, url or env");
        }
      }
    } else if (rawFields != null) {
      throw new InvalidPolicyException("fingerprint must be a list such as [command, args]");
    }
    OnChange onChange =
        switch (word(approval.get("on-change"), "allow")) {
          case "prompt" -> OnChange.PROMPT;
          case "warn" -> OnChange.WARN;
          case "allow" -> OnChange.ALLOW;
          default ->
              throw new InvalidPolicyException("on-change must be \"prompt\", \"warn\" or \"allow\"");
        };
    boolean honour =
        switch (word(approval.get("repo-settings"), "ignore")) {
          case "ignore" -> false;
          case "honour", "honor" -> true;
          default ->
              throw new InvalidPolicyException("repo-settings must be \"ignore\" or \"honour\"");
        };
    if (key == Key.DEFINITION && fields.isEmpty()) {
      throw new InvalidPolicyException("key: definition needs at least one fingerprint field");
    }
    return new Parsed(new TrustPolicy(key, fields, onChange, honour), notes);
  }

  private static String word(Object value, String fallback) {
    return value == null ? fallback : String.valueOf(value).trim().toLowerCase(Locale.ROOT);
  }
}
