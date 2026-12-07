// @ts-check
/**
 * Listens to the server-sent events of `service/events`: the server says
 * when the progress or the mailbox of the user changed, and the shell then
 * loads that data again.
 *
 * The browser opens a new stream by itself when one ends. When it gives up,
 * for example because the session has ended or a proxy does not pass the
 * stream on, `onUnavailable` is called so the shell can ask every few seconds
 * instead.
 *
 * A tab in the background closes its stream and opens a new one when it is
 * shown again. Over HTTP/1.1 a browser keeps at most six connections to a
 * server, so six open WebGoat tabs would otherwise block every other request.
 */

export const ServerEvent = Object.freeze({
  /** Sent when a stream opens, also after a reconnect: load everything that may have changed. */
  READY: 'ready',
  PROGRESS: 'progress',
  MAIL: 'mail',
});

export class ServerEvents {
  #url;
  #handlers;
  /** @type {EventSource | null} */
  #source = null;
  #gaveUp = false;

  /**
   * @param {string} url
   * @param {{ onProgress: () => void, onMail: () => void, onUnavailable: () => void }} handlers
   */
  constructor(url, handlers) {
    this.#url = url;
    this.#handlers = handlers;
  }

  start() {
    if (typeof EventSource !== 'function') {
      this.#handlers.onUnavailable();
      return;
    }
    if (!document.hidden) this.#open();
    document.addEventListener('visibilitychange', () => {
      if (document.hidden) this.#close();
      else if (!this.#source && !this.#gaveUp) this.#open();
    });
  }

  #open() {
    const { onProgress, onMail, onUnavailable } = this.#handlers;
    const source = new EventSource(this.#url);
    this.#source = source;
    source.addEventListener(ServerEvent.READY, () => {
      onProgress();
      onMail();
    });
    source.addEventListener(ServerEvent.PROGRESS, () => onProgress());
    source.addEventListener(ServerEvent.MAIL, () => onMail());
    source.addEventListener('error', () => {
      // CONNECTING means the browser tries again by itself; CLOSED means it gave up.
      if (source.readyState !== EventSource.CLOSED || this.#source !== source) return;
      this.#source = null;
      this.#gaveUp = true;
      onUnavailable();
    });
  }

  #close() {
    this.#source?.close();
    this.#source = null;
  }
}
