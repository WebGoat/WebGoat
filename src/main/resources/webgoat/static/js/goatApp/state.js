// @ts-check
/**
 * The single source of truth for the shell. Views read from the store and
 * re-render when their slice changes; nothing is kept in the DOM.
 */

import { Store } from './core/store.js';
import { Route } from './router.js';
import { initialMenuCollapsed } from './menuMode.js';
import { initialTheme } from './theme.js';

/** @typedef {import('./domain/lesson.js').Lesson} Lesson */
/** @typedef {import('./domain/lesson.js').LessonPage} LessonPage */
/** @typedef {import('./domain/progress.js').Progress} Progress */
/** @typedef {import('./domain/hint.js').Hint} Hint */
/** @typedef {import('./domain/menu.js').MenuCategory} MenuCategory */

/**
 * @typedef {object} HintPanel
 * @property {boolean} visible
 * @property {number} index index into the hints of the current page
 */

/**
 * @typedef {object} AppState
 * @property {Route} route
 * @property {readonly MenuCategory[]} menu
 * @property {string | null} openCategoryId the expanded menu category
 * @property {Lesson | null} lesson the lesson whose HTML is in the page
 * @property {string} lessonTitle label key of the lesson title
 * @property {Progress | null} progress progress on `lesson`
 * @property {readonly Hint[]} hints all hints of all lessons
 * @property {HintPanel} hintPanel
 * @property {import('./theme.js').ThemeValue} theme
 * @property {boolean} menuOpen the sidebar on small screens
 * @property {boolean} menuCollapsed the sidebar is a narrow rail on large screens
 */

/** @type {HintPanel} */
export const HIDDEN_HINTS = Object.freeze({ visible: false, index: 0 });

/** @returns {Store<AppState>} */
export function createAppStore() {
  return new Store(
    /** @type {AppState} */ ({
      route: Route.NONE,
      menu: [],
      openCategoryId: null,
      lesson: null,
      lessonTitle: '',
      progress: null,
      hints: [],
      hintPanel: HIDDEN_HINTS,
      theme: initialTheme(),
      menuOpen: false,
      menuCollapsed: initialMenuCollapsed(),
    })
  );
}

/**
 * The lesson page the route points at, if that lesson is loaded.
 *
 * @param {AppState} state
 * @returns {LessonPage | undefined}
 */
export function currentPage(state) {
  if (!state.lesson || state.route.lessonName !== state.lesson.name) return undefined;
  return state.lesson.page(state.route.page);
}

/**
 * The menu category that holds the lesson the route points at.
 *
 * @param {AppState} state
 * @returns {MenuCategory | undefined}
 */
export function currentCategory(state) {
  const name = state.route.lessonName;
  if (!name) return undefined;
  return state.menu.find((c) => c.lessons.some((l) => l.route.lessonName === name));
}
