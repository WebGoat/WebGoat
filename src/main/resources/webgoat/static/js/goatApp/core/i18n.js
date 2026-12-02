// @ts-check
/**
 * Labels from `service/labels.mvc`, exposed to lessons as `window.polyglot`
 * (part of the lesson contract) and to the shell as {@link t}.
 */

import { Endpoint } from './api.js';
import { installPolyglot } from './globals.js';

/** @typedef {import('./api.js').Api} Api */
/** @typedef {import('./globals.js').PolyglotInstance} PolyglotInstance */

/** @type {PolyglotInstance | null} */
let polyglot = null;

/** @param {Api} api */
export async function loadLabels(api) {
  polyglot = installPolyglot(await api.json(Endpoint.LABELS));
}

/**
 * Translate a label key; unknown keys come back unchanged.
 *
 * @param {string} key
 */
export function t(key) {
  return polyglot ? polyglot.t(key) : key;
}
