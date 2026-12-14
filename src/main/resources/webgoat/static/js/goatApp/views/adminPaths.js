// @ts-check
/**
 * Administration, Paths tab: put a path together and download it as a path
 * file. Each student runs their own WebGoat, so the file is how a path gets to
 * a class: students import it on the start page (see `views/path.js`).
 */

import { Endpoint } from '../core/api.js';
import { h, mount } from '../core/dom.js';
import { t } from '../core/i18n.js';
import { trackDescription, trackTitle } from '../domain/track.js';

/** @typedef {import('../core/api.js').Api} Api */
/** @typedef {import('../core/api.js').AdminLessonDto} AdminLessonDto */
/** @typedef {import('../core/store.js').Store<import('../state.js').AppState>} AppStore */

const LEVELS = Object.freeze(['level.beginner', 'level.intermediate', 'level.advanced']);

/** Why the server refused the path, by the code it sent. */
const ERRORS = Object.freeze(
  /** @type {Record<string, string>} */ ({
    title: 'Give the path a name.',
    lessons: 'Add at least one lesson.',
    'too.long': 'The name or the line for students is too long.',
    'too.many.lessons': 'A path can have at most 100 lessons.',
    'unknown.lessons': 'The path has a lesson this WebGoat does not have.',
  })
);

export class AdminPathsView {
  #api;
  #store;
  #root;
  /** @type {AdminLessonDto[]} */
  #catalog = [];
  /** @type {Map<string, AdminLessonDto>} */
  #byId = new Map();
  #title = '';
  #description = '';
  /** @type {string[]} */
  #lessons = [];
  /** @type {string | null} */
  #level = null;
  /** @type {string | null} */
  #topic = null;
  #query = '';
  /** @type {HTMLElement | null} */
  #chosenList = null;
  /** @type {HTMLElement | null} */
  #results = null;
  /** @type {HTMLElement | null} */
  #filters = null;
  /** @type {HTMLElement | null} */
  #message = null;
  /** @type {HTMLInputElement | null} */
  #titleInput = null;
  /** @type {HTMLInputElement | null} */
  #descriptionInput = null;

  /** @param {{ api: Api, store: AppStore, root: HTMLElement }} deps */
  constructor({ api, store, root }) {
    this.#api = api;
    this.#store = store;
    this.#root = root;
  }

  async show() {
    if (this.#catalog.length === 0) {
      try {
        this.#catalog = await this.#api.json(Endpoint.ADMIN_LESSONS);
      } catch {
        mount(this.#root, h('div', { class: 'alert alert-danger' }, 'Unable to load the lessons.'));
        return;
      }
      this.#byId = new Map(this.#catalog.map((lesson) => [lesson.id, lesson]));
    }
    this.#render();
  }

  #render() {
    this.#titleInput = h('input', {
      type: 'text',
      class: 'form-control',
      id: 'admin-path-title',
      maxlength: 80,
      value: this.#title,
      oninput: (/** @type {Event} */ e) => (this.#title = /** @type {HTMLInputElement} */ (e.target).value),
    });
    this.#descriptionInput = h('input', {
      type: 'text',
      class: 'form-control',
      id: 'admin-path-description',
      maxlength: 300,
      value: this.#description,
      oninput: (/** @type {Event} */ e) => (this.#description = /** @type {HTMLInputElement} */ (e.target).value),
    });
    this.#chosenList = h('ol', { class: 'wg-builder-list', id: 'admin-path-lessons' });
    this.#filters = h('div', { class: 'wg-builder-filters' });
    this.#results = h('div', { class: 'wg-builder-results', id: 'admin-path-results' });
    this.#message = h('div', { id: 'admin-path-message' });

    mount(
      this.#root,
      h(
        'section',
        { class: 'wg-card wg-builder' },
        h('h2', {}, 'Share a path with your class'),
        h(
          'p',
          { class: 'text-body-secondary' },
          'Put a path together and download it as a path file. Students import the file on the start page, under "Got a path file from your teacher?".'
        ),
        h(
          'div',
          { class: 'row g-3' },
          h(
            'div',
            { class: 'col-md-4' },
            h('label', { class: 'form-label', for: 'admin-path-start' }, 'Start from'),
            this.#startFrom()
          ),
          h('div', { class: 'col-md-4' }, h('label', { class: 'form-label', for: 'admin-path-title' }, 'Name'), this.#titleInput),
          h(
            'div',
            { class: 'col-md-4' },
            h('label', { class: 'form-label', for: 'admin-path-description' }, 'Shown to students (optional)'),
            this.#descriptionInput
          )
        ),
        h('h3', { class: 'wg-builder-heading' }, 'Lessons, in order'),
        this.#chosenList,
        h('h3', { class: 'wg-builder-heading' }, 'Add lessons'),
        h(
          'div',
          { class: 'wg-builder-add' },
          h('label', { class: 'visually-hidden', for: 'admin-path-search' }, 'Search lessons'),
          h('input', {
            type: 'search',
            class: 'form-control',
            id: 'admin-path-search',
            placeholder: 'Search by title, or filter by level and topic',
            oninput: (/** @type {Event} */ e) => {
              this.#query = /** @type {HTMLInputElement} */ (e.target).value;
              this.#renderResults();
            },
          }),
          this.#filters,
          this.#results
        ),
        h(
          'div',
          { class: 'wg-builder-actions' },
          h(
            'button',
            { type: 'button', class: 'wg-button-primary', id: 'admin-path-download', onclick: () => void this.#download() },
            h('i', { class: 'bi bi-download', 'aria-hidden': 'true' }),
            'Download path file'
          )
        ),
        this.#message
      )
    );
    this.#renderChosen();
    this.#renderFilters();
    this.#renderResults();
  }

  /** A built-in or imported path to start from; it fills the lessons, and the name when empty. */
  #startFrom() {
    const tracks = this.#store.state.tracks;
    return h(
      'select',
      {
        class: 'form-select',
        id: 'admin-path-start',
        onchange: (/** @type {Event} */ e) => {
          const id = /** @type {HTMLSelectElement} */ (e.target).value;
          const track = tracks.find((candidate) => candidate.id === id);
          if (!track) return;
          this.#lessons = track.lessons.filter((lesson) => this.#byId.has(lesson));
          if (!this.#title.trim()) this.#title = trackTitle(track);
          if (!this.#description.trim()) this.#description = trackDescription(track);
          if (this.#titleInput) this.#titleInput.value = this.#title;
          if (this.#descriptionInput) this.#descriptionInput.value = this.#description;
          this.#renderChosen();
          this.#renderResults();
        },
      },
      h('option', { value: '' }, 'An empty path'),
      tracks.map((track) => h('option', { value: track.id }, trackTitle(track)))
    );
  }

  #renderChosen() {
    if (!this.#chosenList) return;
    if (this.#lessons.length === 0) {
      mount(this.#chosenList, h('li', { class: 'wg-builder-empty' }, 'No lessons yet. Add them below, or start from a path.'));
      return;
    }
    mount(
      this.#chosenList,
      this.#lessons.map((id, index) => {
        const lesson = this.#byId.get(id);
        const title = lesson ? t(lesson.title) : id;
        return h(
          'li',
          { class: 'wg-builder-row' },
          h('span', { class: 'wg-builder-number', 'aria-hidden': 'true' }, String(index + 1)),
          h('span', { class: 'wg-builder-title' }, title),
          lesson?.level && h('span', { class: 'wg-tag wg-tag-level' }, t(lesson.level)),
          h('span', { class: 'wg-builder-topic' }, lesson?.topics[0] ? t(lesson.topics[0]) : ''),
          iconButton('bi-arrow-up', `Move ${title} up`, index === 0, () => this.#move(index, -1)),
          iconButton('bi-arrow-down', `Move ${title} down`, index === this.#lessons.length - 1, () => this.#move(index, 1)),
          iconButton('bi-x-lg', `Remove ${title}`, false, () => this.#remove(index))
        );
      })
    );
  }

  #renderFilters() {
    if (!this.#filters) return;
    const topics = [...new Set(this.#catalog.flatMap((lesson) => lesson.topics))];
    /**
     * @param {string} key
     * @param {boolean} on
     * @param {() => void} toggle
     */
    const chip = (key, on, toggle) =>
      h('button', { type: 'button', class: on ? 'wg-filter on' : 'wg-filter', 'aria-pressed': String(on), onclick: toggle }, t(key));
    mount(
      this.#filters,
      h('span', { class: 'wg-builder-filter-label' }, 'Level'),
      LEVELS.map((level) =>
        chip(level, this.#level === level, () => {
          this.#level = this.#level === level ? null : level;
          this.#renderFilters();
          this.#renderResults();
        })
      ),
      h('span', { class: 'wg-builder-filter-label' }, 'Topic'),
      topics.map((topic) =>
        chip(topic, this.#topic === topic, () => {
          this.#topic = this.#topic === topic ? null : topic;
          this.#renderFilters();
          this.#renderResults();
        })
      )
    );
  }

  #renderResults() {
    if (!this.#results) return;
    const query = this.#query.trim().toLowerCase();
    const matches = this.#catalog.filter(
      (lesson) =>
        !this.#lessons.includes(lesson.id) &&
        (!this.#level || lesson.level === this.#level) &&
        (!this.#topic || lesson.topics.includes(this.#topic)) &&
        (!query || t(lesson.title).toLowerCase().includes(query))
    );
    mount(
      this.#results,
      matches.length === 0
        ? h('span', { class: 'text-body-secondary' }, 'No other lessons match.')
        : matches.map((lesson) =>
            h(
              'button',
              { type: 'button', class: 'wg-builder-candidate', 'data-lesson': lesson.id, onclick: () => this.#add(lesson.id) },
              h('i', { class: 'bi bi-plus-lg', 'aria-hidden': 'true' }),
              t(lesson.title)
            )
          )
    );
  }

  /** @param {string} id */
  #add(id) {
    this.#lessons = [...this.#lessons, id];
    this.#renderChosen();
    this.#renderResults();
  }

  /** @param {number} index */
  #remove(index) {
    this.#lessons = this.#lessons.filter((_, i) => i !== index);
    this.#renderChosen();
    this.#renderResults();
  }

  /**
   * @param {number} index
   * @param {number} by -1 for up, 1 for down
   */
  #move(index, by) {
    const lessons = [...this.#lessons];
    [lessons[index], lessons[index + by]] = [lessons[index + by], lessons[index]];
    this.#lessons = lessons;
    this.#renderChosen();
    document.querySelectorAll('#admin-path-lessons .wg-builder-row')[index + by]?.querySelector(by < 0 ? '[data-icon="bi-arrow-up"]' : '[data-icon="bi-arrow-down"]')?.closest('button')?.focus();
  }

  async #download() {
    const body = { title: this.#title, description: this.#description || null, lessons: this.#lessons };
    const { ok, blob, fileName, error } = await this.#api.download(Endpoint.ADMIN_EXPORT_TRACK, body);
    if (!this.#message) return;
    if (!ok || !blob) {
      mount(this.#message, h('div', { class: 'alert alert-danger mt-3', role: 'alert' }, ERRORS[error ?? ''] ?? 'The path file could not be made.'));
      return;
    }
    const url = URL.createObjectURL(blob);
    const link = h('a', { href: url, download: fileName ?? 'webgoat-path.yaml', hidden: true });
    document.body.append(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
    mount(
      this.#message,
      h('div', { class: 'alert alert-success mt-3', role: 'status' }, `Downloaded ${fileName ?? 'the path file'}. Share it with your class.`)
    );
  }
}

/**
 * @param {string} icon
 * @param {string} label
 * @param {boolean} disabled
 * @param {() => void} onclick
 */
function iconButton(icon, label, disabled, onclick) {
  return h(
    'button',
    { type: 'button', class: 'wg-builder-icon', 'aria-label': label, title: label, disabled, onclick },
    h('i', { class: `bi ${icon}`, 'data-icon': icon, 'aria-hidden': 'true' })
  );
}
