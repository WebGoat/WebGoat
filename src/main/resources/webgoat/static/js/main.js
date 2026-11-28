// @ts-check
/**
 * Entry point of the WebGoat shell, loaded by `main_new.html` as an ES module
 * after the classic scripts (jQuery, jQuery UI, Bootstrap, Polyglot).
 */

import { startApp } from './goatApp/app.js';

startApp().catch((error) => console.error('WebGoat failed to start', error));
