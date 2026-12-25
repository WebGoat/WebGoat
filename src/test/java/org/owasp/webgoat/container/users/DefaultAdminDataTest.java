/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.CoreMatchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.function.Function;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** The default admin can use the report card and the SQL lessons, also on an existing install. */
class DefaultAdminDataTest extends LessonTest {

  private static final String ADMIN = "webgoat-admin";
  private static final String PROGRESS_ID =
      "SELECT id FROM CONTAINER.user_progress WHERE username = ?";

  @Autowired private DefaultUserInitializer initializer;
  @Autowired private UserRepository userRepository;
  @Autowired private UserProgressRepository progressRepository;
  @Autowired private JdbcTemplate jdbcTemplate;
  @Autowired private Function<String, Flyway> lessonTables;

  @BeforeEach
  void useSecurity() {
    mockMvc =
        MockMvcBuilders.webAppContextSetup(wac)
            .apply(SecurityMockMvcConfigurers.springSecurity())
            .build();
  }

  @AfterEach
  void restoreAdmin() {
    removeAdminData();
    initializer.run(null);
  }

  @Test
  @DisplayName("a new install gives the admin progress and lesson tables")
  void newInstall() throws Exception {
    removeAdminData();
    userRepository.deleteById(ADMIN);

    initializer.run(null);

    assertThat(userRepository.findByUsername(ADMIN).getRole()).isEqualTo(WebGoatUser.ROLE_ADMIN);
    assertAdminCanPlay();
  }

  @Test
  @DisplayName("a restart adds what an admin from an older version misses")
  void existingAdminWithoutData() throws Exception {
    removeAdminData();

    initializer.run(null);

    assertAdminCanPlay();
  }

  @Test
  @DisplayName("a restart works when a lesson reset already created the lesson tables")
  void lessonTablesCreatedByReset() throws Exception {
    removeAdminData();
    lessonTables.apply(ADMIN).migrate();

    initializer.run(null);

    assertAdminCanPlay();
  }

  @Test
  @DisplayName("a restart keeps the progress and the lesson data of the admin")
  void keepsExistingData() {
    var progressId = jdbcTemplate.queryForObject(PROGRESS_ID, Long.class, ADMIN);
    jdbcTemplate.update("DELETE FROM \"webgoat-admin\".employees WHERE first_name = 'Bob'");

    initializer.run(null);

    assertThat(jdbcTemplate.queryForObject(PROGRESS_ID, Long.class, ADMIN)).isEqualTo(progressId);
    assertThat(
            jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM \"webgoat-admin\".employees WHERE first_name = 'Bob'",
                Integer.class))
        .isZero();
  }

  private void removeAdminData() {
    var progress = progressRepository.findByUser(ADMIN);
    if (progress != null) {
      progressRepository.delete(progress);
    }
    jdbcTemplate.execute("DROP SCHEMA \"webgoat-admin\" IF EXISTS CASCADE");
  }

  private void assertAdminCanPlay() throws Exception {
    assertThat(progressRepository.findByUser(ADMIN)).isNotNull();
    var admin = userRepository.findByUsername(ADMIN);
    admin.createUser();
    mockMvc.perform(get("/service/reportcard.mvc").with(user(admin))).andExpect(status().isOk());
    mockMvc
        .perform(
            post("/SqlInjection/attack2")
                .with(user(admin))
                .param("query", "SELECT department FROM employees WHERE first_name='Bob'"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }
}
