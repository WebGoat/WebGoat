// @ts-check
/**
 * Tiny DOM builder. The shell builds all of its own markup with {@link h};
 * text always goes through `textContent`, never through HTML parsing.
 *
 * The only places that insert HTML strings are the lesson sinks in
 * `views/lesson.js` and `views/forms.js`: lesson HTML and server feedback
 * deliberately go through jQuery `.html()` so inline lesson scripts keep
 * running (see the lesson contract).
 */

/**
 * @typedef {string | number | Node | null | undefined | false} Child
 * @typedef {Record<string, string | number | boolean | EventListener | null | undefined>} Attrs
 */

/**
 * Create an element.
 *
 * - `class` maps to `className`.
 * - `on<event>` keys with a function value become event listeners (`onclick`, `oninput`).
 * - `true` sets an empty attribute, `false`/`null`/`undefined` skip it.
 * - Strings and numbers among the children become text nodes.
 *
 * @template {keyof HTMLElementTagNameMap} K
 * @param {K} tag
 * @param {Attrs} [attrs]
 * @param {...(Child | Child[])} children
 * @returns {HTMLElementTagNameMap[K]}
 */
export function h(tag, attrs = {}, ...children) {
  const el = document.createElement(tag);
  for (const [key, value] of Object.entries(attrs)) {
    if (value === false || value === null || value === undefined) continue;
    if (typeof value === 'function') {
      el.addEventListener(key.replace(/^on/, ''), /** @type {EventListener} */ (value));
    } else if (key === 'class') {
      el.className = String(value);
    } else {
      el.setAttribute(key, value === true ? '' : String(value));
    }
  }
  append(el, children);
  return el;
}

/**
 * @param {Element} parent
 * @param {(Child | Child[])[]} children
 */
function append(parent, children) {
  for (const child of children.flat()) {
    if (child === null || child === undefined || child === false) continue;
    parent.append(child instanceof Node ? child : document.createTextNode(String(child)));
  }
}

/**
 * Replace all children of `parent`.
 *
 * @param {Element} parent
 * @param {...(Child | Child[])} children
 */
export function mount(parent, ...children) {
  parent.replaceChildren();
  append(parent, children);
}

/**
 * Look up a required element by id; a missing element is a template bug.
 *
 * @param {string} id
 * @returns {HTMLElement}
 */
export function byId(id) {
  const el = document.getElementById(id);
  if (!el) throw new Error(`Missing element #${id}`);
  return el;
}

/**
 * @param {Element} el
 * @param {boolean} visible
 */
export function setVisible(el, visible) {
  /** @type {HTMLElement} */ (el).style.display = visible ? '' : 'none';
}
