/*
 * SPDX-FileCopyrightText: Copyright © 2025 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.users;

import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Seeds default accounts on first startup so that the platform is immediately usable
 * without manual database intervention.
 *
 * <p>If the users already exist, their credentials are left untouched (for normal users)
 * or re-ensured (for admins), making this bean idempotent across restarts.
 */
@Component
@AllArgsConstructor
@Slf4j
public class DefaultUserInitializer implements ApplicationRunner {

  private static final String ADMIN_USERNAME = "webgoat-admin";
  private static final String DEFAULT_USER_USERNAME = "webgoat-user";

  private final UserRepository userRepository;
  private final UserService userService;
  private final PasswordEncoder passwordEncoder;
  private final Environment environment;

  @Override
  public void run(ApplicationArguments args) {
    String adminCredential =
        environment.getProperty("webgoat.admin.credential", UUID.randomUUID().toString());
    String userCredential =
        environment.getProperty("webgoat.user.credential", UUID.randomUUID().toString());
    // 1. Seed the default admin
    if (userRepository.existsByUsername(ADMIN_USERNAME)) {
      // Ensure the administrator keeps the configured role and credential after a restart.
      userRepository.save(
          new WebGoatUser(
              ADMIN_USERNAME,
              passwordEncoder.encode(adminCredential),
              WebGoatUser.ROLE_ADMIN));
      log.info(
          "Ensured '{}' account is WEBGOAT_ADMIN with the configured credential.",
          ADMIN_USERNAME);
    } else {
      userRepository.save(
          new WebGoatUser(
              ADMIN_USERNAME,
              passwordEncoder.encode(adminCredential),
              WebGoatUser.ROLE_ADMIN));
      log.info(
          "Created default admin account '{}' with role {}.",
          ADMIN_USERNAME,
          WebGoatUser.ROLE_ADMIN);
    }

    // 2. Seed the default regular user
    if (!userRepository.existsByUsername(DEFAULT_USER_USERNAME)) {
      // Use UserService here because it properly provisions lessons and progress trackers
      // for a normal user, which is required for them to actually play the game.
      userService.addUser(DEFAULT_USER_USERNAME, userCredential);
      log.info("Created default regular user account '{}' and provisioned lessons.", DEFAULT_USER_USERNAME);
    } else {
      log.info("Default regular user account '{}' already exists. Skipping initialization.", DEFAULT_USER_USERNAME);
    }
  }
}
