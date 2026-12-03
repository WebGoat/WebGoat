// @ts-check
/**
 * The lesson menu: categories with their lessons, as shown in the sidebar.
 */

import { Route } from '../router.js';

/** @typedef {import('../core/api.js').MenuItemDto} MenuItemDto */

/** The headings the categories are listed under. */
export const MenuGroup = Object.freeze({
  /** Introduction and General: first in the menu, without a heading. */
  BASICS: 'basics',
  OWASP_TOP_10: 'owasp',
  PRACTICE: 'practice',
});

/** @typedef {typeof MenuGroup[keyof typeof MenuGroup]} MenuGroupValue */

const BASICS_KEYS = new Set(['category.introduction', 'category.general']);
const OWASP_KEY = /^category\.(a\d+)$/;

/**
 * DOM id derived from a translated name. The ids are part of the page: the
 * search box and existing bookmarks/tests address menu entries by them.
 *
 * @param {string} name
 */
export function menuId(name) {
  return name.replace(/[\s()!:;@#$%^&*]/g, '');
}

export class MenuLesson {
  /**
   * @param {string} id
   * @param {string} title translated title
   * @param {Route} route
   * @param {boolean} complete
   */
  constructor(id, title, route, complete) {
    this.id = id;
    this.title = title;
    this.route = route;
    this.complete = complete;
    Object.freeze(this);
  }
}

export class MenuCategory {
  /**
   * @param {string} id
   * @param {string} title translated title, e.g. `(A7) Identity & Auth Failure`
   * @param {readonly MenuLesson[]} lessons
   * @param {string} code OWASP code, e.g. `A7`; empty for the other categories
   * @param {MenuGroupValue} group
   * @param {string} [icon] Bootstrap Icons class that stands for a category without a code in the
   *   narrow menu
   */
  constructor(id, title, lessons, code, group, icon = DEFAULT_ICON) {
    this.id = id;
    this.title = title;
    this.lessons = lessons;
    this.code = code;
    this.group = group;
    this.icon = icon;
    Object.freeze(this);
  }

  /** The title without its `(A7)` prefix; the menu shows the code separately. */
  get name() {
    return this.code ? this.title.replace(`(${this.code})`, '').trim() : this.title;
  }

  /** Number of solved lessons. */
  get solved() {
    return this.lessons.filter((lesson) => lesson.complete).length;
  }

  /**
   * @param {MenuItemDto} dto
   * @param {(key: string) => string} t
   */
  static fromDto(dto, t) {
    const title = t(dto.name);
    const id = menuId(title);
    const lessons = (dto.children ?? []).map((child) => {
      const lessonTitle = t(child.name);
      return new MenuLesson(`${id}-${menuId(lessonTitle)}`, lessonTitle, Route.parse(child.link ?? ''), child.complete);
    });
    const code = OWASP_KEY.exec(dto.name)?.[1].toUpperCase() ?? '';
    return new MenuCategory(id, title, Object.freeze(lessons), code, groupOf(dto.name, code), ICONS[dto.name]);
  }
}

/** Icons of the categories without an OWASP code, by label key. */
const ICONS = Object.freeze(
  /** @type {Record<string, string>} */ ({
    'category.introduction': 'bi-house',
    'category.general': 'bi-book',
    'category.client.side': 'bi-window',
    'category.challenge': 'bi-trophy',
  })
);
const DEFAULT_ICON = 'bi-folder';

/**
 * @param {string} key label key of the category
 * @param {string} code
 * @returns {MenuGroupValue}
 */
function groupOf(key, code) {
  if (code) return MenuGroup.OWASP_TOP_10;
  return BASICS_KEYS.has(key) ? MenuGroup.BASICS : MenuGroup.PRACTICE;
}

/**
 * A stable fingerprint, so a poll that returns the same menu does not re-render.
 *
 * @param {readonly MenuCategory[]} menu
 */
export function menuSignature(menu) {
  return menu
    .map((c) => `${c.id}[${c.lessons.map((l) => `${l.id}:${l.complete ? 1 : 0}`).join(',')}]`)
    .join('|');
}
