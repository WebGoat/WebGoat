// @ts-check
/**
 * Page navigation of a lesson: a segmented bar with one link per page,
 * coloured by {@link PageStatus}, a summary line, and previous/next buttons
 * below the lesson.
 *
 * Tests and lessons address the page links by their classes
 * (`.attack-link.solved-true`, `.cur-page`) and by their text, which is
 * exactly the page number.
 */

import { h, update } from '../core/dom.js';
import { PageStatus } from '../domain/lesson.js';
import { Route } from '../router.js';
import { currentPage } from '../state.js';

/** @typedef {import('../core/store.js').Store<import('../state.js').AppState>} AppStore */
/** @typedef {import('../state.js').AppState} AppState */
/** @typedef {import('../domain/lesson.js').Lesson} Lesson */
/** @typedef {import('../domain/lesson.js').LessonPage} LessonPage */
/** @typedef {import('../domain/lesson.js').PageStatusValue} PageStatusValue */

/**
 * How each status is drawn: the segment's modifier class, the legacy class on
 * the number, the decoration after it and the tooltip.
 *
 * @type {Readonly<Record<PageStatusValue, { segment: string, number: string, mark: string, title: string }>>}
 */
const STATUS_STYLE = Object.freeze({
  [PageStatus.CONTENT]: { segment: '', number: 'page-link', mark: '', title: 'Explanation' },
  [PageStatus.SOLVED]: { segment: 'solved', number: 'attack-link solved-true', mark: '✓', title: 'Assignment solved' },
  [PageStatus.UNSOLVED]: { segment: 'open', number: 'attack-link solved-false', mark: '•', title: 'Assignment open' },
});

export class PaginationView {
  #controls;
  #pager;

  /**
   * @param {{ store: AppStore, controls: HTMLElement, pager: HTMLElement }} deps
   */
  constructor({ store, controls, pager }) {
    this.#controls = controls;
    this.#pager = pager;
    const render = () => this.#render(store.state);
    store.watch(currentPage, render);
    store.watch((s) => s.progress, render);
  }

  /** @param {AppState} state */
  #render(state) {
    const { lesson, progress } = state;
    const current = currentPage(state);
    if (!lesson || !progress || !current) {
      this.#controls.replaceChildren();
      this.#pager.replaceChildren();
      return;
    }

    const statuses = lesson.pages.map((page) => page.status(progress));
    const assignments = statuses.filter((s) => s !== PageStatus.CONTENT).length;
    const solved = statuses.filter((s) => s === PageStatus.SOLVED).length;

    update(
      this.#controls,
      h(
        'nav',
        { class: 'wg-pages page-link-wrapper', 'aria-label': 'Pages of this lesson' },
        lesson.pages.map((page, i) => this.#segment(lesson, page, statuses[i], page === current))
      ),
      h(
        'div',
        { class: 'wg-page-summary' },
        h('span', {}, `Page ${current.number} of ${lesson.pages.length}`),
        assignments > 0 && h('span', {}, `${solved} of ${assignments} assignments solved`)
      )
    );

    update(
      this.#pager,
      this.#step(lesson, lesson.pages[current.index - 1], 'show-prev-page', 'Previous', 'bi-arrow-left'),
      this.#step(lesson, lesson.pages[current.index + 1], 'show-next-page', 'Next', 'bi-arrow-right')
    );
  }

  /**
   * @param {Lesson} lesson
   * @param {LessonPage} page
   * @param {PageStatusValue} status
   * @param {boolean} isCurrent
   */
  #segment(lesson, page, status, isCurrent) {
    const style = STATUS_STYLE[status];
    return h(
      'a',
      {
        href: Route.lesson(lesson.name, page.index).hash,
        class: `wg-page ${style.segment}`.trim(),
        title: style.title,
        'aria-current': isCurrent ? 'page' : null,
      },
      h(
        'span',
        {},
        h('span', { class: `${style.number}${isCurrent ? ' cur-page' : ''}` }, page.number),
        style.mark && h('span', { class: 'wg-page-mark', 'aria-hidden': 'true' }, style.mark)
      )
    );
  }

  /**
   * Previous/next button; hidden at the first and last page.
   *
   * @param {Lesson} lesson
   * @param {LessonPage | undefined} target
   * @param {string} className
   * @param {string} label
   * @param {string} icon
   */
  #step(lesson, target, className, label, icon) {
    const iconEl = h('i', { class: `bi ${icon}`, 'aria-hidden': 'true' });
    return h(
      'a',
      {
        href: target ? Route.lesson(lesson.name, target.index).hash : '#',
        class: className,
        hidden: !target,
      },
      className === 'show-prev-page' ? [iconEl, label] : [label, iconEl]
    );
  }
}
