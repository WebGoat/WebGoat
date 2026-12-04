/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.xxe;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.users.WebGoatUser;

class CommentsCacheTest {

  // The comments are shared by the whole application, so every test uses its own users and texts.
  private final CommentsCache cache = new CommentsCache();
  private final WebGoatUser alice = user();
  private final WebGoatUser bob = user();

  private static WebGoatUser user() {
    return new WebGoatUser("user-" + UUID.randomUUID(), "password");
  }

  private final String id = UUID.randomUUID().toString();

  private Comment comment(String text) {
    return new Comment(null, null, text(text));
  }

  private String text(String text) {
    return text + " " + id;
  }

  private static List<String> texts(CommentsCache.Comments comments) {
    return comments.stream().map(Comment::getText).toList();
  }

  @Test
  @DisplayName("a reset by another user keeps the comments everyone sees")
  void resetByAnotherUser() {
    cache.addComment(comment("for everyone"), alice, true);

    cache.reset(bob);

    assertThat(texts(cache.getComments(alice))).contains(text("for everyone"));
    assertThat(texts(cache.getComments(bob))).contains(text("for everyone"));
  }

  @Test
  @DisplayName("a reset removes the user's own comments and keeps the default comments")
  void resetOwnComments() {
    cache.addComment(comment("for everyone"), alice, true);
    cache.addComment(comment("only for alice"), alice, false);

    cache.reset(alice);

    assertThat(texts(cache.getComments(alice)))
        .doesNotContain(text("for everyone"), text("only for alice"))
        .contains("Silly cat....", "Lol!! :-).");
  }

  @Test
  @DisplayName("a user's private comments add up and only that user sees them")
  void privateComments() {
    cache.addComment(comment("first"), alice, false);
    cache.addComment(comment("second"), alice, false);

    assertThat(texts(cache.getComments(alice))).contains(text("first"), text("second"));
    assertThat(texts(cache.getComments(bob))).doesNotContain(text("first"), text("second"));
  }
}
