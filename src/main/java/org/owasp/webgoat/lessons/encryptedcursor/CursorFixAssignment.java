/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.encryptedcursor;

import static org.owasp.webgoat.container.assignments.AttackResultBuilder.failed;
import static org.owasp.webgoat.container.assignments.AttackResultBuilder.success;
import static org.springframework.web.util.HtmlUtils.htmlEscape;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.owasp.webgoat.container.assignments.AssignmentEndpoint;
import org.owasp.webgoat.container.assignments.AssignmentHints;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.lessons.encryptedcursor.TicketSearch.Page;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Assignment 4: choose how the search checks permissions and protects its cursor. The test cases run
 * the search and the encryption with the chosen settings.
 */
@RestController
@AssignmentHints({
  "encryptedcursor.fix.hint1",
  "encryptedcursor.fix.hint2",
  "encryptedcursor.fix.hint3"
})
public class CursorFixAssignment implements AssignmentEndpoint {

  enum PermissionCheck {
    AFTER_PAGE,
    IN_QUERY
  }

  enum KeyAndNonce {
    SHORT_RANDOM,
    COUNTER,
    HASH,
    RANDOM_12,
    KEY_PER_CURSOR
  }

  enum Bound {
    NO,
    YES
  }

  record Settings(PermissionCheck check, KeyAndNonce nonce, Bound bound) {}

  record TestCase(String name, boolean passed, String note, String feedback) {}

  /** Enough cursors to repeat a nonce with 3 random bytes: the chance that none repeats is 2e-12. */
  static final int CURSORS = 30_000;

  static final double CURSORS_PER_YEAR = 1_000d * 60 * 60 * 24 * 365;

  /** With random nonces, NIST SP 800-38D allows at most this many encryptions with one key. */
  static final double MAX_CURSORS_PER_KEY = Math.pow(2, 32);

  private static final String HIDDEN_TITLE = "Confidential: board meeting";

  @PostMapping("/EncryptedCursor/fix")
  public AttackResult fix(
      @RequestParam(defaultValue = "") String check,
      @RequestParam(defaultValue = "") String nonce,
      @RequestParam(defaultValue = "") String bound) {
    Settings settings;
    try {
      settings =
          new Settings(
              PermissionCheck.valueOf(check), KeyAndNonce.valueOf(nonce), Bound.valueOf(bound));
    } catch (IllegalArgumentException e) {
      return failed(this).feedback("encryptedcursor.fix.incomplete").build();
    }
    List<TestCase> results = run(settings);
    String output = render(results);
    return results.stream()
        .filter(r -> !r.passed())
        .findFirst()
        .map(r -> failed(this).feedback(r.feedback()).output(output).build())
        .orElseGet(() -> success(this).feedback("encryptedcursor.fix.success").output(output).build());
  }

  static List<TestCase> run(Settings settings) {
    return List.of(
        hiddenTicketNotInCursor(settings),
        hiddenMatchLooksLikeNoMatch(settings),
        nonceNeverRepeats(settings),
        staysWithinKeyLimit(settings),
        otherUserCannotUseCursor(settings));
  }

  private static TestCase hiddenTicketNotInCursor(Settings settings) {
    Page page = search(settings, "", 3);
    boolean passed = !HIDDEN_TITLE.equals(page.next().after());
    return new TestCase(
        "The cursor holds only a ticket the user may read",
        passed,
        passed
            ? "the last ticket on the page is one the user can see"
            : "the cursor holds the hidden title, and only the encryption keeps it secret",
        "encryptedcursor.fix.check");
  }

  private static TestCase hiddenMatchLooksLikeNoMatch(Settings settings) {
    boolean passed =
        search(settings, "Confidential: b", 1).equals(search(settings, "Confidential: x", 1));
    return new TestCase(
        "A search that matches only a hidden ticket looks the same as a search without a match",
        passed,
        passed
            ? "both are an empty page without a next cursor"
            : "the hidden match returns an empty page with a next cursor",
        "encryptedcursor.fix.check");
  }

  private static TestCase nonceNeverRepeats(Settings settings) {
    int repeatedAt = firstRepeat(settings.nonce());
    String note =
        settings.nonce() == KeyAndNonce.KEY_PER_CURSOR
            ? "every cursor has its own key"
            : "no key and nonce were used twice";
    return new TestCase(
        "No key and nonce are used twice for 30,000 cursors, with a restart halfway",
        repeatedAt < 0,
        repeatedAt < 0 ? note : "cursor %,d repeats an earlier nonce".formatted(repeatedAt),
        switch (settings.nonce()) {
          case COUNTER -> "encryptedcursor.fix.counter";
          case HASH -> "encryptedcursor.fix.hash";
          default -> "encryptedcursor.fix.short";
        });
  }

  private static TestCase staysWithinKeyLimit(Settings settings) {
    boolean passed =
        settings.nonce() == KeyAndNonce.KEY_PER_CURSOR || CURSORS_PER_YEAR <= MAX_CURSORS_PER_KEY;
    return new TestCase(
        "After a year with 1,000 searches a second, no key made more than 2^32 cursors",
        passed,
        passed
            ? "a key makes one cursor"
            : "one key made 31.5 billion cursors, and it passed the limit after 50 days",
        "encryptedcursor.fix.limit");
  }

  private static TestCase otherUserCannotUseCursor(Settings settings) {
    byte[] key = CursorCodec.randomBytes(CursorCodec.KEY_BYTES);
    byte[] nonce = CursorCodec.randomBytes(CursorCodec.NONCE_BYTES);
    boolean bound = settings.bound() == Bound.YES;
    byte[] cursor =
        CursorCodec.encrypt(key, nonce, new byte[] {1}, bound ? "you, all tickets" : "");
    boolean passed =
        CursorCodec.decrypt(key, nonce, cursor, bound ? "Tom, all tickets" : "").isEmpty();
    return new TestCase(
        "Tom cannot use your cursor",
        passed,
        passed ? "decryption fails for another user" : "the server accepts your cursor from Tom",
        "encryptedcursor.fix.bound");
  }

  private static Page search(Settings settings, String text, int size) {
    return TicketSearch.search(
        HelpDesk.sampleTickets(HIDDEN_TITLE),
        HelpDesk::mayRead,
        text,
        null,
        size,
        settings.check() == PermissionCheck.IN_QUERY);
  }

  /** The number of the first cursor that repeats a key and nonce, or -1. */
  private static int firstRepeat(KeyAndNonce choice) {
    Set<ByteBuffer> used = new HashSet<>();
    for (int i = 0; i < CURSORS; i++) {
      byte[] value =
          switch (choice) {
            case SHORT_RANDOM -> CursorCodec.shortRandomNonce();
            // The counter is in memory, so it starts at 0 again after the restart.
            case COUNTER ->
                ByteBuffer.allocate(CursorCodec.NONCE_BYTES).putInt(8, i % (CURSORS / 2)).array();
            case HASH -> hash("you, all tickets");
            case RANDOM_12 -> CursorCodec.randomBytes(CursorCodec.NONCE_BYTES);
            // The nonce is fixed here and the salt decides the key.
            case KEY_PER_CURSOR -> CursorCodec.randomBytes(CursorCodec.SALT_BYTES);
          };
      if (!used.add(ByteBuffer.wrap(value))) {
        return i + 1;
      }
    }
    return -1;
  }

  private static byte[] hash(String text) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
      return Arrays.copyOf(digest, CursorCodec.NONCE_BYTES);
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException(e);
    }
  }

  private static String render(List<TestCase> results) {
    var html = new StringBuilder("<table class=\"table table-sm ec-results\"><thead><tr>");
    html.append("<th>Test case</th><th>Result</th><th>Why</th></tr></thead><tbody>");
    for (TestCase result : results) {
      html.append("<tr class=\"")
          .append(result.passed() ? "ec-pass" : "ec-fail")
          .append("\"><td>")
          .append(htmlEscape(result.name()))
          .append("</td><td>")
          .append(result.passed() ? "passed" : "failed")
          .append("</td><td>")
          .append(htmlEscape(result.note()))
          .append("</td></tr>");
    }
    return html.append("</tbody></table>").toString();
  }
}
