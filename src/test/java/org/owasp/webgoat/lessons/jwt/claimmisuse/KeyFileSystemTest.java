/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.jwt.claimmisuse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class KeyFileSystemTest {

  @ParameterizedTest
  @CsvSource({
    "webgoat_key, /opt/webgoat/keys/webgoat_key",
    "./webgoat_key, /opt/webgoat/keys/webgoat_key",
    "../keys//webgoat_key, /opt/webgoat/keys/webgoat_key",
    "../../../dev/null, /dev/null",
    "../../../../../../../dev/null, /dev/null",
    "/proc/sys/kernel/randomize_va_space, /proc/sys/kernel/randomize_va_space",
    "'', /opt/webgoat/keys",
    "../../.., /"
  })
  void resolvesLikeAPosixPath(String kid, String expected) {
    assertThat(KeyFileSystem.resolve(KeyFileSystem.KEYS_DIRECTORY, kid)).isEqualTo(expected);
  }

  @Test
  void readsTheWebGoatKey() throws IOException {
    assertThat(KeyFileSystem.readKey("webgoat_key")).isEqualTo(KeyFileSystem.WEBGOAT_KEY + "\n");
  }

  @Test
  void readsAFileOutsideTheKeysDirectory() throws IOException {
    assertThat(KeyFileSystem.readKey("../../../proc/sys/kernel/randomize_va_space"))
        .isEqualTo("2\n");
  }

  @Test
  void aMissingFileNamesTheResolvedPath() {
    assertThatThrownBy(() -> KeyFileSystem.readKey("../secret"))
        .isInstanceOf(NoSuchFileException.class)
        .hasMessage("/opt/webgoat/secret");
  }

  @Test
  void aDirectoryCannotBeRead() {
    assertThatThrownBy(() -> KeyFileSystem.readKey("../../../proc"))
        .isInstanceOf(IOException.class)
        .hasMessage("/proc: Is a directory");
  }

  @Test
  void neverReadsTheRealFilesystem() {
    assertThatThrownBy(() -> KeyFileSystem.readKey("../../../etc/passwd"))
        .isInstanceOf(NoSuchFileException.class);
  }
}
