// @ts-check
/**
 * "There was an unexpected error" banner, shown for three seconds after a
 * failed shell request.
 */

import { AppEvent } from '../core/bus.js';
import { setVisible } from '../core/dom.js';

/** @typedef {import('../core/bus.js').EventBus} EventBus */

const VISIBLE_MS = 3000;

export class ErrorNotificationView {
  /** @type {ReturnType<typeof setTimeout> | undefined} */
  #timer;

  /** @param {{ bus: EventBus, root: HTMLElement }} deps */
  constructor({ bus, root }) {
    setVisible(root, false);
    bus.on(AppEvent.REQUEST_FAILED, () => {
      setVisible(root, true);
      clearTimeout(this.#timer);
      this.#timer = setTimeout(() => setVisible(root, false), VISIBLE_MS);
    });
  }
}
