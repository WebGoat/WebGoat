/*
 * Applies the saved colour theme before the first paint, so the page does not
 * flash. Dark is the default. The shell's theme module (goatApp/theme.js)
 * owns the key and keeps it up to date.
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
})();
