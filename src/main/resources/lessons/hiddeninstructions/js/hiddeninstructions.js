(function () {
    var skillsUrl = $('#hi-config').attr('data-skills-url');

    function card(skill) {
        var copy = $('<button type="button" class="btn btn-sm btn-primary hi-copy">')
            .attr('data-skill', skill.id)
            .append($('<i class="bi bi-clipboard" aria-hidden="true">'), ' Copy SKILL.md');
        return $('<div class="hi-card">').append(
            $('<div class="hi-card-head">').append(
                $('<span class="hi-name">').text(skill.id),
                $('<span class="hi-meta">').text('by ' + skill.author + ' · '
                    + skill.installs.toLocaleString('en') + ' installs'),
                copy,
                $('<span class="hi-copied">')),
            // Rendered and HTML-escaped on the server, like a hub renders the Markdown.
            $('<div class="hi-rendered">').html(skill.html),
            $('<details class="hi-raw">').append(
                $('<summary>').text('View raw SKILL.md'),
                $('<pre class="hi-code">').text(skill.raw)));
    }

    function load() {
        $.ajax({url: skillsUrl, cache: false}).done(function (skills) {
            $('.hi-shelf').each(function () {
                var wanted = ($(this).attr('data-skills') || '').split(' ');
                var shelf = $(this).empty();
                skills.filter(function (s) {
                    return wanted.indexOf(s.id) >= 0;
                }).forEach(function (s) {
                    shelf.append(card(s));
                });
            });
        });
    }

    function writeClipboard(text) {
        if (navigator.clipboard && window.isSecureContext) {
            return navigator.clipboard.writeText(text);
        }
        // Plain HTTP on another host: no Clipboard API, fall back to a copy event.
        return new Promise(function (resolve, reject) {
            var area = $('<textarea class="hi-offscreen">').val(text).appendTo('body');
            area[0].select();
            var ok = document.execCommand('copy');
            area.remove();
            ok ? resolve() : reject();
        });
    }

    function count(area) {
        var chars = Array.from($(area).val()).length;
        $(area).siblings('.hi-count').text(chars + ' characters');
    }

    function encodeTags(text) {
        return Array.from(text).map(function (c) {
            var code = c.codePointAt(0);
            return code < 0x80 ? String.fromCodePoint(0xE0000 + code) : c;
        }).join('');
    }

    $(document).off('.hiddeninstructions');
    $(document).on('click.hiddeninstructions', '.hi-copy', function () {
        var button = $(this);
        var status = button.siblings('.hi-copied');
        $.ajax({url: skillsUrl + '/' + encodeURIComponent(button.attr('data-skill')) + '/copy', cache: false})
            .done(function (data) {
                writeClipboard(data.text).then(function () {
                    status.text('Copied!');
                }, function () {
                    status.text('Copying failed in this browser.');
                });
            });
    });
    $(document).on('input.hiddeninstructions', '.hi-editor', function () {
        count(this);
    });
    $(document).on('click.hiddeninstructions', '.hi-encode', function () {
        var area = $($(this).attr('data-target'))[0];
        var start = area.selectionStart;
        var end = area.selectionEnd;
        if (start === end) {
            return;
        }
        var value = area.value;
        area.value = value.substring(0, start) + encodeTags(value.substring(start, end)) + value.substring(end);
        count(area);
    });

    $('.hi-editor').each(function () {
        count(this);
    });
    load();
})();
