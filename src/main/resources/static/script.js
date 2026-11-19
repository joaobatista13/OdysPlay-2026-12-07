if (window.location.protocol === 'file:') {
  const page = window.location.pathname.split('/').pop() || '';
  window.location.replace(new URL(page, 'http://localhost:8080/').href);
}

const API_BASE = ''; // Frontend servido pelo próprio Spring Boot em http://localhost:8080
const TOKEN_KEY = 'token';
function showMessage(text, type='') {
  const el = document.getElementById('message');
  if (!el) return;
  el.textContent = text;
  el.className = type ? `msg ${type}` : 'msg';
}
async function readResponse(response) {
  const text = await response.text();
  if (!text) return null;
  try { return JSON.parse(text); } catch { return text; }
}
async function login(event) {
  event.preventDefault();
  const username = document.getElementById('username').value.trim();
  const password = document.getElementById('password').value;
  try {
    const response = await fetch(`${API_BASE}/login`, {
      method: 'POST', headers: {'Content-Type':'application/json'},
      body: JSON.stringify({username, password})
    });
    const data = await readResponse(response);
    if (!response.ok) throw new Error(data?.message || 'Usuário ou senha inválidos.');
    const header = response.headers.get('Authorization') || '';
    const token = data?.token || (header.startsWith('Bearer ') ? header.slice(7) : header);
    if (!token) throw new Error('Login realizado, mas a API não retornou o token JWT.');
    localStorage.setItem(TOKEN_KEY, token);
    window.location.href = 'dashboard.html';
  } catch (error) { showMessage(error.message || 'Não foi possível entrar.', 'error'); }
}
async function signup(event) {
  event.preventDefault();
  const payload = {
    nome: document.getElementById('nome').value.trim(),
    username: document.getElementById('newUsername').value.trim(),
    email: document.getElementById('email').value.trim(),
    password: document.getElementById('newPassword').value,
    biografia: document.getElementById('biografia').value.trim()
  };
  try {
    const response = await fetch(`${API_BASE}/user`, {
      method:'POST', headers:{'Content-Type':'application/json'}, body:JSON.stringify(payload)
    });
    const data = await readResponse(response);
    if (!response.ok) throw new Error(data?.message || 'Não foi possível cadastrar. Confira os dados.');
    showMessage('Cadastro realizado! Redirecionando para o login...', 'success');
    setTimeout(() => window.location.href='index.html', 900);
  } catch (error) { showMessage(error.message, 'error'); }
}
function logout() {
  localStorage.removeItem(TOKEN_KEY);
  window.location.href = 'index.html';
}
async function apiFetch(path, options={}) {
  const token = localStorage.getItem(TOKEN_KEY);
  if (!token) { logout(); throw new Error('Sessão ausente. Faça login novamente.'); }
  const headers = {...(options.headers || {}), 'Authorization': `Bearer ${token}`};
  if (options.body && !headers['Content-Type']) headers['Content-Type']='application/json';
  const response = await fetch(`${API_BASE}${path}`, {...options, headers});
  if (response.status === 401 || response.status === 403) {
    logout();
    throw new Error('Sua sessão expirou ou não possui permissão. Entre novamente.');
  }
  const data = await readResponse(response);
  if (!response.ok) throw new Error(data?.message || `Erro HTTP ${response.status}`);
  return data;
}
function renderItems(targetId, items, kind) {
  const el = document.getElementById(targetId);
  if (!Array.isArray(items) || items.length === 0) {
    el.textContent = 'Nenhum registro encontrado para sua conta.';
    return;
  }
  el.replaceChildren();
  for (const item of items) {
    const div = document.createElement('div'); div.className='item';
    const title = document.createElement('strong');
    title.textContent = kind === 'noticia' ? (item.titulo || 'Notícia sem título') : (item.nome || 'Comunidade sem nome');
    const desc = document.createElement('p');
    desc.className='muted';
    desc.textContent = kind === 'noticia' ? `${item.categoria || ''} · ${item.autor || ''}` : (item.descricao || item.topicoPrincipal || '');
    div.append(title, desc); el.append(div);
  }
}
async function loadResources() {
  if (!localStorage.getItem(TOKEN_KEY)) { logout(); return; }
  try {
    const [noticias, comunidades] = await Promise.all([
      apiFetch('/noticia'), apiFetch('/comunidade')
    ]);
    renderItems('noticias', noticias, 'noticia');
    renderItems('comunidades', comunidades, 'comunidade');
  } catch (error) {
    showMessage(error.message || 'Erro ao carregar recursos.', 'error');
    const n=document.getElementById('noticias'), c=document.getElementById('comunidades');
    if(n) n.textContent='Não foi possível carregar.';
    if(c) c.textContent='Não foi possível carregar.';
  }
}