/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.audienceconfusion;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.stereotype.Component;

/**
 * The token checks of the lesson's two APIs. Notes checks the audience; the Bank does what Spring
 * Boot does when only {@code issuer-uri} is configured: signature, issuer and expiry, no audience.
 */
@Component
public class ResourceServers {

  private final MiniIdp idp;
  private final JwtDecoder notes;
  private final JwtDecoder bank;

  public ResourceServers(MiniIdp idp) {
    this.idp = idp;
    this.notes = decoder(MiniIdp.ISSUER, List.of(MiniIdp.NOTES_AUDIENCE));
    // Deliberately vulnerable: issuer only, no audience validator.
    this.bank = decoder(MiniIdp.ISSUER, List.of());
  }

  /** Builds a decoder the way Spring Boot does from issuer-uri and audiences properties. */
  JwtDecoder decoder(String issuer, Collection<String> audiences) {
    var decoder = idp.decoder();
    OAuth2TokenValidator<Jwt> validator =
        issuer == null ? JwtValidators.createDefault() : JwtValidators.createDefaultWithIssuer(issuer);
    if (!audiences.isEmpty()) {
      validator =
          JwtValidators.createDefaultWithValidators(
              validator,
              new JwtClaimValidator<List<String>>(
                  JwtClaimNames.AUD, aud -> aud != null && !Collections.disjoint(aud, audiences)));
    }
    decoder.setJwtValidator(validator);
    return decoder;
  }

  public Result notes(String authorization) {
    return verify(notes, authorization);
  }

  public Result bank(String authorization) {
    return verify(bank, authorization);
  }

  static Result verify(JwtDecoder decoder, String authorization) {
    var token = bearer(authorization);
    if (token.isEmpty()) {
      return Result.rejected("no bearer token in the Authorization header");
    }
    try {
      return Result.accepted(decoder.decode(token.get()));
    } catch (JwtException e) {
      return Result.rejected(e.getMessage());
    }
  }

  static Optional<String> bearer(String authorization) {
    if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
      return Optional.empty();
    }
    var token = authorization.substring(7).trim();
    return token.isEmpty() ? Optional.empty() : Optional.of(token);
  }

  /** Outcome of a token check: a 200 with the decoded token, or a 401 with the reason. */
  public record Result(Jwt jwt, String error) {
    static Result accepted(Jwt jwt) {
      return new Result(jwt, null);
    }

    static Result rejected(String error) {
      return new Result(null, error);
    }

    public boolean ok() {
      return jwt != null;
    }

    public int status() {
      return ok() ? 200 : 401;
    }

    public String learner() {
      return ok() ? jwt.getClaimAsString(MiniIdp.LEARNER_CLAIM) : null;
    }

    public boolean audienceIs(String audience) {
      return ok() && jwt.getAudience() != null && jwt.getAudience().contains(audience);
    }
  }
}
