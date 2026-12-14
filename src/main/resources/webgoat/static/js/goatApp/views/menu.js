// @ts-check
/**
 * The lesson menu in the sidebar: categories under group headings, each with
 * a progress ring, and the lessons of the open category. The total number of
 * solved lessons is shown next to the logo.
 *
 * In the narrow menu (theme.css, `data-wg-menu="collapsed"`) only the rings are
 * shown, with the OWASP code or an icon in them. Hovering or focusing a
 * category shows its lessons next to the rail.
 *
 * When the user follows a track, the menu shows only the lessons of the track,
 * in its order, instead of the categories; each lesson has a ring like a category. The path switcher above
 * the menu changes the track or goes back to every lesson.
 */

import { h, mount } from '../core/dom.js';
import { t } from '../core/i18n.js';
import { MenuGroup } from '../domain/menu.js';
import { trackTitle } from '../domain/track.js';
import { Route } from '../router.js';
import { currentCategory } from '../state.js';

/** @typedef {import('../core/store.js').Store<import('../state.js').AppState>} AppStore */
/** @typedef {import('../state.js').AppState} AppState */
/** @typedef {import('../domain/menu.js').MenuCategory} MenuCategory */
/** @typedef {import('../domain/menu.js').MenuLesson} MenuLesson */
/** @typedef {import('../domain/menu.js').MenuGroupValue} MenuGroupValue */
/** @typedef {import('../core/api.js').TrackDto} TrackDto */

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
  #onChooseTrack;
  #switcherOpen = false;

  /**
   * @param {{ store: AppStore, root: HTMLElement, onChooseTrack: (id: string | null) => Promise<void> }} deps
   */
  constructor({ store, root, onChooseTrack }) {
    this.#store = store;
    this.#root = root;
    this.#onChooseTrack = onChooseTrack;
    mount(root, h('div', { class: 'spinner-border spinner-border-sm text-secondary m-2', role: 'status' }));

    const render = () => this.#render(store.state);
    store.watch((s) => s.menu, render);
    store.watch((s) => s.openCategoryId, render);
    store.watch((s) => s.route.lessonName, render);
    store.watch((s) => s.tracks, render);
    store.watch((s) => s.trackId, render);
    store.watch((s) => s.menuCollapsed, render);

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
    const track = state.tracks.find((candidate) => candidate.id === state.trackId);

    mount(
      this.#root,
      state.tracks.length > 0 && this.#pathSwitcher(state, track),
      track ? this.#path(track, state) : this.#categories(state)
    );

    // Rendering replaces the elements; keep keyboard users where they were.
    if (focused) document.getElementById(focused)?.focus();
  }

  /** @param {AppState} state */
  #categories(state) {
    return GROUPS.map(({ group, heading }) => {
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
    });
  }

  #closeSwitcher() {
    this.#switcherOpen = false;
    this.#render(this.#store.state);
  }

  /** @param {string | null} id */
  #choose(id) {
    this.#switcherOpen = false;
    void this.#onChooseTrack(id);
  }

  /**
   * The chip that names the track the user follows, with the list of tracks under it.
   *
   * @param {AppState} state
   * @param {TrackDto | undefined} current
   */
  #pathSwitcher(state, current) {
    const open = this.#switcherOpen;
    /**
     * @param {string | null} id
     * @param {string} name
     * @param {string} count
     */
    const option = (id, name, count) => {
      const selected = (current?.id ?? null) === id;
      return h(
        'li',
        {},
        h(
          'button',
          {
            type: 'button',
            class: 'wg-path-option',
            id: `path-option-${id ?? 'all'}`,
            'aria-pressed': String(selected),
            onclick: () => this.#choose(id),
          },
          h('span', { class: 'wg-path-option-name' }, name),
          count && h('span', { class: 'wg-path-option-count' }, count),
          selected && h('i', { class: 'bi bi-check-lg', 'aria-hidden': 'true' })
        )
      );
    };
    return h(
      'section',
      { class: 'wg-path' },
      h(
        'button',
        {
          type: 'button',
          class: 'wg-path-chip',
          id: 'path-switcher',
          'aria-expanded': String(open),
          'aria-controls': 'path-options',
          onclick: () => {
            this.#switcherOpen = !this.#switcherOpen;
            this.#render(this.#store.state);
          },
        },
        h('i', { class: 'bi bi-signpost-split wg-path-icon', 'aria-hidden': 'true' }),
        h(
          'span',
          { class: 'wg-path-label' },
          h('span', { class: 'wg-path-caption' }, t('menu.path')),
          h('span', { class: 'wg-path-name' }, current ? trackTitle(current) : t('menu.path.all'))
        ),
        h('i', { class: 'bi bi-chevron-down wg-path-chevron', 'aria-hidden': 'true' })
      ),
      h(
        'ul',
        { class: 'wg-path-options', id: 'path-options', hidden: !open, 'aria-label': t('menu.path.switch') },
        state.tracks.map((track) => {
          const lessons = trackLessons(track, state);
          const solved = lessons.filter((lesson) => lesson.complete).length;
          return option(track.id, trackTitle(track), `${solved} / ${lessons.length}`);
        }),
        option(null, t('menu.path.all'), ''),
        h(
          'li',
          {},
          h(
            'a',
            { class: 'wg-path-option wg-path-guide', id: 'path-option-guide', href: Route.CHOOSE_PATH.hash, onclick: () => this.#closeSwitcher() },
            h('i', { class: 'bi bi-compass', 'aria-hidden': 'true' }),
            h('span', { class: 'wg-path-option-name' }, t('menu.path.guide'))
          )
        )
      )
    );
  }

  /**
   * The lessons of a track, numbered in its order, with the progress on the track above them.
   *
   * @param {TrackDto} track
   * @param {AppState} state
   */
  #path(track, state) {
    const lessons = trackLessons(track, state);
    const solved = lessons.filter((lesson) => lesson.complete).length;
    const percentage = lessons.length > 0 ? Math.round((solved / lessons.length) * 100) : 0;
    return h(
      'section',
      { class: 'wg-path-steps' },
      h(
        'div',
        { class: 'wg-path-progress', id: 'path-progress' },
        h('span', {}, `${t('menu.progress')}: ${solved} / ${lessons.length}`),
        h('span', { class: 'wg-path-bar', style: `--wg-progress: ${percentage}%`, 'aria-hidden': 'true' })
      ),
      h(
        'ol',
        { class: 'wg-path-lessons', 'aria-label': trackTitle(track) },
        lessons.map((lesson, index) => {
          const current = lesson.route.lessonName === state.route.lessonName;
          return h(
            'li',
            {},
            h(
              'a',
              {
                href: lesson.route.hash,
                id: `path-${lesson.route.lessonName}`,
                class: lesson.complete ? 'complete' : null,
                // Only the narrow rail hides the names; there the tooltip names the lesson.
                title: state.menuCollapsed ? lesson.title : null,
                'aria-current': current ? 'page' : null,
              },
              // The ring of the categories; the narrow rail shows the step number in it.
              progressRing(lesson.complete ? 1 : 0, 1, String(index + 1), ''),
              h('span', { class: 'wg-path-title' }, lesson.title),
              lesson.complete && h('span', { class: 'visually-hidden' }, ', solved')
            )
          );
        })
      )
    );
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
 * The menu entries of the lessons of a track, in its order. A lesson that is not in the menu (for
 * example one left out with `EXCLUDE_LESSONS`) is skipped.
 *
 * @param {TrackDto} track
 * @param {AppState} state
 * @returns {MenuLesson[]}
 */
function trackLessons(track, state) {
  /** @type {Map<string, MenuLesson>} */
  const byName = new Map();
  for (const category of state.menu) {
    for (const lesson of category.lessons) {
      if (lesson.route.lessonName) byName.set(lesson.route.lessonName, lesson);
    }
  }
  return track.lessons.flatMap((name) => byName.get(name) ?? []);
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
