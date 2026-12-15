// @ts-check
/**
 * Hash routing for the WebGoat shell.
 *
 * Routes are data: the table below maps a hash pattern to a {@link RouteKind},
 * and a parsed hash becomes an immutable {@link Route}. Code never builds a
 * hash by concatenating strings; it asks a route for its `hash`.
 *
 *   #lesson/:name            first page of a lesson
 *   #lesson/:name/:page      zero-based page of a lesson
 *   #test/:param             test route, renders the parameter in the lesson area
 *   #reportCard              report card
 *   #adminPanel              administration (admins only)
 *   #choosePath              the path picker, opened on the first visit
 */

import { bareLessonName } from './domain/lesson.js';

export const RouteKind = Object.freeze({
  NONE: 'none',
  LESSON: 'lesson',
  TEST: 'test',
  REPORT_CARD: 'reportCard',
  ADMIN_PANEL: 'adminPanel',
  CHOOSE_PATH: 'choosePath',
});

/** @typedef {typeof RouteKind[keyof typeof RouteKind]} RouteKindValue */

/**
 * @typedef {object} RouteParams
 * @property {string} [name] bare lesson name
 * @property {number} [page] zero-based page index
 * @property {string} [param] value of the test route
 */

export class Route {
  /**
   * @param {RouteKindValue} kind
   * @param {RouteParams} [params]
   */
  constructor(kind, params = {}) {
    this.kind = kind;
    this.params = Object.freeze({ ...params });
    Object.freeze(this);
  }

  static NONE = new Route(RouteKind.NONE);
  static REPORT_CARD = new Route(RouteKind.REPORT_CARD);
  static ADMIN_PANEL = new Route(RouteKind.ADMIN_PANEL);
  static CHOOSE_PATH = new Route(RouteKind.CHOOSE_PATH);
  /** Opened when the address has no route. */
  static START = Route.lesson('WebGoatIntroduction');

  /**
   * @param {string} name lesson name, with or without `.lesson`
   * @param {number} [page] zero-based page index
   */
  static lesson(name, page = 0) {
    return new Route(RouteKind.LESSON, { name: bareLessonName(name), page });
  }

  /** @param {string} param */
  static test(param) {
    return new Route(RouteKind.TEST, { param });
  }

  /** Lesson name for a lesson route, otherwise `undefined`. */
  get lessonName() {
    return this.params.name;
  }

  get page() {
    return this.params.page ?? 0;
  }

  /** The location hash for this route, including `#`. */
  get hash() {
    switch (this.kind) {
      case RouteKind.LESSON: {
        const base = `#lesson/${encodeURIComponent(this.params.name ?? '')}.lesson`;
        return this.page > 0 ? `${base}/${this.page}` : base;
      }
      case RouteKind.TEST:
        return `#test/${encodeURIComponent(this.params.param ?? '')}`;
      case RouteKind.REPORT_CARD:
      case RouteKind.ADMIN_PANEL:
      case RouteKind.CHOOSE_PATH:
        return `#${this.kind}`;
      default:
        return '#';
    }
  }

  /** @param {Route} other */
  equals(other) {
    return this.hash === other.hash;
  }

  /**
   * Parse a location hash (with or without `#`). Unknown hashes give {@link Route.NONE}.
   *
   * @param {string} hash
   */
  static parse(hash) {
    const fragment = hash.replace(/^#/, '');
    for (const { regex, create } of COMPILED_ROUTES) {
      const match = regex.exec(fragment);
      if (match) return create(decodeGroups(match.groups ?? {}));
    }
    return Route.NONE;
  }
}

/**
 * @typedef {object} RouteDefinition
 * @property {string} pattern `:name` segments match anything but `/` and `?`
 * @property {(params: Record<string, string>) => Route} create
 */

/** @type {readonly RouteDefinition[]} */
const ROUTES = Object.freeze([
  { pattern: 'lesson/:name/:page', create: ({ name, page }) => Route.lesson(name, toPageIndex(page)) },
  { pattern: 'lesson/:name', create: ({ name }) => Route.lesson(name) },
  { pattern: 'test/:param', create: ({ param }) => Route.test(param) },
  { pattern: 'reportCard', create: () => Route.REPORT_CARD },
  { pattern: 'adminPanel', create: () => Route.ADMIN_PANEL },
  { pattern: 'choosePath', create: () => Route.CHOOSE_PATH },
]);

const COMPILED_ROUTES = ROUTES.map(({ pattern, create }) => ({
  regex: new RegExp(`^${pattern.replace(/:(\w+)/g, '(?<$1>[^/?]+)')}(?:\\?[\\s\\S]*)?$`),
  create,
}));

/** @param {string | undefined} value */
function toPageIndex(value) {
  const page = Number.parseInt(value ?? '', 10);
  return Number.isInteger(page) && page >= 0 ? page : 0;
}

/** @param {Record<string, string>} groups */
function decodeGroups(groups) {
  return Object.fromEntries(Object.entries(groups).map(([key, value]) => [key, safeDecode(value)]));
}

/** @param {string} value */
function safeDecode(value) {
  try {
    return decodeURIComponent(value);
  } catch {
    return value;
  }
}

/**
 * Follows `location.hash` and calls back with the parsed route.
 *
 * A change to a hash without a route is ignored, so the current page stays
 * open. Many lessons have placeholder links with `href="#"`.
 */
export class Router {
  /** @param {(route: Route) => void} onRoute */
  constructor(onRoute) {
    this.onRoute = onRoute;
  }

  /**
   * @param {Route} [landing] opened when the address has no route; a link to a lesson always opens
   *   that lesson
   */
  start(landing = Route.START) {
    window.addEventListener('hashchange', () => {
      const route = this.current();
      if (route.kind !== RouteKind.NONE) this.onRoute(route);
    });
    const route = this.current();
    if (route.kind === RouteKind.NONE) {
      // Replaces the history entry, so the back button does not return to an empty page.
      window.location.replace(landing.hash);
    } else {
      this.onRoute(route);
    }
  }

  /** @returns {Route} */
  current() {
    return Route.parse(window.location.hash);
  }

  /** @param {Route} route */
  navigate(route) {
    if (window.location.hash === route.hash) {
      this.onRoute(route);
    } else {
      window.location.hash = route.hash;
    }
  }
}
