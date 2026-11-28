// @ts-check
/**
 * The lesson menu: categories with their lessons, as shown in the sidebar.
 */

import { Route } from '../router.js';

/** @typedef {import('../core/api.js').MenuItemDto} MenuItemDto */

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
   * @param {string} title translated title
   * @param {readonly MenuLesson[]} lessons
   */
  constructor(id, title, lessons) {
    this.id = id;
    this.title = title;
    this.lessons = lessons;
    Object.freeze(this);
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
    return new MenuCategory(id, title, Object.freeze(lessons));
  }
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
