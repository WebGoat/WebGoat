/*
 * Applies the saved colour theme and menu width before the first paint, so the
 * page does not flash. Dark and an open menu are the defaults. The shell's
 * theme module (goatApp/theme.js) owns the theme key and keeps it up to date.
 */
(function () {
  var theme = 'dark';
  try {
    var saved = window.localStorage.getItem('webgoat.theme');
    if (saved === 'light' || saved === 'dark') theme = saved;
  } catch (e) {
    // Storage blocked: keep the default.
  }
  document.documentElement.setAttribute('data-bs-theme', theme);

  // The narrow lesson menu (goatApp/menuMode.js owns this key).
  try {
    if (window.localStorage.getItem('webgoat.menu') === 'collapsed') {
      document.documentElement.setAttribute('data-wg-menu', 'collapsed');
    }
  } catch (e) {
    // Storage blocked: the menu stays open.
  }
})();
