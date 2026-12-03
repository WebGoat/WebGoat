// @ts-check
/**
 * The lesson menu in the sidebar: categories under group headings, each with
 * a progress ring, and the lessons of the open category. The total number of
 * solved lessons is shown next to the logo.
 *
 * In the narrow menu (theme.css, `data-wg-menu="collapsed"`) only the rings are
 * shown, with the OWASP code or an icon in them. Hovering or focusing a
 * category shows its lessons next to the rail.
 */

import { h, mount } from '../core/dom.js';
import { t } from '../core/i18n.js';
import { MenuGroup } from '../domain/menu.js';
import { currentCategory } from '../state.js';

/** @typedef {import('../core/store.js').Store<import('../state.js').AppState>} AppStore */
/** @typedef {import('../state.js').AppState} AppState */
/** @typedef {import('../domain/menu.js').MenuCategory} MenuCategory */
/** @typedef {import('../domain/menu.js').MenuLesson} MenuLesson */
/** @typedef {import('../domain/menu.js').MenuGroupValue} MenuGroupValue */

/**
 * The groups in menu order, with the label key of their heading.
 *
 * @type {readonly { group: MenuGroupValue, heading: string | null }[]}
 */
const GROUPS = Object.freeze([
  { group: MenuGroup.BASICS, heading: null },
  { group: MenuGroup.OWASP_TOP_10, heading: 'menu.group.owasp' },
  { group: MenuGroup.PRACTICE, heading: 'menu.group.practice' },
]);

export class MenuView {
  #store;
  #root;

  /** @param {{ store: AppStore, root: HTMLElement }} deps */
  constructor({ store, root }) {
    this.#store = store;
    this.#root = root;
    mount(root, h('div', { class: 'spinner-border spinner-border-sm text-secondary m-2', role: 'status' }));

    const render = () => this.#render(store.state);
    store.watch((s) => s.menu, render);
    store.watch((s) => s.openCategoryId, render);
    store.watch((s) => s.route.lessonName, render);

    // Opening a lesson by link or search unfolds its category once the menu knows it.
    store.watch(
      (s) => currentCategory(s)?.id,
      (id) => {
        if (id) store.set({ openCategoryId: id });
      }
    );
  }

  /** @param {string} id */
  #toggle(id) {
    this.#store.set((s) => ({ openCategoryId: s.openCategoryId === id ? null : id }));
  }

  /** @param {AppState} state */
  #render(state) {
    if (state.menu.length === 0) return;
    const focused = this.#root.contains(document.activeElement) ? document.activeElement?.id : undefined;

    mount(
      this.#root,
      GROUPS.map(({ group, heading }) => {
        const categories = state.menu.filter((category) => category.group === group);
        if (categories.length === 0) return null;
        return h(
          'section',
          { class: 'wg-nav-group' },
          heading && h('h2', { class: 'wg-nav-heading' }, t(heading)),
          h(
            'ul',
            {},
            categories.map((category) =>
              this.#category(category, category.id === state.openCategoryId, state.route.lessonName)
            )
          )
        );
      })
    );

    // Rendering replaces the elements; keep keyboard users where they were.
    if (focused) document.getElementById(focused)?.focus();
  }

  /**
   * @param {MenuCategory} category
   * @param {boolean} open
   * @param {string | undefined} currentLesson
   */
  #category(category, open, currentLesson) {
    const { id, title, name, code, icon, solved, lessons } = category;
    return h(
      'li',
      {
        class: open ? 'wg-nav-item open' : 'wg-nav-item',
        onmouseenter: placeFlyout,
        onfocusin: placeFlyout,
      },
      h(
        'button',
        {
          type: 'button',
          class: 'wg-nav-category',
          id: `${id}-toggle`,
          category: id,
          'aria-label': `${title}, ${solved} / ${lessons.length}`,
          'aria-expanded': String(open),
          'aria-controls': id,
          onclick: () => this.#toggle(id),
        },
        progressRing(solved, lessons.length, code, icon),
        h('span', { class: 'wg-nav-name' }, name),
        code && h('span', { class: 'wg-nav-code' }, code)
      ),
      h(
        'ul',
        { class: 'wg-nav-lessons', id, hidden: !open },
        h(
          'li',
          { class: 'wg-nav-flyout-head', 'aria-hidden': 'true' },
          code && h('span', { class: 'wg-nav-code' }, code),
          h('span', { class: 'wg-nav-name' }, name),
          h('span', { class: 'wg-nav-count' }, `${solved} / ${lessons.length}`)
        ),
        lessons.map((lesson) => this.#lesson(lesson, lesson.route.lessonName === currentLesson))
      )
    );
  }

  /**
   * @param {MenuLesson} lesson
   * @param {boolean} current
   */
  #lesson(lesson, current) {
    const statusId = `${lesson.id}-status`;
    return h(
      'li',
      { class: 'lesson' },
      h(
        'a',
        {
          href: lesson.route.hash,
          id: lesson.id,
          'aria-current': current ? 'page' : null,
          'aria-describedby': lesson.complete ? statusId : null,
        },
        lesson.title,
        lesson.complete && h('i', { class: 'bi bi-check-lg lesson-complete', 'aria-hidden': 'true' })
      ),
      lesson.complete && h('span', { class: 'visually-hidden', id: statusId }, 'solved')
    );
  }
}

/**
 * @param {number} solved
 * @param {number} total
 * @param {string} code OWASP code, shown in the narrow menu
 * @param {string} icon shown in the narrow menu when there is no code
 */
function progressRing(solved, total, code, icon) {
  const complete = total > 0 && solved === total;
  const percentage = total > 0 ? Math.round((solved / total) * 100) : 0;
  return h(
    'span',
    { class: complete ? 'wg-nav-ring complete' : 'wg-nav-ring', style: `--wg-progress: ${percentage}%`, 'aria-hidden': 'true' },
    complete && h('i', { class: 'bi bi-check wg-nav-check' }),
    code ? h('span', { class: 'wg-nav-short' }, code) : h('i', { class: `bi ${icon} wg-nav-short` })
  );
}

/** Space between a flyout and the bottom of the window. */
const FLYOUT_MARGIN = 12;

/**
 * The lessons of a category in the narrow menu are fixed next to the rail, so the
 * scrolling menu does not cut them off. They start at the height of the category,
 * or higher when they would not fit below it.
 *
 * @param {Event} event
 */
function placeFlyout(event) {
  const item = /** @type {HTMLElement} */ (event.currentTarget);
  const list = item.querySelector('.wg-nav-lessons');
  const place = () => {
    const height = list instanceof HTMLElement ? list.offsetHeight : 0;
    const top = Math.min(item.getBoundingClientRect().top, window.innerHeight - height - FLYOUT_MARGIN);
    item.style.setProperty('--wg-flyout-top', `${Math.max(FLYOUT_MARGIN, Math.round(top))}px`);
  };
  place();
  // The list shows once the hover or focus style applies; measure it again then.
  requestAnimationFrame(place);
}

/** Solved lessons out of all lessons, next to the logo. */
export class OverallProgressView {
  /** @param {{ store: AppStore, root: HTMLElement }} deps */
  constructor({ store, root }) {
    store.watch(
      (s) => s.menu,
      (menu) => {
        const total = menu.reduce((sum, category) => sum + category.lessons.length, 0);
        const solved = menu.reduce((sum, category) => sum + category.solved, 0);
        root.hidden = total === 0;
        root.textContent = `${solved} / ${total}`;
      }
    );
  }
}
