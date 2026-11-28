// @ts-check
/**
 * The report card: totals and per-lesson statistics for the current user.
 */

import { Endpoint } from '../core/api.js';
import { h, mount } from '../core/dom.js';

/** @typedef {import('../core/api.js').Api} Api */
/** @typedef {import('../core/api.js').ReportCardDto} ReportCardDto */

export class ReportCardView {
  #api;
  #root;

  /** @param {{ api: Api, root: HTMLElement }} deps */
  constructor({ api, root }) {
    this.#api = api;
    this.#root = root;
  }

  async show() {
    /** @type {ReportCardDto} */
    const report = await this.#api.json(Endpoint.REPORT_CARD);
    mount(this.#root, overview(report), lessons(report));
  }
}

/** @param {ReportCardDto} report */
function overview(report) {
  /** @type {[string, string][]} */
  const stats = [
    ['Total number of lessons', String(report.totalNumberOfLessons)],
    ['Total number of lessons solved', String(report.numberOfLessonsSolved)],
    ['Total number of assignments', String(report.totalNumberOfAssignments)],
    ['Total number of assignments solved', String(report.numberOfAssignmentsSolved)],
  ];
  return h(
    'section',
    { class: 'wg-card' },
    h('h2', {}, 'Overview'),
    h(
      'div',
      { class: 'wg-stat-grid' },
      stats.map(([label, value]) =>
        h('div', { class: 'wg-stat' }, h('div', { class: 'wg-stat-value' }, value), h('div', { class: 'wg-stat-label' }, label))
      )
    )
  );
}

/** @param {ReportCardDto} report */
function lessons(report) {
  return h(
    'section',
    { class: 'wg-card' },
    h('h2', {}, 'Lesson overview'),
    h(
      'div',
      { class: 'table-responsive' },
      h(
        'table',
        { class: 'table align-middle mb-0' },
        h(
          'thead',
          {},
          h('tr', {}, h('th', { scope: 'col' }, 'Lesson name'), h('th', { scope: 'col' }, 'Solved'), h('th', { scope: 'col' }, 'Number of attempts'))
        ),
        h(
          'tbody',
          {},
          report.lessonStatistics.map((lesson) =>
            h(
              'tr',
              {},
              h('td', {}, lesson.name),
              h(
                'td',
                {},
                lesson.solved
                  ? h('span', { class: 'badge text-bg-success' }, 'Solved')
                  : h('span', { class: 'text-body-secondary' }, 'Not yet')
              ),
              h('td', {}, lesson.numberOfAttempts)
            )
          )
        )
      )
    )
  );
}
