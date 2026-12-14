// @ts-check
/**
 * Loads lesson HTML into `.lesson-content` and shows the page the route points at.
 *
 * The lesson HTML goes in through jQuery `.html()` so the inline `<script>`s
 * of the lessons run, exactly as before.
 */

import { AppEvent } from '../core/bus.js';
import { Endpoint } from '../core/api.js';
import { jQuery } from '../core/globals.js';
import { Lesson } from '../domain/lesson.js';
import { Progress } from '../domain/progress.js';
import { RouteKind } from '../router.js';
import { HIDDEN_HINTS, currentPage } from '../state.js';
import { bindAssignmentForms, hideFeedback } from './forms.js';
import { renderQuizzes } from './quiz.js';

/** @typedef {import('../core/api.js').Api} Api */
/** @typedef {import('../core/api.js').LessonInfoDto} LessonInfoDto */
/** @typedef {import('../core/bus.js').EventBus} EventBus */
/** @typedef {import('../core/store.js').Store<import('../state.js').AppState>} AppStore */
/** @typedef {import('../domain/lesson.js').LessonPage} LessonPage */
/** @typedef {import('../router.js').Route} Route */

export class LessonView {
  #api;
  #bus;
  #store;
  #content;
  /** Guards against a slow response for a lesson the user already left. */
  #loadToken = 0;

  /**
   * @param {{ api: Api, bus: EventBus, store: AppStore, content: HTMLElement }} deps
   */
  constructor({ api, bus, store, content }) {
    this.#api = api;
    this.#bus = bus;
    this.#store = store;
    this.#content = content;

    store.watch((s) => s.route, (route) => this.#onRoute(route));
    store.watch(currentPage, (page) => this.#showPage(page));
  }

  /**
   * Fetch the lesson again (after a reset); forms, feedback and lesson scripts start fresh.
   *
   * @param {string} name
   */
  reload(name) {
    return this.#load(name);
  }

  /** @param {Route} route */
  #onRoute(route) {
    if (route.kind === RouteKind.TEST) {
      this.#renderTestParam(route.params.param ?? '');
    } else if (route.kind === RouteKind.LESSON && route.lessonName !== this.#store.state.lesson?.name) {
      void this.#load(route.lessonName ?? '');
    }
  }

  /** @param {string} name */
  async #load(name) {
    const token = ++this.#loadToken;
    const [html, info] = await Promise.all([
      this.#api.text(Endpoint.lessonContent(name)),
      this.#api.json(Endpoint.lessonInfo(name)),
    ]);
    if (token !== this.#loadToken) return;

    jQuery()(this.#content).html(html);
    hideFeedback(this.#content);
    void renderQuizzes(this.#content, this.#api);
    bindAssignmentForms(this.#content, {
      onSolved: (assignment) =>
        this.#bus.emit(AppEvent.ASSIGNMENT_SOLVED, { lessonName: name, assignmentPath: assignment.path }),
    });

    const lesson = Lesson.fromDom(name, this.#content);
    const lessonInfo = /** @type {LessonInfoDto} */ (info);
    this.#store.set({
      lesson,
      lessonTitle: lessonInfo.lessonTitle,
      lessonTags: { level: lessonInfo.level ?? null, topics: lessonInfo.topics ?? [] },
      progress: Progress.empty(lesson.name),
      hintPanel: HIDDEN_HINTS,
    });
    window.scrollTo(0, 0);
    this.#bus.emit(AppEvent.LESSON_LOADED, { lesson });
  }

  /** @param {LessonPage | undefined} page */
  #showPage(page) {
    for (const p of this.#store.state.lesson?.pages ?? []) {
      p.element.style.display = p === page ? '' : 'none';
    }
  }

  /**
   * DELIBERATELY VULNERABLE (DOM-based XSS lesson): the route parameter is
   * inserted as HTML, so `#test/<script>…</script>` executes.
   *
   * @param {string} param
   */
  #renderTestParam(param) {
    this.#loadToken++;
    this.#store.set({ lesson: null, progress: null, lessonTitle: '', lessonTags: null });
    jQuery()(this.#content).html('test:' + param);
  }
}
