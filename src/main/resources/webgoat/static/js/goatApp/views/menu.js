// @ts-check
/**
 * The lesson menu in the sidebar: an accordion of categories, plus the
 * overall progress card above it.
 */

import { h, mount } from '../core/dom.js';
import { currentCategory } from '../state.js';

/** @typedef {import('../core/store.js').Store<import('../state.js').AppState>} AppStore */
/** @typedef {import('../state.js').AppState} AppState */
/** @typedef {import('../domain/menu.js').MenuCategory} MenuCategory */
/** @typedef {import('../domain/menu.js').MenuLesson} MenuLesson */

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
    mount(
      this.#root,
      h(
        'ul',
        {},
        state.menu.map((category) =>
          this.#category(category, category.id === state.openCategoryId, state.route.lessonName)
        )
      )
    );
  }

  /**
   * @param {MenuCategory} category
   * @param {boolean} open
   * @param {string | undefined} currentLesson
   */
  #category(category, open, currentLesson) {
    const listId = category.id;
    return h(
      'li',
      { class: 'sub-menu' },
      h(
        'button',
        {
          type: 'button',
          class: 'wg-nav-category',
          category: category.id,
          'aria-expanded': String(open),
          'aria-controls': listId,
          onclick: () => this.#toggle(category.id),
        },
        h('span', {}, category.title),
        h('i', { class: 'bi bi-chevron-right', 'aria-hidden': 'true' })
      ),
      h(
        'ul',
        { class: 'wg-nav-lessons', id: listId, hidden: !open },
        category.lessons.map((lesson) => this.#lesson(lesson, lesson.route.lessonName === currentLesson))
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

export class OverallProgressView {
  /** @param {{ store: AppStore, root: HTMLElement }} deps */
  constructor({ store, root }) {
    const count = root.querySelector('#overall-progress-count');
    const bar = root.querySelector('.progress');
    const fill = root.querySelector('.progress-bar');

    store.watch(
      (s) => s.menu,
      (menu) => {
        const lessons = menu.flatMap((c) => c.lessons);
        const solved = lessons.filter((l) => l.complete).length;
        const percentage = lessons.length ? Math.round((solved / lessons.length) * 100) : 0;
        root.hidden = lessons.length === 0;
        if (count) count.textContent = `${solved} / ${lessons.length}`;
        bar?.setAttribute('aria-valuenow', String(percentage));
        bar?.setAttribute('aria-valuemin', '0');
        bar?.setAttribute('aria-valuemax', '100');
        if (fill instanceof HTMLElement) fill.style.width = `${percentage}%`;
      }
    );
  }
}
