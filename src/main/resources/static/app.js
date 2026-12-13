const H = { 'Content-Type': 'application/json', 'X-User-Id': '1' };
const $ = id => document.getElementById(id);
let monthChart, catChart;

async function api(path, opts = {}) {
  const res = await fetch('/api' + path, { ...opts, headers: { ...H, ...(opts.headers || {}) } });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.error || 'Request failed (' + res.status + ')');
  return data;
}

function esc(s) { const d = document.createElement('div'); d.textContent = s ?? ''; return d.innerHTML; }

async function loadCategories() {
  const cats = await api('/categories');
  $('category').innerHTML = cats.map(c => `<option value="${c.id}">${esc(c.name)}</option>`).join('');
}

async function loadExpenses() {
  const rows = await api('/expenses');
  $('empty').hidden = rows.length > 0;
  $('rows').innerHTML = rows.map(r => `<tr>
    <td>${esc(r.spent_on)}</td><td>${esc(r.category)}</td><td>${esc(r.description)}</td>
    <td class="num">${Number(r.amount).toFixed(2)}</td>
    <td><button class="link" data-id="${r.id}" aria-label="Delete expense">Delete</button></td></tr>`).join('');
}

async function loadCharts() {
  const [months, cats] = await Promise.all([api('/analytics/monthly'), api('/analytics/categories')]);
  monthChart?.destroy(); catChart?.destroy();
  monthChart = new Chart($('monthChart'), { type: 'bar',
    data: { labels: months.map(m => m.month), datasets: [{ label: 'Total', data: months.map(m => m.total), backgroundColor: '#0f6b5c' }] },
    options: { plugins: { legend: { display: false } } } });
  catChart = new Chart($('catChart'), { type: 'doughnut',
    data: { labels: cats.map(c => c.category), datasets: [{ data: cats.map(c => c.total) }] } });
}

const refresh = () => Promise.all([loadExpenses(), loadCharts()]);

$('addBtn').onclick = async () => {
  const msg = $('formMsg'); msg.className = 'msg'; msg.textContent = '';
  try {
    await api('/expenses', { method: 'POST', body: JSON.stringify({
      categoryId: Number($('category').value), amount: Number($('amount').value),
      spentOn: $('date').value, description: $('desc').value }) });
    $('amount').value = ''; $('desc').value = '';
    msg.textContent = 'Expense added.'; await refresh();
  } catch (e) { msg.className = 'msg err'; msg.textContent = e.message; }
};

$('rows').onclick = async e => {
  const id = e.target.dataset.id; if (!id) return;
  await api('/expenses/' + id, { method: 'DELETE' }); await refresh();
};

$('askBtn').onclick = async () => {
  const out = $('answer'); out.textContent = 'Thinking...';
  try {
    const r = await api('/assistant/ask', { method: 'POST', body: JSON.stringify({ question: $('question').value }) });
    out.innerHTML = `<span class="tag">${esc(r.route)}</span>${esc(r.answer)}`
      + (r.sql ? `<code>${esc(r.sql)}</code>` : '')
      + (r.sources ? `<p class="msg">Sources: ${esc([...r.sources].join(', '))}</p>` : '');
  } catch (e) { out.innerHTML = `<span class="msg err">${esc(e.message)}</span>`; }
};

$('uploadBtn').onclick = async () => {
  const f = $('file').files[0]; const out = $('answer');
  if (!f) { out.innerHTML = '<span class="msg err">Choose a .txt or .md file first.</span>'; return; }
  const fd = new FormData(); fd.append('file', f); out.textContent = 'Indexing...';
  try {
    const res = await fetch('/api/documents', { method: 'POST', headers: { 'X-User-Id': '1' }, body: fd });
    const data = await res.json(); if (!res.ok) throw new Error(data.error);
    out.textContent = `Indexed ${f.name} in ${data.chunks} chunk(s). You can now ask about it.`;
  } catch (e) { out.innerHTML = `<span class="msg err">${esc(e.message)}</span>`; }
};

$('date').valueAsDate = new Date();
loadCategories().then(refresh).catch(e => { $('formMsg').className = 'msg err'; $('formMsg').textContent = e.message; });
