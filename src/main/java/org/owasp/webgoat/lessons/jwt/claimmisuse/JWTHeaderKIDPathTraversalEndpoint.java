/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.jwt.claimmisuse;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwsHeader;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SigningKeyResolverAdapter;
import java.io.IOException;
import org.apache.commons.lang3.StringUtils;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * The server loads the verification key from the file named by the {@code kid} header, without
 * checking that the file stays in the keys directory. The files live in {@link KeyFileSystem}, not
 * on the real disk.
 */
@RestController
@AssignmentHints({
  "jwt-kid-path-hint1",
  "jwt-kid-path-hint2",
  "jwt-kid-path-hint3",
  "jwt-kid-path-hint4",
  "jwt-kid-path-hint5",
  "jwt-kid-path-hint6"
})
public class JWTHeaderKIDPathTraversalEndpoint implements AssignmentEndpoint {

  @PostMapping("/JWT/kid-path/delete")
  public @ResponseBody AttackResult deleteAccount(@RequestParam("token") String token) {
    if (StringUtils.isEmpty(token)) {
      return failed(this).feedback("jwt-invalid-token").build();
    }
    try {
      Claims claims =
          Jwts.parser()
              .setSigningKeyResolver(
                  new SigningKeyResolverAdapter() {
                    @Override
                    public byte[] resolveSigningKeyBytes(JwsHeader header, Claims claims) {
                      return readKey(header.getKeyId());
                    }
                  })
              .parseClaimsJws(token)
              .getBody();
      String username = claims.get("username", String.class);
      if ("Jerry".equals(username)) {
        return failed(this).feedback("jwt-final-jerry-account").build();
      }
      if ("Tom".equals(username)) {
        return success(this).build();
      }
      return failed(this).feedback("jwt-final-not-tom").build();
    } catch (KeyFileException e) {
      return failed(this).output(e.getMessage()).build();
    } catch (EmptyKeyException e) {
      return failed(this).feedback("jwt-kid-path-empty-key").build();
    } catch (JwtException e) {
      return failed(this).feedback("jwt-invalid-token").output(e.toString()).build();
    }
  }

  private static byte[] readKey(String kid) {
    if (kid == null) {
      throw new KeyFileException("No 'kid' in the token header, cannot find the key");
    }
    String key;
    try {
      key = KeyFileSystem.readKey(kid).trim();
    } catch (IOException e) {
      throw new KeyFileException(e.toString());
    }
    if (key.isEmpty()) {
      throw new EmptyKeyException();
    }
    return key.getBytes(UTF_8);
  }

  private static class KeyFileException extends JwtException {
    KeyFileException(String message) {
      super(message);
    }
  }

  private static class EmptyKeyException extends JwtException {
    EmptyKeyException() {
      super("Empty key");
    }
  }
}
