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
 * @property {string | null} level label key of the lesson's level
 * @property {string[]} topics label keys of the lesson's topics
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
 * @typedef {object} TrackDto
 * @property {string} id
 * @property {string} title label key; the text itself for an imported track
 * @property {string | null} description label key of the pitch on the card; the text itself for an imported track
 * @property {string | null} detail label key of the sentence shown once the track is picked
 * @property {string | null} level label key
 * @property {string[]} lessons lesson names, in order
 * @property {boolean} imported imported from a file
 *
 * @typedef {object} TracksDto
 * @property {string | null} current id of the track the user follows, `null` for every lesson
 * @property {boolean} chosen whether the user picked a track or every lesson
 * @property {TrackDto[]} tracks
 * @property {Record<string, string>} lessonTopics label key of the main topic of each lesson in a track
 *
 * @typedef {object} ImportResultDto
 * @property {TrackDto} track
 * @property {string[]} unknownLessons lessons in the file that this WebGoat does not have
 *
 * @typedef {object} AdminLessonDto
 * @property {string} id lesson id, as used in a path file
 * @property {string} title label key
 * @property {string} category label key
 * @property {string | null} level label key
 * @property {string[]} topics label keys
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
  ADMIN_LESSONS: 'service/admin/lessons',
  ADMIN_EXPORT_TRACK: 'service/admin/tracks/export',
  EVENTS: 'service/events',
  TRACKS: 'service/tracks',
  CURRENT_TRACK: 'service/tracks/current',
  IMPORT_TRACK: 'service/tracks/import',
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

/**
 * Whether the server sent the request to the login page because the session ended, for example
 * after a restart. `fetch` follows that redirect by itself and gets the login page with a 200.
 *
 * @param {Response} response
 */
function sentToLogin(response) {
  return response.redirected && new URL(response.url).pathname.endsWith('/login');
}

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
   * Post a form with a file. A refused upload (400) is not an error here: its body says why.
   *
   * @param {string} url
   * @param {FormData} form
   * @returns {Promise<{ ok: boolean, body: any }>}
   */
  async upload(url, form) {
    const response = await fetch(url, { method: 'POST', credentials: 'same-origin', body: form });
    if (response.status === 401 || response.status === 403 || sentToLogin(response)) {
      window.top?.location.assign('login');
      throw new ApiError(url, response.status);
    }
    const body = await response.json().catch(() => null);
    return { ok: response.ok, body };
  }

  /**
   * Post JSON and receive a file. A refused request (400) is not an error here: `error` says why.
   *
   * @param {string} url
   * @param {unknown} body sent as JSON
   * @returns {Promise<{ ok: boolean, blob?: Blob, fileName?: string, error?: string }>}
   */
  async download(url, body) {
    const response = await fetch(url, {
      method: 'POST',
      credentials: 'same-origin',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body),
    }).catch(() => null);
    if (!response) return { ok: false };
    if (response.status === 401 || response.status === 403 || sentToLogin(response)) {
      window.top?.location.assign('login');
      return { ok: false };
    }
    if (!response.ok) {
      const error = await response.json().catch(() => null);
      return { ok: false, error: error?.error };
    }
    const disposition = response.headers.get('Content-Disposition') ?? '';
    const fileName = /filename="([^"]+)"/.exec(disposition)?.[1];
    return { ok: true, blob: await response.blob(), fileName };
  }

  /**
   * @param {string} url
   * @param {unknown} body sent as JSON
   * @returns {Promise<void>}
   */
  async put(url, body) {
    await this.#request(url, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body),
    });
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
    if (sentToLogin(response)) {
      window.top?.location.assign('login');
      throw new ApiError(url, 401);
    }
    if (response.ok) return response;

    if (response.status === 401 || response.status === 403) {
      window.top?.location.assign('login');
    } else if (REPORTED_STATUSES.has(response.status)) {
      this.#bus.emit(AppEvent.REQUEST_FAILED, { url, status: response.status });
    }
    throw new ApiError(url, response.status);
  }
}
