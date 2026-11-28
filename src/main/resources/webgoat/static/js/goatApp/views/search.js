// @ts-check
/**
 * The search box: finds a lesson by (part of) its title and opens it.
 *
 * Full-text search over the lesson content comes later; this keeps the
 * behaviour of the old search box, including its shortcuts for "sql" and
 * "pass".
 */

/** @typedef {import('../core/store.js').Store<import('../state.js').AppState>} AppStore */
/** @typedef {import('../domain/menu.js').MenuCategory} MenuCategory */
/** @typedef {import('../domain/menu.js').MenuLesson} MenuLesson */
/** @typedef {import('../router.js').Route} Route */

const DEBOUNCE_MS = 1000;
const MIN_QUERY_LENGTH = 3;

/**
 * Short queries that should open a specific lesson rather than the first match.
 *
 * @type {readonly { matches: (query: string) => boolean, lessonId: string }[]}
 */
const SHORTCUTS = Object.freeze([
  { matches: (q) => q.length < 7 && q.includes('sql'), lessonId: 'A3Injection-SQLInjectionintro' },
  { matches: (q) => q.length < 9 && q.includes('pass'), lessonId: 'A7IdentityAuthFailure-Passwordreset' },
]);

/**
 * @typedef {object} SearchHit
 * @property {MenuCategory} category
 * @property {MenuLesson} lesson
 */

/**
 * @param {readonly MenuCategory[]} menu
 * @param {string} rawQuery
 * @returns {SearchHit | null}
 */
export function findLesson(menu, rawQuery) {
  const query = rawQuery.trim().toLowerCase();
  if (query.length < MIN_QUERY_LENGTH) return null;

  const all = menu.flatMap((category) => category.lessons.map((lesson) => ({ category, lesson })));
  const matches = all.filter((hit) => hit.lesson.title.toLowerCase().includes(query));
  if (matches.length === 0) return null;

  const shortcut = SHORTCUTS.find((s) => s.matches(query));
  const preferred = shortcut && all.find((hit) => hit.lesson.id === shortcut.lessonId);
  return preferred ?? matches[0];
}

export class SearchView {
  /**
   * @param {{ store: AppStore, input: HTMLInputElement, navigate: (route: Route) => void }} deps
   */
  constructor({ store, input, navigate }) {
    /** @type {ReturnType<typeof setTimeout> | undefined} */
    let timer;
    input.addEventListener('keyup', () => {
      clearTimeout(timer);
      timer = setTimeout(() => {
        const hit = findLesson(store.state.menu, input.value);
        if (!hit) return;
        input.value = hit.lesson.title.toLowerCase();
        store.set({ openCategoryId: hit.category.id });
        navigate(hit.lesson.route);
      }, DEBOUNCE_MS);
    });
  }
}
