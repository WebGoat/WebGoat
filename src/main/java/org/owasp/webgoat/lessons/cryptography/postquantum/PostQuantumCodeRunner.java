/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography.postquantum;

import jakarta.servlet.http.HttpSession;
import java.security.GeneralSecurityException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Runs the code of the signing editor with the key pair and challenge of the session. See {@link
 * JcaEditor}: the code is read, not compiled or executed.
 */
@RestController
public class PostQuantumCodeRunner {

  @PostMapping("/crypto/pq/run")
  public JcaEditor.Result run(HttpSession session, @RequestParam(defaultValue = "") String code)
      throws GeneralSecurityException {
    var challenge = MlDsaChallenge.forSession(session);
    var keys = challenge.keyPair();
    return JcaEditor.run(code, keys.getPrivate(), keys.getPublic(), challenge.challenge());
  }
}
