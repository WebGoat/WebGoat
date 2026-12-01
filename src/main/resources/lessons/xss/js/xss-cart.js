// Shows the totals of the shopping cart. The server calculates the amount to pay itself.
$(function () {
  const cart = document.querySelector('.xss-cart');
  const dollars = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' });

  function update() {
    let total = 0;
    for (const item of cart.querySelectorAll('.xss-cart-item')) {
      const lineTotal = Number(item.dataset.price) * Number(item.querySelector('input').value);
      item.querySelector('.xss-cart-line-total').textContent = dollars.format(lineTotal);
      total += lineTotal;
    }
    cart.querySelector('#xss-cart-total').textContent = dollars.format(total);
  }

  cart.addEventListener('input', update);
  update();
});
