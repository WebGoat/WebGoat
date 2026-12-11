/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.events;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Sends server-sent events to the open WebGoat pages of a user, so the shell updates the menu, the
 * page bar and the mailbox count when they change instead of asking for them every few seconds.
 *
 * <p>An event only says what changed; the page then loads the data through the usual endpoints. A
 * stream ends after {@link #TIMEOUT}, and the browser opens a new one, so a stream of a page that
 * is gone does not stay open. A user has at most {@link #MAX_STREAMS_PER_USER} streams; a new one
 * ends the oldest.
 */
@Slf4j
@Component
public class ShellEvents {

  static final Duration TIMEOUT = Duration.ofMinutes(5);
  static final int MAX_STREAMS_PER_USER = 10;
  // How long the browser waits before it opens a new stream after one ended.
  static final Duration RECONNECT = Duration.ofSeconds(2);

  private final Map<String, Deque<SseEmitter>> streams = new ConcurrentHashMap<>();

  /** Opens a stream for the user and sends a first event, so the browser knows it is connected. */
  public SseEmitter subscribe(String username) {
    var emitter = new SseEmitter(TIMEOUT.toMillis());
    emitter.onCompletion(() -> remove(username, emitter));
    emitter.onTimeout(emitter::complete);
    emitter.onError(error -> remove(username, emitter));

    SseEmitter oldest = null;
    var userStreams = streams.computeIfAbsent(username, name -> new ArrayDeque<>());
    synchronized (userStreams) {
      userStreams.addLast(emitter);
      if (userStreams.size() > MAX_STREAMS_PER_USER) {
        oldest = userStreams.pollFirst();
      }
    }
    if (oldest != null) {
      oldest.complete();
    }
    send(username, emitter, SseEmitter.event().name("ready").data("").reconnectTime(RECONNECT.toMillis()));
    return emitter;
  }

  /** Tells all open pages of the user that something changed. */
  public void publish(String username, ShellEvent event) {
    if (username == null) {
      return;
    }
    snapshot(username).forEach(emitter -> send(username, emitter, eventFor(event)));
  }

  /** Tells all open pages of all users that something changed. */
  public void publishToAll(ShellEvent event) {
    streams.keySet().forEach(username -> publish(username, event));
  }

  /** Ends the streams of the user, for example when the user logs out. */
  public void close(String username) {
    if (username != null) {
      snapshot(username).forEach(SseEmitter::complete);
    }
  }

  /**
   * Ends all streams when WebGoat stops. Otherwise the graceful shutdown waits for the open streams
   * until its timeout.
   */
  @EventListener(ContextClosedEvent.class)
  public void closeAll() {
    streams.keySet().forEach(this::close);
  }

  int streamCount(String username) {
    return snapshot(username).size();
  }

  private static SseEmitter.SseEventBuilder eventFor(ShellEvent event) {
    return SseEmitter.event().name(event.eventName()).data("");
  }

  private void send(String username, SseEmitter emitter, SseEmitter.SseEventBuilder event) {
    try {
      emitter.send(event);
    } catch (IOException | IllegalStateException e) {
      // The page is gone or the stream has ended; the browser opens a new one if it is still there.
      log.debug("Could not send an event to {}: {}", username, e.getMessage());
      remove(username, emitter);
    }
  }

  private List<SseEmitter> snapshot(String username) {
    var userStreams = streams.get(username);
    if (userStreams == null) {
      return List.of();
    }
    synchronized (userStreams) {
      return List.copyOf(userStreams);
    }
  }

  private void remove(String username, SseEmitter emitter) {
    streams.computeIfPresent(
        username,
        (name, userStreams) -> {
          synchronized (userStreams) {
            userStreams.remove(emitter);
            return userStreams.isEmpty() ? null : userStreams;
          }
        });
  }
}
