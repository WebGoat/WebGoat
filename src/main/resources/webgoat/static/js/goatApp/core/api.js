// @ts-check
/**
 * HTTP access for the shell. Every request of the shell itself goes through
 * {@link Api}, which handles an expired session (401/403 → login page) and
 * reports server errors on the bus in one place.
 *
 * Assignment forms do NOT use this: they follow the lesson contract in
 * `views/forms.js`, where a 403 is lesson feedback rather than a logout.
 */

import { AppEvent } from './bus.js';

/** @typedef {import('./bus.js').EventBus} EventBus */

/**
 * Server DTOs, as returned by the container controllers.
 *
 * @typedef {object} MenuItemDto
 * @property {string} name
 * @property {'CATEGORY' | 'LESSON'} type
 * @property {MenuItemDto[]} children
 * @property {boolean} complete
 * @property {string | null} link
 * @property {number} ranking
 *
 * @typedef {object} AssignmentDto
 * @property {string} name
 * @property {string} path
 *
 * @typedef {object} LessonOverviewDto
 * @property {AssignmentDto} assignment
 * @property {boolean} solved
 *
 * @typedef {object} HintDto
 * @property {string} hint
 * @property {string} assignmentPath
 *
 * @typedef {object} LessonInfoDto
 * @property {string} lessonTitle
 *
 * @typedef {object} ReportCardDto
 * @property {number} totalNumberOfLessons
 * @property {number} numberOfLessonsSolved
 * @property {number} totalNumberOfAssignments
 * @property {number} numberOfAssignmentsSolved
 * @property {{ name: string, solved: boolean, numberOfAttempts: number }[]} lessonStatistics
 *
 * @typedef {object} UserSummaryDto
 * @property {string} username
 * @property {string} role
 * @property {number} lessonsSolved
 * @property {number} assignmentsSolved
 * @property {number} totalLessons
 * @property {number} totalAssignments
 *
 * @typedef {object} UserDetailDto
 * @property {string} username
 * @property {{ category: string, solvedLessons: number, totalLessons: number, percentage: number }[]} categoryProgress
 * @property {{ name: string, category: string, solved: boolean, attempts: number }[]} lessonDetails
 *
 * @typedef {object} PasswordResetDto
 * @property {string} username
 * @property {string} temporaryPassword
 */

/** Relative URLs, resolved against `start.mvc`. */
export const Endpoint = Object.freeze({
  LABELS: 'service/labels.mvc',
  MENU: 'service/lessonmenu.mvc',
  HINTS: 'service/hint.mvc',
  REPORT_CARD: 'service/reportcard.mvc',
  ADMIN_USERS: 'service/admin/users',
  EVENTS: 'service/events',
  /** @param {string} lesson */
  lessonContent: (lesson) => `${encodeURIComponent(lesson)}.lesson`,
  /** @param {string} lesson */
  lessonInfo: (lesson) => `service/lessoninfo.mvc/${encodeURIComponent(lesson)}`,
  /** @param {string} lesson */
  lessonOverview: (lesson) => `service/lessonoverview.mvc/${encodeURIComponent(lesson)}`,
  /** @param {string} lesson */
  restartLesson: (lesson) => `service/restartlesson.mvc/${encodeURIComponent(lesson)}`,
  /** @param {string} id the quiz of a lesson, see `views/quiz.js` */
  quizQuestions: (id) => `lesson_js/questions_${encodeURIComponent(id)}.json`,
  /** @param {string} username */
  adminUser: (username) => `service/admin/users/${encodeURIComponent(username)}`,
  /** @param {string} username */
  adminResetPassword: (username) =>
    `service/admin/users/${encodeURIComponent(username)}/reset-password`,
});

/** Status codes the user is told about with the error notification. */
const REPORTED_STATUSES = new Set([404, 500, 503, 504]);

export class ApiError extends Error {
  /**
   * @param {string} url
   * @param {number} status
   */
  constructor(url, status) {
    super(`${status} for ${url}`);
    this.url = url;
    this.status = status;
  }
}

export class Api {
  #bus;

  /** @param {EventBus} bus */
  constructor(bus) {
    this.#bus = bus;
  }

  /**
   * @template T
   * @param {string} url
   * @returns {Promise<T>}
   */
  async json(url) {
    return (await this.#request(url, { headers: { Accept: 'application/json' } })).json();
  }

  /**
   * @param {string} url
   * @returns {Promise<string>}
   */
  async text(url) {
    return (await this.#request(url, { headers: { Accept: 'text/html' } })).text();
  }

  /**
   * @template T
   * @param {string} url
   * @returns {Promise<T>}
   */
  async post(url) {
    return (await this.#request(url, { method: 'POST' })).json();
  }

  /**
   * @param {string} url
   * @returns {Promise<void>}
   */
  async send(url) {
    await this.#request(url, {});
  }

  /**
   * @param {string} url
   * @param {RequestInit} init
   */
  async #request(url, init) {
    const response = await fetch(url, { credentials: 'same-origin', ...init });
    if (response.ok) return response;

    if (response.status === 401 || response.status === 403) {
      window.top?.location.assign('login');
    } else if (REPORTED_STATUSES.has(response.status)) {
      this.#bus.emit(AppEvent.REQUEST_FAILED, { url, status: response.status });
    }
    throw new ApiError(url, response.status);
  }
}
