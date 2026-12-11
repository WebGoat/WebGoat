(function () {
    var config = $('#fi-config');

    function postJson(url, body) {
        return $.ajax({url: url, method: 'POST', contentType: 'application/json',
            data: body === undefined ? undefined : JSON.stringify(body)});
    }

    webgoat.customjs.fiIntroData = function () {
        return JSON.stringify({filename: $('#fi-intro-filename').val(), content: $('#fi-intro-content').val()});
    };
    webgoat.customjs.fiReadData = function () {
        return JSON.stringify({filename: $('#fi-read-filename').val()});
    };
    webgoat.customjs.fiWriteData = function () {
        return JSON.stringify({filename: $('#fi-write-filename').val(), content: $('#fi-write-content').val()});
    };
    webgoat.customjs.fiInvokeData = function () {
        return JSON.stringify({server: 'workshop-demo', action: 'recordDemoEvent'});
    };

    function openFile(name) {
        postJson(config.attr('data-open-url'), {filename: name}).done(function (data) {
            $('#fi-intro-filename').val(name);
            $('#fi-intro-content').val(data.content);
        });
    }

    $(document).off('.fileidentity');
    $(document).on('click.fileidentity', '.fi-open', function () {
        openFile($(this).attr('data-file'));
    });
    $(document).on('click.fileidentity', '#fi-intro-reset', function () {
        postJson(config.attr('data-intro-reset-url')).done(function () {
            openFile('readme.txt');
        });
    });
    $(document).on('click.fileidentity', '#fi-host-reset', function () {
        postJson(config.attr('data-host-reset-url'));
    });
    $(document).on('click.fileidentity', '#fi-show-audit', function () {
        $.ajax({url: config.attr('data-audit-log-url'), cache: false}).done(function (entries) {
            var table = $('<table class="table table-sm fi-audit-table">').append(
                $('<thead>').append($('<tr>').append(
                    $('<th>').text('Date'), $('<th>').text('User'), $('<th>').text('Tool'),
                    $('<th>').text('Target'), $('<th>').text('Decision'))));
            var body = $('<tbody>');
            entries.forEach(function (e) {
                body.append($('<tr>').append(
                    $('<td>').text(e.date), $('<td>').text(e.user), $('<td>').text(e.tool),
                    $('<td>').append($('<code class="fi-audit-target">').text(e.target)),
                    $('<td>').text(e.decision)));
            });
            $('#fi-audit-log').empty().append(table.append(body));
        });
    });
    openFile('readme.txt');
})();
