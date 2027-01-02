/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf.responses;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A response a user hosts on WebWolf, the path is unique over all users. */
@Entity
@Table(name = "WEBWOLF_RESPONSE")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class HostedResponse {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String username;
  private String path;
  private String headers;
  private String body;

  public HostedResponse(String username) {
    this.username = username;
  }

  public void update(String path, String headers, String body) {
    this.path = path;
    this.headers = headers;
    this.body = body;
  }
}
