// @ts-check
/**
 * The user's progress on the assignments of one lesson.
 */

import { Assignment } from './lesson.js';

/** @typedef {import('../core/api.js').LessonOverviewDto} LessonOverviewDto */

export class Progress {
  /** @type {ReadonlyMap<string, boolean>} assignment key → solved */
  #assignments;

  /**
   * @param {string} lessonName
   * @param {Iterable<[string, boolean]>} assignments assignment keys (see {@link Assignment.keyOf}) and whether they are solved
   */
  constructor(lessonName, assignments) {
    this.lessonName = lessonName;
    this.#assignments = new Map(assignments);
    Object.freeze(this);
  }

  /** @param {string} lessonName */
  static empty(lessonName) {
    return new Progress(lessonName, []);
  }

  /**
   * @param {string} lessonName
   * @param {LessonOverviewDto[]} overview
   */
  static fromOverview(lessonName, overview) {
    return new Progress(
      lessonName,
      overview.map((o) => [Assignment.keyOf(o.assignment.path), o.solved])
    );
  }

  /** @param {Assignment} assignment */
  isSolved(assignment) {
    return this.#assignments.get(assignment.key) === true;
  }

  /** @param {Progress} other */
  equals(other) {
    return (
      this.lessonName === other.lessonName &&
      this.#assignments.size === other.#assignments.size &&
      [...this.#assignments].every(([key, solved]) => other.#assignments.get(key) === solved)
    );
  }
}
