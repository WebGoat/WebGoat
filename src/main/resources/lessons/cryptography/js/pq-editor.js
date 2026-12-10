/*
 * The code editor of the ML-DSA signing assignment. WebGoat reads the code on the server and
 * carries out the JCA calls it knows (see JcaEditor); it never compiles or runs the code.
 */
(function () {
  ace.define('ace/theme/webgoat', ['require', 'exports', 'module', 'ace/lib/dom'], (require, exports) => {
    exports.isDark = true;
    exports.cssClass = 'ace-webgoat';
    exports.cssText = `
.ace-webgoat { background: var(--wg-code-bg); color: #e6e9ef; }
.ace-webgoat .ace_gutter { background: var(--wg-code-bg); color: #5c6677; }
.ace-webgoat .ace_gutter-active-line { background: rgba(255, 255, 255, 0.04); color: #aab3c2; }
.ace-webgoat .ace_marker-layer .ace_active-line { background: rgba(255, 255, 255, 0.04); }
.ace-webgoat .ace_marker-layer .ace_selection { background: rgba(130, 170, 255, 0.28); }
.ace-webgoat .ace_marker-layer .ace_bracket { border: 1px solid #5c6677; }
.ace-webgoat .ace_cursor { color: #ff9b8c; }
.ace-webgoat .ace_keyword, .ace-webgoat .ace_storage { color: #ff9b8c; }
.ace-webgoat .ace_storage.ace_type, .ace-webgoat .ace_support.ace_type { color: #82aaff; }
.ace-webgoat .ace_string { color: #a5d6a7; }
.ace-webgoat .ace_comment { color: #7d8799; font-style: italic; }
.ace-webgoat .ace_constant.ace_numeric, .ace-webgoat .ace_constant.ace_language { color: #f2c46d; }
.ace-webgoat .ace_support.ace_function, .ace-webgoat .ace_entity.ace_name.ace_function { color: #c3a6ff; }
.ace-webgoat .ace_gutter-cell.ace_error { background: none; color: #ff8a80; }
.ace-webgoat .ace_gutter-cell.ace_error::before { content: '●'; position: absolute; left: 6px; }
`;
    const dom = require('ace/lib/dom');
    dom.importCssString(exports.cssText, exports.cssClass, false);
  });

  function setUp(root) {
    if (root.dataset.ready) return;
    root.dataset.ready = 'true';

    const area = root.querySelector('.pq-code-editor');
    const hidden = root.querySelector('input[type=hidden]');
    const output = root.querySelector('.pq-code-output');
    const runButton = root.querySelector('.pq-code-run');
    if (/Mac|iPhone|iPad/.test(navigator.platform)) {
      root.querySelector('.pq-code-modifier').textContent = '\u2318';
    }
    const starter = area.textContent.replace(/^\n/, '').replace(/\s+$/, '\n');

    const editor = ace.edit(area, {
      mode: 'ace/mode/java',
      theme: 'ace/theme/webgoat',
      value: starter,
      minLines: 10,
      maxLines: 24,
      fontSize: 14,
      tabSize: 4,
      useSoftTabs: true,
      showPrintMargin: false,
      highlightActiveLine: true,
      wrap: false,
    });
    editor.clearSelection();
    editor.renderer.setScrollMargin(10, 10);
    editor.renderer.setPadding(12);
    hidden.value = starter;
    editor.session.on('change', () => {
      hidden.value = editor.getValue();
      editor.session.clearAnnotations();
    });

    function show(lines, error, line, explanation) {
      output.replaceChildren();
      for (const text of lines) {
        const row = document.createElement('div');
        row.className = 'pq-code-line';
        row.textContent = text;
        output.append(row);
      }
      if (error) {
        const row = document.createElement('div');
        row.className = 'pq-code-line pq-code-error';
        row.textContent = line ? `line ${line}: ${error}` : error;
        output.append(row);
        if (explanation) {
          const note = document.createElement('div');
          note.className = 'pq-code-line pq-code-explanation';
          note.textContent = explanation;
          output.append(note);
        }
        if (line) {
          editor.session.setAnnotations([{ row: line - 1, column: 0, text: error, type: 'error' }]);
        }
      }
      if (lines.length === 0 && !error) {
        const row = document.createElement('div');
        row.className = 'pq-code-line pq-code-muted';
        row.textContent = 'The code ran without printing anything.';
        output.append(row);
      }
      root.querySelector('.pq-code-use').disabled = !lines.some((text) => text.trim().length >= 16);
    }

    async function run() {
      runButton.disabled = true;
      root.classList.add('pq-code-running');
      try {
        const response = await fetch('crypto/pq/run', {
          method: 'POST',
          credentials: 'same-origin',
          body: new URLSearchParams({ code: editor.getValue() }),
        });
        if (!response.ok) throw new Error(`HTTP ${response.status}`);
        const result = await response.json();
        show(result.output ?? [], result.error, result.line, result.explanation);
      } catch (e) {
        show([], `The code could not be sent to WebGoat (${e.message}).`, null);
      } finally {
        runButton.disabled = false;
        root.classList.remove('pq-code-running');
      }
    }

    editor.commands.addCommand({
      name: 'run',
      bindKey: { win: 'Ctrl-Enter', mac: 'Command-Enter' },
      exec: () => void run(),
    });
    runButton.addEventListener('click', () => void run());
    root.querySelector('.pq-code-reset').addEventListener('click', () => {
      editor.setValue(starter, -1);
      editor.focus();
    });
    root.querySelector('.pq-code-use').addEventListener('click', () => {
      // The last printed line that looks like a Base64 signature, so printing the key size after
      // it does not matter.
      const signatures = [...output.querySelectorAll('.pq-code-line:not(.pq-code-error):not(.pq-code-explanation)')]
        .map((line) => line.textContent.trim())
        .filter((text) => text.length >= 16 && /^[A-Za-z0-9+/]+={0,2}$/.test(text));
      const field = document.getElementById('pq-signature');
      if (signatures.length > 0 && field) {
        field.value = signatures[signatures.length - 1];
        field.focus();
      }
    });
  }

  document.querySelectorAll('.pq-code').forEach(setUp);
})();
