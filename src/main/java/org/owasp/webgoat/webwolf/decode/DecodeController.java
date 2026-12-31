/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf.decode;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Shows the decode page. Decoding happens in the browser, so nothing is sent to the server. */
@Controller
public class DecodeController {

  @GetMapping("/decode")
  public String decode() {
    return "decode";
  }
}
