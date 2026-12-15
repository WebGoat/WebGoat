/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.tracks;

import java.util.List;

/**
 * A path through the lessons. With a track chosen, the menu shows only its lessons, in this order.
 * A track only changes the menu: every lesson stays reachable by its link.
 *
 * <p>A built-in track has label keys for its texts; a track imported from a file has the text
 * itself, and no detail and no level.
 *
 * @param id stable id, stored with the user
 * @param title label key of the name, or the name of an imported track
 * @param description label key of the one-line pitch on the card, or the text of an imported track
 * @param detail label key of the sentence that explains the track once it is picked
 * @param level label key of the level the track is for
 * @param lessons ids of the lessons ({@link org.owasp.webgoat.container.lessons.Lesson#getId()}),
 *     in order
 * @param imported whether the track was imported from a file
 */
public record Track(
    String id,
    String title,
    String description,
    String detail,
    String level,
    List<String> lessons,
    boolean imported) {

  static Track fromImport(ImportedTrack track, List<String> lessons) {
    return new Track(
        track.getId(), track.getTitle(), track.getDescription(), null, null, lessons, true);
  }
}
