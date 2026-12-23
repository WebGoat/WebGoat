/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import jakarta.servlet.ServletException;
import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.ValveBase;

/** Serves the ACME HTTP-01 challenge at the domain root. */
public class AcmeChallengeValve extends ValveBase {

  static final String CHALLENGE_PATH =
      "/.well-known/acme-challenge/nA0lXA0v7H7p3EZWtEN930pVqfu-VdMafZiSTIJ5JHE";
  static final byte[] CHALLENGE_BODY =
      ("nA0lXA0v7H7p3EZWtEN930pVqfu-VdMafZiSTIJ5JHE"
              + ".T8LraeNiiB8tP7n2qn8Jyr0neX-sHDtJsTT-VOQQgGs")
          .getBytes(StandardCharsets.US_ASCII);

  public AcmeChallengeValve() {
    setAsyncSupported(true);
  }

  @Override
  public void invoke(Request request, Response response) throws IOException, ServletException {
    if (CHALLENGE_PATH.equals(request.getRequestURI())) {
      response.setStatus(200);
      response.setContentType("text/plain");
      response.setContentLength(CHALLENGE_BODY.length);
      response.getOutputStream().write(CHALLENGE_BODY);
      response.getOutputStream().flush();
      return;
    }
    getNext().invoke(request, response);
  }
}
