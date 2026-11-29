const page = document.body.dataset.page;
const root = document.querySelector('#module-content');
const navItems = [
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
  ['Boosters', '/boosters.html', '+'],
  ['Badges', '/badges.html', 'A']
];
const pageDetails = {
  tasks: ['Your tasks', 'A calmer list for what you want to get done.', 'Small steps count. Keep the list kind.'],
  schedule: ['Schedule', 'Give the important things room in your day.', 'Add events and see the shape of your calendar.'],
  habits: ['Your habits', 'Build a rhythm gently, one check-in at a time.', 'Consistency can be soft. Your streak is information, not a score.'],
  wellbeing: ['Wellbeing', 'Notice how you are doing, not just what you are doing.', 'Sleep, water, mood and movement in one private place.'],
  journal: ['Daily journal', 'A place to land and leave a few words.', 'Search reflections, revisit moods, and write without pressure.'],
  finance: ['Finances', 'Know where your money is going without judgement.', 'Track income, spending, recurring bills, and monthly limits.'],
  meals: ['Meals & groceries', 'A little planning can make the week gentler.', 'Plan meals and check ingredients off as you shop.'],
  goals: ['Goals', 'Keep the bigger picture connected to small steps.', 'Add milestones and link the tasks or habits that move you forward.'],
  insights: ['Your insights', 'Patterns to notice, not targets to chase.', 'Personal summaries use only the information in your account.'],
  'daily-log': ['Daily log', 'A record of what each day held.', 'Look back at completed tasks, habits, wellbeing and the day’s notes.']
};
const localDay = (date = new Date()) => {
  const adjusted = new Date(date.getTime() - date.getTimezoneOffset() * 60000);
  return adjusted.toISOString().slice(0, 10);
};
const today = localDay();
let items = [];
let selectedDate = today;
let currentAccountId = '';

const el = (tag, text, className = '') => {
  const element = document.createElement(tag);
  if (text !== undefined && text !== null) element.textContent = text;
  if (className) element.className = className;
  return element;
};
const api = async (path, options = {}) => {
  const response = await fetch(path, { headers: { 'Content-Type': 'application/json' }, ...options });
  if (response.status === 401) {
    window.location.assign('/login.html');
    throw new Error('Your session ended. Please sign in again.');
  }
  const data = response.status === 204 ? null : await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(data.error || `Request failed (${response.status})`);
  return data;
};
const noteStatus = (message) => {
  const status = document.querySelector('#module-status');
  if (status) status.textContent = message;
};
const section = (title, description = '') => {
  const card = el('section', undefined, 'card module-panel');
  const header = el('div', undefined, 'panel-heading');
  header.append(el('h2', title));
  if (description) header.append(el('p', description, 'muted'));
  card.append(header);
  return card;
};
const createSidebar = (account) => {
  const sidebar = document.querySelector('#sidebar-mount');
  const aside = el('aside', undefined, 'sidebar');
  const brand = el('a', 'lumen.', 'wordmark');
  brand.href = '/';
  aside.append(brand, el('p', 'YOUR SPACE', 'side-label'));
  const nav = el('nav', undefined, 'side-nav');
  nav.setAttribute('aria-label', 'Planner navigation');
  navItems.forEach(([label, href, mark]) => {
    const link = el('a');
    link.href = href;
    link.setAttribute('aria-label', label);
    if (href === `/${page}.html`) {
      link.classList.add('active');
      link.setAttribute('aria-current', 'page');
    }
    link.append(el('span', mark), el('span', label));
    nav.append(link);
  });
  aside.append(nav);
  const bottom = el('div', undefined, 'sidebar-bottom');
  bottom.append(el('span', account.displayName, 'account-name'));
  const appearance = el('button', undefined, 'theme-toggle');
  appearance.type = 'button';
  appearance.setAttribute('aria-label', 'Toggle dark mode');
  appearance.append(el('span', 'D'), el('span', 'Appearance'));
  appearance.addEventListener('click', () => {
    document.body.classList.toggle('dark');
    localStorage.setItem('lumen-dark', String(document.body.classList.contains('dark')));
  });
  if (localStorage.getItem('lumen-dark') === 'true') document.body.classList.add('dark');
  bottom.append(appearance);
  const history = el('a');
  history.href = '/daily-log.html';
  history.append(el('span', '◷'), el('span', 'Daily log'));
  bottom.append(history);
  const logout = el('a');
  logout.href = '/logout.html';
  logout.append(el('span', '↪'), el('span', 'Sign out'));
  bottom.append(logout);
  aside.append(bottom);
  sidebar.replaceWith(aside);
};
const field = (form, labelText, name, type = 'text', options = {}) => {
  const label = el('label', labelText, 'form-field');
  label.htmlFor = `field-${name}`;
  let input;
  if (type === 'select') {
    input = document.createElement('select');
    options.choices.forEach(([value, text]) => {
      const option = el('option', text);
      option.value = value;
      input.append(option);
    });
  } else if (type === 'textarea') {
    input = document.createElement('textarea');
    input.rows = options.rows || 3;
    input.placeholder = options.placeholder || '';
  } else {
    input = document.createElement('input');
    input.type = type;
    input.placeholder = options.placeholder || '';
    if (options.step) input.step = options.step;
    if (options.min !== undefined) input.min = options.min;
    if (options.max !== undefined) input.max = options.max;
    if (options.required) input.required = true;
    if (options.value !== undefined) input.value = options.value;
    if (options.autocomplete) input.autocomplete = options.autocomplete;
  }
  input.id = `field-${name}`;
  input.name = name;
  if (options.required) input.required = true;
  if (options.wide) label.classList.add('field-wide');
  label.append(input);
  form.append(label);
  return input;
};
const createForm = (card, fields, submitText, onSubmit) => {
  const form = el('form', undefined, 'module-form feature-form');
  const controls = {};
  fields.forEach((definition) => {
    controls[definition.name] = field(form, definition.label, definition.name,
      definition.type || 'text', definition);
  });
  const button = el('button', submitText, 'button button-small');
  button.type = 'submit';
  form.append(button);
  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    button.disabled = true;
    noteStatus('');
    try {
      await onSubmit(controls);
      if (onSubmit.reset !== false) form.reset();
      await refresh();
      noteStatus('Saved to your planner.');
    } catch (error) {
      noteStatus(error.message);
    } finally {
      button.disabled = false;
    }
  });
  card.append(form);
  return controls;
};
const showList = (container, entries, emptyText, renderEntry) => {
  container.replaceChildren();
  if (!entries.length) {
    container.append(el('p', emptyText, 'empty-state'));
    return;
  }
  entries.forEach((entry) => container.append(renderEntry(entry)));
};
const removeButton = (item) => {
  const button = el('button', 'Remove', 'text-action danger-action');
  button.type = 'button';
  button.addEventListener('click', async () => {
    if (!window.confirm(`Remove “${item.title}” from your planner?`)) return;
    try {
      await api(`/api/items/${encodeURIComponent(item.id)}`, { method: 'DELETE' });
      await refresh();
      noteStatus('Removed from your planner.');
    } catch (error) {
      noteStatus(error.message);
    }
  });
  return button;
};
const postItem = (data) => api('/api/items', { method: 'POST', body: JSON.stringify(data) });
const getByType = (type) => items.filter((item) => item.type === type);

function renderTasks(body) {
  const create = section('Add a task', 'Keep the next step clear and manageable.');
  createForm(create, [
    { name: 'title', label: 'Task title', required: true, wide: true },
    { name: 'priority', label: 'Priority', type: 'select', choices: [['LOW', 'Low'], ['MEDIUM', 'Medium'], ['HIGH', 'High'], ['URGENT', 'Urgent']] },
    { name: 'dueDate', label: 'Due date', type: 'date' },
    { name: 'tags', label: 'Tags', placeholder: 'Comma-separated', wide: true },
    { name: 'subtasks', label: 'Subtasks', placeholder: 'Comma-separated, one level' },
    { name: 'remindAt', label: 'Reminder', type: 'datetime-local' }
  ], 'Add task', async (controls) => postItem({
    type: 'task', title: controls.title.value, priority: controls.priority.value,
    dueDate: controls.dueDate.value || null, remindAt: controls.remindAt.value || null,
    tags: controls.tags.value.split(',').map((tag) => tag.trim()).filter(Boolean),
    subtasks: controls.subtasks.value.split(',').map((title) => title.trim()).filter(Boolean)
      .map((title) => ({ title, completed: false, subtasks: [] }))
  }));
  const list = section('Your list', 'Check off finished tasks. Completion dates are kept in your daily log.');
  const search = field(list, 'Search tasks', 'task-search', 'search', { placeholder: 'Title or tag' });
  const rows = el('div', undefined, 'feature-list');
  search.addEventListener('input', () => renderTaskRows(rows, search.value));
  list.append(rows);
  body.append(create, list);
  renderTaskRows(rows, '');
}

function renderTaskRows(rows, query) {
  const filtered = getByType('task').filter((task) => `${task.title} ${(task.tags || []).join(' ')}`.toLowerCase().includes(query.toLowerCase()));
  showList(rows, filtered, 'No tasks yet. Add one small next step above.', (task) => {
    const row = el('article', undefined, `feature-row${task.completed ? ' task-done' : ''}`);
    const title = el('div', undefined, 'feature-row-main');
    title.append(el('h3', task.title), el('p', `${task.priority || 'MEDIUM'} priority${task.dueDate ? ` · due ${task.dueDate}` : ''}`, 'microcopy'));
    if (task.tags?.length) title.append(el('p', task.tags.join(' · '), 'microcopy'));
    if (task.subtasks?.length) title.append(el('p', `${Math.round(Number(task.progress || 0) * 100)}% subtasks complete · ${task.subtasks.map((subtask) => subtask.title).join(', ')}`, 'microcopy'));
    row.append(title);
    if (!task.completed) {
      const complete = el('button', 'Complete', 'button button-small');
      complete.type = 'button';
      complete.addEventListener('click', async () => {
        try {
          await api(`/api/tasks/${encodeURIComponent(task.id)}/complete`, { method: 'PATCH' });
          await refresh();
          noteStatus('Task completed and added to your daily log.');
        } catch (error) { noteStatus(error.message); }
      });
      row.append(complete);
    } else {
      row.append(el('span', `Done ${task.completedAt?.slice(0, 10) || task.updatedAt?.slice(0, 10) || ''}`, 'task-priority'));
    }
    row.append(removeButton(task));
    return row;
  });
}

function renderSchedule(body) {
  const create = section('Plan an event', 'Events that overlap existing events are rejected.');
  createForm(create, [
    { name: 'title', label: 'Event title', required: true },
    { name: 'startsAt', label: 'Starts', type: 'datetime-local', required: true },
    { name: 'endsAt', label: 'Ends', type: 'datetime-local', required: true },
    { name: 'remindAt', label: 'Reminder', type: 'datetime-local' },
    { name: 'repeat', label: 'Repeat', type: 'select', choices: [['', 'Does not repeat'], ['DAILY', 'Daily'], ['WEEKLY', 'Weekly'], ['MONTHLY', 'Monthly']] }
  ], 'Add to schedule', async (controls) => {
    const recurring = Boolean(controls.repeat.value);
    const data = {
      type: recurring ? 'recurring-event' : 'event', title: controls.title.value,
      startsAt: controls.startsAt.value, endsAt: controls.endsAt.value,
      remindAt: controls.remindAt.value || null
    };
    if (recurring) data.recurrenceRule = `FREQ=${controls.repeat.value}`;
    await postItem(data);
  });
  const list = section('Upcoming events');
  const rows = el('div', undefined, 'feature-list');
  list.append(rows);
  body.append(create, list);
  showList(rows, getByType('event').concat(getByType('recurring-event')).sort((a, b) => (a.startsAt || '').localeCompare(b.startsAt || '')),
    'No events scheduled yet.', (event) => {
      const row = el('article', undefined, 'feature-row');
      row.append(el('div', `${event.startsAt?.replace('T', ' ') || 'No start'} – ${event.endsAt?.replace('T', ' ') || ''}`, 'microcopy'),
        el('h3', event.title),
        el('p', event.recurrenceRule ? `Repeats ${event.recurrenceRule}` : 'One-time event', 'microcopy'),
        removeButton(event));
      return row;
    });
}

function renderHabits(body) {
  const create = section('Start a habit', 'Choose a practice that feels kind and realistic.');
  createForm(create, [{ name: 'title', label: 'Habit', required: true, wide: true }], 'Add habit',
    (controls) => postItem({ type: 'habit', title: controls.title.value, checkIns: [], streakFreezeDays: 0 }));
  const list = section('Your rhythm', 'Check in once each day. The heatmap remembers the last 28 days.');
  const rows = el('div', undefined, 'feature-list');
  list.append(rows);
  body.append(create, list);
  showList(rows, getByType('habit'), 'No habits yet. Add one small daily practice.', (habit) => {
    const row = el('article', undefined, 'feature-row habit-feature-row');
    const done = (habit.checkIns || []).includes(today);
    const content = el('div', undefined, 'feature-row-main');
    content.append(el('h3', habit.title), el('p', `${streak(habit.checkIns)} day current streak · ${longestStreak(habit.checkIns)} longest`, 'microcopy'));
    const heatmap = el('div', undefined, 'feature-heatmap');
    const checked = new Set(habit.checkIns || []);
    for (let age = 27; age >= 0; age--) {
      const date = new Date();
      date.setDate(date.getDate() - age);
      const key = localDay(date);
      const square = el('span', '', checked.has(key) ? 'heat-day checked' : 'heat-day');
      square.title = `${key}: ${checked.has(key) ? 'checked in' : 'not checked in'}`;
      heatmap.append(square);
    }
    content.append(heatmap);
    row.append(content);
    const check = el('button', done ? 'Done today' : 'Check in', 'button button-small');
    check.type = 'button';
    check.disabled = done;
    check.addEventListener('click', async () => {
      try {
        await api(`/api/habits/${encodeURIComponent(habit.id)}/check-in`, { method: 'POST' });
        await refresh();
        noteStatus('Habit check-in saved.');
      } catch (error) { noteStatus(error.message); }
    });
    row.append(check, removeButton(habit));
    return row;
  });
}

function streak(checkIns = []) {
  const days = new Set(checkIns);
  const current = new Date();
  let date = localDay(current);
  if (!days.has(date)) { current.setDate(current.getDate() - 1); date = localDay(current); }
  let total = 0;
  while (days.has(date)) { total++; current.setDate(current.getDate() - 1); date = localDay(current); }
  return total;
}

function longestStreak(checkIns = []) {
  let best = 0;
  let run = 0;
  let previous = '';
  [...new Set(checkIns)].sort().forEach((date) => {
    run = previous && (new Date(`${date}T00:00:00`) - new Date(`${previous}T00:00:00`)) === 86_400_000 ? run + 1 : 1;
    previous = date;
    best = Math.max(best, run);
  });
  return best;
}

function renderWellbeing(body) {
  const health = getByType('health');
  const sleep = health.map((entry) => Number(entry.sleepHours)).filter((value) => value > 0);
  const moods = health.map((entry) => Number(entry.mood)).filter((value) => value >= 1 && value <= 5);
  const summary = section('Your recent check-ins');
  const metrics = el('div', undefined, 'summary-metrics');
  metrics.append(metric('Average sleep', average(sleep), 'hours'), metric('Average mood', `${average(moods)}/5`, 'out of 5'),
    metric('Workout days', String(health.filter((entry) => entry.workout?.trim()).length), 'logged'));
  summary.append(metrics);
  const create = section('Log how you are', 'All fields are optional except mood so your check-in has a signal.');
  createForm(create, [
    { name: 'sleep', label: 'Sleep hours', type: 'number', min: 0, max: 24, step: 0.1 },
    { name: 'water', label: 'Water (litres)', type: 'number', min: 0, step: 0.1 },
    { name: 'mood', label: 'Mood', type: 'select', choices: [['', 'Choose mood'], ['1', '1 · Low'], ['2', '2'], ['3', '3 · Okay'], ['4', '4'], ['5', '5 · Good']], required: true },
    { name: 'workout', label: 'Movement (optional)', placeholder: 'Walk, stretch, workout' }
  ], 'Save check-in', (controls) => postItem({
    type: 'health', title: 'Daily health log', date: today,
    sleepHours: Number(controls.sleep.value || 0), waterLitres: Number(controls.water.value || 0),
    mood: Number(controls.mood.value), workout: controls.workout.value
  }));
  const history = section('Recent entries');
  const rows = el('div', undefined, 'feature-list');
  showList(rows, health.slice().sort((a, b) => (b.date || '').localeCompare(a.date || '')),
    'No wellbeing entries yet.', (entry) => {
      const row = el('article', undefined, 'feature-row');
      row.append(el('h3', entry.date || 'Health check-in'),
        el('p', `${entry.sleepHours || 0} h sleep · ${entry.waterLitres || 0} L water · mood ${entry.mood || '—'}/5${entry.workout ? ` · ${entry.workout}` : ''}`, 'microcopy'),
        removeButton(entry));
      return row;
    });
  history.append(rows);
  body.append(summary, create, history);
}

function average(values) {
  return values.length ? (values.reduce((sum, value) => sum + value, 0) / values.length).toFixed(1) : '—';
}

function metric(title, value, hint) {
  const card = el('article', undefined, 'metric-card');
  card.append(el('span', title, 'microcopy'), el('strong', value), el('span', hint, 'microcopy'));
  return card;
}

function renderJournal(body) {
  const create = section('Write a reflection', 'Markdown is welcome. Save a sentence or a whole page.');
  createForm(create, [
    { name: 'title', label: 'Title', required: true, value: `Reflection · ${today}` },
    { name: 'mood', label: 'Mood', type: 'select', choices: [['', 'Choose a mood'], ['calm', 'Calm'], ['grateful', 'Grateful'], ['hopeful', 'Hopeful'], ['tired', 'Tired'], ['anxious', 'Anxious']] },
    { name: 'tags', label: 'Tags', placeholder: 'Comma-separated' },
    { name: 'markdown', label: 'Your note', type: 'textarea', rows: 5, required: true, wide: true, placeholder: 'What would you like to remember?' }
  ], 'Save reflection', (controls) => postItem({
    type: 'note', title: controls.title.value, mood: controls.mood.value,
    tags: controls.tags.value.split(',').map((tag) => tag.trim()).filter(Boolean),
    markdown: controls.markdown.value
  }));
  const list = section('Your journal');
  const search = field(list, 'Search notes and tags', 'journal-search', 'search', { placeholder: 'Type a word or tag' });
  const rows = el('div', undefined, 'feature-list');
  list.append(rows);
  search.addEventListener('input', () => renderJournalRows(rows, search.value));
  body.append(create, list);
  renderJournalRows(rows, '');
}

function renderJournalRows(rows, query) {
  const filtered = getByType('note').filter((note) =>
    `${note.title} ${note.markdown} ${note.mood} ${(note.tags || []).join(' ')}`.toLowerCase().includes(query.toLowerCase()))
    .sort((a, b) => (b.createdAt || '').localeCompare(a.createdAt || ''));
  showList(rows, filtered, 'Your reflections will collect here.', (note) => {
    const row = el('article', undefined, 'feature-row');
    row.append(el('p', note.createdAt?.slice(0, 10) || '', 'microcopy'),
      el('h3', note.title), el('p', note.markdown, 'journal-excerpt'),
      el('p', [note.mood, ...(note.tags || [])].filter(Boolean).join(' · '), 'microcopy'),
      removeButton(note));
    return row;
  });
}

function renderFinance(body) {
  const month = today.slice(0, 7);
  const entries = getByType('expense').filter((expense) => (expense.createdAt || '').startsWith(month));
  const spent = entries.filter((entry) => !entry.income).reduce((sum, entry) => sum + Number(entry.amount || 0), 0);
  const income = entries.filter((entry) => entry.income).reduce((sum, entry) => sum + Number(entry.amount || 0), 0);
  const summary = section('This month');
  const metrics = el('div', undefined, 'summary-metrics');
  metrics.append(metric('Spent', spent.toFixed(2), 'expenses'), metric('Income', income.toFixed(2), 'income'),
    metric('Balance', (income - spent).toFixed(2), 'income less spending'));
  summary.append(metrics);
  const addExpense = section('Add income or spending');
  createForm(addExpense, [
    { name: 'title', label: 'Description', required: true },
    { name: 'amount', label: 'Amount', type: 'number', min: 0.01, step: 0.01, required: true },
    { name: 'category', label: 'Category', placeholder: 'e.g. groceries' },
    { name: 'income', label: 'Entry type', type: 'select', choices: [['false', 'Expense'], ['true', 'Income']] },
    { name: 'recurring', label: 'Recurring bill?', type: 'select', choices: [['false', 'One-time'], ['true', 'Recurring monthly']] }
  ], 'Add entry', (controls) => postItem({
    type: 'expense', title: controls.title.value, amount: Number(controls.amount.value),
    category: controls.category.value || 'Other', income: controls.income.value === 'true',
    recurring: controls.recurring.value === 'true', recurrence: 'MONTHLY'
  }));
  const addBudget = section('Monthly category limit');
  createForm(addBudget, [
    { name: 'category', label: 'Category (or All)', required: true, placeholder: 'e.g. groceries' },
    { name: 'limit', label: 'Monthly limit', type: 'number', min: 0.01, step: 0.01, required: true }
  ], 'Set budget', (controls) => postItem({
    type: 'budget', title: `${controls.category.value.trim()} monthly budget`,
    category: controls.category.value.trim(), month, monthlyLimit: Number(controls.limit.value)
  }));
  const budgetSection = section('Budget progress');
  const budgets = getByType('budget').filter((budget) => budget.month === month);
  const budgetRows = el('div', undefined, 'feature-list');
  showList(budgetRows, budgets, 'Set a monthly limit to see your progress.', (budget) => {
    const row = el('article', undefined, 'feature-row budget-feature');
    const current = entries.filter((entry) => !entry.income && (budget.category === 'All' || entry.category === budget.category))
      .reduce((sum, entry) => sum + Number(entry.amount || 0), 0);
    const limit = Number(budget.monthlyLimit || 0);
    row.append(el('h3', `${budget.category} · ${current.toFixed(2)} / ${limit.toFixed(2)}`));
    const progress = document.createElement('progress');
    progress.max = limit || 1;
    progress.value = Math.min(current, limit || 1);
    row.append(progress, removeButton(budget));
    return row;
  });
  budgetSection.append(budgetRows);
  const history = section('Recent entries');
  const rows = el('div', undefined, 'feature-list');
  const recent = getByType('expense').slice().sort((a, b) => (b.createdAt || '').localeCompare(a.createdAt || ''));
  showList(rows, recent, 'No financial entries yet.', (entry) => {
    const row = el('article', undefined, 'feature-row');
    row.append(el('span', `${entry.income ? '+' : '−'}${Number(entry.amount || 0).toFixed(2)} · ${entry.category || 'Other'}`, 'task-priority'),
      el('h3', entry.title), el('p', entry.recurring ? 'Recurring monthly' : 'One-time entry', 'microcopy'), removeButton(entry));
    return row;
  });
  history.append(rows);
  body.append(summary, addExpense, addBudget, budgetSection, history);
}

function renderMeals(body) {
  const create = section('Plan a meal', 'Add ingredients to build a simple grocery checklist.');
  createForm(create, [
    { name: 'title', label: 'Meal', required: true },
    { name: 'date', label: 'Planned for', type: 'date', value: today },
    { name: 'ingredients', label: 'Ingredients', placeholder: 'Comma-separated', wide: true },
    { name: 'plantBased', label: 'Meal style', type: 'select', choices: [['false', 'Any meal'], ['true', 'Plant-based']] }
  ], 'Plan meal', (controls) => postItem({
    type: 'meal', title: controls.title.value, date: controls.date.value || today,
    ingredients: controls.ingredients.value.split(',').map((item) => item.trim()).filter(Boolean),
    plantBased: controls.plantBased.value === 'true', mealType: 'Meal'
  }));
  const planned = section('Planned meals');
  const rows = el('div', undefined, 'feature-list');
  showList(rows, getByType('meal').slice().sort((a, b) => (a.date || '').localeCompare(b.date || '')),
    'Your meal plan is ready for its first entry.', (meal) => {
      const row = el('article', undefined, 'feature-row');
      row.append(el('p', `${meal.date || ''}${meal.plantBased ? ' · plant-based' : ''}`, 'microcopy'),
        el('h3', meal.title), el('p', (meal.ingredients || []).join(', '), 'microcopy'), removeButton(meal));
      return row;
    });
  planned.append(rows);
  const grocerySection = section('Grocery list', 'Check-off is saved in this browser.');
  const groceries = [...new Set(getByType('meal').filter((meal) => !meal.date || meal.date >= today)
    .flatMap((meal) => meal.ingredients || []).map((item) => item.trim()).filter(Boolean))].sort();
  const groceryList = el('div', undefined, 'grocery-list grocery-list-page');
  groceries.forEach((ingredient) => {
    const label = el('label', undefined, 'grocery-item');
    const checkbox = document.createElement('input');
    checkbox.type = 'checkbox';
    const storageKey = `lumen-grocery-${currentAccountId}-${ingredient}`;
    checkbox.checked = localStorage.getItem(storageKey) === 'true';
    checkbox.addEventListener('change', () => localStorage.setItem(storageKey, String(checkbox.checked)));
    label.append(checkbox, el('span', ingredient));
    groceryList.append(label);
  });
  if (!groceries.length) groceryList.append(el('p', 'Ingredients from upcoming meals appear here.', 'empty-state'));
  grocerySection.append(groceryList);
  body.append(create, planned, grocerySection);
}

function renderGoals(body) {
  const create = section('Start a goal', 'Milestones and linked tasks make progress easier to see.');
  const available = items.filter((item) => item.type === 'task' || item.type === 'habit');
  const linkChoices = [['', 'No linked item'], ...available.map((item) => [item.id, `${item.type}: ${item.title}`])];
  createForm(create, [
    { name: 'title', label: 'Goal', required: true, wide: true },
    { name: 'horizon', label: 'Horizon', type: 'select', choices: [['SHORT_TERM', 'Short-term'], ['LONG_TERM', 'Long-term']] },
    { name: 'progress', label: 'Starting progress (%)', type: 'number', min: 0, max: 100, value: 0 },
    { name: 'milestones', label: 'Milestones', placeholder: 'Comma-separated', wide: true },
    { name: 'linked', label: 'Link to task or habit', type: 'select', choices: linkChoices, wide: true }
  ], 'Add goal', (controls) => postItem({
    type: 'goal', title: controls.title.value, horizon: controls.horizon.value,
    manualProgress: Number(controls.progress.value || 0) / 100,
    milestones: controls.milestones.value.split(',').map((item) => item.trim()).filter(Boolean),
    linkedItemIds: controls.linked.value ? [controls.linked.value] : []
  }));
  const goalsSection = section('Goals you are growing');
  const rows = el('div', undefined, 'feature-list');
  showList(rows, getByType('goal'), 'You can start with one thing that matters to you.', (goal) => {
    const row = el('article', undefined, 'feature-row goal-feature');
    row.append(el('span', goal.horizon === 'LONG_TERM' ? 'Long-term' : 'Short-term', 'task-priority'),
      el('h3', goal.title));
    const progress = document.createElement('progress');
    progress.max = 1;
    progress.value = Number(goal.manualProgress || 0);
    progress.setAttribute('aria-label', `${goal.title} progress`);
    row.append(progress, el('p', `${Math.round(Number(goal.manualProgress || 0) * 100)}% complete`, 'microcopy'));
    if (goal.milestones?.length) row.append(el('p', `Milestones: ${goal.milestones.join(' · ')}`, 'microcopy'));
    if (goal.linkedItemIds?.length) {
      const titles = goal.linkedItemIds.map((id) => items.find((item) => item.id === id)?.title || 'Linked item');
      row.append(el('p', `Linked: ${titles.join(', ')}`, 'microcopy'));
    }
    row.append(removeButton(goal));
    return row;
  });
  goalsSection.append(rows);
  body.append(create, goalsSection);
}

async function renderInsights(body) {
  const loading = section('Your patterns');
  loading.append(el('p', 'Gathering your personal summaries…', 'muted'));
  body.append(loading);
  try {
    const [correlation, balance, pace, eco] = await Promise.all([
      api('/api/analytics/correlation'), api('/api/analytics/balance'),
      api('/api/analytics/pace'), api('/api/analytics/eco')
    ]);
    loading.replaceChildren();
    loading.append(el('div', undefined, 'panel-heading'));
    const heading = loading.querySelector('.panel-heading');
    heading.append(el('h2', 'Your patterns'), el('p', 'Computed from your planner entries.', 'muted'));
    const grid = el('div', undefined, 'insight-grid');
    grid.append(insightCard('Sleep & mood', correlation.insight, `Based on ${correlation.sampleSize || 0} paired days · confidence ${correlation.confidence || 'building'}`));
    insightCard('Life balance', balance.nudge, Object.entries(balance.scores || {}).map(([area, score]) => `${area} ${Number(score).toFixed(0)}/10`).join(' · '), grid);
    insightCard('Sustainable pace', pace.message, `${pace.level} pace · ${Math.round(Number(pace.risk || 0) * 100)}% estimated risk`, grid);
    insightCard('Eco footprint', eco.suggestion, `${eco.plantBasedMeals || 0} plant-based meals · ~${Number(eco.estimatedKgSaved || 0).toFixed(1)} kg CO₂e saved this week`, grid);
    loading.append(grid);
  } catch (error) {
    loading.append(el('p', error.message, 'form-message'));
  }
}

function insightCard(title, insight, detail, parent) {
  const card = el('article', undefined, 'insight-card');
  card.append(el('p', title, 'eyebrow'), el('h3', insight || 'More entries will help reveal a pattern.'), el('p', detail || '', 'microcopy'));
  if (parent) parent.append(card);
  return card;
}

function renderDailyLog(body) {
  const controls = section('Choose a day', 'Your log updates from planner data saved to this account.');
  const dateRow = el('div', undefined, 'daily-date-controls');
  const previous = el('button', '← Previous day', 'button button-small secondary-button');
  previous.type = 'button';
  const date = document.createElement('input');
  date.type = 'date';
  date.id = 'daily-log-date';
  date.value = selectedDate;
  date.setAttribute('aria-label', 'Choose a day for your log');
  date.addEventListener('change', () => { selectedDate = date.value || today; renderDailyLogEntries(body); });
  const next = el('button', 'Next day →', 'button button-small secondary-button');
  next.type = 'button';
  previous.addEventListener('click', () => shiftDate(-1));
  next.addEventListener('click', () => shiftDate(1));
  dateRow.append(previous, date, next);
  controls.append(dateRow);
  body.append(controls);
  const entriesHost = el('div');
  entriesHost.id = 'daily-log-entries';
  body.append(entriesHost);
  renderDailyLogEntries(body);
}

function shiftDate(amount) {
  const date = new Date(`${selectedDate}T12:00:00`);
  date.setDate(date.getDate() + amount);
  selectedDate = localDay(date);
  document.querySelector('#daily-log-date').value = selectedDate;
  renderDailyLogEntries(root.querySelector('.module-content'));
}

async function renderDailyLogEntries(body) {
  const host = document.querySelector('#daily-log-entries');
  if (!host) return;
  host.replaceChildren();
  const chosen = selectedDate;
  const tasks = getByType('task').filter((task) => task.completed
    && (task.completedAt?.slice(0, 10) || task.updatedAt?.slice(0, 10)) === chosen);
  const habits = getByType('habit').filter((habit) => (habit.checkIns || []).includes(chosen));
  const health = getByType('health').filter((entry) => entry.date === chosen);
  const notes = getByType('note').filter((note) => note.createdAt?.slice(0, 10) === chosen);
  const meals = getByType('meal').filter((meal) => meal.date === chosen);
  const events = getByType('event').concat(getByType('recurring-event'))
    .filter((event) => event.startsAt?.slice(0, 10) === chosen);
  const expenses = getByType('expense').filter((entry) => entry.createdAt?.slice(0, 10) === chosen);
  const stats = section(new Date(`${chosen}T12:00:00`).toLocaleDateString(undefined, {
    weekday: 'long', month: 'long', day: 'numeric', year: 'numeric'
  }));
  const spent = expenses.filter((entry) => !entry.income).reduce((sum, entry) => sum + Number(entry.amount || 0), 0);
  const completed = tasks.length;
  const sleepValues = health.map((entry) => Number(entry.sleepHours)).filter((value) => value > 0);
  const moodValues = health.map((entry) => Number(entry.mood)).filter((value) => value > 0);
  const metrics = el('div', undefined, 'summary-metrics');
  metrics.append(metric('Tasks completed', String(completed), 'on this day'),
    metric('Habit check-ins', String(habits.length), 'practices'),
    metric('Sleep', average(sleepValues), 'hours'),
    metric('Mood', average(moodValues), 'out of 5'),
    metric('Spent', spent.toFixed(2), 'expenses'));
  stats.append(metrics);
  host.append(stats);

  const daySections = [
    ['Completed tasks', tasks.map((item) => `${item.title}${item.completedAt ? ` · ${item.completedAt.slice(11, 16)}` : ''}`)],
    ['Habit check-ins', habits.map((item) => item.title)],
    ['Schedule', events.map((item) => `${item.startsAt?.slice(11, 16) || ''} ${item.title}`)],
    ['Wellbeing', health.map((item) => `${item.sleepHours || 0} h sleep · ${item.waterLitres || 0} L water · mood ${item.mood || '—'}/5${item.workout ? ` · ${item.workout}` : ''}`)],
    ['Journal', notes.map((item) => `${item.title}: ${item.markdown}`)],
    ['Meals', meals.map((item) => `${item.title}${item.plantBased ? ' · plant-based' : ''}`)],
    ['Finances', expenses.map((item) => `${item.income ? '+' : '−'}${Number(item.amount || 0).toFixed(2)} · ${item.title}`)]
  ];
  daySections.forEach(([title, values]) => {
    const card = section(title);
    const rows = el('div', undefined, 'daily-log-list');
    showList(rows, values, 'Nothing recorded for this day.', (value) => el('p', value, 'daily-log-entry'));
    card.append(rows);
    host.append(card);
  });
  try {
    const correlation = await api('/api/analytics/correlation');
    const insights = section('Your broader pattern');
    insights.append(el('p', correlation.insight, 'insight-copy'));
    if (correlation.confidence) insights.append(el('p',
      `${correlation.sampleSize} paired days · ${correlation.confidence} confidence`, 'microcopy'));
    host.append(insights);
  } catch (error) {
    noteStatus(error.message);
  }
}

async function refresh() {
  items = await api('/api/items');
  const body = root.querySelector('.module-content');
  if (page === 'tasks') renderTaskRows(root.querySelector('.feature-list'), root.querySelector('#field-task-search')?.value || '');
  if (page === 'schedule' || page === 'habits' || page === 'wellbeing' || page === 'journal'
      || page === 'finance' || page === 'meals' || page === 'goals' || page === 'insights') {
    body.replaceChildren();
    renderModule(body);
  }
  if (page === 'daily-log') renderDailyLogEntries(body);
}

function renderModule(body) {
  if (page === 'schedule') renderSchedule(body);
  else if (page === 'habits') renderHabits(body);
  else if (page === 'wellbeing') renderWellbeing(body);
  else if (page === 'journal') renderJournal(body);
  else if (page === 'finance') renderFinance(body);
  else if (page === 'meals') renderMeals(body);
  else if (page === 'goals') renderGoals(body);
  else if (page === 'insights') renderInsights(body);
}

async function start() {
  try {
    const session = await api('/api/auth/session');
    currentAccountId = session.account.id;
    createSidebar(session.account);
    const body = createLayoutContent(session.account);
    items = await api('/api/items');
    if (page === 'tasks') renderTasks(body);
    else if (page === 'daily-log') renderDailyLog(body);
    else renderModule(body);
  } catch (error) {
    noteStatus(error.message);
  }
}

function createLayoutContent(account) {
  const [title, subtitle, eyebrow] = pageDetails[page];
  const header = el('header', undefined, 'dash-header module-header');
  const copy = el('div');
  copy.append(el('p', eyebrow.toUpperCase(), 'eyebrow'), el('h1', title), el('p', subtitle, 'muted'));
  header.append(copy, el('span', account.displayName.slice(0, 1).toUpperCase(), 'avatar'));
  const body = el('div', undefined, 'module-content');
  const status = el('p', '', 'module-status');
  status.id = 'module-status';
  status.setAttribute('role', 'status');
  status.setAttribute('aria-live', 'polite');
  root.append(header, body, status);
  return body;
}

start();
