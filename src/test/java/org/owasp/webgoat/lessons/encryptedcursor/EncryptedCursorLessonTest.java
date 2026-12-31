/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.encryptedcursor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.owasp.webgoat.lessons.encryptedcursor.CursorFixAssignment.Bound;
import org.owasp.webgoat.lessons.encryptedcursor.CursorFixAssignment.KeyAndNonce;
import org.owasp.webgoat.lessons.encryptedcursor.CursorFixAssignment.PermissionCheck;
import org.owasp.webgoat.lessons.encryptedcursor.CursorFixAssignment.Settings;
import org.owasp.webgoat.lessons.encryptedcursor.HelpDesk.Desk;
import org.owasp.webgoat.lessons.encryptedcursor.HelpDesk.Stage;
import org.owasp.webgoat.lessons.encryptedcursor.OwnAssistantCheck.Keys;
import org.owasp.webgoat.lessons.encryptedcursor.OwnAssistantCheck.Verdict;
import org.owasp.webgoat.lessons.encryptedcursor.TicketSearch.Cursor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.ResultActions;

class EncryptedCursorLessonTest extends LessonTest {

  @Autowired private HelpDesk helpDesk;
  private Desk desk;

  @BeforeEach
  void desk() {
    desk = helpDesk.forUser(SecurityContextHolder.getContext().getAuthentication().getName());
  }

  private String search(String stage, String text, int size, String cursor) throws Exception {
    return mockMvc
        .perform(
            get("/EncryptedCursor/{stage}/tickets/search", stage)
                .param("q", text)
                .param("size", String.valueOf(size))
                .param("cursor", cursor))
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString();
  }

  private static String next(String json) {
    return JsonPath.read(json, "$.next");
  }

  private ResultActions submit(String assignment, String title) throws Exception {
    return mockMvc.perform(post("/EncryptedCursor/" + assignment).param("title", title));
  }

  private ResultActions fix(String check, String nonce, String bound) throws Exception {
    return mockMvc.perform(
        post("/EncryptedCursor/fix")
            .param("check", check)
            .param("nonce", nonce)
            .param("bound", bound));
  }

  @Test
  void firstPageMissesTheHiddenTicketAndItsCursorContainsTheTitle() throws Exception {
    String page = search("plain", "", 3, "");

    assertThat(JsonPath.<List<Integer>>read(page, "$.items[*].id")).containsExactly(1, 2);
    String cursor =
        new String(Base64.getUrlDecoder().decode(next(page)), StandardCharsets.UTF_8);
    assertThat(cursor)
        .isEqualTo("{\"after\":\"%s\",\"id\":3}".formatted(desk.hiddenTitle(Stage.PLAIN)));
    submit("plain", desk.hiddenTitle(Stage.PLAIN))
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }

  @ParameterizedTest
  @ValueSource(strings = {"plain", "nonce", "sealed"})
  void pagingReturnsEveryReadableTicketOnce(String stage) throws Exception {
    List<Integer> ids = new ArrayList<>();
    String cursor = "";
    while (cursor != null) {
      String page = search(stage, "", 3, cursor);
      ids.addAll(JsonPath.<List<Integer>>read(page, "$.items[*].id"));
      cursor = next(page);
    }
    assertThat(ids).containsExactly(1, 2, 4, 5, 6, 7, 9);
  }

  @ParameterizedTest
  @ValueSource(strings = {"plain", "nonce", "sealed"})
  void rejectsACursorItDidNotIssue(String stage) throws Exception {
    for (String cursor : List.of("%%%", "AAAA", "A".repeat(80))) {
      mockMvc
          .perform(get("/EncryptedCursor/{stage}/tickets/search", stage).param("cursor", cursor))
          .andExpect(status().isBadRequest());
    }
  }

  @Test
  void rejectsUnknownVersionsAndLargePages() throws Exception {
    mockMvc
        .perform(get("/EncryptedCursor/other/tickets/search"))
        .andExpect(status().isNotFound());
    mockMvc
        .perform(get("/EncryptedCursor/plain/tickets/search").param("size", "11"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void aRepeatedNonceRevealsTheHiddenTitle() throws Exception {
    // The same key and nonce for both cursors, so the test does not depend on chance.
    byte[] key = CursorCodec.randomBytes(CursorCodec.KEY_BYTES);
    byte[] nonce = CursorCodec.shortRandomNonce();
    String hiddenTitle = desk.hiddenTitle(Stage.NONCE);
    byte[] ownText = CursorCodec.plaintext(new Cursor("a".repeat(80), HelpDesk.OWN_TICKET_ID));
    byte[] own = CursorCodec.encrypt(key, nonce, ownText, "");
    byte[] hidden = CursorCodec.encrypt(key, nonce, CursorCodec.plaintext(new Cursor(hiddenTitle, 3)), "");

    byte[] text = new byte[hidden.length - CursorCodec.TAG_BYTES];
    for (int i = 0; i < text.length; i++) {
      text[i] = (byte) (ownText[i] ^ own[i] ^ hidden[i]);
    }

    assertThat(new String(text, StandardCharsets.UTF_8))
        .isEqualTo("{\"after\":\"%s\",\"id\":3}".formatted(hiddenTitle));
    submit("nonce", hiddenTitle).andExpect(jsonPath("$.lessonCompleted", is(true)));
  }

  @Test
  void onlyThreeNonceBytesOfTheSecondVersionChange() throws Exception {
    byte[] first = Base64.getUrlDecoder().decode(next(search("nonce", "", 1, "")));
    byte[] second = Base64.getUrlDecoder().decode(next(search("nonce", "", 1, "")));

    assertThat(Arrays.copyOf(first, 9)).isEqualTo(Arrays.copyOf(second, 9));
    assertThat(first).isNotEqualTo(second);
  }

  @Test
  void learnerCanPutTheirOwnTitleInACursor() throws Exception {
    String title = "My own ticket ".repeat(6).trim();
    mockMvc
        .perform(post("/EncryptedCursor/own-ticket").param("title", title))
        .andExpect(jsonPath("$.id", is(9)));

    String page = search("plain", title, 1, "");
    assertThat(new String(Base64.getUrlDecoder().decode(next(page)), StandardCharsets.UTF_8))
        .contains(title);
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "say \"hi\"", "<b>bold</b>", "back\\slash"})
  void ownTitleCannotBreakTheCursorFormat(String title) throws Exception {
    mockMvc
        .perform(post("/EncryptedCursor/own-ticket").param("title", title))
        .andExpect(status().isBadRequest());
  }

  @Test
  void hiddenTitleCanBeGuessedThroughTheNextCursor() throws Exception {
    String characters = "abcdefghijklmnopqrstuvwxyz0123456789 :";
    String known = "confidential: ";
    int length;
    do {
      length = known.length();
      for (char c : characters.toCharArray()) {
        if (next(search("sealed", known + c, 1, "")) != null) {
          known += c;
          break;
        }
      }
    } while (known.length() > length);

    assertThat(known).isEqualToIgnoringCase(desk.hiddenTitle(Stage.SEALED));
    submit("sealed", known).andExpect(jsonPath("$.lessonCompleted", is(true)));
  }

  @Test
  void everyAssignmentNeedsItsOwnTitle() throws Exception {
    submit("sealed", desk.hiddenTitle(Stage.PLAIN))
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(
            jsonPath("$.feedback", is(messages.getMessage("encryptedcursor.title.other"))));
    submit("nonce", "Confidential")
        .andExpect(
            jsonPath("$.feedback", is(messages.getMessage("encryptedcursor.nonce.failure"))));
  }

  @Test
  void aCursorOfAnotherUserIsRejected() {
    byte[] key = CursorCodec.randomBytes(CursorCodec.KEY_BYTES);
    String cursor = CursorCodec.keyPerCursor(key, "you").encode(new Cursor("Fish", 6));

    assertThat(CursorCodec.keyPerCursor(key, "you").decode(cursor)).contains(new Cursor("Fish", 6));
    assertThat(CursorCodec.keyPerCursor(key, "tom").decode(cursor)).isEmpty();
  }

  @Test
  void exactlyOneCombinationOfSettingsPassesAllTestCases() {
    List<Settings> passing = new ArrayList<>();
    for (PermissionCheck check : PermissionCheck.values()) {
      for (KeyAndNonce nonce : KeyAndNonce.values()) {
        for (Bound bound : Bound.values()) {
          Settings settings = new Settings(check, nonce, bound);
          if (CursorFixAssignment.run(settings).stream().allMatch(r -> r.passed())) {
            passing.add(settings);
          }
        }
      }
    }
    assertThat(passing)
        .containsExactly(
            new Settings(PermissionCheck.IN_QUERY, KeyAndNonce.KEY_PER_CURSOR, Bound.YES));
  }

  @ParameterizedTest
  @CsvSource({
    "'',KEY_PER_CURSOR,YES,incomplete",
    "AFTER_PAGE,KEY_PER_CURSOR,YES,check",
    "IN_QUERY,SHORT_RANDOM,YES,short",
    "IN_QUERY,COUNTER,YES,counter",
    "IN_QUERY,HASH,YES,hash",
    "IN_QUERY,RANDOM_12,YES,limit",
    "IN_QUERY,KEY_PER_CURSOR,NO,bound"
  })
  void wrongSettingsExplainTheProblem(String check, String nonce, String bound, String feedback)
      throws Exception {
    fix(check, nonce, bound)
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(
            jsonPath("$.feedback", is(messages.getMessage("encryptedcursor.fix." + feedback))));
  }

  @Test
  void rightSettingsSolveTheFixAssignment() throws Exception {
    fix("IN_QUERY", "KEY_PER_CURSOR", "YES")
        .andExpect(jsonPath("$.lessonCompleted", is(true)))
        .andExpect(jsonPath("$.output", containsString("Tom cannot use your cursor")));
  }

  @ParameterizedTest
  @CsvSource({
    "yes,yes,no,yes,repeats,NOT_ENCRYPTED,LEAKS,3",
    "no,yes,no,no,always different,ONE_KEY,CAUSE_REMAINS,3",
    "no,yes,no,no,always different,KEY_PER_CURSOR,CAUSE_REMAINS,2",
    "no,yes,no,no,repeats,ONE_KEY,CAUSE_REMAINS,4",
    "no,no,yes,yes,repeats,NOT_ENCRYPTED,CORRECT,0"
  })
  void explainsTheReportOfTheOwnAssistant(
      String inCursor,
      String guessed,
      String full,
      String readable,
      String start,
      Keys keys,
      Verdict verdict,
      int findings) {
    String report =
        "hiddenTitleInCursor=%s\r\nhiddenTitleCanBeGuessed=%s\r\npageIsFull=%s\r\ncursorReadable=%s\r\ncursorStart=%s\r\n"
            .formatted(inCursor, guessed, full, readable, start);

    var result = OwnAssistantCheck.explain(report, keys);

    assertThat(result.verdict()).isEqualTo(verdict);
    assertThat(result.findings()).hasSize(findings);
  }

  @Test
  void anIncompleteReportGetsNoVerdict() throws Exception {
    mockMvc
        .perform(post("/EncryptedCursor/own-assistant").param("report", "pageIsFull=yes"))
        .andExpect(jsonPath("$.verdict", is("NO_REPORT")))
        .andExpect(jsonPath("$.findings", hasSize(0)));
  }

  @Test
  void downloadContainsTheProjectTheTicketsAndTheCheck() throws Exception {
    byte[] zip =
        mockMvc
            .perform(get("/EncryptedCursor/petbuddy-tickets.zip"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsByteArray();
    List<String> names = new ArrayList<>();
    try (var in = new ZipInputStream(new ByteArrayInputStream(zip))) {
      for (var entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
        names.add(entry.getName());
      }
    }
    assertThat(names)
        .contains(
            "petbuddy-tickets-check/README.md",
            "petbuddy-tickets-check/check/CursorCheck.java",
            "petbuddy-tickets-check/petbuddy-tickets/pom.xml",
            "petbuddy-tickets-check/tickets/ticket-1-close-the-leak.md");
  }

  @Test
  void resetGivesNewHiddenTitles() throws Exception {
    helpDesk.initialize(
        (WebGoatUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal());

    assertThat(next(search("plain", "", 3, "")))
        .isNotEqualTo(CursorCodec.plain().encode(new Cursor(desk.hiddenTitle(Stage.PLAIN), 3)));
  }
}
