/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.audienceconfusion;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

/**
 * A tiny identity provider inside the lesson. It has one RSA key, generated at startup and kept in
 * memory, and one issuer. Every token it signs is genuine: the lesson is about a resource server
 * that accepts a genuine token that was meant for another service.
 */
@Component
public class MiniIdp {

  public static final String ISSUER = "https://idp.webgoat.local";
  public static final String NOTES_AUDIENCE = "https://notes.webgoat.local";
  public static final String BANK_AUDIENCE = "https://bank.webgoat.local";

  /** Private claim that ties a token to the WebGoat user it was minted for. */
  public static final String LEARNER_CLAIM = "webgoat_user";

  static final Duration LIFETIME = Duration.ofMinutes(30);

  private final RSAKey key;

  public MiniIdp() {
    try {
      this.key = new RSAKeyGenerator(2048).keyID("webgoat-idp-1").generate();
    } catch (JOSEException e) {
      throw new IllegalStateException("Cannot generate the IdP key", e);
    }
  }

  public String mint(String subject, String audience, String learner) {
    return mint(ISSUER, subject, audience, learner, Instant.now().plus(LIFETIME));
  }

  public String mint(
      String issuer, String subject, String audience, String learner, Instant expiresAt) {
    var now = Instant.now();
    var claims =
        new JWTClaimsSet.Builder()
            .issuer(issuer)
            .subject(subject)
            .audience(List.of(audience))
            .issueTime(Date.from(now.isBefore(expiresAt) ? now : expiresAt.minusSeconds(60)))
            .expirationTime(Date.from(expiresAt))
            .jwtID(UUID.randomUUID().toString())
            .claim("scope", "openid profile")
            .claim(LEARNER_CLAIM, learner)
            .build();
    try {
      var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims);
      jwt.sign(new RSASSASigner(key));
      return jwt.serialize();
    } catch (JOSEException e) {
      throw new IllegalStateException("Cannot sign a token", e);
    }
  }

  /** A decoder that trusts this IdP's key; the caller decides which claims it validates. */
  public NimbusJwtDecoder decoder() {
    try {
      RSAPublicKey publicKey = key.toRSAPublicKey();
      return NimbusJwtDecoder.withPublicKey(publicKey).build();
    } catch (JOSEException e) {
      throw new IllegalStateException("Cannot read the IdP public key", e);
    }
  }
}
