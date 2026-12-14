/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.tracks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.owasp.webgoat.container.session.Course;
import org.owasp.webgoat.container.tracks.TrackController.ChooseTrack;
import org.owasp.webgoat.container.tracks.TrackController.ImportError;
import org.owasp.webgoat.container.tracks.TrackController.ImportResult;
import org.owasp.webgoat.container.users.UserRepository;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.owasp.webgoat.lessons.promptinjection.PromptInjection;
import org.owasp.webgoat.lessons.sqlinjection.introduction.SqlInjection;
import org.owasp.webgoat.lessons.xss.CrossSiteScripting;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class TrackControllerTest {

  @Mock private UserRepository userRepository;
  @Mock private ImportedTrackRepository importedTracks;
  private TrackController controller;
  private final WebGoatUser user = new WebGoatUser("student", "password");

  @BeforeEach
  void setup() {
    var course =
        new Course(List.of(new SqlInjection(), new CrossSiteScripting(), new PromptInjection()));
    controller = new TrackController(new Tracks(course), userRepository, importedTracks);
  }

  private static MockMultipartFile file(String yaml) {
    return new MockMultipartFile(
        "file", "path.yaml", "application/yaml", yaml.getBytes(StandardCharsets.UTF_8));
  }

  @Test
  @DisplayName("a new user follows no track and sees every lesson")
  void noTrackByDefault() {
    when(userRepository.findByUsername("student")).thenReturn(user);

    var response = controller.tracks("student");

    assertThat(response.current()).isNull();
    assertThat(response.chosen()).isFalse();
    assertThat(response.tracks())
        .extracting(Track::id)
        .containsExactly(Tracks.FIRST_STEPS, Tracks.DEVELOPER, Tracks.AI);
  }

  @Test
  @DisplayName("choosing a track stores it with the user")
  void chooseTrack() {
    when(userRepository.findByUsername("student")).thenReturn(user);

    var response = controller.choose("student", new ChooseTrack(Tracks.DEVELOPER));

    assertThat(response.getStatusCode().value()).isEqualTo(204);
    assertThat(user.getTrack()).isEqualTo(Tracks.DEVELOPER);
    assertThat(user.isTrackChosen()).isTrue();
    verify(userRepository).save(user);
    assertThat(controller.tracks("student").current()).isEqualTo(Tracks.DEVELOPER);
  }

  @Test
  @DisplayName("choosing no track goes back to every lesson")
  void chooseEveryLesson() {
    user.setTrack(Tracks.AI);
    when(userRepository.findByUsername("student")).thenReturn(user);

    controller.choose("student", new ChooseTrack(null));

    assertThat(user.getTrack()).isNull();
    assertThat(user.isTrackChosen()).isTrue();
    assertThat(controller.tracks("student").chosen()).isTrue();
  }

  @Test
  @DisplayName("an unknown track is refused and nothing is stored")
  void unknownTrack() {
    var response = controller.choose("student", new ChooseTrack("does-not-exist"));

    assertThat(response.getStatusCode().value()).isEqualTo(400);
    verify(userRepository, never()).save(any());
  }

  @Test
  @DisplayName("a stored track that no longer exists shows every lesson")
  void removedTrack() {
    user.setTrack("removed-track");
    when(userRepository.findByUsername("student")).thenReturn(user);

    assertThat(controller.tracks("student").current()).isNull();
  }

  @Test
  @DisplayName("importing a file stores the path, leaving out lessons this WebGoat does not have")
  void importFile() {
    var response =
        controller.importTrack(
            "student",
            file(
                """
                title: Team workshop
                lessons: [SqlInjection, LessonFromTheFuture, PromptInjection]
                """));

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    var result = (ImportResult) response.getBody();
    assertThat(result.track().title()).isEqualTo("Team workshop");
    assertThat(result.track().imported()).isTrue();
    assertThat(result.track().id()).startsWith(ImportedTrack.ID_PREFIX);
    assertThat(result.track().lessons()).containsExactly("SqlInjection", "PromptInjection");
    assertThat(result.unknownLessons()).containsExactly("LessonFromTheFuture");
    verify(importedTracks).save(any(ImportedTrack.class));
  }

  @Test
  @DisplayName("importing a file with the same title again replaces the path")
  void importReplaces() {
    var existing =
        new ImportedTrack("student", new TrackFile("Team workshop", null, List.of("SqlInjection")));
    when(importedTracks.findByUsernameAndTitle("student", "Team workshop"))
        .thenReturn(Optional.of(existing));

    var response =
        controller.importTrack(
            "student", file("title: Team workshop\nlessons: [CrossSiteScripting]"));

    var result = (ImportResult) response.getBody();
    assertThat(result.track().id()).isEqualTo(existing.getId());
    assertThat(existing.lessonIds()).containsExactly("CrossSiteScripting");
    verify(importedTracks).save(existing);
  }

  @Test
  @DisplayName("a file that is not a path is refused with the reason")
  void importInvalid() {
    var response = controller.importTrack("student", file("lessons: [SqlInjection]"));

    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(((ImportError) response.getBody()).error()).isEqualTo("title");
    verify(importedTracks, never()).save(any());
  }

  @Test
  @DisplayName("a file without a lesson this WebGoat has is refused")
  void importNoKnownLessons() {
    var response =
        controller.importTrack("student", file("title: Elsewhere\nlessons: [NotALesson]"));

    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(((ImportError) response.getBody()).error()).isEqualTo("no.known.lessons");
  }

  @Test
  @DisplayName("an imported path is listed and can be followed")
  void followImported() {
    var imported =
        new ImportedTrack(
            "student", new TrackFile("Team workshop", "Monday", List.of("PromptInjection")));
    when(importedTracks.findByUsernameOrderByTitle("student")).thenReturn(List.of(imported));
    when(importedTracks.findByUsernameAndId("student", imported.getId()))
        .thenReturn(Optional.of(imported));
    when(userRepository.findByUsername("student")).thenReturn(user);

    controller.choose("student", new ChooseTrack(imported.getId()));
    var response = controller.tracks("student");

    assertThat(response.current()).isEqualTo(imported.getId());
    assertThat(response.tracks()).extracting(Track::title).contains("Team workshop");
  }

  @Test
  @DisplayName("another user's imported path cannot be followed")
  void otherUsersPath() {
    var response =
        controller.choose("student", new ChooseTrack(ImportedTrack.ID_PREFIX + "someone-else"));

    assertThat(response.getStatusCode().value()).isEqualTo(400);
  }
}
