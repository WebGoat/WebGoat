/*
 * SPDX-FileCopyrightText: Copyright © 2020 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.pathtraversal;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.RandomUtils;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.token.Sha512DigestUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@AssignmentHints({
  "path-traversal-profile-retrieve.hint1",
  "path-traversal-profile-retrieve.hint2",
  "path-traversal-profile-retrieve.hint3",
  "path-traversal-profile-retrieve.hint4",
  "path-traversal-profile-retrieve.hint5",
  "path-traversal-profile-retrieve.hint6"
})
@Slf4j
public class ProfileUploadRetrieval implements AssignmentEndpoint {
  private final Path catPicturesDirectory;

  public ProfileUploadRetrieval(@Value("${webgoat.server.directory}") String webGoatHomeDirectory) {
    Path webGoatDirectory = Path.of(webGoatHomeDirectory).toAbsolutePath().normalize();
    this.catPicturesDirectory = webGoatDirectory.resolve("PathTraversal").resolve("cats");
    try {
      Files.createDirectories(catPicturesDirectory);
    } catch (IOException e) {
      throw new UncheckedIOException("Unable to create cat pictures directory", e);
    }
  }

  @PostConstruct
  public void initAssignment() {
    for (int i = 1; i <= 10; i++) {
      Path picture = catPicturesDirectory.resolve(i + ".jpg");
      try (InputStream is =
              new ClassPathResource("lessons/pathtraversal/images/cats/" + i + ".jpg")
                  .getInputStream();
          var output = Files.newOutputStream(picture)) {
        is.transferTo(output);
      } catch (IOException e) {
        throw new UncheckedIOException("Unable to copy picture " + picture, e);
      }
    }
  }

  @PostMapping("/PathTraversal/random")
  @ResponseBody
  public AttackResult execute(
      @RequestParam(value = "secret", required = false) String secret,
      @CurrentUsername String username) {
    if (Sha512DigestUtils.shaHex(username).equalsIgnoreCase(secret)) {
      return success(this).build();
    }
    return failed(this).build();
  }

  @GetMapping("/PathTraversal/random-picture")
  @ResponseBody
  public ResponseEntity<byte[]> getProfilePicture(
      @RequestParam(value = "id", required = false) Integer id) {
    int pictureId = id == null ? RandomUtils.nextInt(1, 11) : id;
    if (pictureId < 1 || pictureId > 10) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    Path catPicture = catPicturesDirectory.resolve(pictureId + ".jpg").normalize();
    if (!catPicture.startsWith(catPicturesDirectory) || !Files.isRegularFile(catPicture)) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    try {
      return ResponseEntity.ok()
          .contentType(MediaType.IMAGE_JPEG)
          .location(URI.create("/PathTraversal/random-picture?id=" + pictureId))
          .body(Base64.getEncoder().encode(Files.readAllBytes(catPicture)));
    } catch (IOException e) {
      log.error("Image not found", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }
}
