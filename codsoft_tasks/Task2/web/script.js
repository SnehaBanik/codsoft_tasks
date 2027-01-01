const form = document.getElementById('calculator');
const subjects = document.getElementById('subjects');
const result = document.getElementById('result');
const error = document.getElementById('error');
function addSubject() {
    if (subjects.children.length >= 30) return;
    const row = document.createElement('div');
    row.className = 'subject';
    row.innerHTML = '<label>Subject<input class="subjectName" required placeholder="Subject name"></label><label>Marks<input class="mark" type="number" min="0" max="100" step="any" required placeholder="0–100"></label><button type="button" class="remove">×</button>';
    row.querySelector('.remove').setAttribute('aria-label', 'Remove subject');
    row.querySelector('.remove').onclick = () => { if (subjects.children.length > 1) row.remove(); };
    subjects.appendChild(row);
}
document.getElementById('add').onclick = addSubject;
addSubject(); addSubject();
form.addEventListener('reset', () => { subjects.replaceChildren(); addSubject(); addSubject(); result.hidden = true; error.textContent = ''; });
form.addEventListener('submit', async event => {
    event.preventDefault(); error.textContent = ''; result.hidden = true;
    const params = new URLSearchParams();
    document.querySelectorAll('.mark').forEach(input => params.append('mark', input.value));
    try {
        const response = await fetch('/api/calculate', {method:'POST', body:params});
        if (!response.ok) throw new Error('Invalid marks. Check your entries.');
        const data = await response.json();
        result.textContent = `Student: ${document.getElementById('student').value}\nTotal: ${data.total} / ${data.maximum}\nPercentage: ${data.percentage}%\nGrade: ${data.grade}\nStatus: ${data.status}`;
        result.hidden = false;
    } catch (e) { error.textContent = 'Could not calculate. Run the Java server and open http://localhost:8081.'; }
});
