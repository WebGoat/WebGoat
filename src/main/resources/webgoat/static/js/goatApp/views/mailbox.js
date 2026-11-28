// @ts-check
/**
 * Mailbox button: opens the mailbox popup and shows the number of e-mails.
 */

/** Badge text for a mail count; `null` hides the badge. */
const MAX_SHOWN = 99;

/** @param {number} count */
export function badgeText(count) {
  if (count <= 0) return null;
  return count > MAX_SHOWN ? `${MAX_SHOWN}+` : String(count);
}

export class MailboxView {
  #button;
  #badge;

  /** @param {{ button: HTMLElement, badge: HTMLElement }} elements */
  constructor({ button, badge }) {
    this.#button = button;
    this.#badge = badge;
    button.addEventListener('click', () => this.#open());
  }

  /** Popup window, reused on subsequent clicks. */
  #open() {
    const popup = window.open(
      this.#button.dataset.url,
      'webgoatMailbox',
      'width=900,height=650,resizable=yes,scrollbars=yes'
    );
    popup?.focus();
  }

  /** @param {number} count */
  showCount(count) {
    const text = badgeText(count);
    this.#badge.textContent = text ?? '';
    this.#badge.style.display = text ? 'inline-block' : 'none';
  }

  get countUrl() {
    return this.#button.dataset.countUrl ?? '';
  }
}
