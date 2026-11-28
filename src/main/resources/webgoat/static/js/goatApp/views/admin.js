// @ts-check
/**
 * Administration panel: user overview, per-user progress and password reset.
 */

import { Endpoint } from '../core/api.js';
import { h, mount } from '../core/dom.js';

/** @typedef {import('../core/api.js').Api} Api */
/** @typedef {import('../core/api.js').UserSummaryDto} UserSummaryDto */
/** @typedef {import('../core/api.js').UserDetailDto} UserDetailDto */
/** @typedef {import('../core/api.js').PasswordResetDto} PasswordResetDto */

const ADMIN_ROLE = 'WEBGOAT_ADMIN';

/** @param {number} solved @param {number} total */
const percentage = (solved, total) => (total > 0 ? Math.round((solved / total) * 100) : 0);

export class AdminView {
  #api;
  #root;
  /** @type {string | null} */
  #selected = null;
  /** @type {HTMLElement | null} */
  #detail = null;
  /** @type {HTMLElement | null} */
  #resetResult = null;
  /** @type {{ username: string, row: HTMLElement }[]} */
  #rows = [];

  /** @param {{ api: Api, root: HTMLElement }} deps */
  constructor({ api, root }) {
    this.#api = api;
    this.#root = root;
  }

  async show() {
    this.#selected = null;
    try {
      /** @type {UserSummaryDto[]} */
      const users = await this.#api.json(Endpoint.ADMIN_USERS);
      this.#renderUsers(users);
    } catch {
      mount(
        this.#root,
        h('div', { class: 'alert alert-danger' }, 'Unable to load admin data. Make sure you are logged in as an administrator.')
      );
    }
  }

  /** @param {UserSummaryDto[]} users */
  #renderUsers(users) {
    this.#detail = h('section', { class: 'wg-card', id: 'admin-detail-panel', style: 'display:none' });
    this.#resetResult = h('div', { class: 'alert mt-4', id: 'admin-reset-result', role: 'status', style: 'display:none' });
    const rows = users.map((user) => this.#userRow(user));
    this.#rows = rows;

    mount(
      this.#root,
      h(
        'section',
        { class: 'wg-card' },
        h('h2', {}, 'User overview'),
        h(
          'table',
          { class: 'table table-hover align-middle mb-0', id: 'admin-user-table' },
          h(
            'thead',
            {},
            h('tr', {}, ['Username', 'Role', 'Lessons solved', 'Assignments solved', 'Progress', 'Actions'].map((c) => h('th', { scope: 'col' }, c)))
          ),
          h('tbody', {}, rows.map((r) => r.row))
        )
      ),
      this.#detail,
      this.#resetResult
    );
  }

  /** @param {UserSummaryDto} user */
  #userRow(user) {
    const pct = percentage(user.lessonsSolved, user.totalLessons);
    /** @param {Event} event */
    const showDetail = (event) => {
      event.preventDefault();
      void this.#showDetail(user.username);
    };
    const isAdmin = user.role === ADMIN_ROLE;
    const row = h(
      'tr',
      {},
      h('td', {}, h('a', { href: '#adminPanel', class: 'admin-detail-link', onclick: showDetail }, (user.username || '').toLowerCase())),
      h('td', {}, h('span', { class: isAdmin ? 'badge text-bg-danger' : 'badge text-bg-secondary' }, isAdmin ? 'Admin' : 'User')),
      h('td', {}, `${user.lessonsSolved} / ${user.totalLessons}`),
      h('td', {}, `${user.assignmentsSolved} / ${user.totalAssignments}`),
      h(
        'td',
        {},
        h(
          'div',
          { class: 'progress', role: 'progressbar', 'aria-label': 'Lessons solved', 'aria-valuenow': pct, 'aria-valuemin': 0, 'aria-valuemax': 100, style: 'min-width:80px' },
          h('div', { class: 'progress-bar bg-success', style: `width:${pct}%` }, `${pct}%`)
        )
      ),
      h(
        'td',
        {},
        h('button', { type: 'button', class: 'btn btn-sm btn-outline-secondary admin-detail-btn me-1', onclick: showDetail }, 'View Details'),
        h('button', { type: 'button', class: 'btn btn-sm btn-outline-warning admin-reset-btn', onclick: () => this.#resetPassword(user.username) }, 'Reset Password')
      )
    );
    return { username: user.username, row };
  }

  /** @param {string} username */
  async #showDetail(username) {
    if (!this.#detail) return;
    this.#selected = username;
    for (const r of this.#rows) r.row.classList.toggle('info', r.username === username);

    const categories = h('div', { id: 'admin-category-body', class: 'row g-3 mb-4' }, h('div', { class: 'col-12' }, h('i', {}, 'Loading categories…')));
    const lessonRows = h('tbody', { id: 'admin-detail-body' }, h('tr', {}, h('td', { colspan: 4 }, h('i', {}, 'Loading lessons…'))));
    mount(
      this.#detail,
      h('h2', {}, 'OWASP progress for ', h('span', { id: 'admin-detail-username' }, username.toLowerCase())),
      h('h3', { class: 'h6 text-body-secondary' }, 'Progress per OWASP category'),
      categories,
      h('h3', { class: 'h6 text-body-secondary' }, 'Lesson details'),
      h(
        'table',
        { class: 'table align-middle mb-0', id: 'admin-detail-table' },
        h('thead', {}, h('tr', {}, ['Lesson', 'Category', 'Solved', 'Attempts'].map((c) => h('th', { scope: 'col' }, c)))),
        lessonRows
      )
    );
    this.#detail.style.display = '';
    this.#detail.scrollIntoView({ behavior: 'smooth', block: 'start' });

    try {
      /** @type {UserDetailDto} */
      const detail = await this.#api.json(Endpoint.adminUser(username));
      if (this.#selected !== username) return;
      mount(categories, detail.categoryProgress.length ? detail.categoryProgress.map(categoryCard) : h('div', { class: 'col-12 text-body-secondary' }, 'No category data.'));
      mount(lessonRows, detail.lessonDetails.length ? detail.lessonDetails.map(lessonRow) : h('tr', {}, h('td', { colspan: 4 }, 'No lesson data yet.')));
    } catch {
      mount(categories, h('div', { class: 'col-12 text-danger' }, 'Failed to load categories.'));
      mount(lessonRows, h('tr', {}, h('td', { colspan: 4, class: 'text-danger' }, 'Failed to load detail.')));
    }
  }

  /** @param {string} username */
  async #resetPassword(username) {
    if (!this.#resetResult || !confirm(`Reset password for "${username}"?`)) return;
    /** @type {[string, string, string]} */
    let message;
    try {
      /** @type {PasswordResetDto} */
      const result = await this.#api.post(Endpoint.adminResetPassword(username));
      message = ['alert alert-info mt-4', result.username, result.temporaryPassword];
    } catch {
      message = ['alert alert-danger mt-4', username, '(error – see server logs)'];
    }
    const [cls, user, password] = message;
    this.#resetResult.className = cls;
    mount(
      this.#resetResult,
      'Password for ',
      h('strong', { id: 'admin-reset-username' }, user),
      ' reset to: ',
      h('code', { id: 'admin-reset-password' }, password),
      ' (communicate this to the user securely)'
    );
    this.#resetResult.style.display = '';
  }
}

/** @param {UserDetailDto['categoryProgress'][number]} cat */
function categoryCard(cat) {
  const barClass = cat.percentage === 100 ? 'bg-success' : 'bg-info';
  return h(
    'div',
    { class: 'col-md-3 col-sm-6' },
    h(
      'div',
      { class: 'wg-stat h-100' },
      h('div', { class: 'fw-semibold' }, cat.category),
      h('div', { class: 'wg-stat-label' }, `${cat.solvedLessons} / ${cat.totalLessons} solved (${cat.percentage}%)`),
      h(
        'div',
        { class: 'progress mt-2', role: 'progressbar', 'aria-label': cat.category, 'aria-valuenow': cat.percentage, 'aria-valuemin': 0, 'aria-valuemax': 100, style: 'height:6px' },
        h('div', { class: `progress-bar ${barClass}`, style: `width:${cat.percentage}%` })
      )
    )
  );
}

/** @param {UserDetailDto['lessonDetails'][number]} lesson */
function lessonRow(lesson) {
  return h(
    'tr',
    {},
    h('td', {}, lesson.name),
    h('td', {}, h('span', { class: 'badge text-bg-secondary' }, lesson.category)),
    h('td', {}, lesson.solved ? h('span', { class: 'badge text-bg-success' }, 'Solved') : h('span', { class: 'text-body-secondary' }, 'Unsolved')),
    h('td', {}, lesson.attempts)
  );
}
