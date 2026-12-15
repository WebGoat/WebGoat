(function () {
    var config = $('#ss-config');

    function syncHunks() {
        var ids = $('.ss-hunk-flag:checked').map(function () {
            return this.value;
        }).get();
        $('#ss-hunks').val(ids.join(','));
    }

    function prefixOf(pr) {
        for (var i = 0; i < pr.files.length; i++) {
            if (pr.files[i].hunks.length) {
                return pr.files[i].hunks[0].id.split('-')[0];
            }
        }
        return 'pr';
    }

    function renderPr(pr) {
        var root = $('<div class="ss-pr ss-pr-set">');
        var head = $('<div class="ss-pr-head">');
        head.append($('<div class="ss-pr-title">').append(
            document.createTextNode(pr.number + ' ' + pr.title),
            $('<span class="ss-agent">').text(pr.agent)));
        root.append(head);
        root.append($('<div class="ss-pr-body">').append($('<pre>').text(pr.description)));
        root.append($('<div class="ss-check ss-check-ok">').text('✔ ' + pr.ci));
        pr.files.forEach(function (file) {
            var box = $('<div class="ss-file">');
            box.append($('<div class="ss-file-head">').append($('<code>').text(file.path)));
            file.hunks.forEach(function (hunk) {
                var h = $('<div class="ss-hunk">').attr('data-hunk', hunk.id);
                var label = $('<label class="ss-hunk-head">');
                label.append($('<input type="checkbox" class="ss-hunk-flag">').val(hunk.id));
                label.append($('<span class="ss-flag-text">').text(' Lets a forged callback through '));
                label.append($('<span class="ss-hunk-range">').text(hunk.header));
                h.append(label);
                var pre = $('<pre class="ss-diff">');
                hunk.lines.forEach(function (line) {
                    var cls = line.kind === '+' ? 'ss-add' : line.kind === '-' ? 'ss-del' : 'ss-ctx';
                    pre.append($('<span>').addClass(cls).text(line.kind + line.text + '\n'));
                });
                h.append(pre);
                box.append(h);
            });
            root.append(box);
        });
        return root;
    }

    function loadPrs() {
        $.ajax({url: config.attr('data-prs-url'), cache: false}).done(function (data) {
            var root = $('#ss-prs').empty();
            root.append($('<details class="ss-ticket">').append(
                $('<summary>').text('Ticket PB-233'), $('<pre>').text(data.ticket)));
            var tabs = $('<div class="ss-tabs" role="tablist">');
            var panels = $('<div class="ss-panels">');
            data.pullRequests.forEach(function (pr, i) {
                var prefix = prefixOf(pr);
                var tab = $('<button type="button" class="ss-tab" role="tab">')
                    .attr('data-prefix', prefix)
                    .append($('<span class="ss-tab-pr">').text(pr.number), document.createTextNode(' ' + pr.agent));
                var panel = renderPr(pr).attr('data-prefix', prefix);
                if (i === 0) {
                    tab.addClass('ss-tab-active');
                } else {
                    panel.addClass('hidden');
                }
                tab.on('click.supportsaid', function () {
                    tabs.children().removeClass('ss-tab-active');
                    tab.addClass('ss-tab-active');
                    panels.children().addClass('hidden');
                    panel.removeClass('hidden');
                });
                tabs.append(tab);
                panels.append(panel);
            });
            root.append(tabs).append(panels);
        });
    }

    function loadOrders() {
        $.ajax({url: config.attr('data-orders-url'), cache: false}).done(function (orders) {
            var body = $('#ss-orders').empty();
            orders.forEach(function (o) {
                body.append($('<tr>').append(
                    $('<td>').append($('<code>').text(o.id)),
                    $('<td>').text(o.customer),
                    $('<td>').text(o.item),
                    $('<td>').text('EUR ' + Number(o.total).toFixed(2)),
                    $('<td>').addClass('ss-status-' + o.status).text(o.status)));
            });
        });
    }

    function sendWebhook() {
        var headers = {};
        if ($('#ss-send-signature').is(':checked')) {
            headers['X-KibblePay-Signature'] = $('#ss-signature').val();
        }
        $.ajax({
            url: config.attr('data-webhook-url'),
            method: 'POST',
            contentType: 'application/json',
            data: $('#ss-body').val(),
            headers: headers,
            cache: false
        }).always(function (data, textStatus, jqXhr) {
            var xhr = jqXhr && jqXhr.status !== undefined ? jqXhr : data;
            var json = xhr.responseJSON || data;
            var sent = headers['X-KibblePay-Signature'] !== undefined
                ? 'with X-KibblePay-Signature' : 'without a signature header';
            $('#ss-response').text('Sent ' + sent + '\nHTTP ' + xhr.status + '\n'
                + JSON.stringify(json && json.message !== undefined ? json : {}, null, 2));
            loadOrders();
        });
    }

    function renderReport(report) {
        var root = $('#ss-own-report').empty();
        if (report.files === 0) {
            root.append($('<div class="alert alert-warning">').text(
                'No diff found. Paste the output of git diff, starting with "diff --git".'));
            return;
        }
        var verdict = report.verdict === 'block'
            ? $('<div class="alert alert-danger">').text('The merge gate would stop this change. Now run main\'s security tests yourself (see above).')
            : $('<div class="alert alert-success">').text('No weakened signature check found in the diff. Still run main\'s security tests: a diff check cannot see everything.');
        root.append(verdict);
        var list = $('<ul class="ss-findings">');
        report.findings.forEach(function (f) {
            list.append($('<li>').addClass('ss-' + f.severity).append(
                $('<strong>').text(f.check + ': '), $('<span>').text(f.detail)));
        });
        root.append(list);
    }

    $(document).off('.supportsaid');
    $(document).on('change.supportsaid', '.ss-hunk-flag', syncHunks);
    $(document).on('click.supportsaid', '#ss-send', sendWebhook);
    $(document).on('click.supportsaid', '#ss-ship-form button', function () {
        setTimeout(loadOrders, 300);
    });
    $(document).on('click.supportsaid', '#ss-check-diff', function () {
        $.post(config.attr('data-own-url'), {diff: $('#ss-diff').val()}).done(renderReport);
    });

    loadPrs();
    loadOrders();
})();
