/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.webwolf.files;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A file a user hosts on WebWolf, the name is unique per user. */
@Entity
@Table(name = "WEBWOLF_FILE")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UploadedFile {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String username;
  private String name;

  @Column(name = "file_size")
  private long size;

  private Instant created;
  @Lob private byte[] content;

  public UploadedFile(String username, String name) {
    this.username = username;
    this.name = name;
  }

  public void replaceContent(byte[] content) {
    this.content = content;
    this.size = content.length;
    this.created = Instant.now();
  }
}
