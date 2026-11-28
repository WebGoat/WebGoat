// @ts-check
/**
 * A minimal observable store: one frozen state object, replaced (never
 * mutated) by `set`, and watchers that run when their slice of the state
 * changes.
 */

/**
 * @template {object} S
 */
export class Store {
  /** @type {S} */
  #state;
  /** @type {Set<() => void>} */
  #watchers = new Set();

  /** @param {S} initial */
  constructor(initial) {
    this.#state = Object.freeze({ ...initial });
  }

  /** @returns {S} */
  get state() {
    return this.#state;
  }

  /**
   * Merge a patch into the state and notify watchers.
   *
   * @param {Partial<S> | ((state: S) => Partial<S>)} patch
   */
  set(patch) {
    const changes = typeof patch === 'function' ? patch(this.#state) : patch;
    this.#state = Object.freeze({ ...this.#state, ...changes });
    for (const notify of [...this.#watchers]) notify();
  }

  /**
   * Run `listener` whenever `select(state)` changes (compared with `Object.is`).
   *
   * Every watcher remembers the last value it saw, so a `set` from inside a
   * listener is safe: each watcher still sees each change exactly once.
   *
   * @template T
   * @param {(state: S) => T} select
   * @param {(value: T, state: S) => void} listener
   * @returns {() => void} unsubscribe
   */
  watch(select, listener) {
    let last = select(this.#state);
    const notify = () => {
      const value = select(this.#state);
      if (Object.is(value, last)) return;
      last = value;
      listener(value, this.#state);
    };
    this.#watchers.add(notify);
    return () => this.#watchers.delete(notify);
  }
}
