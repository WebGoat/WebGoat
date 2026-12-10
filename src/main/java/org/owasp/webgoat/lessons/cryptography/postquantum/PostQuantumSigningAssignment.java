/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography.postquantum;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import jakarta.servlet.http.HttpSession;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

/** Sign a challenge with ML-DSA-65, the post-quantum twin of the RSA signing assignment. */
@RestController
@AssignmentHints({
  "pq-signing.hints.1",
  "pq-signing.hints.2",
  "pq-signing.hints.3",
  "pq-signing.hints.4"
})
public class PostQuantumSigningAssignment implements AssignmentEndpoint {

  @PostMapping("/crypto/pq/verify")
  @ResponseBody
  public AttackResult completed(
      HttpSession session,
      @RequestParam(defaultValue = "") String signature,
      @RequestParam(defaultValue = "") String publicKeySize) {
    var challenge = MlDsaChallenge.existing(session);
    if (challenge == null) {
      return failed(this).feedback("pq-signing.nokey").build();
    }
    if (!challenge.verify(signature)) {
      return failed(this).feedback("pq-signing.notok").build();
    }
    int size;
    try {
      size = Integer.parseInt(publicKeySize.trim());
    } catch (NumberFormatException e) {
      return failed(this).feedback("pq-signing.sizenotok").build();
    }
    if (size == MlDsaChallenge.PUBLIC_KEY_SIZE || size == MlDsaChallenge.ENCODED_PUBLIC_KEY_SIZE) {
      return success(this).feedback("pq-signing.success").build();
    }
    return failed(this).feedback("pq-signing.sizenotok").build();
  }
}
