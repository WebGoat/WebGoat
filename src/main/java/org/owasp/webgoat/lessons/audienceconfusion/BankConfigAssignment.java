/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.audienceconfusion;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;
import static org.springframework.web.util.HtmlUtils.htmlEscape;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

/**
 * Assignment 3: the learner fixes the Bank's resource server configuration. The fragment is never
 * bound into WebGoat's own Spring context: only {@code issuer-uri} and {@code audiences} are read,
 * a decoder is built from them the way Spring Boot does it, and four test tokens are run through
 * that decoder.
 */
@RestController
@RequiredArgsConstructor
@AssignmentHints({
  "audienceconfusion.assignment3.hint1",
  "audienceconfusion.assignment3.hint2",
  "audienceconfusion.assignment3.hint3"
})
public class BankConfigAssignment implements AssignmentEndpoint {

  static final int MAX_CONFIG_LENGTH = 4096;
  static final String OTHER_ISSUER = "https://partner-idp.webgoat.local";

  private final MiniIdp idp;
  private final ResourceServers servers;

  /** Issuer and audiences read from the fragment; issuer is null when it is missing. */
  record Config(String issuer, List<String> audiences) {}

  record Check(String name, boolean shouldPass, ResourceServers.Result result) {
    boolean asExpected() {
      return result.ok() == shouldPass;
    }
  }

  @PostMapping("/AudienceConfusion/bank/config")
  public AttackResult configure(
      @CurrentUsername String username, @RequestParam(value = "config", defaultValue = "") String yaml) {
    Config config;
    try {
      config = parse(yaml);
    } catch (IllegalArgumentException e) {
      return failed(this)
          .feedback("audienceconfusion.assignment3.invalid")
          .output(htmlEscape(e.getMessage()))
          .build();
    }

    var decoder = servers.decoder(config.issuer(), config.audiences());
    var now = Instant.now();
    var checks =
        List.of(
            check(decoder, "Tom's Bank token", true, idp.mint(BankState.TOM, MiniIdp.BANK_AUDIENCE, username)),
            check(decoder, "Tom's Notes token", false, idp.mint(BankState.TOM, MiniIdp.NOTES_AUDIENCE, username)),
            check(
                decoder,
                "Bank token from another issuer",
                false,
                idp.mint(OTHER_ISSUER, BankState.TOM, MiniIdp.BANK_AUDIENCE, username, now.plusSeconds(600))),
            check(
                decoder,
                "Expired Bank token",
                false,
                idp.mint(MiniIdp.ISSUER, BankState.TOM, MiniIdp.BANK_AUDIENCE, username, now.minusSeconds(600))));

    var output = table(checks);
    boolean bankOk = checks.get(0).result().ok();
    boolean notesOk = checks.get(1).result().ok();
    if (checks.stream().allMatch(Check::asExpected)) {
      return success(this).feedback("audienceconfusion.assignment3.success").output(output).build();
    }
    String feedback;
    if (!bankOk) {
      var error = String.valueOf(checks.get(0).result().error());
      feedback =
          error.contains("iss claim")
              ? "audienceconfusion.assignment3.issuer-wrong"
              : "audienceconfusion.assignment3.locked-out";
    } else if (notesOk && config.audiences().isEmpty()) {
      feedback = "audienceconfusion.assignment3.no-audience";
    } else if (notesOk) {
      feedback = "audienceconfusion.assignment3.both-audiences";
    } else {
      feedback = "audienceconfusion.assignment3.issuer-missing";
    }
    return failed(this).feedback(feedback).output(output).build();
  }

  private static Check check(
      org.springframework.security.oauth2.jwt.JwtDecoder decoder,
      String name,
      boolean shouldPass,
      String token) {
    return new Check(name, shouldPass, ResourceServers.verify(decoder, "Bearer " + token));
  }

  static Config parse(String yaml) {
    if (yaml.length() > MAX_CONFIG_LENGTH) {
      throw new IllegalArgumentException("The configuration is longer than " + MAX_CONFIG_LENGTH + " characters.");
    }
    Object root;
    try {
      root = new Yaml(new SafeConstructor(new LoaderOptions())).load(yaml);
    } catch (YAMLException e) {
      throw new IllegalArgumentException("This is not valid YAML: " + firstLine(e.getMessage()));
    }
    var jwt = path(root, "spring", "security", "oauth2", "resourceserver", "jwt");
    if (!(jwt instanceof Map<?, ?> properties)) {
      throw new IllegalArgumentException(
          "Expected the properties under spring.security.oauth2.resourceserver.jwt");
    }
    var issuer = properties.get("issuer-uri");
    var audiences = new ArrayList<String>();
    var value = properties.get("audiences");
    if (value instanceof List<?> list) {
      list.stream().filter(v -> v != null).map(String::valueOf).map(String::trim).forEach(audiences::add);
    } else if (value != null) {
      for (var part : String.valueOf(value).split(",")) {
        if (!part.isBlank()) {
          audiences.add(part.trim());
        }
      }
    }
    return new Config(issuer == null ? null : String.valueOf(issuer).trim(), audiences);
  }

  private static Object path(Object node, String... keys) {
    for (var key : keys) {
      if (!(node instanceof Map<?, ?> map)) {
        return null;
      }
      node = map.get(key);
    }
    return node;
  }

  private static String firstLine(String message) {
    return message == null ? "" : message.lines().findFirst().orElse("");
  }

  private static String table(List<Check> checks) {
    var html = new StringBuilder("<table class=\"table table-sm\"><thead><tr><th>Test token</th>");
    html.append("<th>Expected</th><th>Bank answered</th><th></th></tr></thead><tbody>");
    for (var check : checks) {
      var result = check.result();
      html.append("<tr><td>")
          .append(htmlEscape(check.name()))
          .append("</td><td>")
          .append(check.shouldPass() ? "200" : "401")
          .append("</td><td>")
          .append(result.status())
          .append(result.ok() ? "" : " (" + htmlEscape(result.error()) + ")")
          .append("</td><td>")
          .append(check.asExpected() ? "&#10004;" : "&#10008;")
          .append("</td></tr>");
    }
    return html.append("</tbody></table>").toString();
  }
}
