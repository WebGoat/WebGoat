// @ts-check
/**
 * "Show hints" / "Reset lesson" buttons and the hint panel.
 *
 * Only hints of the assignments on the current page are shown; the panel
 * closes and starts at the first hint whenever the page changes.
 */

import { setVisible } from '../core/dom.js';
import { jQuery } from '../core/globals.js';
import { t } from '../core/i18n.js';
import { Hint } from '../domain/hint.js';
import { HIDDEN_HINTS, currentPage } from '../state.js';

/** @typedef {import('../core/store.js').Store<import('../state.js').AppState>} AppStore */
/** @typedef {import('../state.js').AppState} AppState */

/**
 * @typedef {object} HintElements
 * @property {HTMLElement} showButton  `#show-hints-button`
 * @property {HTMLElement} resetButton `#restart-lesson-button`
 * @property {HTMLElement} panel       `#lesson-hint-container`
 * @property {HTMLElement} content     `#lesson-hint-content`
 * @property {HTMLElement} previous    `#show-prev-hint`
 * @property {HTMLElement} next        `#show-next-hint`
 * @property {HTMLElement} position    `#lesson-hint-position`
 */

/** @param {AppState} state */
function pageHints(state) {
  return Hint.forPage(state.hints, currentPage(state));
}

export class HintsView {
  #store;
  #el;

  /**
   * @param {{ store: AppStore, elements: HintElements, onReset: () => void }} deps
   */
  constructor({ store, elements, onReset }) {
    this.#store = store;
    this.#el = elements;

    elements.showButton.addEventListener('click', () => this.#update((p) => ({ ...p, visible: !p.visible })));
    elements.previous.addEventListener('click', () => this.#step(-1));
    elements.next.addEventListener('click', () => this.#step(1));
    elements.resetButton.addEventListener('click', onReset);

    store.watch(currentPage, () => store.set({ hintPanel: HIDDEN_HINTS }));
    const render = () => this.#render(store.state);
    store.watch((s) => s.hintPanel, render);
    store.watch((s) => s.hints, render);
    store.watch(currentPage, render);
  }

  /** @param {number} delta */
  #step(delta) {
    const count = pageHints(this.#store.state).length;
    this.#update((p) => ({ ...p, index: Math.min(Math.max(p.index + delta, 0), count - 1) }));
  }

  /** @param {(panel: import('../state.js').HintPanel) => import('../state.js').HintPanel} change */
  #update(change) {
    this.#store.set((s) => ({ hintPanel: Object.freeze(change(s.hintPanel)) }));
  }

  /** @param {AppState} state */
  #render(state) {
    const hints = pageHints(state);
    const { visible, index } = state.hintPanel;
    const open = visible && hints.length > 0;

    setVisible(this.#el.showButton, hints.length > 0);
    this.#el.showButton.textContent = t(open ? 'hide.hints' : 'show.hints');
    this.#el.panel.style.display = open ? 'block' : 'none';
    this.#el.previous.style.visibility = index > 0 ? 'visible' : 'hidden';
    this.#el.next.style.visibility = index < hints.length - 1 ? 'visible' : 'hidden';
    this.#el.position.textContent = open ? `Hint ${index + 1} of ${hints.length}` : '';
    this.#el.showButton.setAttribute('aria-expanded', String(open));

    // Hint texts are lesson content (HTML from the lesson's labels).
    jQuery()(this.#el.content).html(open ? t(hints[index].text) : '');
  }
}
