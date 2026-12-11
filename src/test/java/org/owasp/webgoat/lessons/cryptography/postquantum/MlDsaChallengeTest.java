/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography.postquantum;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class MlDsaChallengeTest {

  @Test
  void validSignatureFromThePemKey() throws Exception {
    var challenge = MlDsaChallenge.create();

    var signature = sign(readPem(challenge.privateKeyPem()), challenge.challenge());

    assertThat(challenge.verify(signature)).isTrue();
    // OpenSSL wraps Base64 at 64 characters.
    assertThat(challenge.verify(Base64.getMimeEncoder().encodeToString(Base64.getDecoder().decode(signature))))
        .isTrue();
  }

  @Test
  void signatureFromAnotherKey() throws Exception {
    var challenge = MlDsaChallenge.create();
    var other = MlDsaChallenge.create();

    assertThat(challenge.verify(sign(other.keyPair().getPrivate(), challenge.challenge())))
        .isFalse();
  }

  @Test
  void signatureOverAnotherChallenge() throws Exception {
    var challenge = MlDsaChallenge.create();

    assertThat(challenge.verify(sign(challenge.keyPair().getPrivate(), challenge.challenge() + "\n")))
        .isFalse();
  }

  @Test
  void garbage() throws Exception {
    var challenge = MlDsaChallenge.create();

    assertThat(challenge.verify("not base64 !!")).isFalse();
    assertThat(challenge.verify("")).isFalse();
    assertThat(challenge.verify(null)).isFalse();
    assertThat(challenge.verify(Base64.getEncoder().encodeToString(new byte[3309]))).isFalse();
  }

  @Test
  void keyAndSignatureSizes() throws Exception {
    var challenge = MlDsaChallenge.create();

    assertThat(challenge.keyPair().getPublic().getEncoded())
        .hasSize(MlDsaChallenge.ENCODED_PUBLIC_KEY_SIZE);
    assertThat(Base64.getDecoder().decode(sign(challenge.keyPair().getPrivate(), "x")))
        .hasSize(3309);
    assertThat(challenge.challenge()).startsWith("webgoat-pq-");
  }

  static PrivateKey readPem(String pem) throws Exception {
    var base64 =
        pem.replace("-----BEGIN PRIVATE KEY-----", "")
            .replace("-----END PRIVATE KEY-----", "")
            .replaceAll("\\s", "");
    return KeyFactory.getInstance("ML-DSA")
        .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
  }

  static String sign(PrivateKey key, String message) throws Exception {
    var signer = Signature.getInstance("ML-DSA");
    signer.initSign(key);
    signer.update(message.getBytes(StandardCharsets.UTF_8));
    return Base64.getEncoder().encodeToString(signer.sign());
  }
}
