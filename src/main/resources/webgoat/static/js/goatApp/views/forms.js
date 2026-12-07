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
 * - `.assignment-success i` next to the form loses `hidden` when solved;
 * - the `marks` of a quiz colour its questions (see `quiz.js`).
 *
 * Feedback and output are inserted with jQuery `.html()` on purpose: several
 * lessons (XSS) reflect markup in them and rely on it being rendered.
 */

import { h, mount } from '../core/dom.js';
import { customJs, jQuery } from '../core/globals.js';
import { t } from '../core/i18n.js';
import { Assignment } from '../domain/lesson.js';
import { showMarks } from './quiz.js';

/**
 * @typedef {object} AttackResult
 * @property {string} [feedback]
 * @property {string} [output]
 * @property {boolean} [attemptWasMade]
 * @property {boolean} [assignmentCompleted]
 * @property {boolean} [lessonCompleted]
 * @property {boolean[]} [marks] per question of a quiz whether the answer was right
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

/** Colour that lights up behind the feedback. */
const HIGHLIGHT = Object.freeze({
  [Outcome.SOLVED]: 'var(--wg-ok)',
  [Outcome.FAILED]: 'var(--wg-accent-text)',
  [Outcome.INFORMATIONAL]: 'var(--bs-secondary-color)',
});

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
    if (response.status === 403) {
      showForbidden(container, await response.text());
      highlightResponse(container, Outcome.FAILED);
    }
    return;
  }

  /** @type {AttackResult} */
  const result = await response.json().catch(() => ({}));
  render(container, '.attack-feedback', result.feedback ?? '');
  render(container, '.attack-output', result.output ?? '');
  showMarks(form, result.marks);

  const outcome = outcomeOf(result);
  highlightResponse(container, outcome);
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

/**
 * @typedef {object} ServerError
 * @property {string} [message]
 * @property {string} trace
 */

/**
 * @param {string} body
 * @returns {ServerError | undefined} the error of Spring Boot, if the body is one with a stack trace
 */
function parseServerError(body) {
  try {
    const error = JSON.parse(body);
    return typeof error?.trace === 'string' ? error : undefined;
  } catch {
    return undefined;
  }
}

/**
 * Show the message and the stack trace of a server error. Any other response
 * is shown as before, because lessons can send their own.
 *
 * @param {Element | null} container
 * @param {string} body
 */
function showForbidden(container, body) {
  const error = parseServerError(body);
  if (!error) {
    render(container, '.attack-feedback', body);
    return;
  }
  for (const el of container?.querySelectorAll('.attack-feedback') ?? []) el.textContent = t(error.message ?? '');
  for (const el of container?.querySelectorAll('.attack-output') ?? []) {
    mount(/** @type {HTMLElement} */ (el), h('pre', { class: 'wg-stack-trace', tabindex: '0' }, error.trace.trim()));
  }
  jQuery()(container?.querySelectorAll('.attack-feedback, .attack-output') ?? []).show(400);
}

/**
 * Light up the feedback and output for a moment. Without this, nothing changes
 * on the page when the same answer comes back twice. Only the colour changes,
 * so this is also fine for people who prefer reduced motion.
 *
 * @param {Element | null} container
 * @param {OutcomeValue} outcome
 */
function highlightResponse(container, outcome) {
  for (const el of container?.querySelectorAll('.attack-feedback, .attack-output') ?? []) {
    if (!el.textContent?.trim()) continue;
    const color = `color-mix(in srgb, ${HIGHLIGHT[outcome]} 35%, transparent)`;
    el.animate([{ backgroundColor: color }, { backgroundColor: 'transparent' }], { duration: 1000, easing: 'ease-out' });
  }
}
