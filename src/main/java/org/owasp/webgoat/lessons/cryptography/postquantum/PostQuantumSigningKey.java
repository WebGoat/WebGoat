/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography.postquantum;

import jakarta.servlet.http.HttpSession;
import java.security.GeneralSecurityException;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Hands out the ML-DSA private key and the challenge for the signing assignment. */
@RestController
public class PostQuantumSigningKey {

  @GetMapping("/crypto/pq/getprivate")
  public Map<String, String> privateKey(HttpSession session) throws GeneralSecurityException {
    var challenge = MlDsaChallenge.forSession(session);
    return Map.of("privateKey", challenge.privateKeyPem(), "challenge", challenge.challenge());
  }
}
