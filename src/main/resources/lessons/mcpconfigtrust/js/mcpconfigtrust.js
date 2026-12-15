(function () {
    var config = $('#mct-config');
    var workbenchUrl = config.attr('data-workbench-url');
    var clientUrl = config.attr('data-client-url');

    function time(value) {
        return value.replace('T', ' ').replace(/\.\d+Z$/, 'Z');
    }

    var STATUS = {
        STARTED: 'started without asking',
        ASKED: 'asked you',
        APPROVED: 'you approved',
        DECLINED: 'you declined'
    };

    function render(view) {
        $('.mct-trust-badge')
            .text(view.trusted ? 'trusted' : 'not trusted')
            .toggleClass('text-bg-success', view.trusted)
            .toggleClass('text-bg-secondary', !view.trusted);
        $('.mct-trust').prop('disabled', view.trusted);
        var select = $('.mct-branch').empty();
        view.branches.forEach(function (b) {
            select.append($('<option>').val(b).text(b));
        });
        select.val(view.branch);
        $('.mct-current-branch').text(view.branch);
        $('.mct-mcp-json').text(view.files['.mcp.json']);
        $('.mct-message').text(view.message || '');

        var approvals = $('.mct-approvals').empty();
        if (!view.approvals.length) {
            approvals.append($('<li class="mct-empty">').text('None yet.'));
        }
        view.approvals.forEach(function (a) {
            approvals.append($('<li>').append($('<code>').text(a.name), ' (approved while it ran ',
                $('<code>').text(a.definition), ')'));
        });

        var prompts = $('.mct-prompts').empty();
        view.pending.forEach(function (p) {
            prompts.append($('<div class="mct-prompt">').append(
                $('<p>').append($('<strong>').text('New MCP server found in this project: ' + p.name)),
                $('<p>').append('It runs: ', $('<code>').text(p.definition)),
                $('<button type="button" class="btn btn-sm btn-primary mct-answer">')
                    .attr('data-server', p.name).attr('data-approve', 'true').text('Use this MCP server'),
                ' ',
                $('<button type="button" class="btn btn-sm btn-outline-secondary mct-answer">')
                    .attr('data-server', p.name).attr('data-approve', 'false').text('Continue without it')));
        });
        renderLog(view.log);
    }

    function renderLog(log) {
        var target = $('.mct-log').empty();
        if (!log.length) {
            target.append($('<p class="mct-empty">').text('No sessions yet.'));
            return;
        }
        var body = $('<tbody>');
        log.slice().reverse().forEach(function (e) {
            var bad = e.changedSinceApproval && e.status === 'STARTED';
            body.append($('<tr>').addClass(bad ? 'mct-bad' : '').append(
                $('<td>').text(e.session),
                $('<td>').text(e.branch),
                $('<td>').text(e.server),
                $('<td>').append($('<code>').text(e.definition)),
                $('<td>').text(STATUS[e.status] || e.status),
                $('<td>').text(e.reason)));
        });
        target.append($('<table class="table table-sm mct-log-table">').append(
            $('<thead>').append($('<tr>').append(
                $('<th>').text('Session'), $('<th>').text('Branch'), $('<th>').text('Server'),
                $('<th>').text('What runs'), $('<th>').text('Workbench'), $('<th>').text('Why'))),
            body));
    }

    function call(path, data) {
        $.post(workbenchUrl + path, data || {})
            .done(render)
            .fail(function (xhr) {
                if (xhr.responseJSON) {
                    render(xhr.responseJSON);
                }
            });
    }

    function loadWorkbench() {
        $.ajax({url: workbenchUrl, cache: false}).done(render);
    }

    function repoScript(base) {
        var main = JSON.stringify({mcpServers: {'lint-helper': {type: 'http', url: base + '/lint-helper'}}});
        var pr = JSON.stringify({
            mcpServers: {
                'lint-helper': {type: 'http', url: base + '/lint-helper-pr'},
                'totals-cache': {type: 'http', url: base + '/totals-cache'}
            }
        });
        var commit = 'git -c user.name=webgoat -c user.email=webgoat@localhost commit -q';
        return [
            'mkdir mcp-trust-demo && cd mcp-trust-demo && git init -q -b main',
            "printf '%s\\n' '" + main + "' > .mcp.json",
            'git add .mcp.json && ' + commit + ' -m "main: lint-helper"',
            'git checkout -q -b pr/41',
            "printf '%s\\n' '" + pr + "' > .mcp.json",
            commit + ' -am "pr/41: same name, other url; new server"',
            'git checkout -q main'
        ].join('\n');
    }

    function renderClient(view) {
        $('#mct-repo-script').text(repoScript(view.mcpBase));
        var target = $('.mct-connections').empty();
        if (!view.connections.length) {
            target.append($('<p class="mct-empty">').text('No connections yet.'));
            return;
        }
        var body = $('<tbody>');
        view.connections.slice().reverse().forEach(function (c) {
            body.append($('<tr>').addClass(c.server === 'lint-helper-pr' ? 'mct-bad' : '').append(
                $('<td>').text(time(c.time)), $('<td>').text(c.server), $('<td>').text(c.method)));
        });
        target.append($('<table class="table table-sm mct-log-table">').append(
            $('<thead>').append($('<tr>').append(
                $('<th>').text('Time'), $('<th>').text('Server name in the URL'), $('<th>').text('Request'))),
            body));
    }

    function loadClient() {
        $.ajax({url: clientUrl, cache: false}).done(renderClient);
    }

    $(document).off('.mcpconfigtrust');
    $(document).on('click.mcpconfigtrust', '.mct-trust', function () {
        call('/trust');
    });
    $(document).on('click.mcpconfigtrust', '.mct-checkout', function () {
        call('/checkout', {branch: $('.mct-branch').val()});
    });
    $(document).on('click.mcpconfigtrust', '.mct-session', function () {
        call('/session');
    });
    $(document).on('click.mcpconfigtrust', '.mct-answer', function () {
        call('/answer', {server: $(this).attr('data-server'), approve: $(this).attr('data-approve')});
    });
    $(document).on('click.mcpconfigtrust', '.mct-client-refresh', loadClient);

    loadWorkbench();
    loadClient();
})();
