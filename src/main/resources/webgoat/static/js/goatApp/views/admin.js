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
    this.#detail = h('div', { class: 'panel panel-default', id: 'admin-detail-panel', style: 'margin-top:25px;display:none' });
    this.#resetResult = h('div', { class: 'alert', id: 'admin-reset-result', style: 'margin-top:20px;display:none' });
    const rows = users.map((user) => this.#userRow(user));
    this.#rows = rows;

    mount(
      this.#root,
      h(
        'div',
        { class: 'panel panel-default', style: 'margin-top:25px' },
        h('div', { class: 'panel-heading alt' }, h('b', {}, 'Administration – User Overview')),
        h(
          'table',
          { class: 'table table-striped table-hover', id: 'admin-user-table' },
          h(
            'thead',
            {},
            h('tr', {}, ['Username', 'Role', 'Lessons solved', 'Assignments solved', 'Progress', 'Actions'].map((c) => h('th', {}, c)))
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
      h('td', {}, h('span', { class: isAdmin ? 'label label-danger' : 'label label-default' }, isAdmin ? 'Admin' : 'User')),
      h('td', {}, `${user.lessonsSolved} / ${user.totalLessons}`),
      h('td', {}, `${user.assignmentsSolved} / ${user.totalAssignments}`),
      h(
        'td',
        {},
        h(
          'div',
          { class: 'progress', style: 'margin-bottom:0;min-width:80px' },
          h('div', { class: 'progress-bar progress-bar-success', role: 'progressbar', style: `width:${pct}%` }, `${pct}%`)
        )
      ),
      h(
        'td',
        {},
        h('button', { class: 'btn btn-xs btn-primary admin-detail-btn', style: 'margin-right:5px;', onclick: showDetail }, 'View Details'),
        h('button', { class: 'btn btn-xs btn-warning admin-reset-btn', onclick: () => this.#resetPassword(user.username) }, 'Reset Password')
      )
    );
    return { username: user.username, row };
  }

  /** @param {string} username */
  async #showDetail(username) {
    if (!this.#detail) return;
    this.#selected = username;
    for (const r of this.#rows) r.row.classList.toggle('info', r.username === username);

    const categories = h('div', { id: 'admin-category-body', class: 'row', style: 'margin-bottom:20px' }, h('div', { class: 'col-xs-12' }, h('i', {}, 'Loading categories…')));
    const lessonRows = h('tbody', { id: 'admin-detail-body' }, h('tr', {}, h('td', { colspan: 4 }, h('i', {}, 'Loading lessons…'))));
    mount(
      this.#detail,
      h('div', { class: 'panel-heading' }, h('b', {}, 'OWASP Progress for: ', h('span', { id: 'admin-detail-username', style: 'text-transform: none;' }, username.toLowerCase()))),
      h(
        'div',
        { class: 'panel-body' },
        h('h4', { style: 'margin-top:5px;margin-bottom:15px' }, h('b', {}, 'Progress per OWASP Category')),
        categories,
        h('h4', { style: 'margin-bottom:15px' }, h('b', {}, 'Lesson Details')),
        h(
          'table',
          { class: 'table', id: 'admin-detail-table' },
          h('thead', {}, h('tr', {}, ['Lesson', 'Category', 'Solved', 'Attempts'].map((c) => h('th', {}, c)))),
          lessonRows
        )
      )
    );
    this.#detail.style.display = '';
    this.#detail.scrollIntoView({ behavior: 'smooth', block: 'start' });

    try {
      /** @type {UserDetailDto} */
      const detail = await this.#api.json(Endpoint.adminUser(username));
      if (this.#selected !== username) return;
      mount(categories, detail.categoryProgress.length ? detail.categoryProgress.map(categoryCard) : h('div', { class: 'col-xs-12 text-muted' }, 'No category data.'));
      mount(lessonRows, detail.lessonDetails.length ? detail.lessonDetails.map(lessonRow) : h('tr', {}, h('td', { colspan: 4 }, 'No lesson data yet.')));
    } catch {
      mount(categories, h('div', { class: 'col-xs-12 text-danger' }, 'Failed to load categories.'));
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
      message = ['alert alert-info', result.username, result.temporaryPassword];
    } catch {
      message = ['alert alert-danger', username, '(error – see server logs)'];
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
  const barClass = cat.percentage === 100 ? 'progress-bar-success' : 'progress-bar-info';
  return h(
    'div',
    { class: 'col-md-3 col-sm-6', style: 'margin-bottom:12px' },
    h(
      'div',
      { style: 'border:1px solid #e7e7e7;padding:10px;border-radius:4px;background:#f9f9f9' },
      h('div', {}, h('strong', {}, cat.category)),
      h('div', { style: 'font-size:12px;color:#666' }, `${cat.solvedLessons} / ${cat.totalLessons} solved (${cat.percentage}%)`),
      h(
        'div',
        { class: 'progress', style: 'margin-top:5px;margin-bottom:0;height:12px' },
        h(
          'div',
          { class: `progress-bar ${barClass}`, role: 'progressbar', style: `width:${cat.percentage}%;line-height:12px;font-size:10px` },
          cat.percentage > 0 ? `${cat.percentage}%` : ''
        )
      )
    )
  );
}

/** @param {UserDetailDto['lessonDetails'][number]} lesson */
function lessonRow(lesson) {
  return h(
    'tr',
    { class: lesson.solved ? 'success' : null },
    h('td', {}, lesson.name),
    h('td', {}, h('span', { class: 'label label-info' }, lesson.category)),
    h('td', {}, lesson.solved ? h('span', { class: 'text-success' }, '✓ Solved') : h('span', { class: 'text-muted' }, 'Unsolved')),
    h('td', {}, lesson.attempts)
  );
}
