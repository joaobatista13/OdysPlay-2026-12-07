async function initAppShell(activePage) {
  if (!requireAuth()) return null;

  let session;
  try {
    session = await fetchSession(true);
  } catch (err) {
    return null;
  }

  const headerHost = document.getElementById('appHeader');
  if (headerHost) {
    const navItems = [
      { id: 'home', href: 'home.html', label: 'Home' },
      { id: 'noticias', href: 'noticias.html', label: 'Notícias' },
      { id: 'comunidades', href: 'comunidades.html', label: 'Comunidades' },
      { id: 'gamejams', href: 'gamejams.html', label: 'Game Jams' },
      { id: 'ofertas', href: 'ofertas.html', label: 'Vagas', profiles: ['DEV', 'EMPRESA'] },
      { id: 'recomendados', href: 'recomendados.html', label: 'Recomendados' },
      { id: 'favoritos', href: 'favoritos.html', label: 'Favoritos' }
    ];
    const visibleNavItems = navItems.filter(item =>
      !item.profiles || item.profiles.includes(session.activeProfile)
    );

    const available = session.availableProfiles || ['USER'];
    const optionsHtml = available.map(p =>
      `<option value="${escapeHtml(p)}" ${p === session.activeProfile ? 'selected' : ''}>${escapeHtml(profileLabel(p))}</option>`
    ).join('');

    headerHost.className = 'topbar';
    headerHost.innerHTML = `
      <div class="topbar-inner">
        <a class="brand" href="home.html">
          <span class="brand-logo" aria-hidden="true"></span>
          <span>ODYSPLAY</span>
        </a>
        <nav class="nav-links" aria-label="Navegação principal">
          ${visibleNavItems.map(item => `
            <a class="nav-link ${activePage === item.id ? 'active' : ''}" href="${item.href}">${item.label}</a>
          `).join('')}
        </nav>
        <div class="nav-actions">
          <div class="profile-switch-wrap" title="Perfil ativo na sessão">
            <span class="muted" style="font-size:0.78rem;">Perfil:</span>
            <select id="globalProfileSelect" aria-label="Selecionar perfil ativo">
              ${optionsHtml}
            </select>
          </div>
          <a href="notificacoes.html" class="bell-btn" title="Central de Notificações" aria-label="Notificações">
            🔔 <span id="bellUnreadBadge" class="bell-badge hidden">0</span>
          </a>
          <a href="perfil.html" class="btn secondary sm ${activePage === 'perfil' ? 'active-tab' : ''}">
            @${escapeHtml(session.user?.username || 'perfil')}
          </a>
          <button type="button" id="globalLogoutBtn" class="secondary sm">Sair</button>
        </div>
      </div>
    `;

    document.getElementById('globalLogoutBtn').addEventListener('click', logoutAccount);
    document.getElementById('globalProfileSelect').addEventListener('change', async (e) => {
      const targetProfile = e.target.value;
      try {
        await switchProfile(targetProfile);
        window.location.reload();
      } catch (err) {
        alert(err.message || 'Não foi possível alternar o perfil.');
        e.target.value = session.activeProfile;
      }
    });
  }

  refreshUnreadBell();
  return session;
}

async function refreshUnreadBell() {
  const badge = document.getElementById('bellUnreadBadge');
  if (!badge) return;
  try {
    const data = await apiRequest('/notificacao');
    const count = Number(data?.naoLidasCount || 0);
    if (count > 0) {
      badge.textContent = count > 99 ? '99+' : String(count);
      badge.classList.remove('hidden');
    } else {
      badge.classList.add('hidden');
    }
  } catch {
    // ignore bell refresh failure
  }
}

function renderPostCard(post, currentUserId, options = {}) {
  const canManage = options.canManage || (currentUserId && Number(post.idUsuario) === Number(currentUserId));
  const comBadge = post.nomeComunidade
    ? `<a href="comunidade.html?id=${post.idComunidade}" class="badge badge-gold">${escapeHtml(post.nomeComunidade)}</a>`
    : '';
  const likeClass = post.curtidaPeloUsuario ? 'success' : 'secondary';
  const likeLabel = post.curtidaPeloUsuario ? 'Curtido' : 'Curtir';

  return `
    <article class="card post-card" data-post-id="${post.id}">
      <div class="card-meta">
        <div class="row">
          ${categoryBadge(post.categoria)}
          ${comBadge}
        </div>
        <span>${formatDateTime(post.dataPublicacao)}</span>
      </div>
      <h3 style="margin: 4px 0;">
        <a href="post.html?id=${post.id}" style="color: var(--text);">${escapeHtml(post.titulo)}</a>
      </h3>
      <p style="margin: 0; white-space: pre-line;">${escapeHtml(post.conteudo)}</p>
      <div class="between" style="margin-top: 8px; padding-top: 10px; border-top: 1px solid var(--border-metallic);">
        <span class="muted" style="font-size: 0.88rem;">
          Por <a href="perfil.html?id=${post.idUsuario}">${escapeHtml(post.autor || 'Usuário')}</a>
          ${post.autorUsername ? `(@${escapeHtml(post.autorUsername)})` : ''}
        </span>
        <div class="row">
          <button type="button" class="${likeClass} sm js-like-btn" data-id="${post.id}">
            ♥ ${likeLabel} (<span>${Number(post.likesCount || 0)}</span>)
          </button>
          <a href="post.html?id=${post.id}" class="btn secondary sm">
            💬 Comentários (${Number(post.commentsCount || 0)})
          </a>
          ${canManage && options.onDelete ? `<button type="button" class="danger sm js-delete-post-btn" data-id="${post.id}">Excluir</button>` : ''}
        </div>
      </div>
    </article>
  `;
}

function bindPostCardActions(container, { onLiked, onDeleted } = {}) {
  container.querySelectorAll('.js-like-btn').forEach(btn => {
    btn.addEventListener('click', async () => {
      const id = btn.dataset.id;
      try {
        const updated = await apiRequest(`/noticia/${id}/curtir`, { method: 'POST' });
        if (onLiked) {
          onLiked(updated);
        }
      } catch (err) {
        alert(err.message || 'Erro ao curtir publicação.');
      }
    });
  });

  if (onDeleted) {
    container.querySelectorAll('.js-delete-post-btn').forEach(btn => {
      btn.addEventListener('click', async () => {
        if (!confirm('Deseja realmente excluir esta publicação?')) return;
        const id = btn.dataset.id;
        try {
          await apiRequest(`/noticia/${id}`, { method: 'DELETE' });
          onDeleted(id);
        } catch (err) {
          alert(err.message || 'Erro ao excluir publicação.');
        }
      });
    });
  }
}
