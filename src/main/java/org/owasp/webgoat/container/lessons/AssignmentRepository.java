/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.lessons;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

  Optional<Assignment> findFirstByNameOrderByIdAsc(String name);

  /**
   * Store an assignment of a lesson once, so the progress of all users refers to the same row. The
   * lessons keep their assignments as long as WebGoat runs, while every request saves the progress
   * in a persistence context of its own, so the progress must not store them again.
   */
  default Assignment store(Assignment assignment) {
    findFirstByNameOrderByIdAsc(assignment.getName())
        .ifPresent(stored -> assignment.setId(stored.getId()));
    save(assignment);
    return assignment;
  }
}
