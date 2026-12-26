/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf.requests;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

@Transactional(readOnly = true)
public interface RecordedRequestRepository extends JpaRepository<RecordedRequest, Long> {

  List<RecordedRequest> findAllByOrderById();

  @Transactional
  @Modifying
  @Query("delete from RecordedRequest r where r.id <= :id")
  void deleteUpTo(long id);
}
