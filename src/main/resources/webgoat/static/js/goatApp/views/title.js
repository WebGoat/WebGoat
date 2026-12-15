// @ts-check
/**
 * The heading in the top bar: the lesson title, or the name of the overview,
 * with the lesson's level and topics below it.
 */

import { h, mount } from '../core/dom.js';
import { t } from '../core/i18n.js';
import { RouteKind } from '../router.js';
import { currentCategory } from '../state.js';

/** @typedef {import('../core/store.js').Store<import('../state.js').AppState>} AppStore */
/** @typedef {import('../state.js').AppState} AppState */
/** @typedef {import('../state.js').LessonTags} LessonTags */
/** @typedef {import('../router.js').RouteKindValue} RouteKindValue */

/** @type {Partial<Record<RouteKindValue, string>>} */
const OVERVIEW_TITLES = Object.freeze({
  [RouteKind.REPORT_CARD]: 'Report card',
  [RouteKind.ADMIN_PANEL]: 'Administration',
  [RouteKind.CHOOSE_PATH]: 'path.heading',
});

/** @param {AppState} state */
function titleOf(state) {
  return OVERVIEW_TITLES[state.route.kind] ?? state.lessonTitle;
}

/** @param {AppState} state */
function tagsOf(state) {
  return OVERVIEW_TITLES[state.route.kind] ? null : state.lessonTags;
}

/**
 * "Lessons / category" above a lesson title; "Overview" above the overviews.
 *
 * @param {AppState} state
 */
function breadcrumbOf(state) {
  if (OVERVIEW_TITLES[state.route.kind]) return 'Overview';
  const category = currentCategory(state);
  return category ? `Lessons / ${category.title}` : '';
}

/** @param {LessonTags | null} tags */
function renderTags(tags) {
  if (!tags || (!tags.level && tags.topics.length === 0)) return null;
  return h(
    'ul',
    { class: 'wg-lesson-tags', id: 'lesson-tags', 'aria-label': 'Lesson level and topics' },
    tags.level ? h('li', { class: 'wg-tag wg-tag-level' }, t(tags.level)) : null,
    tags.topics.map((topic) => h('li', { class: 'wg-tag' }, t(topic)))
  );
}

export class TitleView {
  /** @param {{ store: AppStore, root: HTMLElement, breadcrumb: HTMLElement }} deps */
  constructor({ store, root, breadcrumb }) {
    const heading = h('div', {});
    const tags = h('div', {});
    mount(root, heading, tags);
    store.watch(titleOf, (title) => mount(heading, title ? h('h1', { id: 'lesson-title' }, t(title)) : null));
    store.watch(tagsOf, (lessonTags) => mount(tags, renderTags(lessonTags)));
    store.watch(breadcrumbOf, (text) => {
      breadcrumb.textContent = text;
    });
  }
}
