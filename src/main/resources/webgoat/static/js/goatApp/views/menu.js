// @ts-check
/**
 * The lesson menu in the sidebar: an accordion of categories.
 */

import { h, mount } from '../core/dom.js';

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
    mount(root, h('i', { class: 'fa fa-3x fa-spinner fa-spin' }));

    const render = () => this.#render(store.state);
    store.watch((s) => s.menu, render);
    store.watch((s) => s.openCategoryId, render);
    store.watch((s) => s.route.lessonName, render);
  }

  /** @param {string} id */
  #toggle(id) {
    this.#store.set((s) => ({ openCategoryId: s.openCategoryId === id ? null : id }));
  }

  /** @param {AppState} state */
  #render(state) {
    if (state.menu.length === 0) return;
    const categories = state.menu.map((category) =>
      this.#category(category, category.id === state.openCategoryId, state.route.lessonName)
    );
    mount(this.#root, h('ul', { class: 'nano-content' }, categories));
  }

  /**
   * @param {MenuCategory} category
   * @param {boolean} open
   * @param {string | undefined} currentLesson
   */
  #category(category, open, currentLesson) {
    const lessons = h(
      'ul',
      { class: 'slideDown lessonsAndStages', id: category.id, style: open ? 'display: block' : 'display: none' },
      category.lessons.map((lesson) => this.#lesson(lesson, lesson.route.lessonName === currentLesson))
    );
    return h(
      'li',
      { class: 'sub-menu ng-scope' },
      h(
        'a',
        { category: category.id, onclick: () => this.#toggle(category.id) },
        h('i', { class: 'fa fa-angle-right pull-right' }),
        h('span', {}, category.title)
      ),
      lessons
    );
  }

  /**
   * @param {MenuLesson} lesson
   * @param {boolean} selected
   */
  #lesson(lesson, selected) {
    return h(
      'li',
      { class: selected ? 'lesson selected' : 'lesson' },
      h('a', { href: lesson.route.hash, id: lesson.id, class: selected ? 'selected' : null }, lesson.title),
      lesson.complete && h('span', { class: 'glyphicon glyphicon-check lesson-complete' })
    );
  }
}
