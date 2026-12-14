/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.tracks;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportedTrackRepository extends JpaRepository<ImportedTrack, String> {

  List<ImportedTrack> findByUsernameOrderByTitle(String username);

  Optional<ImportedTrack> findByUsernameAndTitle(String username, String title);

  Optional<ImportedTrack> findByUsernameAndId(String username, String id);
}
