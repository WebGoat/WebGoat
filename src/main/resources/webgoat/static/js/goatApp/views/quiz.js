// @ts-check
/**
 * Multiple choice quizzes in lessons.
 *
 * Lesson contract: an empty `<div class="quiz" data-quiz="<id>">` inside a
 * `form.attack-form`. The shell fetches `lesson_js/questions_<id>.json`
 * (`{"questions": [{"text": "…", "solutions": ["…", "…"]}]}`), shows one
 * group of radio buttons per question and submits the choice of question n as
 * `question_<n>_solution=<index>`. The right answers are only on the server
 * (a subclass of `Quiz`); the result of an answer has `marks`, per question
 * whether it was right, and {@link showMarks} colours the questions.
 *
 * Texts are inserted as text, not HTML.
 */

import { Endpoint } from '../core/api.js';
import { h, mount } from '../core/dom.js';

/** @typedef {import('../core/api.js').Api} Api */

/**
 * @typedef {object} QuizQuestion
 * @property {string} text
 * @property {string[]} solutions
 */

/**
 * @typedef {object} QuizQuestions
 * @property {QuizQuestion[]} questions
 */

const QUESTION = 'quiz_question';

/** The marks a question can get. */
export const Mark = Object.freeze({
  CORRECT: 'correct',
  INCORRECT: 'incorrect',
});

/**
 * Show the questions of every quiz inside `root`.
 *
 * @param {ParentNode} root
 * @param {Api} api
 */
export async function renderQuizzes(root, api) {
  const quizzes = [...root.querySelectorAll('[data-quiz]')];
  await Promise.all(quizzes.map((el) => renderQuiz(/** @type {HTMLElement} */ (el), api)));
}

/**
 * @param {HTMLElement} el
 * @param {Api} api
 */
async function renderQuiz(el, api) {
  const id = el.dataset.quiz ?? '';
  el.closest('.attack-container')?.classList.add('quiz');
  /** @type {QuizQuestions} */
  let quiz;
  try {
    quiz = await api.json(Endpoint.quizQuestions(id));
  } catch (error) {
    // The API already told the user; the rest of the lesson still works.
    console.error(error);
    return;
  }
  mount(el, quiz.questions.map((question, n) => renderQuestion(id, question, n)));
}

/**
 * @param {string} id
 * @param {QuizQuestion} question
 * @param {number} n
 */
function renderQuestion(id, question, n) {
  const name = `question_${n}_solution`;
  return h(
    'div',
    { class: `${QUESTION} lesson-question`, 'data-question': n },
    h(
      'fieldset',
      {},
      h('legend', {}, `${n + 1}. ${question.text}`),
      question.solutions.map((solution, index) => {
        const inputId = `quiz-${id}-${n}-${index}`;
        return h(
          'div',
          { class: 'form-check' },
          h('input', { class: 'form-check-input', type: 'radio', id: inputId, name, value: index, required: true }),
          h('label', { class: 'form-check-label', for: inputId }, solution),
        );
      }),
    ),
  );
}

/**
 * Mark each question of the quizzes in `form` as right or wrong.
 *
 * @param {HTMLFormElement} form
 * @param {unknown} marks per question whether the answer was right, from the AttackResult
 */
export function showMarks(form, marks) {
  if (!Array.isArray(marks)) return;
  for (const question of form.querySelectorAll(`.${QUESTION}`)) {
    const mark = marks[Number(/** @type {HTMLElement} */ (question).dataset.question)];
    if (typeof mark !== 'boolean') continue;
    question.classList.toggle(Mark.CORRECT, mark);
    question.classList.toggle(Mark.INCORRECT, !mark);
  }
}
