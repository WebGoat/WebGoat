/*
 * SPDX-FileCopyrightText: Copyright © 2008 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;

@Controller
public class HammerHead {

  /**
   * Entry point for WebGoat. The redirect has no fragment, so the browser keeps the page that was
   * requested before the login. Without one, the shell opens the first lesson.
   */
  @RequestMapping(
      path = "/attack",
      method = {RequestMethod.GET, RequestMethod.POST})
  public ModelAndView attack() {
    return new ModelAndView("redirect:start.mvc");
  }
}
