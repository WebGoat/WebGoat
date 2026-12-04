// @ts-check
/**
 * Keeps server data in the store up to date: the lesson menu, the progress
 * on the current lesson, the hints and the mailbox count.
 *
 * For now this polls, like the Backbone shell did; the intervals live here
 * so they can later be replaced by server-sent events in one place.
 */

import { AppEvent } from './core/bus.js';
import { Endpoint } from './core/api.js';
import { t } from './core/i18n.js';
import { Hint } from './domain/hint.js';
import { MenuCategory, menuSignature } from './domain/menu.js';
import { Progress } from './domain/progress.js';

/** @typedef {import('./core/api.js').Api} Api */
/** @typedef {import('./core/api.js').MenuItemDto} MenuItemDto */
/** @typedef {import('./core/api.js').HintDto} HintDto */
/** @typedef {import('./core/api.js').LessonOverviewDto} LessonOverviewDto */
/** @typedef {import('./core/bus.js').EventBus} EventBus */
/** @typedef {import('./core/store.js').Store<import('./state.js').AppState>} AppStore */
/** @typedef {import('./views/mailbox.js').MailboxView} MailboxView */

export const PollInterval = Object.freeze({
  MENU_MS: 5000,
  PROGRESS_MS: 5000,
  MAILBOX_MS: 3000,
});

export class ServerSync {
  #api;
  #store;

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
    setInterval(() => void this.refreshMenu(), PollInterval.MENU_MS);
    setInterval(() => void this.refreshProgress(), PollInterval.PROGRESS_MS);
  }

  async refreshMenu() {
    /** @type {MenuItemDto[]} */
    const dtos = await this.#api.json(Endpoint.MENU).catch(() => null);
    if (!dtos) return;
    const menu = Object.freeze(dtos.map((dto) => MenuCategory.fromDto(dto, t)));
    if (menuSignature(menu) !== menuSignature(this.#store.state.menu)) this.#store.set({ menu });
  }

  async refreshProgress() {
    const name = this.#store.state.lesson?.name;
    if (!name) return;
    /** @type {LessonOverviewDto[]} */
    const overview = await this.#api.json(Endpoint.lessonOverview(name)).catch(() => null);
    const { lesson, progress } = this.#store.state;
    if (!overview || lesson?.name !== name) return;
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
    const refresh = async () => {
      const response = await fetch(mailbox.countUrl, { credentials: 'same-origin' }).catch(() => null);
      /** @type {{ count: number } | null} */
      const data = response?.ok ? await response.json() : null;
      mailbox.showCount(data?.count ?? 0);
    };
    void refresh();
    setInterval(refresh, PollInterval.MAILBOX_MS);
    // Refresh straight away when the user returns to the tab, e.g. after reading mail.
    document.addEventListener('visibilitychange', () => {
      if (!document.hidden) void refresh();
    });
  }
}
