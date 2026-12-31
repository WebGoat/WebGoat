/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container;

import java.util.function.Function;
import org.flywaydb.core.Flyway;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Creates and resets the schema with the lesson tables of a user, one at a time for all users.
 *
 * <p>Every user has an own schema, but all schemas are in the same database. Flyway reads the list
 * of schemas and tables of the whole database, and HSQLDB fails that query with "General error"
 * when another connection drops a schema at the same moment. The reset of one user then returned
 * HTTP 500 because another user reset a lesson too, and could leave the user without lesson tables.
 */
@Component
public class LessonSchemas {

  private final JdbcTemplate jdbcTemplate;
  private final Function<String, Flyway> flywayLessons;

  public LessonSchemas(JdbcTemplate jdbcTemplate, Function<String, Flyway> flywayLessons) {
    this.jdbcTemplate = jdbcTemplate;
    this.flywayLessons = flywayLessons;
  }

  /** Creates the schema and the lesson tables of a new user. */
  public synchronized void create(String username) {
    jdbcTemplate.execute("CREATE SCHEMA \"" + username + "\" authorization dba");
    flywayLessons.apply(username).migrate();
  }

  /** Creates the schema and the lesson tables of the user when there is no schema yet. */
  public synchronized void createIfMissing(String username) {
    var schemas =
        jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM INFORMATION_SCHEMA.SCHEMATA WHERE SCHEMA_NAME = ?",
            Integer.class,
            username);
    if (schemas == null || schemas == 0) {
      create(username);
    }
  }

  /** Drops the lesson tables of the user and creates them again with their first content. */
  public synchronized void reset(String username) {
    var flyway = flywayLessons.apply(username);
    flyway.clean();
    flyway.migrate();
  }
}
