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
  const { totalNumberOfLessons, numberOfLessonsSolved, totalNumberOfAssignments, numberOfAssignmentsSolved } = report;
  return h(
    'section',
    { class: 'wg-card' },
    h('h2', {}, 'Overview'),
    h(
      'div',
      { class: 'wg-stat-grid' },
      stat('Total number of lessons', totalNumberOfLessons),
      solvedStat('Total number of lessons solved', numberOfLessonsSolved, totalNumberOfLessons),
      stat('Total number of assignments', totalNumberOfAssignments),
      solvedStat('Total number of assignments solved', numberOfAssignmentsSolved, totalNumberOfAssignments)
    )
  );
}

/**
 * @param {string} label
 * @param {number} value
 */
function stat(label, value) {
  return h(
    'div',
    { class: 'wg-stat' },
    h('div', { class: 'wg-stat-value' }, String(value)),
    h('div', { class: 'wg-stat-label' }, label)
  );
}

/**
 * A number that gets greener with every lesson or assignment that is solved.
 *
 * @param {string} label
 * @param {number} solved
 * @param {number} total
 */
function solvedStat(label, solved, total) {
  const box = stat(label, solved);
  if (solved > 0 && total > 0) {
    const complete = solved >= total;
    box.classList.add('wg-stat-solved');
    box.classList.toggle('wg-stat-complete', complete);
    box.style.setProperty('--wg-solved', String(Math.min(solved / total, 1)));
    box.append(h('div', { class: 'wg-stat-bar', 'aria-hidden': 'true' }));
    if (complete) {
      box.firstElementChild?.append(h('i', { class: 'bi bi-check-circle-fill', 'aria-hidden': 'true' }));
    }
  }
  return box;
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
