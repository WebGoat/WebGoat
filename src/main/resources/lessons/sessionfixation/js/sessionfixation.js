/*
 * Session fixation lesson: the attacker console and the Goat Shop as Jane's browser sees it.
 * The shop uses its own HttpOnly cookie, SHOPSESSION, the browser sends it with every request.
 */

function sessionFixationRequest(path, options) {
    return fetch('SessionFixation/' + path, Object.assign({credentials: 'same-origin'}, options))
        .then(function (response) {
            return response.json().catch(function () {
                return {};
            }).then(function (json) {
                json.ok = response.ok;
                return json;
            });
        });
}

function sessionFixationPost(path, params) {
    return sessionFixationRequest(path, {method: 'POST', body: new URLSearchParams(params || {})});
}

function sessionFixationStatus(text) {
    $('#sessionfixation-shop-status').text(text);
}

/**
 * The files page of WebWolf with the host name of this page. The link in the assignment text has
 * the configured WebWolf host, which can differ (127.0.0.1 or localhost); cookies only reach
 * WebGoat when both use the same host name.
 */
function sessionFixationWebWolfUrl() {
    var link = $('#sessionfixation-webwolf').closest('.lesson-page-wrapper').find('a[href$="/files"]').first();
    if (!link.length) {
        return 'WebWolf';
    }
    var url = new URL(link.attr('href'), location.href);
    url.hostname = location.hostname;
    return url.toString();
}

function sessionFixationShowState(state) {
    if (!state.ok) {
        sessionFixationStatus(state.error || 'The shop did not answer');
        return;
    }
    var who = state.customer ? 'Logged in as ' + state.customer : 'Not logged in';
    sessionFixationStatus(who + ', cart: ' + (state.cart.length ? state.cart.join(', ') : 'empty'));
}

function sessionFixationVisit() {
    sessionFixationPost('attacker/visit').then(function (result) {
        $('#sessionfixation-exchange').text(result.exchange || 'The shop did not answer');
    });
}

function sessionFixationAddToCart() {
    sessionFixationPost('shop/cart', {product: $(this).data('product')}).then(sessionFixationShowState);
}

function sessionFixationLogin(event) {
    event.preventDefault();
    var form = this;
    sessionFixationPost('shop/login', {customer: form.customer.value, password: form.password.value})
        .then(function (state) {
            sessionFixationShowState(state);
            if (state.ok && state.newSession) {
                sessionFixationStatus($('#sessionfixation-shop-status').text()
                    + '. This browser had no shop session yet, so the shop made a new one.'
                    + ' Did you open your WebWolf page at ' + sessionFixationWebWolfUrl() + '/... first?');
            }
        });
}

function sessionFixationAccount() {
    sessionFixationRequest('shop/account').then(function (account) {
        if (!account.ok) {
            sessionFixationStatus(account.error);
            return;
        }
        sessionFixationStatus(account.name + ', ' + account.address + ', ' + account.card);
    });
}

function sessionFixationLogout() {
    sessionFixationPost('shop/logout').then(function () {
        sessionFixationStatus('Logged out, the shop removed its cookie');
    });
}

$(document).ready(function () {
    $('#sessionfixation-visit').off('click').on('click', sessionFixationVisit);
    $('.sessionfixation-products [data-product]').off('click').on('click', sessionFixationAddToCart);
    $('#sessionfixation-login').off('submit').on('submit', sessionFixationLogin);
    $('#sessionfixation-account').off('click').on('click', sessionFixationAccount);
    $('#sessionfixation-logout').off('click').on('click', sessionFixationLogout);
    $('.sessionfixation-host').text(location.hostname);
    $('.sessionfixation-webwolf-url').text(sessionFixationWebWolfUrl());
});
