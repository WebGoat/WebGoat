if (!window.sqlBlindStockCheck) {
    window.sqlBlindStockCheck = true;
    document.addEventListener('submit', async function (event) {
        if (event.target.id !== 'blind-stock-form') {
            return;
        }
        event.preventDefault();
        const id = event.target.elements['article_id'].value;
        const response = await fetch('SqlInjectionAdvanced/blind/article?id=' + encodeURIComponent(id));
        document.getElementById('blind-stock-result').textContent = await response.text();
    });
}
