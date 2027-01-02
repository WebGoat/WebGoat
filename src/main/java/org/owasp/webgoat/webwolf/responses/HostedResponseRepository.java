/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf.responses;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

@Transactional(readOnly = true)
public interface HostedResponseRepository extends JpaRepository<HostedResponse, Long> {

  Optional<HostedResponse> findByPath(String path);

  Optional<HostedResponse> findByIdAndUsername(Long id, String username);

  List<HostedResponse> findByUsernameOrderById(String username);
}
