// @ts-check
/**
 * `window.webgoat.customjs`: the object lesson scripts register their form
 * callbacks on, plus the helpers lessons expect to find there.
 *
 * DELIBERATELY VULNERABLE: `jqueryVuln` is an outdated jQuery for the
 * Vulnerable Components lesson, and `phoneHome` is the function students call
 * through the DOM-based XSS in the `#test/` route (see `router.js`). Do not
 * remove or "fix" them.
 */

import { installWebGoatGlobal, jQuery, vulnerableJQuery } from './core/globals.js';

export function installLessonGlobals() {
  const $ = jQuery();

  installWebGoatGlobal({
    customjs: {
      jquery: $,
      jqueryVuln: vulnerableJQuery(),
      // Shim for the DOM-based XSS lesson.
      phoneHome: () => {
        console.log('phoneHome invoked');
        $.ajax({
          method: 'POST',
          url: 'CrossSiteScripting/phone-home-xss',
          data: { param1: 42, param2: 24 },
          headers: { 'webgoat-requested-by': 'dom-xss-vuln' },
          contentType: 'application/x-www-form-urlencoded; charset=UTF-8',
          /** @param {unknown} data */
          success: (data) => {
            // devs leave stuff like this in all the time
            console.log('phone home said ' + JSON.stringify(data));
          },
        });
      },
    },
  });
}
