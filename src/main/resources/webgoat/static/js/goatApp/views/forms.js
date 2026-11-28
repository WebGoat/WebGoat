// @ts-check
/**
 * Submits assignment forms (`form.attack-form`) the way lessons expect.
 *
 * Lesson contract, unchanged from the Backbone shell:
 * - form attributes `action`, `method`, `enctype`, `contentType`, and the
 *   names of `webgoat.customjs` functions in `prepareData`,
 *   `additionalHeaders`, `successCallback`, `failureCallback` and
 *   `informationalCallback`;
 * - the response is an AttackResult; `feedback` and `output` go through
 *   `polyglot.t()` into `.attack-feedback` / `.attack-output` of the
 *   surrounding `.attack-container`;
 * - `.assignment-success i` next to the form loses `hidden` when solved.
 *
 * Feedback and output are inserted with jQuery `.html()` on purpose: several
 * lessons (XSS) reflect markup in them and rely on it being rendered.
 */

import { customJs, jQuery } from '../core/globals.js';
import { t } from '../core/i18n.js';
import { Assignment } from '../domain/lesson.js';

/**
 * @typedef {object} AttackResult
 * @property {string} [feedback]
 * @property {string} [output]
 * @property {boolean} [attemptWasMade]
 * @property {boolean} [assignmentCompleted]
 * @property {boolean} [lessonCompleted]
 */

/** Names of the form attributes that are part of the lesson contract. */
export const FormAttribute = Object.freeze({
  PREPARE_DATA: 'prepareData',
  ADDITIONAL_HEADERS: 'additionalHeaders',
  SUCCESS_CALLBACK: 'successCallback',
  FAILURE_CALLBACK: 'failureCallback',
  INFORMATIONAL_CALLBACK: 'informationalCallback',
  CONTENT_TYPE: 'contentType',
});

/** Outcome of one submission, derived from the AttackResult. */
export const Outcome = Object.freeze({
  SOLVED: 'solved',
  FAILED: 'failed',
  INFORMATIONAL: 'informational',
});

/** @typedef {typeof Outcome[keyof typeof Outcome]} OutcomeValue */

const DEFAULT_CONTENT_TYPE = 'application/x-www-form-urlencoded; charset=UTF-8';
const MULTIPART = 'multipart/form-data';

/**
 * @param {AttackResult} result
 * @returns {OutcomeValue}
 */
export function outcomeOf(result) {
  if (!result.attemptWasMade) return Outcome.INFORMATIONAL;
  return result.lessonCompleted || result.assignmentCompleted ? Outcome.SOLVED : Outcome.FAILED;
}

/**
 * @typedef {object} FormBindingOptions
 * @property {(assignment: Assignment) => void} onSolved
 */

/**
 * Bind every assignment form inside `root`.
 *
 * @param {ParentNode} root
 * @param {FormBindingOptions} options
 */
export function bindAssignmentForms(root, options) {
  for (const form of root.querySelectorAll('form.attack-form')) {
    form.addEventListener('submit', (event) => {
      event.preventDefault();
      void submit(/** @type {HTMLFormElement} */ (form), options);
    });
  }
}

/**
 * Hide feedback and output of all assignments inside `root`.
 *
 * @param {ParentNode} root
 */
export function hideFeedback(root) {
  for (const el of root.querySelectorAll('.attack-feedback, .attack-output')) {
    /** @type {HTMLElement} */ (el).style.display = 'none';
  }
}

/**
 * @param {HTMLFormElement} form
 * @param {FormBindingOptions} options
 */
async function submit(form, options) {
  const container = form.closest('.attack-container');
  let response;
  try {
    response = await fetch(...buildRequest(form));
  } catch (error) {
    console.error(error);
    return;
  }

  if (!response.ok) {
    console.error(`${response.status} ${response.statusText} for ${response.url}`);
    if (response.status === 403) render(container, '.attack-feedback', await response.text());
    return;
  }

  /** @type {AttackResult} */
  const result = await response.json().catch(() => ({}));
  render(container, '.attack-feedback', result.feedback ?? '');
  render(container, '.attack-output', result.output ?? '');

  const outcome = outcomeOf(result);
  if (outcome !== Outcome.INFORMATIONAL) setSolvedMark(form, outcome === Outcome.SOLVED);
  const callbackAttribute = {
    [Outcome.SOLVED]: FormAttribute.SUCCESS_CALLBACK,
    [Outcome.FAILED]: FormAttribute.FAILURE_CALLBACK,
    [Outcome.INFORMATIONAL]: FormAttribute.INFORMATIONAL_CALLBACK,
  }[outcome];
  lessonCallback(form, callbackAttribute)?.(result);

  if (outcome === Outcome.SOLVED) options.onSolved(Assignment.fromForm(form));
}

/**
 * Translate the form into `fetch` arguments, mirroring what `$.ajax` did.
 *
 * @param {HTMLFormElement} form
 * @returns {[string, RequestInit]}
 */
function buildRequest(form) {
  const method = (form.getAttribute('method') || 'GET').toUpperCase();
  const multipart = form.getAttribute('enctype') === MULTIPART;
  const prepared = lessonCallback(form, FormAttribute.PREPARE_DATA)?.();
  const data = prepared ?? (multipart ? new FormData(form) : serialize(form));
  const extraHeaders = lessonCallback(form, FormAttribute.ADDITIONAL_HEADERS)?.() ?? {};

  /** @type {Record<string, string>} */
  const headers = { 'X-Requested-With': 'XMLHttpRequest', ...extraHeaders };
  let url = form.getAttribute('action') ?? '';
  /** @type {BodyInit | undefined} */
  let body;

  const encoded = data instanceof FormData || typeof data === 'string' ? data : jQuery().param(data);
  if (method === 'GET' || method === 'HEAD') {
    if (typeof encoded === 'string' && encoded) url += (url.includes('?') ? '&' : '?') + encoded;
  } else {
    body = encoded;
    if (!(encoded instanceof FormData)) {
      headers['Content-Type'] = form.getAttribute(FormAttribute.CONTENT_TYPE) || DEFAULT_CONTENT_TYPE;
    }
  }
  return [url, { method, headers, body, credentials: 'same-origin' }];
}

/**
 * `application/x-www-form-urlencoded` like jQuery's `.serialize()`: file inputs are skipped.
 *
 * @param {HTMLFormElement} form
 */
function serialize(form) {
  const params = new URLSearchParams();
  for (const [name, value] of new FormData(form)) {
    if (typeof value === 'string') params.append(name, value);
  }
  return params.toString();
}

/**
 * The `webgoat.customjs` function a form attribute names, if the lesson defined it.
 *
 * @param {HTMLFormElement} form
 * @param {string} attribute
 * @returns {((...args: unknown[]) => any) | undefined}
 */
function lessonCallback(form, attribute) {
  const name = form.getAttribute(attribute);
  const fn = name ? customJs()[name] : undefined;
  return typeof fn === 'function' ? /** @type {(...args: unknown[]) => any} */ (fn) : undefined;
}

/**
 * @param {HTMLFormElement} form
 * @param {boolean} solved
 */
function setSolvedMark(form, solved) {
  for (const sibling of form.parentElement?.children ?? []) {
    if (!sibling.classList.contains('assignment-success')) continue;
    for (const icon of sibling.querySelectorAll('i')) icon.classList.toggle('hidden', !solved);
  }
}

/**
 * Lesson sink: server text, translated, inserted as HTML (see the file header).
 *
 * @param {Element | null} container
 * @param {string} selector
 * @param {string} text
 */
function render(container, selector, text) {
  if (!container) return;
  // Slashes are leftover escapes from the JSON serialization on the server.
  const unescaped = text.replace(/\\(.)/g, '$1');
  jQuery()(container.querySelectorAll(selector))
    .html(t(unescaped) || '')
    .show(400);
}
