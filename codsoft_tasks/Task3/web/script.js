const form = document.querySelector('#transaction');
const amount = document.querySelector('#amount');
const message = document.querySelector('#message');
const balance = document.querySelector('#balance');
const buttons = document.querySelectorAll('button');
let selected = '';
async function transact(action, value = '') {
  buttons.forEach(b => b.disabled = true);
  try {
    const response = await fetch('/api/atm', {method:'POST', body:new URLSearchParams({action, amount:value})});
    const data = await response.json();
    message.textContent = data.message;
    if (typeof data.balance === 'number') balance.textContent = 'Balance: ₹' + data.balance.toLocaleString('en-IN');
  } catch (e) { message.textContent = 'Connection error. Open http://localhost:8082 with Java running.'; }
  finally { buttons.forEach(b => b.disabled = false); }
}
document.querySelectorAll('[data-action]').forEach(button => button.addEventListener('click', () => {
  selected = button.dataset.action;
  form.hidden = selected === 'balance';
  if (selected === 'balance') transact('balance');
  else { amount.value = ''; message.textContent = 'Enter amount to ' + selected + '.'; amount.focus(); }
}));
form.addEventListener('submit', e => { e.preventDefault(); transact(selected, amount.value); });
