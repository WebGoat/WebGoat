// @ts-check
/**
 * Keeps server data in the store up to date: the lesson menu, the progress
 * on the current lesson, the hints and the mailbox count.
 *
 * The server says when something changed through server-sent events (see
 * events.js). Only when the browser cannot keep that stream open does this
 * ask every few seconds, like the old shell did.
 */

import { AppEvent } from './core/bus.js';
import { Endpoint } from './core/api.js';
import { t } from './core/i18n.js';
import { Hint } from './domain/hint.js';
import { MenuCategory, menuSignature } from './domain/menu.js';
import { Progress } from './domain/progress.js';
import { ServerEvents } from './events.js';

/** @typedef {import('./core/api.js').Api} Api */
/** @typedef {import('./core/api.js').MenuItemDto} MenuItemDto */
/** @typedef {import('./core/api.js').HintDto} HintDto */
/** @typedef {import('./core/api.js').TracksDto} TracksDto */
/** @typedef {import('./core/api.js').TrackDto} TrackDto */
/** @typedef {import('./core/api.js').ImportResultDto} ImportResultDto */
/** @typedef {import('./core/api.js').LessonOverviewDto} LessonOverviewDto */
/** @typedef {import('./core/bus.js').EventBus} EventBus */
/** @typedef {import('./core/store.js').Store<import('./state.js').AppState>} AppStore */
/** @typedef {import('./views/mailbox.js').MailboxView} MailboxView */

/** Only used when server-sent events are not available. */
export const PollInterval = Object.freeze({
  MENU_MS: 5000,
  PROGRESS_MS: 5000,
  MAILBOX_MS: 3000,
});

/**
 * Numbers the requests for the same data. One change on the server can start
 * several requests, and their answers can arrive in another order. Without
 * this, an old answer that arrives last replaces the new one, and nothing
 * loads the data again until the next change.
 */
class LatestAnswer {
  #asked = 0;
  #shown = 0;

  /** @returns {() => boolean} call it with the answer: `false` when a newer answer was already used */
  ask() {
    const number = ++this.#asked;
    return () => {
      if (number < this.#shown) return false;
      this.#shown = number;
      return true;
    };
  }
}

export class ServerSync {
  #menuAnswers = new LatestAnswer();
  #progressAnswers = new LatestAnswer();
  #api;
  #store;
  /** @type {() => Promise<void>} */
  #refreshMailbox = async () => {};
  #polling = false;

  /** @param {{ api: Api, bus: EventBus, store: AppStore }} deps */
  constructor({ api, bus, store }) {
    this.#api = api;
    this.#store = store;

    const refresh = () => {
      void this.refreshMenu();
      void this.refreshProgress();
    };
    bus.on(AppEvent.LESSON_LOADED, () => void this.refreshProgress());
    bus.on(AppEvent.ASSIGNMENT_SOLVED, refresh);
    bus.on(AppEvent.LESSON_RESET, refresh);
  }

  start() {
    void this.refreshMenu();
    void this.loadHints();
  }

  /**
   * Loads the tracks and the one the user follows.
   *
   * @returns {Promise<boolean>} whether the user has picked a path yet; `true` when the tracks
   *   cannot be loaded, so the start page does not get stuck on the path picker
   */
  async loadTracks() {
    /** @type {TracksDto | null} */
    const dto = await this.#api.json(Endpoint.TRACKS).catch(() => null);
    if (!dto) return true;
    const tracks = Object.freeze(dto.tracks.map((track) => Object.freeze({ ...track, lessons: Object.freeze([...track.lessons]) })));
    this.#store.set({
      tracks,
      trackId: dto.current,
      trackChosen: dto.chosen,
      lessonTopics: Object.freeze({ ...dto.lessonTopics }),
    });
    return dto.chosen;
  }

  /**
   * Import a path from a file, then load the tracks again so it is listed.
   *
   * @param {File} file
   * @returns {Promise<{ track?: TrackDto, unknownLessons?: string[], error?: string }>}
   */
  async importTrack(file) {
    const form = new FormData();
    form.append('file', file);
    const { ok, body } = await this.#api.upload(Endpoint.IMPORT_TRACK, form).catch(() => ({ ok: false, body: null }));
    if (!ok) return { error: body?.error ?? 'failed' };
    await this.loadTracks();
    const result = /** @type {ImportResultDto} */ (body);
    return { track: result.track, unknownLessons: result.unknownLessons };
  }

  /**
   * Follow a track, or `null` for every lesson. The menu changes straight away.
   *
   * @param {string | null} id
   */
  async chooseTrack(id) {
    const { trackId, trackChosen } = this.#store.state;
    this.#store.set({ trackId: id, trackChosen: true });
    await this.#api
      .put(Endpoint.CURRENT_TRACK, { track: id })
      .catch(() => this.#store.set({ trackId, trackChosen }));
  }

  /**
   * Loads the menu, the progress and the mailbox count again whenever the
   * server says they changed.
   *
   * @param {string} url
   */
  listen(url) {
    new ServerEvents(url, {
      onProgress: () => {
        void this.refreshMenu();
        void this.refreshProgress();
      },
      onMail: () => void this.#refreshMailbox(),
      onUnavailable: () => this.#startPolling(),
    }).start();
  }

  #startPolling() {
    if (this.#polling) return;
    this.#polling = true;
    setInterval(() => void this.refreshMenu(), PollInterval.MENU_MS);
    setInterval(() => void this.refreshProgress(), PollInterval.PROGRESS_MS);
    setInterval(() => void this.#refreshMailbox(), PollInterval.MAILBOX_MS);
  }

  async refreshMenu() {
    const isLatest = this.#menuAnswers.ask();
    /** @type {MenuItemDto[]} */
    const dtos = await this.#api.json(Endpoint.MENU).catch(() => null);
    if (!dtos || !isLatest()) return;
    const menu = Object.freeze(dtos.map((dto) => MenuCategory.fromDto(dto, t)));
    if (menuSignature(menu) !== menuSignature(this.#store.state.menu)) this.#store.set({ menu });
  }

  async refreshProgress() {
    const name = this.#store.state.lesson?.name;
    if (!name) return;
    const isLatest = this.#progressAnswers.ask();
    /** @type {LessonOverviewDto[]} */
    const overview = await this.#api.json(Endpoint.lessonOverview(name)).catch(() => null);
    const { lesson, progress } = this.#store.state;
    if (!overview || lesson?.name !== name || !isLatest()) return;
    const next = Progress.fromOverview(name, overview);
    if (!progress || !progress.equals(next)) this.#store.set({ progress: next });
  }

  async loadHints() {
    /** @type {HintDto[]} */
    const dtos = await this.#api.json(Endpoint.HINTS).catch(() => []);
    this.#store.set({ hints: Object.freeze(dtos.map(Hint.fromDto)) });
  }

  /** @param {MailboxView} mailbox */
  watchMailbox(mailbox) {
    const answers = new LatestAnswer();
    const refresh = async () => {
      const isLatest = answers.ask();
      const response = await fetch(mailbox.countUrl, { credentials: 'same-origin' }).catch(() => null);
      /** @type {{ count: number } | null} */
      const data = response?.ok ? await response.json() : null;
      if (isLatest()) mailbox.showCount(data?.count ?? 0);
    };
    this.#refreshMailbox = refresh;
    void refresh();
    // Refresh straight away when the user returns to the tab, e.g. after reading mail.
    document.addEventListener('visibilitychange', () => {
      if (!document.hidden) void refresh();
    });
  }
}
