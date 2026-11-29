const authMessage = (message) => {
  const output = document.querySelector('#auth-error');
  if (output) output.textContent = message;
};

if (new URLSearchParams(window.location.search).get('passwordReset') === '1') {
  const notice = document.createElement('p');
  notice.className = 'password-reset-success';
  notice.setAttribute('role', 'status');
  notice.textContent = 'Your password has been changed. Sign in with your new password.';
  document.querySelector('#login-form')?.before(notice);
}

const submitAuth = async (form, endpoint, payload) => {
  const button = form.querySelector('button[type="submit"]');
  button.disabled = true;
  authMessage('');
  try {
    const response = await fetch(endpoint, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || 'Could not sign in. Please try again.');
    window.location.assign('/app.html');
  } catch (error) {
    authMessage(error.message);
    button.disabled = false;
  }
};

document.querySelector('#login-form')?.addEventListener('submit', (event) => {
  event.preventDefault();
  submitAuth(event.currentTarget, '/api/auth/login', {
    email: document.querySelector('#login-email').value,
    password: document.querySelector('#login-password').value
  });
});

document.querySelector('#signup-form')?.addEventListener('submit', (event) => {
  event.preventDefault();
  const password = document.querySelector('#signup-password').value;
  if (password !== document.querySelector('#signup-confirm').value) {
    authMessage('Those passwords do not match.');
    return;
  }
  submitAuth(event.currentTarget, '/api/auth/register', {
    displayName: document.querySelector('#signup-name').value,
    email: document.querySelector('#signup-email').value,
    password
  });
});

document.querySelector('#reset-request-form')?.addEventListener('submit', async (event) => {
  event.preventDefault();
  const form = event.currentTarget;
  const button = form.querySelector('button[type="submit"]');
  const message = document.querySelector('#reset-request-message');
  button.disabled = true;
  message.textContent = '';
  try {
    const response = await fetch('/api/auth/request-password-reset', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: document.querySelector('#reset-email').value })
    });
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || 'Could not request a verification code.');
    message.textContent = result.message;
    document.querySelector('#reset-password-form').hidden = false;
    document.querySelector('#reset-code').focus();
  } catch (error) {
    message.textContent = error.message;
    button.disabled = false;
  }
});

document.querySelector('#reset-password-form')?.addEventListener('submit', async (event) => {
  event.preventDefault();
  const form = event.currentTarget;
  const button = form.querySelector('button[type="submit"]');
  const message = document.querySelector('#reset-complete-message');
  if (document.querySelector('#reset-new-password').value !== document.querySelector('#reset-confirm-password').value) {
    message.textContent = 'Those passwords do not match.';
    return;
  }
  button.disabled = true;
  message.textContent = '';
  try {
    const response = await fetch('/api/auth/reset-password', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        email: document.querySelector('#reset-email').value,
        code: document.querySelector('#reset-code').value,
        newPassword: document.querySelector('#reset-new-password').value
      })
    });
    if (!response.ok) {
      const result = await response.json();
      throw new Error(result.error || 'Could not change your password.');
    }
    window.location.assign('/login.html?passwordReset=1');
  } catch (error) {
    message.textContent = error.message;
    button.disabled = false;
  }
});

if (document.querySelector('#logout-heading')) {
  fetch('/api/auth/logout', { method: 'POST' })
    .then((response) => {
      if (!response.ok) throw new Error('Could not end the session. Please try again.');
      document.querySelector('#logout-heading').textContent = 'You’re signed out.';
      document.querySelector('#logout-message').textContent = 'Your planner is safe. You can sign in whenever you are ready.';
      document.querySelector('#logout-link').hidden = false;
    })
    .catch((error) => {
      document.querySelector('#logout-heading').textContent = 'Could not sign out.';
      document.querySelector('#logout-message').textContent = error.message;
      document.querySelector('#logout-link').hidden = false;
    });
}
