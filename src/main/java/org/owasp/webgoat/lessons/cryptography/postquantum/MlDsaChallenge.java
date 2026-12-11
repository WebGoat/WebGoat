/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography.postquantum;

import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.util.Base64;
import java.util.HexFormat;

/** The ML-DSA-65 key pair and the challenge of one session. */
record MlDsaChallenge(KeyPair keyPair, String challenge) implements Serializable {

  static final String ALGORITHM = "ML-DSA-65";

  /** Size of an encoded ML-DSA-65 public key (FIPS 204), without the ASN.1 wrapper. */
  static final int PUBLIC_KEY_SIZE = 1952;

  /** Size of the X.509 SubjectPublicKeyInfo DER encoding, which some tools show instead. */
  static final int ENCODED_PUBLIC_KEY_SIZE = 1974;

  private static final String SESSION_ATTRIBUTE = "pq-mldsa-challenge";
  private static final SecureRandom RANDOM = new SecureRandom();

  static MlDsaChallenge forSession(HttpSession session) throws GeneralSecurityException {
    var existing = (MlDsaChallenge) session.getAttribute(SESSION_ATTRIBUTE);
    if (existing != null) {
      return existing;
    }
    var challenge = create();
    session.setAttribute(SESSION_ATTRIBUTE, challenge);
    return challenge;
  }

  static MlDsaChallenge existing(HttpSession session) {
    return (MlDsaChallenge) session.getAttribute(SESSION_ATTRIBUTE);
  }

  static MlDsaChallenge create() throws GeneralSecurityException {
    var generator = KeyPairGenerator.getInstance(ALGORITHM);
    byte[] nonce = new byte[8];
    RANDOM.nextBytes(nonce);
    return new MlDsaChallenge(
        generator.generateKeyPair(), "webgoat-pq-" + HexFormat.of().formatHex(nonce));
  }

  /** The private key as PKCS#8 PEM, as OpenSSL 3.5 reads it. */
  String privateKeyPem() {
    return "-----BEGIN PRIVATE KEY-----\n"
        + Base64.getMimeEncoder(64, new byte[] {'\n'})
            .encodeToString(keyPair.getPrivate().getEncoded())
        + "\n-----END PRIVATE KEY-----\n";
  }

  /** Verify a Base64 signature over the UTF-8 bytes of the challenge. */
  boolean verify(String base64Signature) {
    return verify(challenge, base64Signature, keyPair.getPublic());
  }

  static boolean verify(String message, String base64Signature, PublicKey publicKey) {
    if (base64Signature == null || base64Signature.isBlank()) {
      return false;
    }
    try {
      byte[] signature = Base64.getMimeDecoder().decode(base64Signature.trim());
      var verifier = Signature.getInstance("ML-DSA");
      verifier.initVerify(publicKey);
      verifier.update(message.getBytes(StandardCharsets.UTF_8));
      return verifier.verify(signature);
    } catch (IllegalArgumentException | GeneralSecurityException e) {
      return false;
    }
  }
}
