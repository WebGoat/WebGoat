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
 * @param {Element | DocumentFragment} parent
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
 * Like {@link mount}, but keeps the elements that are already there and only
 * changes their attributes and text. A click is lost when its element is
 * replaced between pressing and releasing the mouse button.
 *
 * Event listeners of `children` are not copied to existing elements, so use
 * this only for elements without listeners, such as links.
 *
 * @param {Element} parent
 * @param {...(Child | Child[])} children
 */
export function update(parent, ...children) {
  const next = document.createDocumentFragment();
  append(next, children);
  updateChildren(parent, next);
}

/**
 * @param {Element} parent
 * @param {ParentNode & Node} next
 */
function updateChildren(parent, next) {
  const nodes = [...next.childNodes];
  nodes.forEach((node, i) => {
    const existing = parent.childNodes[i];
    if (!existing) {
      parent.append(node);
    } else if (existing.nodeName !== node.nodeName) {
      existing.replaceWith(node);
    } else if (existing instanceof Element && node instanceof Element) {
      updateAttributes(existing, node);
      updateChildren(existing, node);
    } else if (existing.nodeValue !== node.nodeValue) {
      existing.nodeValue = node.nodeValue;
    }
  });
  while (parent.childNodes.length > nodes.length) parent.lastChild?.remove();
}

/**
 * @param {Element} existing
 * @param {Element} next
 */
function updateAttributes(existing, next) {
  for (const name of existing.getAttributeNames()) {
    if (!next.hasAttribute(name)) existing.removeAttribute(name);
  }
  for (const { name, value } of next.attributes) {
    if (existing.getAttribute(name) !== value) existing.setAttribute(name, value);
  }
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
