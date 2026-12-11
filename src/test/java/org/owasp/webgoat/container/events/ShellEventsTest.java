/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

class ShellEventsTest extends LessonTest {

  // The user of @WithWebGoatUser.
  private static final String USER = "test";

  @Autowired private ShellEvents shellEvents;

  private MockHttpServletResponse openStream() throws Exception {
    return mockMvc
        .perform(get("/service/events").accept(MediaType.TEXT_EVENT_STREAM))
        .andExpect(request().asyncStarted())
        .andExpect(header().string("Content-Type", MediaType.TEXT_EVENT_STREAM_VALUE))
        .andExpect(header().string("Cache-Control", "no-cache"))
        .andExpect(header().string("X-Accel-Buffering", "no"))
        .andReturn()
        .getResponse();
  }

  @Test
  @DisplayName("a new stream starts with a ready event and the time to wait before reconnecting")
  void ready() throws Exception {
    var stream = openStream();

    assertThat(stream.getContentAsString()).contains("event:ready\n", "retry:2000\n");
    shellEvents.close(USER);
  }

  @Test
  @DisplayName("an event reaches the streams of its user and not those of another user")
  void eventPerUser() throws Exception {
    var stream = openStream();

    shellEvents.publish("someone-else", ShellEvent.PROGRESS);
    assertThat(stream.getContentAsString()).doesNotContain("event:progress");

    shellEvents.publish(USER, ShellEvent.PROGRESS);
    assertThat(stream.getContentAsString()).contains("event:progress\n");
    shellEvents.close(USER);
  }

  @Test
  @DisplayName("answering an assignment sends a progress event")
  void answerAssignment() throws Exception {
    var stream = openStream();

    mockMvc.perform(post("/HttpBasics/attack1").param("person", "goat"));

    assertThat(stream.getContentAsString()).contains("event:progress\n");
    shellEvents.close(USER);
  }

  @Test
  @DisplayName("mail for the user sends a mail event")
  void newMail() throws Exception {
    var stream = openStream();

    mockMvc.perform(
        post("/mail")
            .contentType(MediaType.APPLICATION_JSON)
            .content(
                """
                {"recipient": "%s", "sender": "webgoat@webgoat.org", "title": "Hi", "contents": "Hello"}
                """
                    .formatted(USER)));

    assertThat(stream.getContentAsString()).contains("event:mail\n");
    shellEvents.close(USER);
  }

  @Test
  @DisplayName("a user has at most ten streams; a new one ends the oldest")
  void limitPerUser() {
    var user = "user-" + UUID.randomUUID();
    SseEmitter first = shellEvents.subscribe(user);
    for (int i = 1; i < ShellEvents.MAX_STREAMS_PER_USER; i++) {
      shellEvents.subscribe(user);
    }
    assertThat(shellEvents.streamCount(user)).isEqualTo(ShellEvents.MAX_STREAMS_PER_USER);

    shellEvents.subscribe(user);

    assertThat(shellEvents.streamCount(user)).isEqualTo(ShellEvents.MAX_STREAMS_PER_USER);
    // The oldest stream has ended, so it no longer accepts events.
    assertThat(sendFails(first)).isTrue();
    shellEvents.close(user);
  }

  @Test
  @DisplayName("logging out ends the streams of that user only")
  void closeUser() {
    var user = "user-" + UUID.randomUUID();
    var other = "user-" + UUID.randomUUID();
    var stream = shellEvents.subscribe(user);
    var otherStream = shellEvents.subscribe(other);

    shellEvents.close(user);

    assertThat(sendFails(stream)).isTrue();
    assertThat(sendFails(otherStream)).isFalse();
    shellEvents.close(other);
  }

  @Test
  @DisplayName("stopping WebGoat ends all streams, so the graceful shutdown does not wait for them")
  void closeAll() {
    var first = shellEvents.subscribe("user-" + UUID.randomUUID());
    var second = shellEvents.subscribe("user-" + UUID.randomUUID());

    shellEvents.closeAll();

    assertThat(sendFails(first)).isTrue();
    assertThat(sendFails(second)).isTrue();
  }

  private static boolean sendFails(SseEmitter emitter) {
    try {
      emitter.send(SseEmitter.event().name("test").data(""));
      return false;
    } catch (Exception e) {
      return true;
    }
  }
}
