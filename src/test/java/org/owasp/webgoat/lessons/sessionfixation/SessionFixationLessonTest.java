/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sessionfixation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.owasp.webgoat.lessons.sessionfixation.SessionFixationPortal.LoginOutcome;
import org.owasp.webgoat.lessons.sessionfixation.SessionFixationPortal.PortalOutcome;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class SessionFixationLessonTest extends LessonTest {

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final Pattern SESSION_ID =
      Pattern.compile("<code class=[^>]*>([A-Za-z0-9_-]{32})<");

  @Autowired private SessionFixationPortal portalStore;

  private JsonNode submit(String path, String... params) throws Exception {
    MockHttpServletRequestBuilder request = post(path);
    for (int i = 0; i < params.length; i += 2) {
      request.param(params[i], params[i + 1]);
    }
    var body =
        mockMvc
            .perform(request)
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JSON.readTree(body);
  }

  private static String feedback(JsonNode result) {
    return result.get("feedback").asText();
  }

  private static boolean solved(JsonNode result) {
    return result.get("lessonCompleted").asBoolean();
  }

  private String start() throws Exception {
    var result = submit("/SessionFixation/start");
    assertThat(solved(result)).isFalse();
    assertThat(result.get("attemptWasMade").asBoolean()).isFalse();
    var matcher = SESSION_ID.matcher(result.get("output").asText());
    assertThat(matcher.find()).as("start output: %s", result.get("output").asText()).isTrue();
    return matcher.group(1);
  }

  @Test
  void attackerReusesTheSessionIdTheVictimSignedInWith() throws Exception {
    var sid = start();
    assertThat(sid).matches("[A-Za-z0-9_-]{32}");

    var beforeLogin = submit("/SessionFixation/portal", "sid", sid);
    assertThat(solved(beforeLogin)).isFalse();
    assertThat(feedback(beforeLogin)).contains("still anonymous");

    var victim = submit("/SessionFixation/victim/login", "sid", sid);
    assertThat(solved(victim)).isFalse();
    assertThat(feedback(victim)).contains("Alice followed the link and signed in");
    assertThat(victim.get("output").asText()).contains("Victim browser", "Alice Morgan", sid);

    var attacker = submit("/SessionFixation/portal", "sid", sid);
    assertThat(solved(attacker)).isTrue();
    assertThat(feedback(attacker)).contains("now signed in as Alice");
    assertThat(attacker.get("output").asText())
        .contains(
            "Attacker browser",
            "Alice Morgan",
            SessionFixationPortal.VICTIM_ACCOUNT,
            sid);
  }

  @Test
  void unknownAndBlankSessionIdsAreRefused() throws Exception {
    var unknown = submit("/SessionFixation/victim/login", "sid", "not-a-session");
    assertThat(solved(unknown)).isFalse();
    assertThat(feedback(unknown)).contains("does not know that session ID");

    var blank = submit("/SessionFixation/portal", "sid", "   ");
    assertThat(solved(blank)).isFalse();
    assertThat(feedback(blank)).contains("Paste the session ID");

    var missing = submit("/SessionFixation/portal");
    assertThat(solved(missing)).isFalse();
    assertThat(feedback(missing)).contains("Paste the session ID");
  }

  @Test
  void signingTheVictimInTwiceKeepsTheSameSession() throws Exception {
    var sid = start();
    submit("/SessionFixation/victim/login", "sid", sid);

    var again = submit("/SessionFixation/victim/login", "sid", sid);
    assertThat(solved(again)).isFalse();
    assertThat(feedback(again)).contains("already signed in");

    assertThat(solved(submit("/SessionFixation/portal", "sid", sid))).isTrue();
  }

  @Test
  void eachLearnerHasASeparatePortal() {
    var attackerSid = portalStore.forUser("alice").startAnonymousSession();
    var bob = portalStore.forUser("bob");

    assertThat(bob.loginAsVictim(attackerSid).outcome()).isEqualTo(LoginOutcome.UNKNOWN_SESSION);
    assertThat(bob.openPortal(attackerSid).outcome()).isEqualTo(PortalOutcome.UNKNOWN_SESSION);
    assertThat(bob.sessionCount()).isZero();
  }

  @Test
  void storeKeepsAtMostMaxSessionsAndEvictsTheOldest() {
    var portal = portalStore.forUser("bounded-user");
    var ids = new ArrayList<String>();
    for (int i = 0; i < SessionFixationPortal.MAX_SESSIONS + 4; i++) {
      ids.add(portal.startAnonymousSession());
    }

    assertThat(portal.sessionCount()).isEqualTo(SessionFixationPortal.MAX_SESSIONS);
    assertThat(ids).doesNotHaveDuplicates();
    for (int i = 0; i < 4; i++) {
      assertThat(portal.hasSession(ids.get(i))).isFalse();
    }
    assertThat(portal.hasSession(ids.get(4))).isTrue();
    assertThat(portal.hasSession(ids.getLast())).isTrue();
  }

  @Test
  void fixNeedsBothANewSessionIdAtLoginAndCookieOnlyIds() throws Exception {
    assertThat(solved(fix("A", "B"))).isTrue();
    assertThat(feedback(fix("A"))).contains("Not quite");
    assertThat(feedback(fix("B"))).contains("Not quite");
    assertThat(feedback(fix("A", "B", "C"))).contains("Longer random");
    assertThat(feedback(fix("A", "B", "D"))).contains("Encrypting");
    assertThat(feedback(fix("A", "B", "E"))).contains("HttpOnly, Secure and SameSite");
    assertThat(feedback(fix("A", "B", "F"))).contains("Keeping the session ID unchanged");
    assertThat(solved(fix())).isFalse();
  }

  private JsonNode fix(String... choices) throws Exception {
    MockHttpServletRequestBuilder request = post("/SessionFixation/fix");
    for (var choice : choices) {
      request.param("fix", choice);
    }
    var body =
        mockMvc
            .perform(request)
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JSON.readTree(body);
  }

  @Test
  void quiz() throws Exception {
    var result =
        submit(
            "/SessionFixation/quiz",
            "question_0_solution",
            "1",
            "question_1_solution",
            "2",
            "question_2_solution",
            "1",
            "question_3_solution",
            "2");
    assertThat(solved(result)).isTrue();
  }
}
