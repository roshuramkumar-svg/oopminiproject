const $ = (selector) => document.querySelector(selector);
const taskList = $('#task-list');
let previewItem = null;
let currentTimelinePeriod = 'day';
let accentIndex = 0;
const accents = ['', 'accent-lavender', 'accent-sand', 'accent-ocean'];
const api = async (path, options = {}) => {
  const response = await fetch(path, { headers: { 'Content-Type': 'application/json' }, ...options });
  if (response.status === 401) {
    window.location.assign('/login.html');
    throw new Error('Your session ended. Please sign in again.');
  }
  if (!response.ok) {
    const result = await response.json().catch(() => ({}));
    throw new Error(result.error || `Request failed (${response.status})`);
  }
  return response.status === 204 ? null : response.json();
};
const dayKey = date => `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
const today = () => dayKey(new Date());
const textNode = (tag, text, className = '') => {
  const node = document.createElement(tag);
  node.textContent = text;
  if (className) node.className = className;
  return node;
};
const sideNav = document.querySelector('.side-nav');
sideNav.replaceChildren();
[
  ['Today', '/app.html', 'T'],
  ['Tasks', '/tasks.html', 'D'],
  ['Schedule', '/schedule.html', 'C'],
  ['Habits', '/habits.html', 'R'],
  ['Wellbeing', '/wellbeing.html', 'W'],
  ['Journal', '/journal.html', 'N'],
  ['Finances', '/finance.html', '$'],
  ['Meals', '/meals.html', 'M'],
  ['Goals', '/goals.html', 'G'],
  ['Insights', '/insights.html', 'I'],
  ['Boosters', '/boosters.html', 'B'],
  ['Badges', '/badges.html', 'A']
].forEach(([label, href, mark]) => {
  const link = document.createElement('a');
  link.href = href;
  link.setAttribute('aria-label', label);
  if (label === 'Today') {
    link.classList.add('active');
    link.setAttribute('aria-current', 'page');
  }
  link.append(textNode('span', mark), textNode('span', label));
  sideNav.append(link);
});
const dailyLogLink = document.createElement('a');
dailyLogLink.href = '/daily-log.html';
dailyLogLink.append(textNode('span', '◷'), textNode('span', 'Daily log'));
const signOutLink = document.createElement('a');
signOutLink.href = '/logout.html';
signOutLink.append(textNode('span', 'Sign out'));
const sideBottom = document.querySelector('.sidebar-bottom');
const themeButton = $('#theme-toggle');
sideBottom.replaceChildren(themeButton, signOutLink, dailyLogLink);
const say = (selector, message) => { $(selector).textContent = message; };
$('#today-label').textContent = new Intl.DateTimeFormat(undefined, { weekday: 'long', month: 'long', day: 'numeric' }).format(new Date()).toUpperCase();

async function loadTasks() {
  const tasks = await api('/api/tasks');
  $('#task-count').textContent = tasks.filter(task => !task.completed).length;
  taskList.replaceChildren();
  if (!tasks.length) { taskList.append(textNode('li', 'Nothing on the list yet. Leave a little room for yourself.', 'empty-state')); return; }
  tasks.slice(0, 8).forEach(task => {
    const row = document.createElement('li');
    if (task.completed) row.classList.add('task-done');
    const check = document.createElement('input');
    check.type = 'checkbox'; check.className = 'task-check'; check.checked = task.completed;
    check.setAttribute('aria-label', `Complete ${task.title}`);
    check.addEventListener('change', async () => {
      try { await api(`/api/tasks/${encodeURIComponent(task.id)}/complete`, { method: 'PATCH' }); await loadDashboard(); }
      catch (error) { say('#capture-status', error.message); }
    });
    row.append(check, textNode('span', task.title, 'task-text'), textNode('span', (task.priority || 'medium').toLowerCase(), 'task-priority'));
    taskList.append(row);
  });
}
function currentStreak(checkIns) {
  const checked = new Set(checkIns || []);
  const date = new Date();
  let key = today();
  if (!checked.has(key)) { date.setDate(date.getDate() - 1); key = dayKey(date); }
  let count = 0;
  while (checked.has(key)) { count++; date.setDate(date.getDate() - 1); key = dayKey(date); }
  return count;
}
function renderTimeline(items) {
  const reference = new Date(`${today()}T00:00:00`); let start = new Date(reference); let end = new Date(reference);
  if (currentTimelinePeriod === 'week') { const offset = (reference.getDay() + 6) % 7; start.setDate(start.getDate() - offset); end.setDate(start.getDate() + 6); }
  if (currentTimelinePeriod === 'month') { start = new Date(reference.getFullYear(), reference.getMonth(), 1); end = new Date(reference.getFullYear(), reference.getMonth() + 1, 0); }
  const startKey = dayKey(start), endKey = dayKey(end);
  const entries = items.map(item => {
    const date = item.dueDate || item.startsAt?.slice(0, 10) || item.date || item.createdAt?.slice(0, 10) || '';
    return { item, date };
  }).filter(({ item, date }) => item.type === 'habit' || (date >= startKey && date <= endKey));
  entries.sort((a, b) => a.date.localeCompare(b.date) || (a.item.startsAt || '').localeCompare(b.item.startsAt || ''));
  const list = $('#timeline-list'); list.replaceChildren();
  if (!entries.length) { list.append(textNode('li', 'A little open space in this view.', 'empty-state')); return; }
  entries.slice(0, 25).forEach(({ item, date }) => {
    const kind = item.type === 'recurring-event' ? 'Event' : item.type[0].toUpperCase() + item.type.slice(1);
    list.append(textNode('li', `${date || 'Every day'} - ${kind}: ${item.title}`, 'simple-row'));
  });
}
async function renderItems(items) {
  renderTimeline(items);
  const habits = items.filter(item => item.type === 'habit');
  const habitList = $('#habit-list'); habitList.replaceChildren();
  const heatmap = $('#habit-heatmap'); heatmap.replaceChildren();
  if (!habits.length) habitList.append(textNode('p', 'Add a habit to start your rhythm.', 'microcopy'));
  habits.forEach(habit => {
    const row = document.createElement('div'); row.className = 'habit-row';
    row.append(textNode('span', habit.title, 'habit-name'));
    row.append(textNode('span', `${currentStreak(habit.checkIns)} day streak`, 'task-priority'));
    const check = document.createElement('button'); check.type = 'button'; check.className = 'text-action'; check.textContent = (habit.checkIns || []).includes(today()) ? 'Done today' : 'Check in';
    check.disabled = (habit.checkIns || []).includes(today());
    check.addEventListener('click', async () => { try { await api(`/api/habits/${encodeURIComponent(habit.id)}/check-in`, { method: 'POST' }); await loadDashboard(); } catch (e) { say('#capture-status', e.message); } });
    row.append(check); habitList.append(row);
    const history = document.createElement('div'); history.className = 'habit-history';
    history.append(textNode('span', `${habit.title} - last 28 days`, 'microcopy'));
    const squares = document.createElement('div'); squares.className = 'habit-heatmap';
    const checkedDays = new Set(habit.checkIns || []);
    for (let age = 27; age >= 0; age--) { const day = new Date(); day.setDate(day.getDate() - age); const key = dayKey(day); const square = document.createElement('span'); square.className = checkedDays.has(key) ? 'heat-day checked' : 'heat-day'; square.title = `${key}: ${checkedDays.has(key) ? 'checked in' : 'not checked in'}`; squares.append(square); }
    history.append(squares); heatmap.append(history);
  });

  const events = items.filter(item => item.type === 'event' || item.type === 'recurring-event').sort((a, b) => (a.startsAt || '').localeCompare(b.startsAt || ''));
  const eventList = $('#event-list'); eventList.replaceChildren();
  if (!events.length) eventList.append(textNode('li', 'No events on the calendar yet.', 'empty-state'));
  events.slice(0, 4).forEach(event => eventList.append(textNode('li', `${event.startsAt?.replace('T', ' ') || 'Scheduled'} - ${event.title}`, 'simple-row')));

  const health = items.filter(item => item.type === 'health');
  const sleep = health.map(item => Number(item.sleepHours)).filter(value => value > 0);
  const moods = health.map(item => Number(item.mood)).filter(value => value >= 1 && value <= 5);
  $('#avg-sleep').textContent = sleep.length ? `${(sleep.reduce((a, b) => a + b, 0) / sleep.length).toFixed(1)}h` : '-';
  $('#avg-mood').textContent = moods.length ? `${(moods.reduce((a, b) => a + b, 0) / moods.length).toFixed(1)}/5` : '-';
  $('#workout-count').textContent = health.filter(item => item.workout?.trim()).length;

  const expenses = items.filter(item => item.type === 'expense');
  const month = today().slice(0, 7);
  const monthExpenses = expenses.filter(item => (item.createdAt || '').startsWith(month));
  const spent = monthExpenses.filter(item => !item.income).reduce((sum, item) => sum + Number(item.amount || 0), 0);
  const income = monthExpenses.filter(item => item.income).reduce((sum, item) => sum + Number(item.amount || 0), 0);
  say('#finance-summary', `This month: ${spent.toFixed(2)} spent, ${income.toFixed(2)} income (${monthExpenses.length} entries).`);
  const expenseList = $('#expense-list'); expenseList.replaceChildren();
  monthExpenses.slice(-4).reverse().forEach(item => expenseList.append(textNode('li', `${item.income ? '+' : '-'}${Number(item.amount).toFixed(2)} - ${item.title}`, 'simple-row')));
  const budgetSummary = $('#budget-summary'); budgetSummary.replaceChildren();
  items.filter(item => item.type === 'budget' && item.month === month).forEach(budget => {
    const spentForCategory = monthExpenses.filter(item => !item.income && (budget.category === 'All' || item.category === budget.category)).reduce((sum, item) => sum + Number(item.amount || 0), 0);
    const limit = Number(budget.monthlyLimit || 0); const row = document.createElement('div'); row.className = 'budget-meter';
    row.append(textNode('span', `${budget.category}: ${spentForCategory.toFixed(2)} / ${limit.toFixed(2)}`));
    const progress = document.createElement('progress'); progress.max = limit || 1; progress.value = Math.min(spentForCategory, limit || 1); progress.setAttribute('aria-label', `${budget.category} budget usage`); row.append(progress); budgetSummary.append(row);
  });

  const meals = items.filter(item => item.type === 'meal').sort((a, b) => (a.date || '').localeCompare(b.date || ''));
  const mealList = $('#meal-list'); mealList.replaceChildren();
  if (!meals.length) mealList.append(textNode('li', 'Plan a meal to build your grocery list.', 'empty-state'));
  meals.slice(-5).reverse().forEach(meal => mealList.append(textNode('li', `${meal.date || ''} - ${meal.title}${meal.plantBased ? ' (plant-based)' : ''}`, 'simple-row')));
  const groceries = [...new Set(meals.filter(meal => !meal.date || meal.date >= today()).flatMap(meal => meal.ingredients || []).map(item => item.trim()).filter(Boolean))].sort();
  const groceryList = $('#grocery-list'); groceryList.replaceChildren();
  groceries.forEach(ingredient => {
    const label = document.createElement('label'); label.className = 'grocery-item';
    const checkbox = document.createElement('input'); checkbox.type = 'checkbox'; checkbox.checked = localStorage.getItem(`lumen-grocery-${ingredient}`) === 'true';
    checkbox.addEventListener('change', () => localStorage.setItem(`lumen-grocery-${ingredient}`, checkbox.checked));
    label.append(checkbox, textNode('span', ingredient)); groceryList.append(label);
  });
  if (!groceries.length) groceryList.append(textNode('span', 'Ingredients from planned meals appear here.', 'microcopy'));

  const goals = items.filter(item => item.type === 'goal');
  const goalList = $('#goal-list'); goalList.replaceChildren();
  if (!goals.length) goalList.append(textNode('li', 'Choose one small thing to work toward.', 'empty-state'));
  goals.slice(-4).forEach(goal => {
    const row = document.createElement('li'); row.className = 'goal-row';
    row.append(textNode('span', goal.title, 'goal-name'), textNode('span', `${Math.round(Number(goal.manualProgress || 0) * 100)}%`, 'task-priority'));
    const progress = document.createElement('progress'); progress.max = 1; progress.value = Number(goal.manualProgress || 0); progress.setAttribute('aria-label', `${goal.title} progress`);
    row.append(progress); goalList.append(row);
  });
  const journal = items.filter(item => item.type === 'note' && item.title === `Daily reflection - ${today()}`).at(-1);
  if (journal && !$('#journal-note').value) $('#journal-note').value = journal.markdown || '';
}
function drawBalance(scores) {
  const host = $('#balance-wheel'); host.replaceChildren();
  const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
  svg.setAttribute('viewBox', '0 0 240 240'); svg.setAttribute('aria-hidden', 'true');
  const areas = Object.keys(scores); const center = 120; const maxRadius = 82;
  const point = (index, radius) => { const angle = -Math.PI / 2 + 2 * Math.PI * index / areas.length; return `${(center + Math.cos(angle) * radius).toFixed(1)},${(center + Math.sin(angle) * radius).toFixed(1)}`; };
  for (let level = 2; level <= 10; level += 2) { const ring = document.createElementNS(svg.namespaceURI, 'polygon'); ring.setAttribute('points', areas.map((_, i) => point(i, maxRadius * level / 10)).join(' ')); ring.setAttribute('fill', 'none'); ring.setAttribute('stroke', 'var(--line)'); svg.append(ring); }
  areas.forEach((name, index) => { const line = document.createElementNS(svg.namespaceURI, 'line'); line.setAttribute('x1', center); line.setAttribute('y1', center); line.setAttribute('x2', point(index, maxRadius).split(',')[0]); line.setAttribute('y2', point(index, maxRadius).split(',')[1]); line.setAttribute('stroke', 'var(--line)'); svg.append(line); const label = document.createElementNS(svg.namespaceURI, 'text'); label.textContent = name; label.setAttribute('x', point(index, maxRadius + 18).split(',')[0]); label.setAttribute('y', point(index, maxRadius + 18).split(',')[1]); label.setAttribute('text-anchor', 'middle'); label.setAttribute('dominant-baseline', 'middle'); label.setAttribute('font-size', '8'); label.setAttribute('fill', 'var(--muted)'); svg.append(label); });
  const shape = document.createElementNS(svg.namespaceURI, 'polygon'); shape.setAttribute('points', areas.map((name, i) => point(i, maxRadius * Math.max(0, Math.min(10, Number(scores[name]))) / 10)).join(' ')); shape.setAttribute('fill', 'var(--accent-pale)'); shape.setAttribute('stroke', 'var(--accent)'); shape.setAttribute('stroke-width', '2'); svg.append(shape); host.append(svg);
}
async function loadDashboard() {
  try {
    const session = await api('/api/auth/session');
    const avatar = document.querySelector('.avatar');
    avatar.textContent = session.account.displayName.slice(0, 1).toUpperCase();
    avatar.setAttribute('aria-label', session.account.displayName);
    let accountName = document.querySelector('.header-account-name');
    if (!accountName) {
      accountName = textNode('span', '', 'header-account-name');
      avatar.before(accountName);
    }
    accountName.textContent = session.account.displayName;
    const items = await api('/api/items');
    await Promise.all([loadTasks(), renderItems(items)]);
  }
  catch (error) { say('#capture-status', `Could not load planner data: ${error.message}`); }
  const safeLoad = async (path, render) => { try { render(await api(path)); } catch (e) { console.error(e); } };
  await Promise.all([
    safeLoad('/api/analytics/correlation', value => say('#correlation-insight', value.insight)),
    safeLoad('/api/analytics/balance', value => { say('#balance-nudge', value.nudge); $('#balance-scores').textContent = Object.entries(value.scores).map(([name, score]) => `${name} ${Number(score).toFixed(0)}/10`).join(' | '); drawBalance(value.scores); }),
    safeLoad('/api/analytics/pace', value => { say('#pace-level', `${value.level} pace`); say('#pace-message', value.message); }),
    safeLoad('/api/analytics/eco', value => { say('#eco-saved', Number(value.estimatedKgSaved).toFixed(1)); say('#eco-suggestion', value.suggestion); })
  ]);
}
$('#task-form').addEventListener('submit', async event => {
  event.preventDefault();
  try {
    await api('/api/tasks', { method: 'POST', body: JSON.stringify({ title: $('#task-title').value, priority: $('#task-priority').value, dueDate: $('#task-due').value || null, remindAt: $('#task-reminder').value || null, tags: $('#task-tags').value.split(',').map(tag => tag.trim()).filter(Boolean), subtasks: $('#task-subtasks').value.split(',').map(title => title.trim()).filter(Boolean).map(title => ({ title, completed: false, subtasks: [] })) }) });
    event.target.reset(); $('#task-priority').value = 'MEDIUM'; await loadDashboard();
  } catch (error) { say('#capture-status', error.message); }
});
$('#habit-form').addEventListener('submit', async event => {
  event.preventDefault();
  try { await api('/api/items', { method: 'POST', body: JSON.stringify({ type: 'habit', title: $('#habit-title').value, checkIns: [], streakFreezeDays: 0 }) }); event.target.reset(); await loadDashboard(); }
  catch (error) { say('#capture-status', error.message); }
});
$('#health-form').addEventListener('submit', async event => {
  event.preventDefault();
  const mood = Number($('#health-mood').value);
  if (!mood) { say('#health-status', 'Choose a mood from 1 to 5 to save this check-in.'); return; }
  try {
    await api('/api/items', { method: 'POST', body: JSON.stringify({ type: 'health', title: 'Daily health log', date: today(), sleepHours: Number($('#health-sleep').value || 0), waterLitres: Number($('#health-water').value || 0), mood, workout: $('#health-workout').value }) });
    event.target.reset(); say('#health-status', 'Health check-in saved.'); await loadDashboard();
  } catch (error) { say('#health-status', error.message); }
});
$('#event-form').addEventListener('submit', async event => {
  event.preventDefault();
  const frequency = $('#event-repeat').value;
  const eventData = { type: frequency ? 'recurring-event' : 'event', title: $('#event-title').value, startsAt: $('#event-start').value, endsAt: $('#event-end').value, remindAt: $('#event-reminder').value || null };
  if (frequency) eventData.recurrenceRule = `FREQ=${frequency}`;
  try { await api('/api/items', { method: 'POST', body: JSON.stringify(eventData) }); event.target.reset(); say('#event-status', 'Event added to your schedule.'); await loadDashboard(); }
  catch (error) { say('#event-status', error.message); }
});
$('#expense-form').addEventListener('submit', async event => {
  event.preventDefault();
  try { await api('/api/items', { method: 'POST', body: JSON.stringify({ type: 'expense', title: $('#expense-title').value, amount: Number($('#expense-amount').value), category: $('#expense-category').value || 'Other', income: $('#expense-income').checked, recurring: $('#expense-recurring').checked, recurrence: 'MONTHLY' }) }); event.target.reset(); await loadDashboard(); }
  catch (error) { say('#capture-status', error.message); }
});
$('#budget-form').addEventListener('submit', async event => {
  event.preventDefault();
  try { const category = $('#budget-category').value.trim(); await api('/api/items', { method: 'POST', body: JSON.stringify({ type: 'budget', title: `${category} monthly budget`, category, month: today().slice(0, 7), monthlyLimit: Number($('#budget-limit').value) }) }); event.target.reset(); await loadDashboard(); }
  catch (error) { say('#capture-status', error.message); }
});
$('#meal-form').addEventListener('submit', async event => {
  event.preventDefault();
  try { await api('/api/items', { method: 'POST', body: JSON.stringify({ type: 'meal', title: $('#meal-title').value, date: $('#meal-date').value || today(), plantBased: $('#meal-plant').checked, ingredients: $('#meal-ingredients').value.split(',').map(item => item.trim()).filter(Boolean), mealType: 'Meal' }) }); event.target.reset(); await loadDashboard(); }
  catch (error) { say('#capture-status', error.message); }
});
$('#goal-form').addEventListener('submit', async event => {
  event.preventDefault();
  try { await api('/api/items', { method: 'POST', body: JSON.stringify({ type: 'goal', title: $('#goal-title').value, horizon: $('#goal-horizon').value, manualProgress: Number($('#goal-progress').value || 0) / 100, milestones: [], linkedItemIds: [] }) }); event.target.reset(); await loadDashboard(); }
  catch (error) { say('#capture-status', error.message); }
});
function showStatus(message) { say('#capture-status', message); }
async function previewCapture(value) {
  if (!value.trim()) { showStatus('Add a thought first, and I will help shape it.'); return; }
  try {
    previewItem = await api('/api/capture/preview', { method: 'POST', body: JSON.stringify({ text: value }) });
    say('#preview-title', previewItem.summary); say('#preview-description', `This will be saved as a ${previewItem.type}.`);
    const item = previewItem.item; say('#preview-detail', item.title || item.category || `${item.sleepHours} hours of sleep`);
    $('#preview-dialog').showModal(); showStatus('');
  } catch (error) { showStatus(error.message); }
}
$('#capture-button').addEventListener('click', () => previewCapture($('#capture-input').value));
$('#capture-input').addEventListener('keydown', event => { if (event.key === 'Enter') previewCapture(event.currentTarget.value); });
$('#confirm-capture').addEventListener('click', async event => {
  event.preventDefault(); if (!previewItem) return;
  try { await api('/api/capture', { method: 'POST', body: JSON.stringify({ text: $('#capture-input').value }) }); $('#preview-dialog').close(); $('#capture-input').value = ''; previewItem = null; showStatus('Saved. One small thing at a time.'); await loadDashboard(); }
  catch (error) { showStatus(error.message); }
});
$('#cancel-capture').addEventListener('click', () => { previewItem = null; $('#preview-dialog').close(); });
let activeRecognition = null;
const micButton = $('#mic-button');
const voiceErrorMessage = error => {
  const messages = {
    'not-allowed': 'Microphone access is blocked. Allow microphone access for localhost in your browser, then try again.',
    'service-not-allowed': 'Your browser has disabled speech recognition. You can type your capture instead.',
    'audio-capture': 'No microphone was found. Check your microphone connection or type instead.',
    'no-speech': 'I did not hear speech. Try again a little closer to the microphone.',
    network: 'Speech recognition could not reach its service. Check your connection or type instead.',
    aborted: 'Voice capture stopped.'
  };
  return messages[error] || `Voice capture failed (${error || 'unknown error'}). You can type instead.`;
};
micButton.addEventListener('click', () => {
  if (activeRecognition) {
    showStatus('Stopping voice capture…');
    activeRecognition.abort();
    return;
  }
  const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
  if (!SpeechRecognition) {
    showStatus('Speech recognition is not available in this browser. Try a current version of Chrome or Edge, or type instead.');
    return;
  }
  const recognition = new SpeechRecognition();
  activeRecognition = recognition;
  let receivedSpeech = false;
  let startupTimer;
  let speechTimer;
  micButton.setAttribute('aria-label', 'Stop voice capture');
  micButton.setAttribute('aria-pressed', 'true');
  micButton.classList.add('is-listening');
  recognition.lang = navigator.language || 'en-US';
  recognition.interimResults = false;
  recognition.continuous = false;
  recognition.maxAlternatives = 1;
  recognition.onstart = () => {
    clearTimeout(startupTimer);
    showStatus('Listening… speak now.');
    speechTimer = setTimeout(() => {
      if (!receivedSpeech && activeRecognition === recognition) {
        showStatus('I did not hear speech. Try again or type instead.');
        recognition.abort();
      }
    }, 30000);
  };
  recognition.onerror = event => {
    clearTimeout(startupTimer);
    clearTimeout(speechTimer);
    showStatus(voiceErrorMessage(event.error));
  };
  recognition.onresult = event => {
    clearTimeout(speechTimer);
    const transcript = event.results?.[0]?.[0]?.transcript?.trim();
    if (!transcript) {
      showStatus('I did not get a transcript. Try again or type instead.');
      return;
    }
    receivedSpeech = true;
    $('#capture-input').value = transcript;
    showStatus('Heard you. Review the preview before saving.');
    previewCapture(transcript);
  };
  recognition.onend = () => {
    clearTimeout(startupTimer);
    clearTimeout(speechTimer);
    if (!receivedSpeech && ['Requesting microphone access…', 'Listening… speak now.'].includes($('#capture-status').textContent)) {
      showStatus(voiceErrorMessage('no-speech'));
    }
    activeRecognition = null;
    micButton.setAttribute('aria-label', 'Start voice capture');
    micButton.setAttribute('aria-pressed', 'false');
    micButton.classList.remove('is-listening');
  };
  try {
    showStatus('Requesting microphone access…');
    startupTimer = setTimeout(() => {
      if (activeRecognition === recognition) {
        showStatus('Speech recognition did not start. Check microphone permission or type instead.');
        recognition.abort();
      }
    }, 12000);
    recognition.start();
  } catch (error) {
    clearTimeout(startupTimer);
    activeRecognition = null;
    micButton.setAttribute('aria-label', 'Start voice capture');
    micButton.setAttribute('aria-pressed', 'false');
    micButton.classList.remove('is-listening');
    showStatus(voiceErrorMessage(error.name === 'NotAllowedError' ? 'not-allowed' : ''));
  }
});
document.querySelectorAll('.timeline-period').forEach(button => button.addEventListener('click', () => { currentTimelinePeriod = button.dataset.period; document.querySelectorAll('.timeline-period').forEach(item => { const selected = item === button; item.classList.toggle('active', selected); item.setAttribute('aria-pressed', String(selected)); }); api('/api/items').then(renderTimeline).catch(error => say('#capture-status', error.message)); }));
$('#theme-toggle').addEventListener('click', () => { document.body.classList.toggle('dark'); localStorage.setItem('lumen-dark', document.body.classList.contains('dark')); });
if (localStorage.getItem('lumen-dark') === 'true') document.body.classList.add('dark');
$('#accent-toggle').addEventListener('click', () => { document.body.classList.remove(...accents.filter(Boolean)); accentIndex = (accentIndex + 1) % accents.length; if (accents[accentIndex]) document.body.classList.add(accents[accentIndex]); localStorage.setItem('lumen-accent', accents[accentIndex]); });
const savedAccent = localStorage.getItem('lumen-accent');
if (savedAccent) { accentIndex = Math.max(0, accents.indexOf(savedAccent)); document.body.classList.add(savedAccent); }
$('#save-note').addEventListener('click', async () => {
  const markdown = $('#journal-note').value.trim();
  if (!markdown) { say('#note-status', 'Write a small reflection first.'); return; }
  try { await api('/api/items', { method: 'POST', body: JSON.stringify({ type: 'note', title: `Daily reflection - ${today()}`, markdown, mood: $('#journal-mood').value }) }); say('#note-status', 'Saved safely to your planner.'); }
  catch (error) { say('#note-status', error.message); }
});
loadDashboard();
