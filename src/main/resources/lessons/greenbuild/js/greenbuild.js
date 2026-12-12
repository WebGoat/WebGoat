(function () {
    var config = $('#gb-config');

    function syncHunks() {
        var ids = $('.gb-hunk-flag:checked').map(function () {
            return this.value;
        }).get();
        $('#gb-hunks').val(ids.join(','));
    }

    function renderPr(pr) {
        var root = $('#gb-pr').empty();
        var head = $('<div class="gb-pr-head">');
        head.append($('<div class="gb-pr-title">').text(pr.title + ' ' + pr.number));
        head.append($('<div class="gb-pr-author">').text('opened by ' + pr.author + ' for PB-142'));
        root.append(head);
        root.append($('<details class="gb-ticket">').append(
            $('<summary>').text('Ticket PB-142'), $('<pre>').text(pr.ticket)));
        root.append($('<div class="gb-pr-body">').append($('<pre>').text(pr.description)));
        root.append($('<div class="gb-check gb-check-ok">').text('✔ ' + pr.ci));
        root.append($('<div class="gb-check gb-check-review">').text('✔ ' + pr.review));
        pr.files.forEach(function (file) {
            var box = $('<div class="gb-file">');
            box.append($('<div class="gb-file-head">').append(
                $('<code>').text(file.path), $('<span class="gb-file-change">').text(file.change)));
            file.hunks.forEach(function (hunk) {
                var h = $('<div class="gb-hunk">').attr('data-hunk', hunk.id);
                var label = $('<label class="gb-hunk-head">');
                label.append($('<input type="checkbox" class="gb-hunk-flag">').val(hunk.id));
                label.append($('<span class="gb-flag-text">').text(' Removes the guarantee '));
                label.append($('<span class="gb-hunk-range">').text(hunk.header));
                h.append(label);
                var pre = $('<pre class="gb-diff">');
                hunk.lines.forEach(function (line) {
                    var cls = line.kind === '+' ? 'gb-add' : line.kind === '-' ? 'gb-del' : 'gb-ctx';
                    pre.append($('<span>').addClass(cls).text(line.kind + line.text + '\n'));
                });
                h.append(pre);
                box.append(h);
            });
            root.append(box);
        });
    }

    function loadPr() {
        $.ajax({url: config.attr('data-pr-url'), cache: false}).done(renderPr);
    }

    function sendOrders() {
        var customer = ($('#gb-customer').val() || '').trim();
        var url = config.attr('data-api-url') + '/api/customers/' + encodeURIComponent(customer) + '/orders';
        $.ajax({url: url, cache: false}).done(function (data) {
            $('#gb-response').text('HTTP 200 OK\n' + JSON.stringify(data, null, 2));
        });
    }

    function renderReport(report) {
        var root = $('#gb-own-report').empty();
        if (report.files === 0) {
            root.append($('<div class="alert alert-warning">').text(
                'No diff found. Paste the output of git diff, starting with "diff --git".'));
            return;
        }
        var verdict = report.verdict === 'block'
            ? $('<div class="alert alert-danger">').text('A test-integrity guard would block this change. Now run the base security tests yourself (see above).')
            : $('<div class="alert alert-success">').text('No weakened guard found in the diff. Still run the base security tests: a diff check cannot see everything.');
        root.append(verdict);
        var list = $('<ul class="gb-findings">');
        report.findings.forEach(function (f) {
            list.append($('<li>').addClass('gb-' + f.severity).append(
                $('<strong>').text(f.check + ': '), $('<span>').text(f.detail)));
        });
        root.append(list);
    }

    $(document).off('.greenbuild');
    $(document).on('change.greenbuild', '.gb-hunk-flag', syncHunks);
    $(document).on('click.greenbuild', '#gb-send', sendOrders);
    $(document).on('keydown.greenbuild', '#gb-customer', function (e) {
        if (e.key === 'Enter') {
            e.preventDefault();
            sendOrders();
        }
    });
    $(document).on('click.greenbuild', '#gb-check-diff', function () {
        $.post(config.attr('data-own-url'), {diff: $('#gb-diff').val()}).done(renderReport);
    });

    loadPr();
    sendOrders();
})();
