// @ts-check
/**
 * Domain model of a loaded lesson: a {@link Lesson} has numbered
 * {@link LessonPage}s, and a page holds zero or more {@link Assignment}s.
 *
 * The model is built from the lesson HTML after it was injected, because the
 * pages and assignment forms only exist in that markup (the lesson contract:
 * one `.lesson-page-wrapper` per page, `form.attack-form` per assignment).
 */

/** @typedef {import('./progress.js').Progress} Progress */

export const PageKind = Object.freeze({
  /** Explanation only. */
  CONTENT: 'content',
  /** Contains at least one `.attack-container`. */
  ASSIGNMENT: 'assignment',
});

/** @typedef {typeof PageKind[keyof typeof PageKind]} PageKindValue */

export const PageStatus = Object.freeze({
  CONTENT: 'content',
  SOLVED: 'solved',
  UNSOLVED: 'unsolved',
});

/** @typedef {typeof PageStatus[keyof typeof PageStatus]} PageStatusValue */

const LESSON_SUFFIX = /\.lesson$/;

/**
 * Lesson names arrive as `HttpBasics` or `HttpBasics.lesson`; the domain
 * always uses the bare name.
 *
 * @param {string} name
 */
export function bareLessonName(name) {
  return name.replace(LESSON_SUFFIX, '');
}

/**
 * One assignment, identified by the path its form posts to.
 */
export class Assignment {
  /**
   * @param {string} path the form's `action` attribute, as written in the lesson
   * @param {string} url the resolved, absolute form URL
   */
  constructor(path, url) {
    this.path = path;
    this.url = url;
    /**
     * Key that matches `assignment.path` from `lessonoverview.mvc`: without
     * query string and without slashes, so `HttpBasics/attack1` and
     * `/HttpBasics/attack1` are the same assignment.
     */
    this.key = Assignment.keyOf(path);
    Object.freeze(this);
  }

  /** @param {HTMLFormElement} form */
  static fromForm(form) {
    return new Assignment(form.getAttribute('action') ?? '', form.action);
  }

  /** @param {string} path */
  static keyOf(path) {
    let normalized = path.split('?')[0];
    // The WebWolf mail form posts to `.../WebWolf/mail/`; its assignment is `/WebWolf/mail/send`.
    if (normalized.endsWith('WebWolf/mail/')) normalized = 'WebWolf/mail/send';
    return normalized.replaceAll('/', '');
  }
}

export class LessonPage {
  /**
   * @param {number} index zero-based, as used in the route
   * @param {HTMLElement} element the `.lesson-page-wrapper`
   * @param {readonly Assignment[]} assignments
   * @param {PageKindValue} kind
   */
  constructor(index, element, assignments, kind) {
    this.index = index;
    this.element = element;
    this.assignments = assignments;
    this.kind = kind;
    Object.freeze(this);
  }

  /**
   * @param {HTMLElement} element
   * @param {number} index
   */
  static fromElement(element, index) {
    const kind = element.querySelector('.attack-container') ? PageKind.ASSIGNMENT : PageKind.CONTENT;
    const forms = element.querySelectorAll('.attack-container form.attack-form');
    const assignments = Object.freeze(
      Array.from(forms, (form) => Assignment.fromForm(/** @type {HTMLFormElement} */ (form)))
    );
    return new LessonPage(index, element, assignments, kind);
  }

  /** One-based number shown to the user. */
  get number() {
    return this.index + 1;
  }

  /**
   * The page's status follows its first assignment that the server tracks. Some
   * pages hold a second form that is a separate assignment (SQL Injection
   * (advanced): login and register); the page counts as solved once the
   * first one is.
   *
   * @param {Progress} progress
   * @returns {PageStatusValue}
   */
  status(progress) {
    if (this.kind === PageKind.CONTENT) return PageStatus.CONTENT;
    const primary = this.assignments.find((a) => progress.isTracked(a)) ?? this.assignments[0];
    return !primary || progress.isSolved(primary) ? PageStatus.SOLVED : PageStatus.UNSOLVED;
  }
}

export class Lesson {
  /**
   * @param {string} name bare lesson name, e.g. `HttpBasics`
   * @param {readonly LessonPage[]} pages
   */
  constructor(name, pages) {
    this.name = bareLessonName(name);
    this.pages = pages;
    Object.freeze(this);
  }

  /**
   * Build the lesson from injected lesson HTML.
   *
   * @param {string} name
   * @param {ParentNode} root
   */
  static fromDom(name, root) {
    const wrappers = root.querySelectorAll('.lesson-page-wrapper');
    const pages = Array.from(wrappers, (el, i) => LessonPage.fromElement(/** @type {HTMLElement} */ (el), i));
    return new Lesson(name, Object.freeze(pages));
  }

  /**
   * The page at `index`, falling back to the first page for an index that
   * does not exist (a stale or hand-typed URL).
   *
   * @param {number} index
   * @returns {LessonPage | undefined}
   */
  page(index) {
    return this.pages[index] ?? this.pages[0];
  }

  /** @returns {Assignment[]} */
  get assignments() {
    return this.pages.flatMap((p) => p.assignments);
  }
}
