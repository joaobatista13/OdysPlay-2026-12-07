if (window.location.protocol === 'file:') {
  const page = window.location.pathname.split('/').pop() || 'index.html';
  window.location.replace(new URL(page + window.location.search, 'http://localhost:8080/').href);
}

const TOKEN_KEY = 'odysplay_token';
const SESSION_KEY = 'odysplay_session';

function getToken() {
  return localStorage.getItem(TOKEN_KEY) || localStorage.getItem('token');
}

function setToken(token) {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem('token', token);
  }
}

function clearAuth() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem('token');
  localStorage.removeItem(SESSION_KEY);
}

function getCachedSession() {
  try {
    const raw = localStorage.getItem(SESSION_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

function setCachedSession(session) {
  if (session) {
    localStorage.setItem(SESSION_KEY, JSON.stringify(session));
  }
}

async function readBody(response) {
  const text = await response.text();
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}

async function apiRequest(path, options = {}) {
  const token = getToken();
  const headers = { ...(options.headers || {}) };
  if (token && !options.skipAuth) {
    headers['Authorization'] = `Bearer ${token}`;
  }
  if (options.body && !(options.body instanceof FormData) && !headers['Content-Type']) {
    headers['Content-Type'] = 'application/json';
  }

  const response = await fetch(path, { ...options, headers });
  const data = await readBody(response);

  if (response.status === 401 && !options.allowUnauthorized) {
    clearAuth();
    window.location.href = 'login.html?expired=1';
    throw new Error(data?.message || 'Sessão expirada. Faça login novamente.');
  }

  if (!response.ok) {
    const err = new Error(data?.message || `Erro HTTP ${response.status}`);
    err.status = response.status;
    err.data = data;
    throw err;
  }

  return data;
}

async function loginAccount({ username, password, profile }) {
  const payload = { username, password };
  if (profile) {
    payload.profile = profile;
  }
  const response = await fetch('/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
  const data = await readBody(response);
  if (!response.ok) {
    const err = new Error(data?.message || 'Credenciais inválidas.');
    err.status = response.status;
    throw err;
  }
  const header = response.headers.get('Authorization') || '';
  const token = data?.token || (header.startsWith('Bearer ') ? header.slice(7) : header);
  if (!token) {
    throw new Error('Autenticação realizada, mas o token JWT não foi retornado.');
  }
  setToken(token);
  return await fetchSession(true);
}

async function registerAccount(payload) {
  const data = await apiRequest('/auth/register', {
    method: 'POST',
    skipAuth: true,
    allowUnauthorized: true,
    body: JSON.stringify(payload)
  });
  if (data?.token) {
    setToken(data.token);
    setCachedSession(data);
  }
  return data;
}

async function fetchSession(forceRefresh = false) {
  const token = getToken();
  if (!token) {
    return null;
  }
  if (!forceRefresh) {
    const cached = getCachedSession();
    if (cached && cached.user) {
      return cached;
    }
  }
  const session = await apiRequest('/auth/me');
  setCachedSession(session);
  return session;
}

async function switchProfile(profile) {
  const session = await apiRequest('/auth/switch-profile', {
    method: 'POST',
    body: JSON.stringify({ profile })
  });
  if (session?.token) {
    setToken(session.token);
  }
  setCachedSession(session);
  return session;
}

async function logoutAccount() {
  try {
    await fetch('/auth/logout', { method: 'POST' });
  } catch {
    // ignore
  }
  clearAuth();
  window.location.href = 'index.html';
}

function requireAuth() {
  if (!getToken()) {
    window.location.href = 'login.html';
    return false;
  }
  return true;
}

function escapeHtml(value) {
  if (value === null || value === undefined) return '';
  return String(value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function normalizeExternalUrl(raw) {
  if (!raw) return '';
  const trimmed = String(raw).trim();
  if (!trimmed || /^\s*javascript:/i.test(trimmed)) return '';
  if (/^https?:\/\//i.test(trimmed)) return trimmed;
  return `https://${trimmed}`;
}

function formatDateTime(iso) {
  if (!iso) return '—';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return String(iso);
  return d.toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' });
}

function formatDate(iso) {
  if (!iso) return '—';
  const parts = String(iso).split('T')[0].split('-');
  if (parts.length === 3) {
    return `${parts[2]}/${parts[1]}/${parts[0]}`;
  }
  return String(iso);
}

function profileLabel(code) {
  switch (code) {
    case 'USER': return 'Gamer';
    case 'DEV': return 'Dev';
    case 'EMPRESA': return 'Empresa';
    case 'ADMIN': return 'Admin';
    default: return code || 'Gamer';
  }
}

function categoryBadge(categoria) {
  const cat = (categoria || 'POSTAGEM').toUpperCase();
  if (cat === 'LANCAMENTOS') return '<span class="badge badge-green">Lançamentos</span>';
  if (cat === 'ATUALIZACOES') return '<span class="badge badge-cyan">Atualizações</span>';
  if (cat === 'NOVIDADES') return '<span class="badge badge-gold">Novidades</span>';
  return '<span class="badge badge-cyan">Postagem</span>';
}

function showMessageBox(elOrId, text, type = 'info') {
  const el = typeof elOrId === 'string' ? document.getElementById(elOrId) : elOrId;
  if (!el) return;
  if (!text) {
    el.innerHTML = '';
    el.className = 'hidden';
    return;
  }
  el.textContent = text;
  el.className = `msg ${type}`;
}
