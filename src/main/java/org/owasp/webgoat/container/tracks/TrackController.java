/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.tracks;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.AllArgsConstructor;
import org.owasp.webgoat.container.CurrentUsername;
import org.owasp.webgoat.container.tracks.TrackFile.InvalidTrackFile;
import org.owasp.webgoat.container.users.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** The tracks, the one the user follows, and the import of a track from a file. */
@RestController
@AllArgsConstructor
public class TrackController {

  public static final String URL_TRACKS = "/service/tracks";
  public static final String URL_CURRENT_TRACK = "/service/tracks/current";
  public static final String URL_IMPORT_TRACK = "/service/tracks/import";

  private final Tracks tracks;
  private final UserRepository userRepository;
  private final ImportedTrackRepository importedTracks;

  /**
   * @param current id of the track the user follows, or {@code null} for the full menu
   * @param chosen whether the user picked a track or every lesson; until then the start page asks
   * @param tracks the built-in tracks, then the ones the user imported
   * @param lessonTopics label key of the main topic of each lesson, by lesson id
   */
  public record TracksResponse(
      String current, boolean chosen, List<Track> tracks, Map<String, String> lessonTopics) {}

  /**
   * @param track id of the track to follow, or {@code null} for the full menu
   */
  public record ChooseTrack(String track) {}

  /**
   * @param track the imported track
   * @param unknownLessons lessons in the file that this WebGoat does not have; they are left out
   */
  public record ImportResult(Track track, List<String> unknownLessons) {}

  /**
   * @param error why the file was refused, see {@link InvalidTrackFile#code()}
   */
  public record ImportError(String error) {}

  @GetMapping(path = URL_TRACKS, produces = "application/json")
  public TracksResponse tracks(@CurrentUsername String username) {
    var user = userRepository.findByUsername(username);
    var current = user == null ? null : user.getTrack();
    var chosen = user != null && user.isTrackChosen();
    // A track that no longer exists falls back to the full menu.
    if (current != null && find(username, current).isEmpty()) {
      current = null;
    }
    return new TracksResponse(current, chosen, all(username), tracks.lessonTopics());
  }

  @PutMapping(path = URL_CURRENT_TRACK, consumes = "application/json")
  public ResponseEntity<Void> choose(
      @CurrentUsername String username, @RequestBody ChooseTrack choice) {
    var id = choice.track();
    if (id != null && find(username, id).isEmpty()) {
      return ResponseEntity.badRequest().build();
    }
    var user = userRepository.findByUsername(username);
    if (user == null) {
      return ResponseEntity.notFound().build();
    }
    user.setTrack(id);
    user.setTrackChosen(true);
    userRepository.save(user);
    return ResponseEntity.noContent().build();
  }

  /**
   * Imports a track from a file (see {@link TrackFile}). A track with the same title that the user
   * imported before is replaced, so a corrected file can be imported again.
   */
  @PostMapping(path = URL_IMPORT_TRACK, produces = "application/json")
  public ResponseEntity<?> importTrack(
      @CurrentUsername String username, @RequestParam("file") MultipartFile upload) {
    TrackFile file;
    try {
      if (upload.getSize() > TrackFile.MAX_BYTES) {
        throw new InvalidTrackFile("too.large");
      }
      file = TrackFile.parse(upload.getBytes());
    } catch (InvalidTrackFile e) {
      return ResponseEntity.badRequest().body(new ImportError(e.code()));
    } catch (IOException e) {
      return ResponseEntity.badRequest().body(new ImportError("not.yaml"));
    }
    var known = tracks.known(file.lessons());
    if (known.isEmpty()) {
      return ResponseEntity.badRequest().body(new ImportError("no.known.lessons"));
    }
    var unknown = new ArrayList<>(file.lessons());
    unknown.removeAll(known);

    var kept = new TrackFile(file.title(), file.description(), known);
    var imported =
        importedTracks
            .findByUsernameAndTitle(username, file.title())
            .map(
                existing -> {
                  existing.replaceWith(kept);
                  return existing;
                })
            .orElseGet(() -> new ImportedTrack(username, kept));
    importedTracks.save(imported);
    return ResponseEntity.ok(
        new ImportResult(Track.fromImport(imported, known), List.copyOf(unknown)));
  }

  private List<Track> all(String username) {
    var all = new ArrayList<>(tracks.all());
    importedTracks.findByUsernameOrderByTitle(username).stream()
        .map(track -> Track.fromImport(track, tracks.known(track.lessonIds())))
        .forEach(all::add);
    return all;
  }

  private Optional<Track> find(String username, String id) {
    if (id.startsWith(ImportedTrack.ID_PREFIX)) {
      return importedTracks
          .findByUsernameAndId(username, id)
          .map(track -> Track.fromImport(track, tracks.known(track.lessonIds())));
    }
    return tracks.find(id);
  }
}
