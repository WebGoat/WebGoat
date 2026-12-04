// @ts-check
/**
 * Shell-internal event bus on top of `EventTarget`.
 *
 * Event names are a frozen constant and every event has a typed payload, so
 * `bus.on(AppEvent.ASSIGNMENT_SOLVED, (payload) => ...)` is checked by the
 * editor.
 */

/** @typedef {import('../domain/lesson.js').Lesson} Lesson */
/** @typedef {import('../router.js').Route} Route */

export const AppEvent = Object.freeze({
  /** The hash changed and was parsed into a route. */
  ROUTE_CHANGED: 'route:changed',
  /** Lesson HTML was injected and the pages were discovered. */
  LESSON_LOADED: 'lesson:loaded',
  /** An assignment form reported `assignmentCompleted` or `lessonCompleted`. */
  ASSIGNMENT_SOLVED: 'assignment:solved',
  /** The server reset the progress of a lesson. */
  LESSON_RESET: 'lesson:reset',
  /** A shell request failed with a server error. */
  REQUEST_FAILED: 'request:failed',
});

/**
 * @typedef {typeof AppEvent[keyof typeof AppEvent]} AppEventName
 *
 * @typedef {{
 *   'route:changed': { route: Route },
 *   'lesson:loaded': { lesson: Lesson },
 *   'assignment:solved': { lessonName: string, assignmentPath: string },
 *   'lesson:reset': { lessonName: string },
 *   'request:failed': { url: string, status: number },
 * }} AppEventPayloads
 */

export class EventBus {
  #target = new EventTarget();

  /**
   * @template {AppEventName} E
   * @param {E} name
   * @param {AppEventPayloads[E]} payload
   */
  emit(name, payload) {
    this.#target.dispatchEvent(new CustomEvent(name, { detail: payload }));
  }

  /**
   * @template {AppEventName} E
   * @param {E} name
   * @param {(payload: AppEventPayloads[E]) => void} listener
   * @returns {() => void} unsubscribe
   */
  on(name, listener) {
    /** @param {Event} event */
    const handler = (event) => listener(/** @type {CustomEvent} */ (event).detail);
    this.#target.addEventListener(name, handler);
    return () => this.#target.removeEventListener(name, handler);
  }
}
