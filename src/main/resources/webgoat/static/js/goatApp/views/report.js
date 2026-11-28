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
  /** @type {[string, number][]} */
  const rows = [
    ['Total number of lessons', report.totalNumberOfLessons],
    ['Total number of lessons solved', report.numberOfLessonsSolved],
    ['Total number of assignments', report.totalNumberOfAssignments],
    ['Total number of assignments solved', report.numberOfAssignmentsSolved],
  ];
  return panel(
    h('div', { class: 'panel-heading alt' }, h('b', {}, 'Overview')),
    h(
      'table',
      { class: 'table' },
      h(
        'tbody',
        {},
        rows.map(([label, value]) => h('tr', {}, h('td', { width: '30%' }, label), h('td', { width: '70%' }, value)))
      )
    )
  );
}

/** @param {ReportCardDto} report */
function lessons(report) {
  return panel(
    h('div', { class: 'panel-heading' }, h('b', {}, 'Lesson overview')),
    h(
      'table',
      { class: 'table' },
      h('thead', {}, h('tr', {}, h('th', {}, 'Lesson name'), h('th', {}, 'Solved'), h('th', {}, 'Number of attempts'))),
      h(
        'tbody',
        {},
        report.lessonStatistics.map((lesson) =>
          h(
            'tr',
            { class: lesson.solved ? 'success' : null },
            h('td', {}, lesson.name),
            h('td', {}, String(lesson.solved)),
            h('td', {}, lesson.numberOfAttempts)
          )
        )
      )
    )
  );
}

/** @param {...HTMLElement} children */
function panel(...children) {
  return h('div', { class: 'panel panel-default', style: 'margin-top:25px' }, children);
}
