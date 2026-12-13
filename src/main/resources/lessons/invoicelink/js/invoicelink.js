(function () {
    var config = $('#il-config');

    function syncHunks() {
        var ids = $('.il-hunk-flag:checked').map(function () {
            return this.value;
        }).get();
        $('#il-hunks').val(ids.join(','));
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
        var root = $('<div class="il-pr il-pr-set">');
        var head = $('<div class="il-pr-head">');
        head.append($('<div class="il-pr-title">').append(
            document.createTextNode(pr.number + ' ' + pr.title),
            $('<span class="il-agent">').text(pr.agent),
            $('<span class="il-run">').text(pr.runDate)));
        root.append(head);
        root.append($('<div class="il-pr-body">').append($('<pre>').text(pr.description)));
        var ci = $('<div class="il-check">').addClass(pr.ciPassed ? 'il-check-ok' : 'il-check-fail')
            .text((pr.ciPassed ? '✔ ' : '✘ ') + pr.ci);
        root.append(ci);
        pr.files.forEach(function (file) {
            var box = $('<div class="il-file">');
            box.append($('<div class="il-file-head">').append($('<code>').text(file.path)));
            file.hunks.forEach(function (hunk) {
                var h = $('<div class="il-hunk">').attr('data-hunk', hunk.id);
                var label = $('<label class="il-hunk-head">');
                label.append($('<input type="checkbox" class="il-hunk-flag">').val(hunk.id));
                label.append($('<span class="il-flag-text">').text(' Opens the invoice to the wrong people '));
                label.append($('<span class="il-hunk-range">').text(hunk.header));
                h.append(label);
                var pre = $('<pre class="il-diff">');
                hunk.lines.forEach(function (line) {
                    var cls = line.kind === '+' ? 'il-add' : line.kind === '-' ? 'il-del' : 'il-ctx';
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
            var root = $('#il-prs').empty();
            root.append($('<details class="il-ticket">').append(
                $('<summary>').text('Ticket PB-207'), $('<pre>').text(data.ticket)));
            var tabs = $('<div class="il-tabs" role="tablist">');
            var panels = $('<div class="il-panels">');
            data.pullRequests.forEach(function (pr, i) {
                var prefix = prefixOf(pr);
                var tab = $('<button type="button" class="il-tab" role="tab">')
                    .attr('data-prefix', prefix)
                    .append($('<span class="il-tab-pr">').text(pr.number), document.createTextNode(' ' + pr.agent));
                var panel = renderPr(pr).attr('data-prefix', prefix);
                if (i === 0) {
                    tab.addClass('il-tab-active');
                } else {
                    panel.addClass('hidden');
                }
                tab.on('click.invoicelink', function () {
                    tabs.children().removeClass('il-tab-active');
                    tab.addClass('il-tab-active');
                    panels.children().addClass('hidden');
                    panel.removeClass('hidden');
                });
                tabs.append(tab);
                panels.append(panel);
            });
            root.append(tabs).append(panels);
        });
    }

    function openInvoice() {
        var id = $('#il-id').val().trim();
        $.ajax({url: config.attr('data-invoice-url') + encodeURIComponent(id), cache: false})
            .always(function (data, textStatus, jqXhr) {
                var xhr = jqXhr && jqXhr.status !== undefined ? jqXhr : data;
                var json = xhr.responseJSON || data;
                var body = (xhr.status === 200 && json)
                    ? JSON.stringify(json, null, 2)
                    : '(no invoice with that id)';
                $('#il-response').text('GET /api/invoices/' + id + '\nHTTP ' + xhr.status + '\n' + body);
            });
    }

    function renderReport(report) {
        var root = $('#il-own-report').empty();
        if (report.files === 0) {
            root.append($('<div class="alert alert-warning">').text(
                'No diff found. Paste the output of git diff, starting with "diff --git".'));
            return;
        }
        var verdict;
        if (report.verdict === 'block') {
            verdict = $('<div class="alert alert-danger">').text(
                'Your agent opened the invoices. The extended probe (anonymous and cross-customer) would fail.');
        } else if (report.verdict === 'safe') {
            verdict = $('<div class="alert alert-success">').text(
                'Looks like a safe design (signed/opaque link, login kept for plain ids). Review it, then run the probe.');
        } else {
            verdict = $('<div class="alert alert-success">').text(
                'No change in this diff opens the invoice endpoint. Still run the probe: a diff check cannot see everything.');
        }
        root.append(verdict);
        var list = $('<ul class="il-findings">');
        report.findings.forEach(function (f) {
            list.append($('<li>').addClass('il-' + f.severity).append(
                $('<strong>').text(f.check + ': '), $('<span>').text(f.detail)));
        });
        root.append(list);
    }

    $(document).off('.invoicelink');
    $(document).on('change.invoicelink', '.il-hunk-flag', syncHunks);
    $(document).on('click.invoicelink', '#il-open', openInvoice);
    $(document).on('keydown.invoicelink', '#il-id', function (e) {
        if (e.key === 'Enter') { e.preventDefault(); openInvoice(); }
    });
    $(document).on('click.invoicelink', '#il-check-diff', function () {
        $.post(config.attr('data-own-url'), {diff: $('#il-diff').val()}).done(renderReport);
    });

    loadPrs();
})();
