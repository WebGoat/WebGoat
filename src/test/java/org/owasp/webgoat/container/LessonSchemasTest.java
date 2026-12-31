/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.stubbing.Answer;
import org.springframework.jdbc.core.JdbcTemplate;

class LessonSchemasTest {

  private final AtomicInteger running = new AtomicInteger();
  private final AtomicInteger mostAtOnce = new AtomicInteger();

  /** Stays in the database for a moment and counts how many others are there too. */
  private final Answer<Object> databaseWork =
      invocation -> {
        mostAtOnce.accumulateAndGet(running.incrementAndGet(), Math::max);
        Thread.sleep(50);
        running.decrementAndGet();
        return null;
      };

  @Test
  @DisplayName("lesson tables of different users are created and reset one at a time")
  void oneAtATime() throws Exception {
    var jdbcTemplate = mock(JdbcTemplate.class);
    doAnswer(databaseWork).when(jdbcTemplate).execute(anyString());
    var flyway = mock(Flyway.class);
    doAnswer(databaseWork).when(flyway).clean();
    doAnswer(databaseWork).when(flyway).migrate();
    var lessonSchemas = new LessonSchemas(jdbcTemplate, username -> flyway);

    var start = new CyclicBarrier(3);
    List<Callable<Void>> users =
        List.of(
            startingTogether(start, () -> lessonSchemas.reset("tom")),
            startingTogether(start, () -> lessonSchemas.reset("jerry")),
            startingTogether(start, () -> lessonSchemas.create("sylvester")));
    try (var executor = Executors.newFixedThreadPool(users.size())) {
      for (var result : executor.invokeAll(users)) {
        result.get();
      }
    }

    assertThat(mostAtOnce).hasValue(1);
  }

  private static Callable<Void> startingTogether(CyclicBarrier start, Runnable work) {
    return () -> {
      start.await();
      work.run();
      return null;
    };
  }
}
