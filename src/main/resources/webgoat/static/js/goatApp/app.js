// @ts-check
/**
 * Composition root: creates the store, bus and API, wires the views to the
 * elements of `main_new.html` and starts routing.
 */

import { Api, Endpoint } from './core/api.js';
import { AppEvent, EventBus } from './core/bus.js';
import { byId } from './core/dom.js';
import { loadLabels } from './core/i18n.js';
import { installLessonGlobals } from './lessonGlobals.js';
import { RouteKind, Router } from './router.js';
import { createAppStore } from './state.js';
import { ServerSync } from './sync.js';
import { AdminView } from './views/admin.js';
import { HintsView } from './views/hints.js';
import { LessonView } from './views/lesson.js';
import { MailboxView } from './views/mailbox.js';
import { MenuView } from './views/menu.js';
import { ErrorNotificationView } from './views/notifications.js';
import { PaginationView } from './views/pagination.js';
import { ReportCardView } from './views/report.js';
import { SearchView } from './views/search.js';
import { TitleView } from './views/title.js';

/** @typedef {import('./router.js').RouteKindValue} RouteKindValue */

/**
 * Which top-level `.pages` element each route shows.
 *
 * @type {Readonly<Record<RouteKindValue, string | null>>}
 */
const PAGE_FOR_ROUTE = Object.freeze({
  [RouteKind.NONE]: null,
  [RouteKind.LESSON]: 'lesson-page',
  [RouteKind.TEST]: 'lesson-page',
  [RouteKind.REPORT_CARD]: 'report-card-page',
  [RouteKind.ADMIN_PANEL]: 'admin-panel-page',
});

export async function startApp() {
  const bus = new EventBus();
  const api = new Api(bus);
  const store = createAppStore();

  await loadLabels(api);
  installLessonGlobals();

  const router = new Router((route) => {
    store.set({ route });
    bus.emit(AppEvent.ROUTE_CHANGED, { route });
  });
  /** @param {import('./router.js').Route} route */
  const navigate = (route) => router.navigate(route);

  const lessonView = new LessonView({ api, bus, store, content: contentElement() });
  new PaginationView({ store, root: byId('lesson-page-controls'), navigate });
  new HintsView({
    store,
    elements: {
      showButton: byId('show-hints-button'),
      resetButton: byId('restart-lesson-button'),
      panel: byId('lesson-hint-container'),
      content: byId('lesson-hint-content'),
      previous: byId('show-prev-hint'),
      next: byId('show-next-hint'),
    },
    onReset: async () => {
      const name = store.state.lesson?.name;
      if (!name) return;
      await api.send(Endpoint.restartLesson(name));
      await lessonView.reload(name);
      bus.emit(AppEvent.LESSON_RESET, { lessonName: name });
    },
  });
  new MenuView({ store, root: byId('menu-container') });
  new TitleView({ store, root: byId('lesson-title-wrapper') });
  new SearchView({ store, input: /** @type {HTMLInputElement} */ (byId('search')), navigate });
  new ErrorNotificationView({ bus, root: byId('error-notification-container') });

  const reportCard = new ReportCardView({ api, root: byId('report-card-page') });
  const admin = new AdminView({ api, root: byId('admin-panel-page') });
  store.watch(
    (s) => s.route,
    (route) => {
      showPage(PAGE_FOR_ROUTE[route.kind]);
      if (route.kind === RouteKind.REPORT_CARD) void reportCard.show();
      if (route.kind === RouteKind.ADMIN_PANEL) void admin.show();
    }
  );

  const sync = new ServerSync({ api, bus, store });
  sync.start();
  sync.watchMailbox(new MailboxView({ button: byId('mailbox-button'), badge: byId('mailbox-count') }));

  router.start();
}

function contentElement() {
  const content = byId('lesson-content-wrapper').querySelector('.lesson-content');
  if (!(content instanceof HTMLElement)) throw new Error('Missing .lesson-content');
  return content;
}

/** @param {string | null} id */
function showPage(id) {
  if (!id) return;
  for (const page of document.querySelectorAll('div.pages')) {
    /** @type {HTMLElement} */ (page).style.display = page.id === id ? '' : 'none';
  }
}
