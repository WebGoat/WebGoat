/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.audienceconfusion;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

class AudienceConfusionLessonTest extends LessonTest {

  private static final String CONFIG =
      """
      spring:
        security:
          oauth2:
            resourceserver:
              jwt:
                issuer-uri: https://idp.webgoat.local
      """;

  @Autowired private MiniIdp idp;

  private String notesToken() throws Exception {
    var body =
        mockMvc
            .perform(post("/AudienceConfusion/idp/notes-login"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(body, "$.access_token");
  }

  private String tomsToken() throws Exception {
    var body =
        mockMvc
            .perform(get("/AudienceConfusion/notes/log"))
            .andReturn()
            .getResponse()
            .getContentAsString();
    String header = JsonPath.read(body, "$[0].authorization");
    return header.substring("Bearer ".length());
  }

  private ResultActions bankAccount(String token) throws Exception {
    return mockMvc.perform(
        post("/AudienceConfusion/bank/account").header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
  }

  private ResultActions transfer(String token, long amount) throws Exception {
    return mockMvc.perform(
        post("/AudienceConfusion/bank/transfer")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
            .param("amount", String.valueOf(amount)));
  }

  private ResultActions configure(String yaml) throws Exception {
    return mockMvc.perform(post("/AudienceConfusion/bank/config").param("config", yaml));
  }

  @Test
  void notesAcceptsItsOwnTokenAndRejectsABankToken() throws Exception {
    mockMvc
        .perform(
            post("/AudienceConfusion/notes/notes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + notesToken()))
        .andExpect(jsonPath("$.status", is(200)))
        .andExpect(jsonPath("$.user", is("test")));

    var bankToken = idp.mint("test", MiniIdp.BANK_AUDIENCE, "test");
    mockMvc
        .perform(
            post("/AudienceConfusion/notes/notes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + bankToken))
        .andExpect(jsonPath("$.status", is(401)))
        .andExpect(jsonPath("$.error", containsString("aud")));
  }

  @Test
  void bankAcceptsANotesTokenAndSolvesAssignmentOne() throws Exception {
    bankAccount(notesToken())
        .andExpect(jsonPath("$.lessonCompleted", is(true)))
        .andExpect(jsonPath("$.output", startsWith("HTTP 200 OK")))
        .andExpect(jsonPath("$.feedback", containsString("notes.webgoat.local")));
  }

  @Test
  void bankWithoutTokenOrWithGarbageAnswers401() throws Exception {
    mockMvc
        .perform(post("/AudienceConfusion/bank/account"))
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.output", containsString("401")));
    bankAccount("not.a.token")
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.output", containsString("401")));
  }

  @Test
  void bankStillChecksIssuerAndExpiry() throws Exception {
    var now = Instant.now();
    bankAccount(idp.mint("https://evil.example", "test", MiniIdp.NOTES_AUDIENCE, "test", now.plusSeconds(600)))
        .andExpect(jsonPath("$.output", containsString("401")));
    bankAccount(idp.mint(MiniIdp.ISSUER, "test", MiniIdp.NOTES_AUDIENCE, "test", now.minusSeconds(600)))
        .andExpect(jsonPath("$.output", containsString("401")));
  }

  @Test
  void tokenOfAnotherLearnerDoesNotCount() throws Exception {
    bankAccount(idp.mint("someone", MiniIdp.NOTES_AUDIENCE, "someone"))
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", containsString("another WebGoat user")));
  }

  @Test
  void transferWithOwnTokenComesFromOwnEmptyAccount() throws Exception {
    transfer(notesToken(), 100)
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.output", containsString("insufficient funds")));
  }

  @Test
  void transferWithTomsNotesTokenSolvesAssignmentTwo() throws Exception {
    transfer(tomsToken(), 5000).andExpect(jsonPath("$.lessonCompleted", is(false)));
    transfer(tomsToken(), 500)
        .andExpect(jsonPath("$.lessonCompleted", is(true)))
        .andExpect(jsonPath("$.output", containsString("Tom's balance: 500 WGC")));
  }

  @Test
  void issuerOnlyConfigIsStillVulnerable() throws Exception {
    configure(CONFIG)
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", containsString("Still vulnerable")));
  }

  @Test
  void wrongAudienceLocksEveryoneOut() throws Exception {
    configure(CONFIG + "          audiences: bank\n")
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", containsString("locked out")));
  }

  @Test
  void bothAudiencesAcceptTheNotesTokenAgain() throws Exception {
    configure(
            CONFIG
                + "          audiences:\n"
                + "            - https://bank.webgoat.local\n"
                + "            - https://notes.webgoat.local\n")
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", containsString("Notes audience too")));
  }

  @Test
  void missingIssuerLetsAnotherIssuerIn() throws Exception {
    configure(
            """
            spring:
              security:
                oauth2:
                  resourceserver:
                    jwt:
                      audiences: https://bank.webgoat.local
            """)
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", containsString("another issuer")));
  }

  @Test
  void wrongIssuerRejectsTheBanksOwnTokens() throws Exception {
    configure(CONFIG.replace("idp.webgoat.local", "idp.example") + "          audiences: https://bank.webgoat.local\n")
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.feedback", containsString("issuer does not match")));
  }

  @Test
  void bankAudienceSolvesAssignmentThree() throws Exception {
    configure(CONFIG + "          audiences:\n            - https://bank.webgoat.local\n")
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
    configure(CONFIG + "          audiences: https://bank.webgoat.local\n")
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }

  @Test
  void invalidOrOversizedConfigGivesAControlledError() throws Exception {
    configure("spring: [unclosed")
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.output", containsString("not valid YAML")));
    configure("other: value")
        .andExpect(jsonPath("$.output", containsString("resourceserver.jwt")));
    configure("x".repeat(BankConfigAssignment.MAX_CONFIG_LENGTH + 1))
        .andExpect(jsonPath("$.output", containsString("longer than")));
    configure("!!javax.script.ScriptEngineManager [!!java.net.URLClassLoader [[!!java.net.URL [\"http://x\"]]]]")
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.output", containsString("not valid YAML")));
  }

  @Test
  void quizWithCorrectAnswersSolvesTheLesson() throws Exception {
    mockMvc
        .perform(
            post("/AudienceConfusion/quiz")
                .param("question_0_solution", "2")
                .param("question_1_solution", "1")
                .param("question_2_solution", "3")
                .param("question_3_solution", "0"))
        .andExpect(jsonPath("$.lessonCompleted", is(true)));
  }
}
