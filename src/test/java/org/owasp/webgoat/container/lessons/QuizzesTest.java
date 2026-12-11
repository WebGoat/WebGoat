/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.container.lessons;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.owasp.webgoat.container.assignments.Quiz;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Every quiz of WebGoat: its questions file, its lesson HTML and its answers fit together. Before
 * the shared {@link Quiz}, these had to be kept in step by hand.
 */
class QuizzesTest extends LessonTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private List<Quiz> quizzes() {
    return List.copyOf(wac.getBeansOfType(Quiz.class).values());
  }

  private static String path(Quiz quiz) {
    return CourseConfiguration.pathOf(quiz.getClass(), "");
  }

  private JsonNode questionsOf(Quiz quiz) throws Exception {
    var body =
        mockMvc
            .perform(get("/lesson_js/questions_" + quiz.id() + ".json"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
    return JSON.readTree(body);
  }

  private static MockHttpServletRequestBuilder answer(Quiz quiz, List<Integer> answers) {
    var request = post(path(quiz));
    for (int i = 0; i < answers.size(); i++) {
      request.param("question_" + i + "_solution", String.valueOf(answers.get(i)));
    }
    return request;
  }

  @Test
  @DisplayName("every lesson quiz uses the shared quiz, each with its own questions file")
  void allQuizzes() {
    var ids = quizzes().stream().map(Quiz::id).toList();

    assertThat(ids).hasSizeGreaterThanOrEqualTo(8).doesNotHaveDuplicates();
  }

  @TestFactory
  @DisplayName("each quiz")
  Stream<DynamicTest> eachQuiz() {
    return quizzes().stream()
        .map(
            quiz ->
                DynamicTest.dynamicTest(
                    quiz.getClass().getSimpleName(),
                    () -> {
                      questionsFitTheAnswers(quiz);
                      lessonHtmlShowsTheQuiz(quiz);
                      rightAnswersSolveIt(quiz);
                      wrongAnswersAreMarked(quiz);
                    }));
  }

  private void questionsFitTheAnswers(Quiz quiz) throws Exception {
    var questions = questionsOf(quiz).get("questions");
    var answers = quiz.answers();

    assertThat(questions.size()).as("questions of %s", quiz.id()).isEqualTo(answers.size());
    for (int i = 0; i < answers.size(); i++) {
      var question = questions.get(i);
      assertThat(question.get("text").asString()).as("text of question %d", i).isNotBlank();
      var solutions = question.get("solutions");
      assertThat(solutions.isArray()).as("choices of question %d are a list", i).isTrue();
      assertThat(answers.get(i)).as("answer of question %d", i).isBetween(0, solutions.size() - 1);
    }
  }

  private void lessonHtmlShowsTheQuiz(Quiz quiz) throws IOException {
    var withQuiz = new ArrayList<String>();
    for (var html :
        new PathMatchingResourcePatternResolver().getResources("classpath*:lessons/*/html/*.html")) {
      var content = html.getContentAsString(StandardCharsets.UTF_8);
      if (content.contains("data-quiz=\"" + quiz.id() + "\"")) {
        assertThat(content)
            .as("the form around the quiz in %s", html.getFilename())
            .contains("th:action=\"@{" + path(quiz) + "}\"");
        withQuiz.add(html.getFilename());
      }
    }
    assertThat(withQuiz).as("lesson HTML with quiz %s", quiz.id()).hasSize(1);
  }

  private void rightAnswersSolveIt(Quiz quiz) throws Exception {
    mockMvc
        .perform(answer(quiz, quiz.answers()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.lessonCompleted", is(true)))
        .andExpect(jsonPath("$.marks", hasSize(quiz.answers().size())))
        .andExpect(jsonPath("$.marks", everyItem(is(true))));
  }

  private void wrongAnswersAreMarked(Quiz quiz) throws Exception {
    var answers = new ArrayList<>(quiz.answers());
    // Another choice for the first question: every question has at least two.
    answers.set(0, answers.getFirst() == 0 ? 1 : 0);
    var expected = new ArrayList<Boolean>();
    for (int i = 0; i < answers.size(); i++) {
      expected.add(i != 0);
    }

    mockMvc
        .perform(answer(quiz, answers))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.lessonCompleted", is(false)))
        .andExpect(jsonPath("$.marks", contains(expected.toArray())));
  }
}
