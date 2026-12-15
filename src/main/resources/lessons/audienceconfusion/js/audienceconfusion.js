(function () {
    var config = $('#ac-config');

    function bearer(selector) {
        var token = ($(selector).val() || '').trim().replace(/^Bearer\s+/i, '');
        return token ? {Authorization: 'Bearer ' + token} : {};
    }

    webgoat.customjs.acAccountHeaders = function () {
        return bearer('#ac-token1');
    };

    webgoat.customjs.acTransferHeaders = function () {
        return bearer('#ac-token2');
    };

    function renderLog(entries) {
        var table = $('<table class="table table-sm ac-log-table">').append(
            $('<thead>').append($('<tr>').append(
                $('<th>').text('Time'), $('<th>').text('User'),
                $('<th>').text('Request'), $('<th>').text('Authorization header'))));
        var body = $('<tbody>');
        entries.forEach(function (entry) {
            body.append($('<tr>').append(
                $('<td>').text(entry.time.replace('T', ' ').replace('Z', '')),
                $('<td>').text(entry.user),
                $('<td>').text(entry.request),
                $('<td>').append($('<code class="ac-log-token">').text(entry.authorization))));
        });
        $('#ac-log').empty().append(table.append(body));
    }

    $(document).off('.audienceconfusion');
    $(document).on('click.audienceconfusion', '#ac-login', function () {
        $.post(config.attr('data-login-url')).done(function (data) {
            $('#ac-token1').val(data.access_token);
        });
    });
    $(document).on('click.audienceconfusion', '#ac-call-notes', function () {
        $.ajax({url: config.attr('data-notes-url'), method: 'POST', headers: bearer('#ac-token1')})
            .done(function (data) {
                $('#ac-notes-response').text('Notes API: HTTP ' + data.status + '\n' +
                    JSON.stringify(data, null, 2));
            });
    });
    $(document).on('click.audienceconfusion', '#ac-load-log', function () {
        $.ajax({url: config.attr('data-log-url'), cache: false}).done(renderLog);
    });
})();
