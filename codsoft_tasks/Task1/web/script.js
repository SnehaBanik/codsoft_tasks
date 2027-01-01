const el = id => document.getElementById(id);
let busy = false;
let finished = false;
function render(game) {
  finished = game.finished;
  el('round').textContent = game.round;
  el('score').textContent = game.score;
  el('wins').textContent = game.wins;
  const left = game.maxAttempts - game.attempts;
  el('remaining').textContent = `${left} / ${game.maxAttempts}`;
  el('bar').style.width = `${left / game.maxAttempts * 100}%`;
  el('track').setAttribute('aria-valuenow', left);
  el('message').textContent = game.message;
  el('message').className = game.finished ? (game.won ? 'win' : 'loss') : '';
  el('next').hidden = !game.finished;
  el('guess').disabled = game.finished;
  el('submit').disabled = game.finished;
  el('guess').value = '';
}
async function request(path, body = '') {
  if (busy) return;
  busy = true;
  el('submit').disabled = el('next').disabled = el('restart').disabled = true;
  try {
    const response = await fetch(`/api/${path}`, {method: 'POST', headers: {'Content-Type': 'text/plain'}, body});
    if (!response.ok) throw new Error('Request failed');
    render(await response.json());
  } catch (error) {
    el('message').textContent = 'Connection error. Check that the Java server is running.';
    el('message').className = 'loss';
  } finally {
    busy = false;
    el('submit').disabled = finished;
    el('next').disabled = el('restart').disabled = false;
  }
}
el('guessForm').addEventListener('submit', async event => {
  event.preventDefault();
  await request('guess', el('guess').value);
  if (!finished) el('guess').focus();
});
el('next').addEventListener('click', () => request('next'));
el('restart').addEventListener('click', () => request('restart'));
request('state');
