// @ts-check
/**
 * The path picker: four cards (the tracks and "every lesson"), and under them
 * the lessons of the picked card with a button to start. It opens on the first
 * visit to the start page, and from "Help me choose" in the path switcher.
 *
 * A path file from a teacher (YAML, see `TrackFile.java`) is imported here; the
 * imported path becomes a card of its own and is picked.
 */

import { h, mount } from '../core/dom.js';
import { t } from '../core/i18n.js';
import { trackDescription, trackDetail, trackLevel, trackTitle } from '../domain/track.js';
import { Route } from '../router.js';

/** @typedef {import('../core/store.js').Store<import('../state.js').AppState>} AppStore */
/** @typedef {import('../state.js').AppState} AppState */
/** @typedef {import('../core/api.js').TrackDto} TrackDto */

/** Id of the "every lesson" card; it is not a track. */
const EVERYTHING = 'everything';

/** Lessons listed under the cards; the rest are named in one line. */
const LISTED = 6;

/** Icon and colour of each card; a track that is added later gets the default. */
const LOOKS = Object.freeze(
  /** @type {Record<string, { icon: string, tone: string }>} */ ({
    'first-steps': { icon: 'bi-mortarboard', tone: 'green' },
    developer: { icon: 'bi-code-slash', tone: 'blue' },
    ai: { icon: 'bi-robot', tone: 'purple' },
    [EVERYTHING]: { icon: 'bi-grid', tone: 'gray' },
  })
);
/** Imported paths, and tracks added later. */
const DEFAULT_LOOK = Object.freeze({ icon: 'bi-people', tone: 'gray' });

/**
 * @typedef {object} Card
 * @property {string} id track id, or {@link EVERYTHING}
 * @property {string} title
 * @property {string} description
 * @property {string} detail
 * @property {string} count
 * @property {string} level empty for every lesson, which has all levels
 * @property {string} start label of the start button
 * @property {{ title: string, topic: string }[]} items lessons, or categories for every lesson
 * @property {Route} first the page the start button opens
 */

export class PathPickerView {
  #store;
  #root;
  #onChoose;
  #onImport;
  #navigate;
  /** @type {string | null} */
  #selected = null;
  /** @type {{ kind: 'success' | 'danger', text: string } | null} */
  #message = null;

  /**
   * @param {{
   *   store: AppStore,
   *   root: HTMLElement,
   *   onChoose: (id: string | null) => Promise<void>,
   *   onImport: (file: File) => Promise<{ track?: TrackDto, unknownLessons?: string[], error?: string }>,
   *   navigate: (route: Route) => void,
   * }} deps
   */
  constructor({ store, root, onChoose, onImport, navigate }) {
    this.#store = store;
    this.#root = root;
    this.#onChoose = onChoose;
    this.#onImport = onImport;
    this.#navigate = navigate;
    const render = () => this.#render();
    store.watch((s) => s.tracks, render);
    store.watch((s) => s.menu, render);
  }

  /** Called when the page opens: the card of the current path is picked. */
  show() {
    const { trackId, trackChosen } = this.#store.state;
    this.#selected = trackChosen ? (trackId ?? EVERYTHING) : null;
    this.#message = null;
    this.#render();
  }

  /** @param {Event} event */
  async #import(event) {
    const input = /** @type {HTMLInputElement} */ (event.target);
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;
    const result = await this.#onImport(file);
    if (result.track) {
      this.#selected = result.track.id;
      const skipped = result.unknownLessons ?? [];
      const text = `${t('path.import.done')}: ${result.track.title}.`;
      this.#message = {
        kind: 'success',
        text: skipped.length > 0 ? `${text} ${t('path.import.skipped')} ${skipped.join(', ')}` : text,
      };
    } else {
      this.#message = { kind: 'danger', text: t(`path.import.error.${result.error ?? 'failed'}`) };
    }
    this.#render();
    document.getElementById('choose-path-import-message')?.focus();
  }

  /** @param {string} id */
  #pick(id) {
    this.#selected = id;
    this.#render();
  }

  /** @param {Card} card */
  async #start(card) {
    await this.#onChoose(card.id === EVERYTHING ? null : card.id);
    this.#navigate(card.first);
  }

  async #skip() {
    await this.#onChoose(null);
    this.#navigate(Route.START);
  }

  #render() {
    const state = this.#store.state;
    if (state.tracks.length === 0) return;
    const focused = this.#root.contains(document.activeElement) ? document.activeElement?.id : undefined;
    const cards = cardsOf(state);
    const selected = cards.find((card) => card.id === this.#selected) ?? cards[0];

    mount(
      this.#root,
      h(
        'div',
        { class: 'wg-choose' },
        h(
          'header',
          { class: 'wg-choose-head' },
          h('p', { class: 'wg-choose-eyebrow' }, t('path.welcome')),
          h('h2', { class: 'wg-choose-title', id: 'choose-path-title' }, t('path.heading')),
          h('p', { class: 'wg-choose-intro' }, t('path.intro'))
        ),
        h(
          'div',
          { class: 'wg-choose-cards', role: 'group', 'aria-labelledby': 'choose-path-title' },
          cards.map((card) => this.#card(card, card.id === selected.id))
        ),
        this.#importRow(),
        this.#panel(selected)
      )
    );

    if (focused) document.getElementById(focused)?.focus();
  }

  /**
   * @param {Card} card
   * @param {boolean} selected
   */
  #card(card, selected) {
    const look = LOOKS[card.id] ?? DEFAULT_LOOK;
    return h(
      'button',
      {
        type: 'button',
        class: selected ? 'wg-pick selected' : 'wg-pick',
        id: `pick-${card.id}`,
        'aria-pressed': String(selected),
        onclick: () => this.#pick(card.id),
      },
      h(
        'span',
        { class: 'wg-pick-top' },
        h('i', { class: `bi ${look.icon} wg-pick-icon wg-tone-${look.tone}`, 'aria-hidden': 'true' }),
        selected && h('i', { class: 'bi bi-check-lg wg-pick-check', 'aria-hidden': 'true' })
      ),
      h('span', { class: 'wg-pick-title' }, card.title),
      h('span', { class: 'wg-pick-text' }, card.description),
      h('span', { class: 'wg-pick-chips' }, h('span', { class: 'wg-tag' }, card.count), card.level && h('span', { class: 'wg-tag' }, card.level))
    );
  }

  /** "Got a path file from your teacher?" with the button that opens the file dialog. */
  #importRow() {
    const input = h('input', {
      type: 'file',
      id: 'choose-path-file',
      class: 'visually-hidden',
      accept: '.yaml,.yml,application/yaml,text/yaml',
      tabindex: '-1',
      'aria-hidden': 'true',
      onchange: (/** @type {Event} */ event) => void this.#import(event),
    });
    return h(
      'div',
      { class: 'wg-choose-import' },
      h(
        'div',
        { class: 'wg-choose-import-row' },
        h('i', { class: 'bi bi-file-earmark-arrow-up', 'aria-hidden': 'true' }),
        h('span', { class: 'wg-choose-import-text' }, t('path.import.prompt')),
        h(
          'button',
          { type: 'button', class: 'wg-button-secondary', id: 'choose-path-import', onclick: () => input.click() },
          t('path.import.button')
        ),
        input
      ),
      this.#message &&
        h(
          'div',
          {
            class: `alert alert-${this.#message.kind} mb-0`,
            id: 'choose-path-import-message',
            role: this.#message.kind === 'danger' ? 'alert' : 'status',
            tabindex: '-1',
          },
          this.#message.text
        )
    );
  }

  /** @param {Card} card */
  #panel(card) {
    const listed = card.items.slice(0, LISTED);
    const rest = card.items.slice(LISTED);
    return h(
      'section',
      { class: 'wg-card wg-choose-panel', 'aria-live': 'polite', 'aria-labelledby': 'choose-path-picked' },
      h(
        'div',
        { class: 'wg-choose-summary' },
        h('p', { class: 'wg-choose-caption' }, t('path.yours')),
        h('h3', { class: 'wg-choose-picked', id: 'choose-path-picked' }, card.title),
        h('p', { class: 'wg-choose-detail' }, card.detail),
        h(
          'div',
          { class: 'wg-choose-actions' },
          h(
            'button',
            { type: 'button', class: 'wg-button-primary', id: 'choose-path-start', onclick: () => void this.#start(card) },
            card.start,
            h('i', { class: 'bi bi-arrow-right', 'aria-hidden': 'true' })
          ),
          card.id !== EVERYTHING &&
            h(
              'button',
              { type: 'button', class: 'wg-choose-skip', id: 'choose-path-skip', onclick: () => void this.#skip() },
              t('path.skip')
            )
        )
      ),
      h(
        'ol',
        { class: 'wg-choose-lessons' },
        listed.map((item, index) =>
          h(
            'li',
            { class: index === 0 ? 'first' : null },
            h('span', { class: 'wg-choose-number', 'aria-hidden': 'true' }, String(index + 1)),
            h('span', { class: 'wg-choose-lesson' }, item.title),
            item.topic && h('span', { class: 'wg-choose-topic' }, item.topic)
          )
        ),
        rest.length > 0 &&
          h(
            'li',
            { class: 'wg-choose-more' },
            `+ ${rest.length} ${t('path.more')}: ${rest.map((item) => item.title).join(', ')}`
          )
      )
    );
  }
}

/**
 * The cards: one per track, then every lesson. Lesson titles come from the menu,
 * so a lesson that is not in the menu is left out, as in the menu itself.
 *
 * @param {AppState} state
 * @returns {Card[]}
 */
function cardsOf(state) {
  /** @type {Map<string, { title: string, route: Route }>} */
  const lessons = new Map();
  for (const category of state.menu) {
    for (const lesson of category.lessons) {
      if (lesson.route.lessonName) lessons.set(lesson.route.lessonName, lesson);
    }
  }
  /** @type {Card[]} */
  const tracks = state.tracks.map((track) => {
    const names = track.lessons.filter((name) => lessons.has(name));
    const items = names.map((name) => ({
      title: lessons.get(name)?.title ?? name,
      topic: state.lessonTopics[name] ? t(state.lessonTopics[name]) : '',
    }));
    const first = names.length > 0 ? Route.lesson(names[0]) : Route.START;
    return {
      id: track.id,
      title: trackTitle(track),
      description: trackDescription(track),
      detail: trackDetail(track),
      count: `${names.length} ${t(names.length === 1 ? 'path.lesson' : 'path.lessons')}`,
      level: trackLevel(track),
      start: `${t('path.start')} ${items[0]?.title ?? ''}`.trim(),
      items,
      first,
    };
  });
  const lessonCount = state.menu.reduce((sum, category) => sum + category.lessons.length, 0);
  const everything = {
    id: EVERYTHING,
    title: t('path.everything.title'),
    description: t('path.everything.description'),
    detail: t('path.everything.detail'),
    count: `${lessonCount} ${t('path.lessons')}`,
    level: '',
    start: t('path.everything.start'),
    items: state.menu.map((category) => ({ title: category.title, topic: '' })),
    first: Route.START,
  };
  return [...tracks, everything];
}
