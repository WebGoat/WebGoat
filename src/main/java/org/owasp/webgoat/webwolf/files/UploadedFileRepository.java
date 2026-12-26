/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf.files;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

@Transactional(readOnly = true)
public interface UploadedFileRepository extends JpaRepository<UploadedFile, Long> {

  /** What the files page shows, without loading the content. */
  record Summary(String name, long size, Instant created) {}

  Optional<UploadedFile> findByUsernameAndName(String username, String name);

  List<Summary> findByUsernameOrderByCreatedDesc(String username);
}
