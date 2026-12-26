/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf.requests;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A request WebWolf caught, stored as the JSON of the HTTP exchange. */
@Entity
@Table(name = "WEBWOLF_REQUEST")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RecordedRequest {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String exchange;

  public RecordedRequest(String exchange) {
    this.exchange = exchange;
  }
}
