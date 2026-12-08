if (!window.sqlBlindStockCheck) {
    window.sqlBlindStockCheck = true;

    const MAX_HISTORY = 8;

    function answer(inStock) {
        const badge = document.createElement('span');
        badge.className = 'sql-blind-badge';
        badge.dataset.state = inStock ? 'in' : 'out';
        const icon = document.createElement('i');
        icon.className = inStock ? 'bi bi-check-circle-fill' : 'bi bi-x-circle-fill';
        icon.setAttribute('aria-hidden', 'true');
        badge.append(icon, inStock ? ' In stock' : ' Not in stock');
        return badge;
    }

    function asked(id) {
        const code = document.createElement('code');
        code.textContent = id;
        return code;
    }

    function show(id, inStock) {
        const result = document.getElementById('blind-stock-result');
        result.dataset.state = inStock ? 'in' : 'out';
        result.replaceChildren(answer(inStock), asked(id));

        const history = document.getElementById('blind-stock-history');
        const entry = document.createElement('li');
        entry.append(answer(inStock), asked(id));
        history.prepend(entry);
        while (history.children.length > MAX_HISTORY) {
            history.lastElementChild.remove();
        }
    }

    function showError() {
        const result = document.getElementById('blind-stock-result');
        result.dataset.state = 'error';
        result.textContent = 'The shop did not answer, please try again.';
    }

    async function check(form) {
        const id = form.elements['article_id'].value.trim();
        if (!id) {
            return;
        }
        const button = form.querySelector('button[type="submit"]');
        button.disabled = true;
        try {
            const response = await fetch('SqlInjectionAdvanced/blind/article?id=' + encodeURIComponent(id));
            if (!response.ok) {
                throw new Error(response.statusText);
            }
            const {inStock} = await response.json();
            show(id, inStock);
        } catch (e) {
            showError();
        } finally {
            button.disabled = false;
        }
    }

    document.addEventListener('submit', function (event) {
        if (event.target.id !== 'blind-stock-form') {
            return;
        }
        event.preventDefault();
        check(event.target);
    });

    document.addEventListener('click', function (event) {
        const article = event.target.closest('.sql-blind-article');
        if (!article) {
            return;
        }
        const form = document.getElementById('blind-stock-form');
        form.elements['article_id'].value = article.dataset.article;
        check(form);
    });
}
