/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.cryptography.postquantum;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.lessons.LessonName;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.owasp.webgoat.container.session.Course;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

class PostQuantumMigrationsTest extends LessonTest {

  @Autowired private Course course;

  @Test
  void assignmentsAreAttachedToTheLesson() {
    var lesson = course.getLessonByName(new LessonName("PostQuantumMigrations"));

    assertThat(lesson.getAssignments())
        .extracting(assignment -> assignment.getName())
        .containsExactlyInAnyOrder(
            "PostQuantumInventoryAssignment", "PostQuantumSigningAssignment", "PostQuantumQuiz");
  }

  @Test
  void lessonPageRenders() throws Exception {
    mockMvc
        .perform(get("/PostQuantumMigrations.lesson"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("Harvest now, decrypt later")))
        .andExpect(content().string(containsString("verdict_11")))
        .andExpect(content().string(containsString("X25519MLKEM768")))
        .andExpect(content().string(containsString("Agility is not")))
        .andExpect(content().string(containsString("alpine/openssl:3.5.10")))
        .andExpect(content().string(containsString("change process, never an incident")));
  }

  @Test
  void inventoryGivesCountsOnly() throws Exception {
    var answers = CryptoInventoryTest.correctAnswers();
    answers.remove("first_10");
    MockHttpServletRequestBuilder request = post("/crypto/pq/inventory");
    answers.forEach(request::param);

    mockMvc
        .perform(request)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.lessonCompleted").value(false))
        .andExpect(jsonPath("$.feedback").value(containsString("11 of 11 classifications")))
        .andExpect(jsonPath("$.feedback").value(containsString("10 of 11 migrate-first")));

    MockHttpServletRequestBuilder solved = post("/crypto/pq/inventory");
    CryptoInventoryTest.correctAnswers().forEach(solved::param);
    mockMvc
        .perform(solved)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.lessonCompleted").value(true));
  }

  @Test
  void signingNeedsAValidSignatureAndTheKeySize() throws Exception {
    var session = new MockHttpSession();
    String body =
        mockMvc
            .perform(get("/crypto/pq/getprivate").session(session))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    String pem = JsonPath.read(body, "$.privateKey");
    String challenge = JsonPath.read(body, "$.challenge");
    String signature = MlDsaChallengeTest.sign(MlDsaChallengeTest.readPem(pem), challenge);

    // The key stays the same for the session.
    mockMvc
        .perform(get("/crypto/pq/getprivate").session(session))
        .andExpect(jsonPath("$.challenge").value(challenge));

    mockMvc
        .perform(
            post("/crypto/pq/verify")
                .session(session)
                .param("signature", MlDsaChallengeTest.sign(MlDsaChallengeTest.readPem(pem), "other"))
                .param("publicKeySize", "1952"))
        .andExpect(jsonPath("$.lessonCompleted").value(false))
        .andExpect(jsonPath("$.feedback").value(containsString("does not verify")));

    mockMvc
        .perform(
            post("/crypto/pq/verify")
                .session(session)
                .param("signature", signature)
                .param("publicKeySize", "256"))
        .andExpect(jsonPath("$.lessonCompleted").value(false))
        .andExpect(jsonPath("$.feedback").value(containsString("size of the public key")));

    mockMvc
        .perform(
            post("/crypto/pq/verify")
                .session(session)
                .param("signature", signature)
                .param("publicKeySize", "1952"))
        .andExpect(jsonPath("$.lessonCompleted").value(true));
  }

  @Test
  void signingWithoutAKey() throws Exception {
    mockMvc
        .perform(post("/crypto/pq/verify").param("signature", "AAAA").param("publicKeySize", "1952"))
        .andExpect(jsonPath("$.lessonCompleted").value(false))
        .andExpect(jsonPath("$.feedback").value(containsString("No key")));
  }

  @Test
  void editorSignsWithTheKeyOfTheSession() throws Exception {
    var session = new MockHttpSession();
    var code =
        """
        var signer = Signature.getInstance("ML-DSA");
        signer.initSign(privateKey);
        signer.update(challenge.getBytes(StandardCharsets.UTF_8));
        System.out.println(Base64.getEncoder().encodeToString(signer.sign()));
        print(publicKey.getEncoded().length);
        """;
    String body =
        mockMvc
            .perform(post("/crypto/pq/run").session(session).param("code", code))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.error").doesNotExist())
            .andReturn()
            .getResponse()
            .getContentAsString();
    String signature = JsonPath.read(body, "$.output[0]");
    String size = JsonPath.read(body, "$.output[1]");

    mockMvc
        .perform(
            post("/crypto/pq/verify")
                .session(session)
                .param("signature", signature)
                .param("publicKeySize", size))
        .andExpect(jsonPath("$.lessonCompleted").value(true));

    mockMvc
        .perform(
            post("/crypto/pq/run")
                .session(session)
                .param("code", "Runtime.getRuntime().exec(\"id\");"))
        .andExpect(jsonPath("$.error").value(containsString("cannot find symbol")))
        .andExpect(jsonPath("$.line").value(1));
  }

  @Test
  void quizNeedsAllAnswersRight() throws Exception {
    var answers = new PostQuantumQuiz().answers();
    var request = post("/crypto/pq/quiz");
    for (int i = 0; i < answers.size(); i++) {
      request.param("question_" + i + "_solution", String.valueOf(answers.get(i)));
    }
    mockMvc.perform(request).andExpect(jsonPath("$.lessonCompleted").value(true));

    mockMvc
        .perform(post("/crypto/pq/quiz").param("question_0_solution", "0"))
        .andExpect(jsonPath("$.lessonCompleted").value(false))
        .andExpect(jsonPath("$.marks[0]").value(false));
  }
}
