/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.events;

import lombok.RequiredArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** The stream of server-sent events the shell listens to; see {@link ShellEvents}. */
@RestController
@RequiredArgsConstructor
public class ShellEventsController {

  private final ShellEvents shellEvents;

  @GetMapping(path = "/service/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public ResponseEntity<SseEmitter> events(@CurrentUsername String username) {
    return ResponseEntity.ok()
        .cacheControl(CacheControl.noCache())
        // A reverse proxy such as nginx would otherwise collect the events before passing them on.
        .header("X-Accel-Buffering", "no")
        .body(shellEvents.subscribe(username));
  }
}
