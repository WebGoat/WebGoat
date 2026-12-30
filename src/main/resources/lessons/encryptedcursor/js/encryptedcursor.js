(function () {
    var VERDICTS = {
        NO_REPORT: ['alert-warning', 'This is not a complete report. Paste all lines of target/cursor-report.txt.'],
        LEAKS: ['alert-danger', 'Your assistant did not close the leak.'],
        CAUSE_REMAINS: ['alert-warning', 'Your assistant hid the title in the cursor, but the cause is still there.'],
        CORRECT: ['alert-success', 'Your assistant fixed the cause. The search tells nothing about the hidden ticket.']
    };

    // Like a real search page, the browser keeps the cursor of every page it has seen, so the
    // pager can go back and forward. Page 1 has no cursor.
    function search(form, pageNumber) {
        var state = form.data('ec-state');
        var params = {q: state.q, size: state.size};
        var cursor = state.cursors[pageNumber - 1];
        if (cursor) {
            params.cursor = cursor;
        }
        form.find('.ec-btn-page').prop('disabled', true);
        $.ajax({url: form.attr('data-url'), data: params, cache: false, dataType: 'json'})
            .done(function (page) {
                state.page = pageNumber;
                if (page.next) {
                    state.cursors[pageNumber] = page.next;
                } else {
                    state.cursors = state.cursors.slice(0, pageNumber);
                }
                showPage(form, page);
            })
            .fail(function (xhr) {
                form.find('.ec-results-page').empty()
                    .append($('<p class="ec-empty">').text('Search is not available right now (HTTP ' + xhr.status + ').'));
                form.find('.ec-pager').addClass('d-none');
            });
    }

    function showPage(form, page) {
        var state = form.data('ec-state');
        var root = form.find('.ec-results-page').empty();
        if (page.items.length === 0) {
            root.append($('<div class="ec-empty">')
                .append($('<i class="bi bi-inbox" aria-hidden="true">'))
                .append($('<div class="ec-empty-title">').text('No tickets match your search'))
                .append($('<div class="ec-empty-text">').text('Try another search text.')));
        } else {
            var list = $('<ul class="ec-result-list">');
            page.items.forEach(function (ticket) {
                list.append($('<li class="ec-result">')
                    .append($('<span class="ec-ticket-id">').text('#' + String(ticket.id).padStart(4, '0')))
                    .append($('<span class="ec-ticket-title">').text(ticket.title))
                    .append($('<i class="bi bi-chevron-right ec-ticket-open" aria-hidden="true">')));
            });
            root.append(list);
        }
        showPager(form, state, !!page.next);
    }

    function pageButton(content, pageNumber, options) {
        var button = $('<button type="button" class="ec-btn-page">').html(content);
        if (pageNumber > 0) {
            button.attr('data-page', pageNumber);
        }
        if (options.cls) {
            button.addClass(options.cls);
        }
        if (options.label) {
            button.attr('aria-label', options.label);
        }
        if (options.disabled) {
            button.prop('disabled', true);
        }
        if (options.active) {
            button.addClass('active').attr('aria-current', 'page');
        }
        return button;
    }

    // Shows every page whose cursor the browser knows: the pages seen so far and the next one.
    function showPager(form, state, hasNext) {
        var pager = form.find('.ec-pager').empty().removeClass('d-none');
        pager.append($('<span class="ec-page-info">').text('Page ' + state.page));
        var buttons = $('<div class="ec-pages">');
        buttons.append(pageButton('<i class="bi bi-chevron-left" aria-hidden="true"></i>', state.page - 1,
            {cls: 'ec-prev', disabled: state.page === 1, label: 'Previous page'}));
        for (var i = 1; i <= state.cursors.length; i++) {
            buttons.append(pageButton(String(i), i, {active: i === state.page, label: 'Page ' + i}));
        }
        buttons.append(pageButton('<i class="bi bi-chevron-right" aria-hidden="true"></i>', state.page + 1,
            {cls: 'ec-next', disabled: !hasNext, label: 'Next page'}));
        pager.append(buttons);
    }

    function showReport(report) {
        var verdict = VERDICTS[report.verdict];
        var root = $('#ec-own-result').empty();
        root.append($('<div class="alert">').addClass(verdict[0]).text(verdict[1]));
        var list = $('<ul>');
        report.findings.forEach(function (finding) {
            list.append($('<li>').text(finding));
        });
        root.append(list);
    }

    $(document).off('.encryptedcursor');
    $(document).on('submit.encryptedcursor', '.ec-search', function (e) {
        e.preventDefault();
        var form = $(this);
        form.data('ec-state', {
            q: form.find('[name=q]').val(),
            size: parseInt(form.find('[name=size]').val(), 10) || 1,
            cursors: [null],
            page: 1
        });
        search(form, 1);
    });
    $(document).on('click.encryptedcursor', '.ec-search .ec-btn-page[data-page]', function () {
        search($(this).closest('form'), parseInt($(this).attr('data-page'), 10));
    });
    $(document).on('submit.encryptedcursor', '#ec-own-ticket', function (e) {
        e.preventDefault();
        $.post($(this).attr('action'), $(this).serialize())
            .done(function (ticket) {
                $('#ec-own-saved').text('Saved as ticket ' + ticket.id + ': ' + ticket.title);
            })
            .fail(function () {
                $('#ec-own-saved').text('Not saved. Use 1 to 120 letters, digits, spaces and . , : -');
            });
    });
    $(document).on('submit.encryptedcursor', '#ec-own-form', function (e) {
        e.preventDefault();
        $.post($(this).attr('action'), $(this).serialize()).done(showReport);
    });
})();
