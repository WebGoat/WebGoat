// @ts-check
/**
 * A hint for one assignment. Hint texts are label keys or HTML from the
 * lesson's `WebGoatLabels.properties`.
 */

/** @typedef {import('./lesson.js').Assignment} Assignment */
/** @typedef {import('./lesson.js').LessonPage} LessonPage */
/** @typedef {import('../core/api.js').HintDto} HintDto */

export class Hint {
  /**
   * @param {string} text
   * @param {string} assignmentPath e.g. `/HttpBasics/attack1`
   */
  constructor(text, assignmentPath) {
    this.text = text;
    this.assignmentPath = assignmentPath;
    Object.freeze(this);
  }

  /** @param {HintDto} dto */
  static fromDto(dto) {
    return new Hint(dto.hint, dto.assignmentPath);
  }

  /**
   * Hints match on the resolved form URL, so the context root does not matter.
   *
   * @param {Assignment} assignment
   */
  appliesTo(assignment) {
    return assignment.url.includes(this.assignmentPath) || safeDecode(assignment.url).includes(this.assignmentPath);
  }

  /**
   * @param {readonly Hint[]} hints
   * @param {LessonPage | undefined} page
   * @returns {Hint[]}
   */
  static forPage(hints, page) {
    if (!page) return [];
    const forAssignments = (/** @type {readonly Assignment[]} */ assignments) =>
      assignments.flatMap((assignment) => hints.filter((hint) => hint.appliesTo(assignment)));
    // Hints of forms outside an `.attack-container` only count when the page has no others; see
    // LessonPage#status.
    const hintsOfPage = forAssignments(page.assignments);
    return hintsOfPage.length > 0 ? hintsOfPage : forAssignments(page.otherAssignments);
  }
}

/** @param {string} value */
function safeDecode(value) {
  try {
    return decodeURIComponent(value);
  } catch {
    return value;
  }
}
