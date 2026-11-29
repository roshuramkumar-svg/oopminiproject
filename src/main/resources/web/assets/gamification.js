const accountName = document.querySelector('[data-account-name]');
const activePage = window.location.pathname;
const sidebarNav = document.querySelector('.side-nav');
if (sidebarNav) {
  const links = [
    ['Today', '/app.html', 'T'], ['Tasks', '/tasks.html', 'D'],
    ['Schedule', '/schedule.html', 'C'], ['Habits', '/habits.html', 'R'],
    ['Wellbeing', '/wellbeing.html', 'W'], ['Journal', '/journal.html', 'N'],
    ['Finances', '/finance.html', '$'], ['Meals', '/meals.html', 'M'],
    ['Goals', '/goals.html', 'G'], ['Insights', '/insights.html', 'I'],
    ['Boosters', '/boosters.html', 'B'], ['Badges', '/badges.html', 'A']
  ];
  sidebarNav.replaceChildren();
  links.forEach(([label, href, mark]) => {
    const link = document.createElement('a');
    link.href = href;
    link.setAttribute('aria-label', label);
    if (href === activePage) {
      link.classList.add('active');
      link.setAttribute('aria-current', 'page');
    }
    const icon = document.createElement('span');
    icon.textContent = mark;
    const text = document.createElement('span');
    text.textContent = label;
    link.append(icon, text);
    sidebarNav.append(link);
  });
  const bottom = document.querySelector('.sidebar-bottom');
  const history = document.createElement('a');
  history.href = '/daily-log.html';
  history.append(document.createElement('span'), document.createElement('span'));
  history.firstElementChild.textContent = '◷';
  history.lastElementChild.textContent = 'Daily log';
  bottom.insertBefore(history, accountName);
}
const api = async (path, options = {}) => {
  const response = await fetch(path, { headers: { 'Content-Type': 'application/json' }, ...options });
  if (response.status === 401) {
    window.location.assign('/login.html');
    throw new Error('Your session ended. Please sign in again.');
  }
  const result = response.status === 204 ? null : await response.json();
  if (!response.ok) throw new Error(result?.error || `Request failed (${response.status})`);
  return result;
};
const node = (tag, text, className = '') => {
  const element = document.createElement(tag);
  element.textContent = text;
  if (className) element.className = className;
  return element;
};
const savedDark = localStorage.getItem('lumen-dark') === 'true';
if (savedDark) document.body.classList.add('dark');
document.querySelector('[data-theme-toggle]')?.addEventListener('click', () => {
  document.body.classList.toggle('dark');
  localStorage.setItem('lumen-dark', String(document.body.classList.contains('dark')));
});

async function loadAccount() {
  const session = await api('/api/auth/session');
  if (accountName) accountName.textContent = session.account.displayName;
}

async function loadBoosters() {
  const grid = document.querySelector('#booster-grid');
  const status = document.querySelector('#booster-status');
  try {
    await loadAccount();
    const boosters = await api('/api/boosters');
    grid.replaceChildren();
    boosters.forEach((booster) => {
      const card = node('article', '', 'booster-card card');
      card.append(node('span', `${booster.minutes} min`, 'booster-time'));
      card.append(node('h2', booster.title));
      card.append(node('p', booster.prompt, 'muted'));
      card.append(node('p', `${booster.usesToday} ${booster.usesToday === 1 ? 'pause' : 'pauses'} chosen today`, 'booster-count'));
      const button = node('button', 'I took this pause', 'button button-small');
      button.type = 'button';
      button.addEventListener('click', async () => {
        button.disabled = true;
        try {
          const result = await api(`/api/boosters/${encodeURIComponent(booster.id)}/use`, { method: 'POST' });
          booster.usesToday += 1;
          card.querySelector('.booster-count').textContent = `${booster.usesToday} ${booster.usesToday === 1 ? 'pause' : 'pauses'} chosen today`;
          status.textContent = result.message;
        } catch (error) {
          status.textContent = error.message;
        } finally {
          button.disabled = false;
        }
      });
      card.append(button);
      grid.append(card);
    });
  } catch (error) {
    status.textContent = error.message;
  }
}

async function loadBadges() {
  const grid = document.querySelector('#badge-grid');
  try {
    await loadAccount();
    const badges = await api('/api/badges');
    const earned = badges.filter((badge) => badge.earned).length;
    document.querySelector('#badge-total').textContent = `${earned} / ${badges.length}`;
    document.querySelector('#badge-summary-text').textContent =
      earned === badges.length ? 'Every milestone is yours. Keep choosing what feels right.' : 'There is no deadline for any of these milestones.';
    grid.replaceChildren();
    badges.forEach((badge) => {
      const card = node('article', '', `badge-card card${badge.earned ? ' earned' : ''}`);
      card.append(node('span', badge.earned ? 'L' : '·', 'badge-mark'));
      card.append(node('h2', badge.title));
      card.append(node('p', badge.description, 'muted'));
      const progress = document.createElement('progress');
      progress.max = badge.target;
      progress.value = badge.progress;
      progress.setAttribute('aria-label', `${badge.title} progress`);
      card.append(progress);
      card.append(node('span', badge.earned ? `Earned ${new Date(badge.earnedAt).toLocaleDateString()}` : `${badge.progress} of ${badge.target}`, 'badge-progress'));
      grid.append(card);
    });
  } catch (error) {
    grid.replaceChildren(node('p', error.message, 'form-message'));
  }
}

if (document.querySelector('#booster-grid')) loadBoosters();
if (document.querySelector('#badge-grid')) loadBadges();
