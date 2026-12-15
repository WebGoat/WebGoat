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
import { Route, RouteKind, Router } from './router.js';
import { createAppStore } from './state.js';
import { ThemeToggle } from './theme.js';
import { ServerSync } from './sync.js';
import { AdminView } from './views/admin.js';
import { HintsView } from './views/hints.js';
import { LayoutView } from './views/layout.js';
import { LessonView } from './views/lesson.js';
import { LocationView } from './views/location.js';
import { MailboxView } from './views/mailbox.js';
import { MenuView, OverallProgressView } from './views/menu.js';
import { ErrorNotificationView } from './views/notifications.js';
import { PaginationView } from './views/pagination.js';
import { PathPickerView } from './views/path.js';
import { ReportCardView } from './views/report.js';
import { SearchView } from './views/search.js';
import { TitleView } from './views/title.js';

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
  new PaginationView({ store, controls: byId('lesson-page-controls'), pager: byId('lesson-pager') });
  new HintsView({
    store,
    elements: {
      showButton: byId('show-hints-button'),
      resetButton: byId('restart-lesson-button'),
      panel: byId('lesson-hint-container'),
      content: byId('lesson-hint-content'),
      previous: byId('show-prev-hint'),
      next: byId('show-next-hint'),
      position: byId('lesson-hint-position'),
    },
    onReset: async () => {
      const name = store.state.lesson?.name;
      if (!name) return;
      await api.send(Endpoint.restartLesson(name));
      await lessonView.reload(name);
      bus.emit(AppEvent.LESSON_RESET, { lessonName: name });
    },
  });
  new MenuView({ store, root: byId('menu-container'), onChooseTrack: (id) => sync.chooseTrack(id) });
  new OverallProgressView({ store, root: byId('overall-progress') });
  new LocationView({ store, root: byId('lesson-location') });
  new TitleView({ store, root: byId('lesson-title-wrapper'), breadcrumb: byId('lesson-breadcrumb') });
  new ThemeToggle({ store, button: byId('theme-toggle') });
  new LayoutView({
    store,
    elements: {
      shell: byId('container'),
      sidebar: byId('sidebar'),
      menuToggle: byId('menu-toggle'),
      helpControls: byId('help-controls'),
    },
  });
  new SearchView({ store, input: /** @type {HTMLInputElement} */ (byId('search')), navigate });
  new ErrorNotificationView({ bus, root: byId('error-notification-container') });

  const reportCard = new ReportCardView({ api, root: byId('report-card-page') });
  const admin = new AdminView({ api, store, root: byId('admin-panel-page') });
  const pathPicker = new PathPickerView({
    store,
    root: byId('choose-path-page'),
    onChoose: (id) => sync.chooseTrack(id),
    onImport: (file) => sync.importTrack(file),
    navigate,
  });
  store.watch(
    (s) => s.route,
    (route) => {
      if (route.kind === RouteKind.REPORT_CARD) void reportCard.show();
      if (route.kind === RouteKind.ADMIN_PANEL) void admin.show();
      if (route.kind === RouteKind.CHOOSE_PATH) pathPicker.show();
    }
  );

  const sync = new ServerSync({ api, bus, store });
  sync.start();
  sync.watchMailbox(new MailboxView({ button: byId('mailbox-button'), badge: byId('mailbox-count') }));
  sync.listen(Endpoint.EVENTS);

  // Until the user picks a path, the start page is the path picker; a link to a lesson still opens it.
  const pathChosen = await sync.loadTracks();
  router.start(pathChosen ? Route.START : Route.CHOOSE_PATH);
}

function contentElement() {
  const content = byId('lesson-content-wrapper').querySelector('.lesson-content');
  if (!(content instanceof HTMLElement)) throw new Error('Missing .lesson-content');
  return content;
}
