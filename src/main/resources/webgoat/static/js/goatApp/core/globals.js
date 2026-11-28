// @ts-check
/**
 * Typed access to the globals the classic scripts in `main_new.html` define
 * (jQuery, Polyglot) and to the globals the lessons rely on
 * (`window.webgoat.customjs`, `window.polyglot`).
 */

/**
 * @typedef {object} PolyglotInstance
 * @property {(key: string) => string} t
 *
 * @typedef {object} CustomJs
 * Lesson callbacks registered by lesson scripts (`prepareData`,
 * `successCallback`, ...) plus the shared helpers below.
 * @property {JQueryStatic} jquery jQuery for the lessons (also the global `$`)
 * @property {JQueryStatic} jqueryVuln the deliberately outdated jQuery 2.1.4 + UI 1.10
 * @property {() => void} phoneHome
 *
 * @typedef {object} WebGoatGlobal
 * @property {CustomJs & Record<string, unknown>} customjs
 *
 * @typedef {any} JQueryStatic
 */

/** @type {any} */
const win = window;

/** @returns {JQueryStatic} */
export function jQuery() {
  return win.jQuery;
}

/**
 * jQuery 2.1.4 with jQuery UI 1.10, captured before the current jQuery loads.
 *
 * @returns {JQueryStatic}
 */
export function vulnerableJQuery() {
  return win.webgoatVulnerableJQuery;
}

/**
 * @param {Record<string, string>} phrases
 * @returns {PolyglotInstance}
 */
export function installPolyglot(phrases) {
  win.polyglot = new win.Polyglot({ phrases });
  return win.polyglot;
}

/** @param {WebGoatGlobal} webgoat */
export function installWebGoatGlobal(webgoat) {
  win.webgoat = webgoat;
}

/** @returns {CustomJs & Record<string, unknown>} */
export function customJs() {
  return win.webgoat.customjs;
}
