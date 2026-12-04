// @ts-check
/**
 * Keeps the requested page while logging in. The browser keeps the hash when
 * it is redirected to the login page, but a form submit drops it. With the
 * hash on the form address it survives the redirects after the login, and
 * also a wrong password.
 */

import { Route, RouteKind } from './goatApp/router.js';

/** The deliberately vulnerable test route is not opened by logging in. */
const KEPT_ROUTES = Object.freeze([RouteKind.LESSON, RouteKind.REPORT_CARD, RouteKind.ADMIN_PANEL]);

const route = Route.parse(window.location.hash);
const form = document.querySelector('form[data-keep-route]');

if (form instanceof HTMLFormElement && KEPT_ROUTES.some((kind) => kind === route.kind)) {
  const action = new URL(form.action);
  action.hash = route.hash;
  form.action = action.href;
}
