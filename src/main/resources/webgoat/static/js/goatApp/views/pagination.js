// @ts-check
/**
 * The page links above the lesson: one link per page, coloured by
 * {@link PageStatus}, with previous/next arrows.
 *
 * Tests and lessons address these links by their CSS classes
 * (`.attack-link.solved-true`) and by their text (the page number).
 */

import { h, mount, setVisible } from '../core/dom.js';
import { PageStatus } from '../domain/lesson.js';
import { Route } from '../router.js';
import { currentPage } from '../state.js';

/** @typedef {import('../core/store.js').Store<import('../state.js').AppState>} AppStore */
/** @typedef {import('../state.js').AppState} AppState */
/** @typedef {import('../domain/lesson.js').LessonPage} LessonPage */
/** @typedef {import('../domain/lesson.js').PageStatusValue} PageStatusValue */

/** @type {Readonly<Record<PageStatusValue, string>>} */
const STATUS_CLASSES = Object.freeze({
  [PageStatus.CONTENT]: 'page-link',
  [PageStatus.SOLVED]: 'attack-link solved-true',
  [PageStatus.UNSOLVED]: 'attack-link solved-false',
});

export class PaginationView {
  #root;

  /**
   * @param {{ store: AppStore, root: HTMLElement, navigate: (route: Route) => void }} deps
   */
  constructor({ store, root, navigate }) {
    this.#root = root;
    this.navigate = navigate;
    const render = () => this.#render(store.state);
    store.watch(currentPage, render);
    store.watch((s) => s.progress, render);
  }

  /** @param {AppState} state */
  #render(state) {
    const { lesson, progress } = state;
    const current = currentPage(state);
    if (!lesson || !progress || !current) {
      this.#root.replaceChildren();
      return;
    }

    /** @param {LessonPage} page */
    const routeTo = (page) => Route.lesson(lesson.name, page.index);
    const previous = lesson.pages[current.index - 1];
    const next = lesson.pages[current.index + 1];

    const prevArrow = h('span', {
      class: 'glyphicon-class glyphicon glyphicon-circle-arrow-left show-prev-page',
      onclick: () => previous && this.navigate(routeTo(previous)),
    });
    const nextArrow = h('span', {
      class: 'glyphicon-class glyphicon glyphicon-circle-arrow-right show-next-page',
      onclick: () => next && this.navigate(routeTo(next)),
    });
    setVisible(prevArrow, Boolean(previous));
    setVisible(nextArrow, Boolean(next));

    const links = lesson.pages.map((page) => {
      const classes = [STATUS_CLASSES[page.status(progress)], page === current ? 'cur-page' : ''];
      return h(
        'a',
        { href: routeTo(page).hash, class: 'no-underline' },
        h('div', { class: classes.join(' ').trim() }, page.number)
      );
    });

    mount(this.#root, h('div', {}, h('div', { class: 'page-link-wrapper' }, prevArrow, links, nextArrow)));
  }
}
