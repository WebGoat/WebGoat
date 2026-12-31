/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sessionfixation;

import static org.springframework.web.util.HtmlUtils.htmlEscape;

/** Renders the pages of the simulated portal. Everything shown comes from this lesson only. */
final class PortalView {

  private PortalView() {}

  static String anonymous(String sessionId) {
    String sid = htmlEscape(sessionId);
    return """
        <div class="card sf-browser">
          <div class="card-header sf-browser-bar"><i class="bi bi-globe2" aria-hidden="true"></i> portal.example</div>
          <div class="card-body">
            <p class="mb-2"><span class="badge text-bg-secondary">anonymous</span></p>
            <p class="mb-1"><strong>Session ID:</strong> <code class="sf-session-id">%s</code></p>
            <p class="mb-1 small">Link for the victim: <code class="sf-link">https://portal.example/login?sid=%s</code></p>
            <p class="mb-0 small text-body-secondary">Not signed in. The portal has no user for this session yet.</p>
          </div>
        </div>
        """
        .formatted(sid, sid);
  }

  static String victimPage(String sessionId, String browser) {
    return """
        <div class="card sf-browser">
          <div class="card-header sf-browser-bar"><i class="bi bi-globe2" aria-hidden="true"></i> portal.example/account</div>
          <div class="card-body">
            <p class="mb-2"><span class="badge text-bg-warning">%s</span></p>
            <p class="mb-1"><strong>Signed in as:</strong> %s</p>
            <p class="mb-1"><strong>Account:</strong> %s</p>
            <p class="mb-1"><strong>Session ID:</strong> <code class="sf-session-id">%s</code></p>
            <p class="mb-0 small text-body-secondary">Support note: the replacement card was sent to the address on file.</p>
          </div>
        </div>
        """
        .formatted(
            htmlEscape(browser),
            htmlEscape(SessionFixationPortal.VICTIM),
            htmlEscape(SessionFixationPortal.VICTIM_ACCOUNT),
            htmlEscape(sessionId));
  }
}
