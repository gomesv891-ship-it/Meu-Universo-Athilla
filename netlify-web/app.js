/* Athilla — Meu Pequeno Universo (Netlify Static PWA Application) */
(() => {
  const DB = window.AthillaDB;

  const state = {
    screen: 'home',
    settingsSection: null,
    diaryCategory: 'ALL',
    quickRegisterOpen: true,
    unlocked: true,
    profile: DB.defaultProfile(),
    settings: DB.defaultSettings(),
    routines: [],
    diaries: [],
    growth: [],
    health: [],
    milestones: [],
    agenda: [],
    vaccines: [],
    savings: [],
    medicationReminders: [],
    storage: { usedBytes: 0, photoCount: 0, videoCount: 0, availableBytes: 0, mediaList: [] },
    lastGeneratedBackup: null,
    previewAudio: null
  };

  const SOUND_OPTIONS = [
    { id: 'sininho', label: 'Sininho delicado', src: '/sounds/sound_sininho.wav' },
    { id: 'estrelinha', label: 'Estrelinha', src: '/sounds/sound_estrelinha.wav' },
    { id: 'caixinha', label: 'Caixinha musical', src: '/sounds/sound_caixinha.wav' },
    { id: 'classico', label: 'Toque clássico', src: '/sounds/sound_classico.wav' },
    { id: 'silent', label: 'Sem som', src: null }
  ];

  // --- Utilities ---
  function esc(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function formatDateBR(ms) {
    if (!ms) return '—';
    return new Date(ms).toLocaleDateString('pt-BR');
  }

  function formatDateLongBR(ms) {
    if (!ms) return '—';
    return new Date(ms).toLocaleDateString('pt-BR', { day: '2-digit', month: 'short', year: 'numeric' });
  }

  function formatDateTimeBR(ms) {
    if (!ms) return '—';
    const d = new Date(ms);
    return `${d.toLocaleDateString('pt-BR')} às ${d.toLocaleTimeString('pt-BR', { hour: '2-digit', minute: '2-digit' })}`;
  }

  function formatBytes(b) {
    if (!b || b < 1024) return `${b || 0} B`;
    if (b < 1024 * 1024) return `${(b / 1024).toFixed(1)} KB`;
    if (b < 1024 * 1024 * 1024) return `${(b / (1024 * 1024)).toFixed(2)} MB`;
    return `${(b / (1024 * 1024 * 1024)).toFixed(2)} GB`;
  }

  function formatMoney(cents) {
    return (Number(cents || 0) / 100).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
  }

  function calcBabyAge(birthMs) {
    const now = new Date();
    const birth = new Date(birthMs);
    if (birth > now) return '2 meses e 13 dias';
    let months = (now.getFullYear() - birth.getFullYear()) * 12 + (now.getMonth() - birth.getMonth());
    let days = now.getDate() - birth.getDate();
    if (days < 0) {
      months -= 1;
      const prevMonth = new Date(now.getFullYear(), now.getMonth(), 0);
      days += prevMonth.getDate();
    }
    if (months <= 0) return `${Math.max(0, days)} ${days === 1 ? 'dia' : 'dias'}`;
    return `${months} ${months === 1 ? 'mês' : 'meses'} e ${days} ${days === 1 ? 'dia' : 'dias'}`;
  }

  function isToday(ms) {
    const a = new Date(ms);
    const b = new Date();
    return a.getFullYear() === b.getFullYear() && a.getMonth() === b.getMonth() && a.getDate() === b.getDate();
  }

  function showToast(msg) {
    const el = document.getElementById('toast');
    el.textContent = msg;
    el.classList.remove('hidden');
    clearTimeout(showToast._t);
    showToast._t = setTimeout(() => el.classList.add('hidden'), 3200);
  }

  function playSound(soundId) {
    if (state.previewAudio) {
      state.previewAudio.pause();
      state.previewAudio = null;
    }
    const opt = SOUND_OPTIONS.find((s) => s.id === soundId) || SOUND_OPTIONS[0];
    if (!opt.src) return;
    const audio = new Audio(opt.src);
    state.previewAudio = audio;
    audio.play().catch(() => {});
  }

  async function sendBrowserTestNotification(category) {
    const baby = state.profile.name || 'Athilla';
    const messages = {
      vacinas: `Está chegando a hora da próxima vacina do ${baby}!`,
      agenda: `Você tem um compromisso com ${baby} amanhã às 14h.`,
      medicamentos: `Horário de medicamento cadastrado para ${baby}.`,
      datas: `Amanhã é um dia especial: mais um mês de ${baby}!`
    };
    playSound(state.settings.globalSound);
    if ('Notification' in window) {
      let perm = Notification.permission;
      if (perm === 'default') perm = await Notification.requestPermission();
      if (perm === 'granted') {
        new Notification(`Athilla • Meu pequeno universo`, {
          body: messages[category] || messages.vacinas,
          icon: '/assets/img_athilla_icon_1798504016496.jpg'
        });
        showToast('Notificação de teste enviada!');
        return;
      }
    }
    showToast(`Alerta: ${messages[category] || messages.vacinas}`);
  }

  // --- State Loader ---
  async function loadAll() {
    await DB.ensureInitialized();
    state.profile = await DB.getKV('profile', DB.defaultProfile());
    state.settings = await DB.getKV('settings', DB.defaultSettings());
    state.routines = (await DB.getAll('routines')).sort((a, b) => b.timestampMillis - a.timestampMillis);
    state.diaries = (await DB.getAll('diaries')).sort((a, b) => b.dateMillis - a.dateMillis);
    state.growth = (await DB.getAll('growth')).sort((a, b) => b.dateMillis - a.dateMillis);
    state.health = (await DB.getAll('health')).sort((a, b) => b.dateMillis - a.dateMillis);
    state.milestones = (await DB.getAll('milestones')).sort((a, b) => b.dateMillis - a.dateMillis);
    state.agenda = (await DB.getAll('agenda')).sort((a, b) => Number(a.completed) - Number(b.completed) || a.dateTimeMillis - b.dateTimeMillis);
    state.vaccines = (await DB.getAll('vaccines')).sort((a, b) => a.scheduledDateMillis - b.scheduledDateMillis);
    state.savings = (await DB.getAll('savings')).sort((a, b) => b.dateMillis - a.dateMillis);
    state.medicationReminders = await DB.getAll('medicationReminders');
    state.storage = await DB.inspectStorage();
  }

  function hydrateMediaImages() {
    document.querySelectorAll('[data-media-id]').forEach(async (el) => {
      const id = el.getAttribute('data-media-id');
      if (!id) return;
      const url = await DB.getMediaObjectUrl(id);
      if (url) el.src = url;
    });
  }

  // --- Modal Helper ---
  function openModal(html, onBind) {
    const backdrop = document.getElementById('modal-backdrop');
    const card = document.getElementById('modal-card');
    card.innerHTML = html;
    backdrop.classList.remove('hidden');
    backdrop.onclick = (e) => { if (e.target === backdrop) closeModal(); };
    if (onBind) onBind(card);
  }

  function closeModal() {
    document.getElementById('modal-backdrop').classList.add('hidden');
  }

  // --- Navigation ---
  function navigate(screen, settingsSection = null) {
    state.screen = screen;
    state.settingsSection = settingsSection;
    updateBottomDock();
    render();
    window.scrollTo({ top: 0, behavior: 'instant' });
  }

  function updateBottomDock() {
    document.querySelectorAll('.dock-tab').forEach((btn) => {
      const tab = btn.getAttribute('data-tab');
      const active = tab === state.screen || (tab === 'profile' && state.screen === 'settings');
      btn.classList.toggle('active', active);
    });
  }

  // --- Main Render Router ---
  function render() {
    const root = document.getElementById('screen-root');
    if (state.settings.appLockEnabled && state.settings.pinHash && !state.unlocked) {
      renderLockOverlay();
      return;
    }
    document.getElementById('lock-overlay').classList.add('hidden');

    switch (state.screen) {
      case 'home': renderHome(root); break;
      case 'diary': renderDiary(root); break;
      case 'growth': renderGrowth(root); break;
      case 'health': renderHealth(root); break;
      case 'routine': renderRoutine(root); break;
      case 'discoveries': renderDiscoveries(root); break;
      case 'agenda': renderAgenda(root); break;
      case 'vaccines': renderVaccines(root); break;
      case 'savings': renderSavings(root); break;
      case 'profile': renderProfile(root); break;
      case 'settings': renderSettings(root); break;
      default: renderHome(root);
    }
    hydrateMediaImages();
  }

  // --- 1. HOME SCREEN (Exact Reference Match) ---
  function renderHome(root) {
    const todayRoutines = state.routines.filter((r) => isToday(r.timestampMillis));
    const feedCount = todayRoutines.filter((r) => r.type === 'FEEDING').length;
    const sleepMin = todayRoutines.filter((r) => r.type === 'SLEEP').reduce((a, r) => a + (Number(r.durationMinutes) || 0), 0);
    const diaperCount = todayRoutines.filter((r) => r.type === 'DIAPER').length;
    const sleepFmt = `${Math.floor(sleepMin / 60)}h ${String(sleepMin % 60).padStart(2, '0')}min`;
    const pendingAlerts = state.vaccines.filter((v) => !v.applied).length + state.agenda.filter((a) => !a.completed).length;

    root.innerHTML = `
      <header class="home-hero">
        <img src="/assets/img_athilla_header_clean.png" alt="Athilla — Meu pequeno universo" class="home-hero-img" />
        <button id="home-bell-btn" class="bell-btn" type="button" aria-label="Notificações">
          <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2.1">
            <path d="M18 8a6 6 0 1 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/>
            <path d="M13.73 21a2 2 0 0 1-3.46 0"/>
          </svg>
          ${state.settings.notificationsEnabled && pendingAlerts > 0 ? '<span class="bell-dot"></span>' : ''}
        </button>
      </header>

      <div class="content-pad">
        <section id="age-card" class="pearl-card age-pill">
          <div class="age-side">
            <img src="/assets/ic_ref_calendar_heart.png" alt="" class="age-icon" />
            <div>
              <div class="age-label">Idade</div>
              <div class="age-value">${esc(calcBabyAge(state.profile.birthDateMillis))}</div>
            </div>
          </div>
          <div class="age-divider"></div>
          <div class="age-side">
            <img src="/assets/ic_ref_cake.png" alt="" class="age-icon" />
            <div>
              <div class="age-label">Nascido em</div>
              <div class="age-value">${esc(formatDateLongBR(state.profile.birthDateMillis))}</div>
            </div>
          </div>
        </section>

        <section class="main-grid">
          <button class="pearl-card menu-tile" data-nav="diary" type="button">
            <img src="/assets/ic_ref_diary_camera.png" alt="" />
            <span>Meu Diário</span>
          </button>
          <button class="pearl-card menu-tile" data-nav="growth" type="button">
            <img src="/assets/ic_ref_growth_chart.png" alt="" />
            <span>Crescimento</span>
          </button>
          <button class="pearl-card menu-tile" data-nav="health" type="button">
            <img src="/assets/ic_ref_health_heart.png" alt="" />
            <span>Saúde</span>
          </button>
          <button class="pearl-card menu-tile" data-nav="routine" type="button">
            <img src="/assets/ic_ref_bottle.png" alt="" />
            <span>Rotina</span>
          </button>
          <button class="pearl-card menu-tile" data-nav="discoveries" type="button">
            <img src="/assets/ic_ref_footprints.png" alt="" />
            <span>Descobertas</span>
          </button>
          <button class="pearl-card menu-tile" data-nav="agenda" type="button">
            <img src="/assets/ic_ref_agenda_cal.png" alt="" />
            <span>Agenda</span>
          </button>
        </section>

        <section id="routine-summary-card" class="pearl-card routine-today-card">
          <div class="routine-today-head">
            <img src="/assets/ic_ref_sun.png" alt="" />
            <h3>Rotina de Hoje</h3>
          </div>
          <div class="routine-metrics">
            <div class="routine-metric">
              <img src="/assets/ic_ref_bottle.png" alt="" />
              <strong>Mamadas</strong>
              <small>${feedCount} ${feedCount === 1 ? 'registro' : 'registros'}</small>
            </div>
            <div class="routine-metric">
              <img src="/assets/ic_ref_sleep_moon.png" alt="" />
              <strong>Sono</strong>
              <small>${sleepFmt}</small>
            </div>
            <div class="routine-metric">
              <img src="/assets/ic_ref_diaper.png" alt="" />
              <strong>Fraldas</strong>
              <small>${diaperCount} ${diaperCount === 1 ? 'troca' : 'trocas'}</small>
            </div>
          </div>
        </section>

        ${state.quickRegisterOpen ? `
          <section class="cool-tray quick-panel">
            <div class="quick-panel-head">
              <h3>Registrar agora</h3>
              <button id="close-quick-btn" class="quick-close-btn" type="button" aria-label="Fechar">✕</button>
            </div>
            <div class="quick-grid">
              <button class="quick-item" data-quick="FEEDING" type="button">
                <img src="/assets/ic_ref_bottle.png" alt="" /><span>Mamada</span>
              </button>
              <button class="quick-item" data-quick="SLEEP" type="button">
                <img src="/assets/ic_ref_sleep_moon.png" alt="" /><span>Sono</span>
              </button>
              <button class="quick-item" data-quick="DIAPER" type="button">
                <img src="/assets/ic_ref_diaper.png" alt="" /><span>Fralda</span>
              </button>
              <button class="quick-item" data-quick="BATH" type="button">
                <img src="/assets/ic_ref_bathtub.png" alt="" /><span>Banho</span>
              </button>
              <button class="quick-item" data-quick="MEDICATION" type="button">
                <img src="/assets/ic_ref_medicine.png" alt="" /><span>Medicamento</span>
              </button>
            </div>
          </section>
        ` : ''}
      </div>
    `;

    root.querySelector('#age-card').onclick = () => navigate('profile');
    root.querySelector('#routine-summary-card').onclick = () => navigate('routine');
    root.querySelector('#home-bell-btn').onclick = openNotificationsSummaryModal;
    root.querySelectorAll('[data-nav]').forEach((b) => {
      b.onclick = () => navigate(b.getAttribute('data-nav'));
    });
    const closeQ = root.querySelector('#close-quick-btn');
    if (closeQ) closeQ.onclick = () => { state.quickRegisterOpen = false; render(); };
    root.querySelectorAll('[data-quick]').forEach((b) => {
      b.onclick = () => openQuickRoutineModal(b.getAttribute('data-quick'));
    });
  }

  function openNotificationsSummaryModal() {
    const pendingVac = state.vaccines.filter((v) => !v.applied).slice(0, 4);
    const pendingAg = state.agenda.filter((a) => !a.completed).slice(0, 4);
    openModal(`
      <h2 style="margin:0;color:var(--ink-dark)">Lembretes do ${esc(state.profile.name)}</h2>
      <div>
        <strong>Próximas vacinas (${state.vaccines.filter((v) => !v.applied).length})</strong>
        ${pendingVac.length ? pendingVac.map((v) => `<div class="item-row" style="margin-top:6px"><span>${esc(v.name)} (${esc(v.dose)})</span><small>${formatDateBR(v.scheduledDateMillis)}</small></div>`).join('') : '<p style="font-size:13px;color:var(--ink-muted)">Todas em dia!</p>'}
      </div>
      <div>
        <strong>Agenda (${pendingAg.length})</strong>
        ${pendingAg.length ? pendingAg.map((a) => `<div class="item-row" style="margin-top:6px"><span>${esc(a.title)}</span><small>${formatDateTimeBR(a.dateTimeMillis)}</small></div>`).join('') : '<p style="font-size:13px;color:var(--ink-muted)">Nenhum compromisso pendente.</p>'}
      </div>
      <div class="btn-row">
        <button class="btn-secondary" id="m-open-notif-settings" type="button">Configurar alertas</button>
        <button class="btn-primary" id="m-close" type="button">Fechar</button>
      </div>
    `, (card) => {
      card.querySelector('#m-close').onclick = closeModal;
      card.querySelector('#m-open-notif-settings').onclick = () => { closeModal(); navigate('settings', 'notifications'); };
    });
  }

  function openQuickRoutineModal(type) {
    const labels = { FEEDING: 'Mamada', SLEEP: 'Sono', DIAPER: 'Fralda', BATH: 'Banho', MEDICATION: 'Medicamento' };
    openModal(`
      <h2 style="margin:0">Registrar ${labels[type] || 'Rotina'}</h2>
      ${type === 'FEEDING' ? `<div class="field"><label>Volume (ml)</label><input id="r-vol" type="number" value="120" /></div>` : ''}
      ${type === 'SLEEP' || type === 'FEEDING' ? `<div class="field"><label>Duração (minutos)</label><input id="r-dur" type="number" value="${type === 'SLEEP' ? 60 : 20}" /></div>` : ''}
      <div class="field"><label>Detalhes / Observações</label><input id="r-notes" type="text" placeholder="Ex: Dormiu tranquilo..." /></div>
      <div class="btn-row">
        <button class="btn-secondary" id="m-cancel" type="button">Cancelar</button>
        <button class="btn-primary" id="m-save" type="button">Salvar</button>
      </div>
    `, (card) => {
      card.querySelector('#m-cancel').onclick = closeModal;
      card.querySelector('#m-save').onclick = async () => {
        await DB.put('routines', {
          type,
          timestampMillis: Date.now(),
          volumeMl: Number(card.querySelector('#r-vol')?.value || 0),
          durationMinutes: Number(card.querySelector('#r-dur')?.value || 0),
          notes: card.querySelector('#r-notes').value.trim()
        });
        await loadAll();
        closeModal();
        showToast(`${labels[type]} registrada!`);
        render();
      };
    });
  }

  // --- 2. MEU DIÁRIO ---
  function renderDiary(root) {
    const cats = [
      { id: 'FOTOS', label: 'Fotos', icon: '/assets/ic_diary_cat_photos.png' },
      { id: 'MOMENTOS', label: 'Momentos', icon: '/assets/ic_diary_cat_moments.png' },
      { id: 'PRIMEIRAS_VEZES', label: 'Primeiras vezes', icon: '/assets/ic_diary_cat_firsts.png' },
      { id: 'DATAS_ESPECIAIS', label: 'Datas especiais', icon: '/assets/ic_diary_cat_dates.png' },
      { id: 'VIDEOS', label: 'Vídeos', icon: '/assets/ic_diary_cat_videos.png' },
      { id: 'ANOTACOES', label: 'Anotações', icon: '/assets/ic_diary_cat_notes.png' }
    ];
    const filtered = state.diaryCategory === 'ALL'
      ? state.diaries
      : state.diaries.filter((d) => d.category === state.diaryCategory);
    const totalPhotos = state.storage.photoCount;
    const lastDate = state.diaries[0]?.dateMillis ? formatDateLongBR(state.diaries[0].dateMillis) : 'Hoje';

    root.innerHTML = `
      <header class="diary-hero">
        <img src="/assets/img_diary_header_clean.png" alt="Meu Diário" class="diary-hero-img" />
        <button class="back-circle diary-back-abs" id="diary-back" type="button" aria-label="Voltar">←</button>
      </header>
      <div class="content-pad">
        <section class="pearl-card diary-story-card">
          <div class="story-avatar-wrap" id="diary-change-avatar" title="Trocar foto do bebê">
            <span class="story-crown">👑</span>
            <img class="story-avatar" ${state.profile.photoMediaId ? `data-media-id="${esc(state.profile.photoMediaId)}"` : ''} src="/assets/img_athilla_header_clean.png" alt="Foto do bebê" />
            <input id="diary-avatar-file" type="file" accept="image/*" class="hidden" />
          </div>
          <div class="story-stats">
            <h3>💛 Nossa História</h3>
            <div class="story-stats-row">
              <div><strong>${state.diaries.length}</strong><span>Lembranças</span></div>
              <div><strong>${totalPhotos}</strong><span>Fotos</span></div>
              <div><strong style="font-size:11.5px">${esc(lastDate)}</strong><span>Última</span></div>
            </div>
          </div>
        </section>

        <section class="diary-cats-row">
          ${cats.map((c) => `
            <button class="diary-cat-btn ${state.diaryCategory === c.id ? 'active' : ''}" data-dcat="${c.id}" type="button">
              <img src="${c.icon}" alt="" />
              <span>${c.label}</span>
            </button>
          `).join('')}
        </section>

        <button id="new-diary-btn" class="btn-primary" type="button">+ Nova Lembrança</button>

        ${filtered.length === 0 ? `
          <div class="pearl-card card-body" style="text-align:center">
            <strong>Nenhuma lembrança nesta categoria ainda</strong>
            <span style="font-size:13px;color:var(--ink-muted)">Toque em "+ Nova Lembrança" para guardar fotos, vídeos ou momentos especiais do ${esc(state.profile.name)}.</span>
          </div>
        ` : filtered.map((d) => `
          <article class="pearl-card card-body">
            <div style="display:flex;justify-content:space-between;align-items:flex-start;gap:8px">
              <div>
                <strong style="font-size:16px">${esc(d.title)}</strong>
                <div style="font-size:12px;color:var(--ink-muted);font-weight:700">${formatDateLongBR(d.dateMillis)} • ${esc(d.category)}</div>
              </div>
              <button class="btn-danger-sm" data-del-diary="${d.id}" type="button">Excluir</button>
            </div>
            ${d.photoMediaId ? `<img data-media-id="${esc(d.photoMediaId)}" alt="${esc(d.title)}" style="width:100%;max-height:240px;object-fit:cover;border-radius:16px;border:2px solid var(--gold-bright)" />` : ''}
            ${d.videoMediaId ? `<video data-media-id="${esc(d.videoMediaId)}" controls style="width:100%;max-height:240px;border-radius:16px;background:#000"></video>` : ''}
            ${d.content ? `<p style="margin:0;font-size:14px;line-height:1.45">${esc(d.content)}</p>` : ''}
          </article>
        `).join('')}
      </div>
    `;

    root.querySelector('#diary-back').onclick = () => navigate('home');
    root.querySelectorAll('[data-dcat]').forEach((b) => {
      b.onclick = () => {
        const id = b.getAttribute('data-dcat');
        state.diaryCategory = state.diaryCategory === id ? 'ALL' : id;
        render();
      };
    });
    const avatarWrap = root.querySelector('#diary-change-avatar');
    const avatarInput = root.querySelector('#diary-avatar-file');
    avatarWrap.onclick = () => avatarInput.click();
    avatarInput.onchange = async () => {
      const f = avatarInput.files?.[0];
      if (!f) return;
      const mediaId = await DB.saveMediaFile(f);
      state.profile = { ...state.profile, photoMediaId: mediaId };
      await DB.setKV('profile', state.profile);
      await loadAll();
      showToast('Foto do bebê atualizada!');
      render();
    };
    root.querySelector('#new-diary-btn').onclick = openNewDiaryModal;
    root.querySelectorAll('[data-del-diary]').forEach((b) => {
      b.onclick = async () => {
        await DB.remove('diaries', Number(b.getAttribute('data-del-diary')));
        await loadAll();
        showToast('Lembrança removida.');
        render();
      };
    });
  }

  function openNewDiaryModal() {
    openModal(`
      <h2 style="margin:0">Nova Lembrança</h2>
      <div class="field"><label>Título</label><input id="d-title" placeholder="Ex: Meu primeiro sorriso" /></div>
      <div class="field"><label>Categoria</label>
        <select id="d-cat">
          <option value="MOMENTOS">Momentos</option>
          <option value="FOTOS">Fotos</option>
          <option value="PRIMEIRAS_VEZES">Primeiras vezes</option>
          <option value="DATAS_ESPECIAIS">Datas especiais</option>
          <option value="VIDEOS">Vídeos</option>
          <option value="ANOTACOES">Anotações</option>
        </select>
      </div>
      <div class="field"><label>História / Descrição</label><textarea id="d-content" rows="3" placeholder="Escreva os detalhes desse momento..."></textarea></div>
      <div class="field"><label>Foto (armazenada localmente)</label><input id="d-photo" type="file" accept="image/*" /></div>
      <div class="field"><label>Vídeo (opcional, armazenado localmente)</label><input id="d-video" type="file" accept="video/*" /></div>
      <div class="btn-row">
        <button class="btn-secondary" id="m-cancel" type="button">Cancelar</button>
        <button class="btn-primary" id="m-save" type="button">Salvar Lembrança</button>
      </div>
    `, (card) => {
      card.querySelector('#m-cancel').onclick = closeModal;
      card.querySelector('#m-save').onclick = async () => {
        const title = card.querySelector('#d-title').value.trim();
        if (!title) { showToast('Informe um título.'); return; }
        const photoFile = card.querySelector('#d-photo').files?.[0];
        const videoFile = card.querySelector('#d-video').files?.[0];
        const photoMediaId = photoFile ? await DB.saveMediaFile(photoFile) : null;
        const videoMediaId = videoFile ? await DB.saveMediaFile(videoFile) : null;
        await DB.put('diaries', {
          title,
          category: card.querySelector('#d-cat').value,
          content: card.querySelector('#d-content').value.trim(),
          dateMillis: Date.now(),
          photoMediaId,
          videoMediaId
        });
        await loadAll();
        closeModal();
        showToast('Lembrança salva no dispositivo!');
        render();
      };
    });
  }

  // --- 3. SIMPLE SUB-SCREENS (Growth, Health, Routine, Discoveries, Agenda, Vaccines, Savings) ---
  function topBarHtml(title, subtitle, showBack = true) {
    return `
      <header class="sub-topbar">
        ${showBack ? `<button class="back-circle" id="sub-back" type="button" aria-label="Voltar">←</button>` : ''}
        <div class="sub-topbar-title">
          <h1>${esc(title)}</h1>
          <p>${esc(subtitle)}</p>
        </div>
      </header>
    `;
  }

  function renderGrowth(root) {
    const latest = state.growth[0];
    root.innerHTML = `
      ${topBarHtml('Crescimento', 'Peso, altura e perímetro cefálico')}
      <div class="content-pad">
        <div class="pearl-card card-body">
          <div class="metric-3">
            <div class="metric-box"><strong>${latest ? latest.weightKg + ' kg' : '—'}</strong><span>Peso</span></div>
            <div class="metric-box"><strong>${latest ? latest.heightCm + ' cm' : '—'}</strong><span>Altura</span></div>
            <div class="metric-box"><strong>${latest ? latest.headCm + ' cm' : '—'}</strong><span>Cabeça</span></div>
          </div>
          <button id="add-growth" class="btn-primary" type="button">+ Registrar medida</button>
        </div>
        ${state.growth.map((g) => `
          <div class="pearl-card card-body">
            <div class="item-row">
              <div><strong>${formatDateBR(g.dateMillis)}</strong><div style="font-size:12.5px;color:var(--ink-muted)">${g.weightKg} kg • ${g.heightCm} cm • PC ${g.headCm} cm</div></div>
              <button class="btn-danger-sm" data-del-g="${g.id}" type="button">Excluir</button>
            </div>
          </div>
        `).join('')}
      </div>
    `;
    root.querySelector('#sub-back').onclick = () => navigate('home');
    root.querySelector('#add-growth').onclick = () => openModal(`
      <h2 style="margin:0">Nova Medida</h2>
      <div class="field"><label>Peso (kg)</label><input id="g-w" type="number" step="0.01" placeholder="5.6" /></div>
      <div class="field"><label>Altura (cm)</label><input id="g-h" type="number" step="0.1" placeholder="58.5" /></div>
      <div class="field"><label>Perímetro cefálico (cm)</label><input id="g-c" type="number" step="0.1" placeholder="39.0" /></div>
      <div class="btn-row"><button class="btn-secondary" id="mc">Cancelar</button><button class="btn-primary" id="ms">Salvar</button></div>
    `, (c) => {
      c.querySelector('#mc').onclick = closeModal;
      c.querySelector('#ms').onclick = async () => {
        await DB.put('growth', {
          dateMillis: Date.now(),
          weightKg: Number(c.querySelector('#g-w').value || 0),
          heightCm: Number(c.querySelector('#g-h').value || 0),
          headCm: Number(c.querySelector('#g-c').value || 0)
        });
        await loadAll(); closeModal(); render();
      };
    });
    root.querySelectorAll('[data-del-g]').forEach((b) => {
      b.onclick = async () => { await DB.remove('growth', Number(b.getAttribute('data-del-g'))); await loadAll(); render(); };
    });
  }

  function renderHealth(root) {
    root.innerHTML = `
      ${topBarHtml('Saúde', 'Consultas, medicamentos e histórico médico')}
      <div class="content-pad">
        <div class="pearl-card card-body">
          <strong>Pediatra: ${esc(state.profile.pediatricianName || 'Não cadastrado')}</strong>
          <span style="font-size:12.5px;color:var(--ink-muted)">Tipo sanguíneo: ${esc(state.profile.bloodType || '—')} • Tel: ${esc(state.profile.pediatricianPhone || '—')}</span>
          <button id="add-health" class="btn-primary" type="button">+ Novo registro de saúde</button>
        </div>
        ${state.health.map((h) => `
          <div class="pearl-card card-body">
            <div class="item-row">
              <div><strong>${esc(h.title)}</strong><div style="font-size:12px;color:var(--ink-muted)">${esc(h.category)} • ${formatDateBR(h.dateMillis)} • ${esc(h.details)}</div></div>
              <button class="btn-danger-sm" data-del-h="${h.id}" type="button">Excluir</button>
            </div>
          </div>
        `).join('')}
      </div>
    `;
    root.querySelector('#sub-back').onclick = () => navigate('home');
    root.querySelector('#add-health').onclick = () => openModal(`
      <h2 style="margin:0">Registro de Saúde</h2>
      <div class="field"><label>Tipo</label><select id="h-cat"><option>Consulta</option><option>Medicamento</option><option>Sintoma</option></select></div>
      <div class="field"><label>Título</label><input id="h-t" placeholder="Ex: Consulta de rotina" /></div>
      <div class="field"><label>Detalhes</label><textarea id="h-d" rows="2"></textarea></div>
      <div class="btn-row"><button class="btn-secondary" id="mc">Cancelar</button><button class="btn-primary" id="ms">Salvar</button></div>
    `, (c) => {
      c.querySelector('#mc').onclick = closeModal;
      c.querySelector('#ms').onclick = async () => {
        const title = c.querySelector('#h-t').value.trim();
        if (!title) return;
        await DB.put('health', { category: c.querySelector('#h-cat').value, title, details: c.querySelector('#h-d').value.trim(), dateMillis: Date.now() });
        await loadAll(); closeModal(); render();
      };
    });
    root.querySelectorAll('[data-del-h]').forEach((b) => {
      b.onclick = async () => { await DB.remove('health', Number(b.getAttribute('data-del-h'))); await loadAll(); render(); };
    });
  }

  function renderRoutine(root) {
    const names = { FEEDING: 'Mamada', SLEEP: 'Sono', DIAPER: 'Fralda', BATH: 'Banho', MEDICATION: 'Medicamento' };
    root.innerHTML = `
      ${topBarHtml('Rotina Diária', 'Histórico completo de mamadas, sono e cuidados')}
      <div class="content-pad">
        <div class="cool-tray quick-panel">
          <div class="quick-grid">
            <button class="quick-item" data-rq="FEEDING" type="button"><img src="/assets/ic_ref_bottle.png" alt="" /><span>Mamada</span></button>
            <button class="quick-item" data-rq="SLEEP" type="button"><img src="/assets/ic_ref_sleep_moon.png" alt="" /><span>Sono</span></button>
            <button class="quick-item" data-rq="DIAPER" type="button"><img src="/assets/ic_ref_diaper.png" alt="" /><span>Fralda</span></button>
            <button class="quick-item" data-rq="BATH" type="button"><img src="/assets/ic_ref_bathtub.png" alt="" /><span>Banho</span></button>
            <button class="quick-item" data-rq="MEDICATION" type="button"><img src="/assets/ic_ref_medicine.png" alt="" /><span>Medicam.</span></button>
          </div>
        </div>
        ${state.routines.length === 0 ? `<div class="pearl-card card-body">Nenhum registro ainda.</div>` : state.routines.map((r) => `
          <div class="pearl-card card-body">
            <div class="item-row">
              <div>
                <strong>${names[r.type] || r.type}</strong>
                <div style="font-size:12px;color:var(--ink-muted)">${formatDateTimeBR(r.timestampMillis)} ${r.volumeMl ? `• ${r.volumeMl}ml` : ''} ${r.durationMinutes ? `• ${r.durationMinutes}min` : ''}</div>
                ${r.notes ? `<div style="font-size:12.5px">${esc(r.notes)}</div>` : ''}
              </div>
              <button class="btn-danger-sm" data-del-r="${r.id}" type="button">Excluir</button>
            </div>
          </div>
        `).join('')}
      </div>
    `;
    root.querySelector('#sub-back').onclick = () => navigate('home');
    root.querySelectorAll('[data-rq]').forEach((b) => { b.onclick = () => openQuickRoutineModal(b.getAttribute('data-rq')); });
    root.querySelectorAll('[data-del-r]').forEach((b) => {
      b.onclick = async () => { await DB.remove('routines', Number(b.getAttribute('data-del-r'))); await loadAll(); render(); };
    });
  }

  function renderDiscoveries(root) {
    root.innerHTML = `
      ${topBarHtml('Descobertas', 'Marcos e primeiras conquistas')}
      <div class="content-pad">
        <button id="add-ms" class="btn-primary" type="button">+ Nova Descoberta</button>
        ${state.milestones.map((m) => `
          <div class="pearl-card card-body">
            <div style="display:flex;gap:10px;align-items:center">
              ${m.photoMediaId ? `<img class="list-thumb" data-media-id="${esc(m.photoMediaId)}" alt="" />` : ''}
              <div style="flex:1">
                <strong>${esc(m.title)}</strong>
                <div style="font-size:12px;color:var(--ink-muted)">${formatDateBR(m.dateMillis)} • ${esc(m.description)}</div>
              </div>
              <button class="btn-danger-sm" data-del-m="${m.id}" type="button">Excluir</button>
            </div>
          </div>
        `).join('')}
      </div>
    `;
    root.querySelector('#sub-back').onclick = () => navigate('home');
    root.querySelector('#add-ms').onclick = () => openModal(`
      <h2 style="margin:0">Nova Descoberta</h2>
      <div class="field"><label>Conquista</label><input id="m-t" placeholder="Ex: Rolou sozinho pela primeira vez" /></div>
      <div class="field"><label>Detalhes</label><textarea id="m-d" rows="2"></textarea></div>
      <div class="field"><label>Foto (opcional)</label><input id="m-p" type="file" accept="image/*" /></div>
      <div class="btn-row"><button class="btn-secondary" id="mc">Cancelar</button><button class="btn-primary" id="ms">Salvar</button></div>
    `, (c) => {
      c.querySelector('#mc').onclick = closeModal;
      c.querySelector('#ms').onclick = async () => {
        const title = c.querySelector('#m-t').value.trim();
        if (!title) return;
        const pf = c.querySelector('#m-p').files?.[0];
        const photoMediaId = pf ? await DB.saveMediaFile(pf) : null;
        await DB.put('milestones', { title, description: c.querySelector('#m-d').value.trim(), dateMillis: Date.now(), photoMediaId });
        await loadAll(); closeModal(); render();
      };
    });
    root.querySelectorAll('[data-del-m]').forEach((b) => {
      b.onclick = async () => { await DB.remove('milestones', Number(b.getAttribute('data-del-m'))); await loadAll(); render(); };
    });
  }

  function renderAgenda(root) {
    root.innerHTML = `
      ${topBarHtml('Agenda', 'Consultas, exames e compromissos')}
      <div class="content-pad">
        <button id="add-ag" class="btn-primary" type="button">+ Novo Compromisso</button>
        ${state.agenda.map((a) => `
          <div class="pearl-card card-body">
            <div class="item-row">
              <div style="flex:1">
                <strong style="${a.completed ? 'text-decoration:line-through;opacity:.6' : ''}">${esc(a.title)}</strong>
                <div style="font-size:12px;color:var(--ink-muted)">${formatDateTimeBR(a.dateTimeMillis)} ${a.location ? `• ${esc(a.location)}` : ''}</div>
              </div>
              <button class="chip ${a.completed ? 'active' : ''}" data-tog-ag="${a.id}" type="button">${a.completed ? 'Feito ✓' : 'Concluir'}</button>
              <button class="btn-danger-sm" data-del-ag="${a.id}" type="button">✕</button>
            </div>
          </div>
        `).join('')}
      </div>
    `;
    root.querySelector('#sub-back').onclick = () => navigate('home');
    root.querySelector('#add-ag').onclick = () => openModal(`
      <h2 style="margin:0">Novo Compromisso</h2>
      <div class="field"><label>Título</label><input id="a-t" placeholder="Ex: Pediatra" /></div>
      <div class="field"><label>Data e hora</label><input id="a-dt" type="datetime-local" /></div>
      <div class="field"><label>Local</label><input id="a-l" placeholder="Clínica..." /></div>
      <div class="btn-row"><button class="btn-secondary" id="mc">Cancelar</button><button class="btn-primary" id="ms">Salvar</button></div>
    `, (c) => {
      c.querySelector('#mc').onclick = closeModal;
      c.querySelector('#ms').onclick = async () => {
        const title = c.querySelector('#a-t').value.trim();
        if (!title) return;
        const dt = c.querySelector('#a-dt').value ? new Date(c.querySelector('#a-dt').value).getTime() : Date.now() + 86400000;
        await DB.put('agenda', { title, dateTimeMillis: dt, location: c.querySelector('#a-l').value.trim(), completed: false });
        await loadAll(); closeModal(); render();
      };
    });
    root.querySelectorAll('[data-tog-ag]').forEach((b) => {
      b.onclick = async () => {
        const item = state.agenda.find((x) => x.id === Number(b.getAttribute('data-tog-ag')));
        if (item) { await DB.put('agenda', { ...item, completed: !item.completed }); await loadAll(); render(); }
      };
    });
    root.querySelectorAll('[data-del-ag]').forEach((b) => {
      b.onclick = async () => { await DB.remove('agenda', Number(b.getAttribute('data-del-ag'))); await loadAll(); render(); };
    });
  }

  function renderVaccines(root) {
    const done = state.vaccines.filter((v) => v.applied).length;
    const pct = state.vaccines.length ? Math.round((done / state.vaccines.length) * 100) : 0;
    root.innerHTML = `
      ${topBarHtml('Caderneta de Vacinas', `${done} de ${state.vaccines.length} doses aplicadas (${pct}%)`, false)}
      <div class="content-pad">
        <div class="pearl-card card-body">
          <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
          <button id="add-vac" class="btn-primary" type="button">+ Adicionar vacina</button>
        </div>
        ${state.vaccines.map((v) => `
          <div class="pearl-card card-body">
            <div class="item-row">
              <div style="flex:1">
                <strong>${esc(v.name)}</strong>
                <div style="font-size:12px;color:var(--ink-muted)">${esc(v.dose)} • ${esc(v.recommendedAge)} • ${formatDateBR(v.scheduledDateMillis)}</div>
              </div>
              <button class="chip ${v.applied ? 'active' : ''}" data-tog-vac="${v.id}" type="button">${v.applied ? 'Aplicada ✓' : 'Pendente'}</button>
            </div>
          </div>
        `).join('')}
      </div>
    `;
    root.querySelector('#add-vac').onclick = () => openModal(`
      <h2 style="margin:0">Nova Vacina</h2>
      <div class="field"><label>Nome</label><input id="v-n" placeholder="Ex: Meningocócica B" /></div>
      <div class="field"><label>Dose</label><input id="v-d" value="1ª dose" /></div>
      <div class="field"><label>Data prevista</label><input id="v-dt" type="date" /></div>
      <div class="btn-row"><button class="btn-secondary" id="mc">Cancelar</button><button class="btn-primary" id="ms">Salvar</button></div>
    `, (c) => {
      c.querySelector('#mc').onclick = closeModal;
      c.querySelector('#ms').onclick = async () => {
        const name = c.querySelector('#v-n').value.trim();
        if (!name) return;
        const dt = c.querySelector('#v-dt').value ? new Date(c.querySelector('#v-dt').value + 'T09:00').getTime() : Date.now();
        await DB.put('vaccines', { name, dose: c.querySelector('#v-d').value.trim(), recommendedAge: 'Personalizada', scheduledDateMillis: dt, applied: false });
        await loadAll(); closeModal(); render();
      };
    });
    root.querySelectorAll('[data-tog-vac]').forEach((b) => {
      b.onclick = async () => {
        const item = state.vaccines.find((x) => x.id === Number(b.getAttribute('data-tog-vac')));
        if (item) { await DB.put('vaccines', { ...item, applied: !item.applied }); await loadAll(); render(); }
      };
    });
  }

  function renderSavings(root) {
    const total = state.savings.reduce((a, s) => a + Number(s.amountCents || 0), 0);
    const goal = state.profile.savingsGoalCents || 1000000;
    const pct = Math.min(100, Math.round((Math.max(0, total) / goal) * 100));
    root.innerHTML = `
      ${topBarHtml('Poupança do Bebê', 'Reserva para o futuro do ' + state.profile.name, false)}
      <div class="content-pad">
        <div class="pearl-card card-body">
          <div style="font-size:26px;font-weight:900;color:var(--ink-dark)">${formatMoney(total)}</div>
          <div style="font-size:12.5px;color:var(--ink-muted)">Meta: ${formatMoney(goal)} (${pct}%)</div>
          <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
          <button id="add-sav" class="btn-primary" type="button">+ Novo depósito</button>
        </div>
        ${state.savings.map((s) => `
          <div class="pearl-card card-body">
            <div class="item-row">
              <div><strong>${esc(s.title)}</strong><div style="font-size:12px;color:var(--ink-muted)">${formatDateBR(s.dateMillis)} • ${esc(s.contributor || '')}</div></div>
              <strong style="color:var(--success)">${formatMoney(s.amountCents)}</strong>
            </div>
          </div>
        `).join('')}
      </div>
    `;
    root.querySelector('#add-sav').onclick = () => openModal(`
      <h2 style="margin:0">Novo Depósito</h2>
      <div class="field"><label>Descrição</label><input id="s-t" placeholder="Ex: Mesada dos avós" /></div>
      <div class="field"><label>Valor (R$)</label><input id="s-v" type="number" step="0.01" placeholder="100.00" /></div>
      <div class="field"><label>Quem contribuiu</label><input id="s-c" value="Papai e Mamãe" /></div>
      <div class="btn-row"><button class="btn-secondary" id="mc">Cancelar</button><button class="btn-primary" id="ms">Salvar</button></div>
    `, (c) => {
      c.querySelector('#mc').onclick = closeModal;
      c.querySelector('#ms').onclick = async () => {
        const cents = Math.round(Number(c.querySelector('#s-v').value || 0) * 100);
        if (cents <= 0) return;
        await DB.put('savings', { title: c.querySelector('#s-t').value.trim() || 'Depósito', amountCents: cents, contributor: c.querySelector('#s-c').value.trim(), dateMillis: Date.now() });
        await loadAll(); closeModal(); render();
      };
    });
  }

  // --- 4. PROFILE SCREEN WITH PROMINENT CONFIGURAÇÕES ENTRY ---
  function renderProfile(root) {
    root.innerHTML = `
      ${topBarHtml('Perfil do Bebê', `Dados do ${state.profile.name} e configurações`, false)}
      <div class="content-pad">
        <div class="pearl-card card-body" style="align-items:center;text-align:center">
          <img class="story-avatar" style="width:94px;height:94px" ${state.profile.photoMediaId ? `data-media-id="${esc(state.profile.photoMediaId)}"` : ''} src="/assets/img_athilla_header_clean.png" alt="Foto do bebê" />
          <strong style="font-size:21px">${esc(state.profile.name)}</strong>
          <span style="font-size:13px;color:var(--ink-muted)">${esc(calcBabyAge(state.profile.birthDateMillis))} • Nascido em ${esc(formatDateLongBR(state.profile.birthDateMillis))}</span>
          <input id="prof-photo-input" type="file" accept="image/*" class="hidden" />
          <button id="prof-photo-btn" class="btn-secondary" type="button" style="max-width:220px">Trocar foto do bebê</button>
        </div>

        <button id="open-settings-btn" class="pearl-card card-body" type="button" style="text-align:left;cursor:pointer">
          <div style="display:flex;align-items:center;gap:12px">
            <div style="width:46px;height:46px;border-radius:50%;background:linear-gradient(180deg,#1F4CA3,#0E255C);border:1.5px solid var(--gold-bright);display:flex;align-items:center;justify-content:center;color:var(--gold-light);font-size:22px;flex-shrink:0">⚙</div>
            <div style="flex:1">
              <strong style="font-size:16px;display:block">Configurações</strong>
              <span style="font-size:12.5px;color:var(--ink-muted)">Notificações, sons, armazenamento local, backup por e-mail, privacidade e responsáveis</span>
            </div>
            <strong style="font-size:20px;color:var(--night-royal)">›</strong>
          </div>
        </button>

        <div class="pearl-card card-body">
          <strong>Dados rápidos</strong>
          <div class="field"><label>Nome do bebê</label><input id="p-name" value="${esc(state.profile.name)}" /></div>
          <div class="field"><label>Tipo sanguíneo</label><input id="p-blood" value="${esc(state.profile.bloodType)}" placeholder="Ex: O+" /></div>
          <div class="field"><label>Pediatra</label><input id="p-ped" value="${esc(state.profile.pediatricianName)}" /></div>
          <div class="field"><label>Telefone do pediatra</label><input id="p-ped-tel" value="${esc(state.profile.pediatricianPhone)}" /></div>
          <button id="save-prof" class="btn-primary" type="button">Salvar Perfil</button>
        </div>
      </div>
    `;

    root.querySelector('#open-settings-btn').onclick = () => navigate('settings', null);
    const fInput = root.querySelector('#prof-photo-input');
    root.querySelector('#prof-photo-btn').onclick = () => fInput.click();
    fInput.onchange = async () => {
      const f = fInput.files?.[0];
      if (!f) return;
      const mediaId = await DB.saveMediaFile(f);
      state.profile = { ...state.profile, photoMediaId: mediaId };
      await DB.setKV('profile', state.profile);
      await loadAll(); showToast('Foto salva localmente!'); render();
    };
    root.querySelector('#save-prof').onclick = async () => {
      state.profile = {
        ...state.profile,
        name: root.querySelector('#p-name').value.trim() || 'Athilla',
        bloodType: root.querySelector('#p-blood').value.trim(),
        pediatricianName: root.querySelector('#p-ped').value.trim(),
        pediatricianPhone: root.querySelector('#p-ped-tel').value.trim()
      };
      await DB.setKV('profile', state.profile);
      showToast('Perfil atualizado!');
      render();
    };
  }

  // --- 5. COMPLETE SETTINGS (All 6 Sections + Backup por E-mail) ---
  function renderSettings(root) {
    const sec = state.settingsSection;
    const titles = {
      notifications: ['Notificações', 'Lembretes, sons exclusivos e horários'],
      backup: ['Backup e restauração', 'Armazenamento local, e-mail, ZIP criptografado e histórico'],
      privacy: ['Privacidade e segurança', 'Bloqueio por PIN local e dados offline'],
      appearance: ['Aparência', 'Preferências visuais do Athilla'],
      caregivers: ['Responsáveis', 'Dados da família e contato principal']
    };
    const [hTitle, hSub] = sec ? titles[sec] : ['Configurações', 'Armazenamento local, backup, alertas e privacidade'];

    root.innerHTML = `${topBarHtml(hTitle, hSub)}<div id="settings-body" class="content-pad"></div>`;
    root.querySelector('#sub-back').onclick = () => {
      if (sec) navigate('settings', null);
      else navigate('profile');
    };
    const body = root.querySelector('#settings-body');

    if (!sec) {
      const menu = [
        { id: 'notifications', icon: '🔔', title: 'Notificações', sub: 'Vacinas, agenda, medicamentos, datas especiais e sons' },
        { id: 'backup', icon: '💾', title: 'Backup e restauração', sub: 'E-mail, ZIP completo, criptografia AES-256 e histórico' },
        { id: 'privacy', icon: '🔒', title: 'Privacidade e segurança', sub: 'Bloqueio por PIN local e armazenamento privado' },
        { id: 'appearance', icon: '✨', title: 'Aparência', sub: 'Painel inicial e preferências visuais' },
        { id: 'caregivers', icon: '👨‍👩‍👦', title: 'Responsáveis', sub: 'Nome, parentesco, telefone e e-mail' }
      ];
      body.innerHTML = `
        <div class="pearl-card card-body">
          <strong>100% Local e Privado (Offline PWA)</strong>
          <span style="font-size:12.5px;color:var(--ink-muted)">${formatBytes(state.storage.usedBytes)} usados • ${state.storage.photoCount} fotos • ${state.storage.videoCount} vídeos salvos no navegador</span>
        </div>
        ${menu.map((m) => `
          <button class="pearl-card card-body" data-ssec="${m.id}" type="button" style="text-align:left;cursor:pointer">
            <div style="display:flex;align-items:center;gap:12px">
              <span style="font-size:24px">${m.icon}</span>
              <div style="flex:1"><strong style="display:block">${m.title}</strong><span style="font-size:12px;color:var(--ink-muted)">${m.sub}</span></div>
              <strong style="font-size:20px;color:var(--night-royal)">›</strong>
            </div>
          </button>
        `).join('')}
      `;
      body.querySelectorAll('[data-ssec]').forEach((b) => {
        b.onclick = () => navigate('settings', b.getAttribute('data-ssec'));
      });
      return;
    }

    if (sec === 'notifications') {
      const s = state.settings;
      body.innerHTML = `
        <div class="pearl-card card-body">
          <div class="toggle-row"><div><strong>Ativar notificações</strong><div style="font-size:12px;color:var(--ink-muted)">Alertas locais de vacinas, agenda, medicamentos e datas especiais</div></div><input type="checkbox" id="n-master" ${s.notificationsEnabled ? 'checked' : ''} /></div>
          <div class="toggle-row"><span>Vacinas</span><input type="checkbox" id="n-vac" ${s.vaccinesEnabled ? 'checked' : ''} /></div>
          <div class="toggle-row"><span>Agenda e compromissos</span><input type="checkbox" id="n-ag" ${s.agendaEnabled ? 'checked' : ''} /></div>
          <div class="toggle-row"><span>Medicamentos cadastrados</span><input type="checkbox" id="n-med" ${s.medicationsEnabled ? 'checked' : ''} /></div>
          <div class="toggle-row"><span>Datas especiais e mesversários</span><input type="checkbox" id="n-dat" ${s.specialDatesEnabled ? 'checked' : ''} /></div>
        </div>
        <div class="pearl-card card-body">
          <strong>Som das notificações (com prévia)</strong>
          ${SOUND_OPTIONS.map((o) => `
            <div class="item-row">
              <label style="display:flex;align-items:center;gap:8px;flex:1;cursor:pointer">
                <input type="radio" name="n-sound" value="${o.id}" ${s.globalSound === o.id ? 'checked' : ''} />
                <strong>${o.label}</strong>
              </label>
              ${o.src ? `<button class="chip" data-play="${o.id}" type="button">▶ Ouvir</button>` : ''}
            </div>
          `).join('')}
          <div class="btn-row">
            <button class="btn-secondary" data-test="vacinas" type="button">Testar Vacina</button>
            <button class="btn-secondary" data-test="datas" type="button">Testar Data Especial</button>
          </div>
        </div>
      `;
      const saveNotif = async () => {
        state.settings = {
          ...state.settings,
          notificationsEnabled: body.querySelector('#n-master').checked,
          vaccinesEnabled: body.querySelector('#n-vac').checked,
          agendaEnabled: body.querySelector('#n-ag').checked,
          medicationsEnabled: body.querySelector('#n-med').checked,
          specialDatesEnabled: body.querySelector('#n-dat').checked
        };
        await DB.setKV('settings', state.settings);
      };
      body.querySelectorAll('input[type="checkbox"]').forEach((cb) => { cb.onchange = saveNotif; });
      body.querySelectorAll('input[name="n-sound"]').forEach((rd) => {
        rd.onchange = async () => {
          state.settings = { ...state.settings, globalSound: rd.value };
          await DB.setKV('settings', state.settings);
          playSound(rd.value);
        };
      });
      body.querySelectorAll('[data-play]').forEach((b) => { b.onclick = () => playSound(b.getAttribute('data-play')); });
      body.querySelectorAll('[data-test]').forEach((b) => { b.onclick = () => sendBrowserTestNotification(b.getAttribute('data-test')); });
      return;
    }

    if (sec === 'backup') {
      const s = state.settings;
      const gen = state.lastGeneratedBackup;
      body.innerHTML = `
        <div class="pearl-card card-body">
          <strong>Armazenamento local</strong>
          <div class="metric-3">
            <div class="metric-box"><strong>${formatBytes(state.storage.usedBytes)}</strong><span>Ocupado</span></div>
            <div class="metric-box"><strong>${state.storage.photoCount} / ${state.storage.videoCount}</strong><span>Fotos / Vídeos</span></div>
            <div class="metric-box"><strong>${formatBytes(state.storage.availableBytes)}</strong><span>Livre</span></div>
          </div>
        </div>

        <div class="banner banner-warn">
          <strong>Atenção:</strong> os dados ficam salvos localmente neste navegador/dispositivo. Limpar os dados do navegador ou perder o celular apagará os registros se você não tiver um backup salvo.
        </div>

        <div class="pearl-card card-body">
          <strong>E-mail da responsável para backup</strong>
          <div class="field"><label>Endereço de e-mail</label><input id="b-email" type="email" value="${esc(s.backupEmail || '')}" placeholder="exemplo@email.com" /></div>
          <button id="b-save-email" class="btn-primary" type="button">Salvar e-mail</button>
        </div>

        <div class="pearl-card card-body">
          <strong>Backup e restauração entre celulares</strong>
          <span style="font-size:12.5px;color:var(--ink-muted)">Inclui todos os dados do bebê, fotos, vídeos, Meu Diário, Rotina, Crescimento, Saúde, Vacinas, Agenda, Poupança e Configurações com verificação SHA-256 e criptografia AES-256 opcional.</span>
          <button id="b-gen-btn" class="btn-primary" type="button">GERAR BACKUP COMPLETO</button>
          <input id="b-restore-input" type="file" accept=".zip,application/zip" class="hidden" />
          <button id="b-restore-btn" class="btn-secondary" type="button">RESTAURAR BACKUP</button>

          ${gen ? `
            <div class="banner banner-ok">
              <strong>Backup pronto:</strong> ${esc(gen.fileName)} (${formatBytes(gen.sizeBytes)}) • ${gen.manifest.counts.mediaFiles} mídias ${gen.encrypted ? '• Criptografado AES-256' : ''}
            </div>
            ${gen.exceedsEmailLimit ? `<div class="banner banner-warn">Este arquivo ultrapassa 20 MB (limite comum de anexo de e-mail). Salve localmente ou compartilhe por outro meio.</div>` : ''}
            <button id="b-send-email" class="btn-primary" type="button">Enviar por e-mail ${s.backupEmail ? `(${esc(s.backupEmail)})` : ''}</button>
            <button id="b-download-zip" class="btn-secondary" type="button">Salvar arquivo ZIP no aparelho</button>
          ` : ''}
        </div>

        <div class="pearl-card card-body">
          <strong>Histórico de backups</strong>
          <div class="item-row"><span>Último backup</span><strong>${s.lastBackupMillis ? formatDateTimeBR(s.lastBackupMillis) : 'Nenhum'}</strong></div>
          <div class="item-row"><span>Tamanho do arquivo</span><strong>${s.lastBackupSizeBytes ? formatBytes(s.lastBackupSizeBytes) : '—'}</strong></div>
          <div class="item-row"><span>E-mail cadastrado</span><strong>${esc(s.backupEmail || 'Não cadastrado')}</strong></div>
          <div class="item-row"><span>Última restauração</span><strong>${s.lastRestoreMillis ? formatDateTimeBR(s.lastRestoreMillis) : 'Nenhuma'}</strong></div>
          ${(s.backupHistory || []).slice(0, 6).map((h) => `
            <div class="item-row" style="font-size:12px">
              <span>${h.type === 'BACKUP' ? '📦 Backup' : '🔄 Restauração'}${h.encrypted ? ' 🔒' : ''} • ${formatDateTimeBR(h.timestampMillis)}</span>
              <strong>${formatBytes(h.sizeBytes)}</strong>
            </div>
          `).join('')}
        </div>
      `;

      body.querySelector('#b-save-email').onclick = async () => {
        const email = body.querySelector('#b-email').value.trim();
        state.settings = { ...state.settings, backupEmail: email };
        await DB.setKV('settings', state.settings);
        showToast('E-mail salvo com sucesso!');
        render();
      };

      body.querySelector('#b-gen-btn').onclick = () => openModal(`
        <h2 style="margin:0">Gerar Backup Completo</h2>
        <p style="margin:0;font-size:13px;color:var(--ink-muted)">Opcionalmente proteja seu arquivo ZIP com criptografia AES-256 por senha.</p>
        <div class="field"><label>Senha de proteção (deixe vazio para sem senha)</label><input id="gp-pwd" type="password" placeholder="Opcional (mín. 4 caracteres)" /></div>
        <div class="btn-row"><button class="btn-secondary" id="mc">Cancelar</button><button class="btn-primary" id="ms">Gerar ZIP</button></div>
      `, (c) => {
        c.querySelector('#mc').onclick = closeModal;
        c.querySelector('#ms').onclick = async () => {
          const pwd = c.querySelector('#gp-pwd').value;
          if (pwd && pwd.length < 4) { showToast('Use ao menos 4 caracteres na senha.'); return; }
          closeModal();
          showToast('Gerando backup completo...');
          state.lastGeneratedBackup = await DB.generateCompleteBackup(pwd || null);
          await loadAll();
          showToast('Backup completo gerado e verificado!');
          render();
        };
      });

      const downloadGen = () => {
        if (!state.lastGeneratedBackup) return;
        const a = document.createElement('a');
        a.href = URL.createObjectURL(state.lastGeneratedBackup.blob);
        a.download = state.lastGeneratedBackup.fileName;
        a.click();
        setTimeout(() => URL.revokeObjectURL(a.href), 5000);
      };

      const dlBtn = body.querySelector('#b-download-zip');
      if (dlBtn) dlBtn.onclick = downloadGen;

      const emailBtn = body.querySelector('#b-send-email');
      if (emailBtn) emailBtn.onclick = async () => {
        const b = state.lastGeneratedBackup;
        if (!b) return;
        const zipFile = new File([b.blob], b.fileName, { type: 'application/zip' });
        if (navigator.canShare && navigator.canShare({ files: [zipFile] })) {
          try {
            await navigator.share({
              title: 'BACKUP COMPLETO — ATHILLA',
              text: `Backup completo do Athilla (${formatBytes(b.sizeBytes)}). Envie para: ${state.settings.backupEmail || 'seu e-mail'}.`,
              files: [zipFile]
            });
            return;
          } catch {}
        }
        downloadGen();
        const to = encodeURIComponent(state.settings.backupEmail || '');
        const sub = encodeURIComponent('BACKUP COMPLETO — ATHILLA');
        const txt = encodeURIComponent(`Anexe o arquivo ${b.fileName} que acabou de ser baixado neste dispositivo.`);
        window.location.href = `mailto:${to}?subject=${sub}&body=${txt}`;
        showToast('Arquivo baixado! Anexe-o no seu e-mail para concluir o envio.');
      };

      const restoreInput = body.querySelector('#b-restore-input');
      body.querySelector('#b-restore-btn').onclick = () => restoreInput.click();
      restoreInput.onchange = async () => {
        const f = restoreInput.files?.[0];
        if (!f) return;
        try {
          const info = await DB.inspectBackupFile(f);
          const m = info.manifest;
          openModal(`
            <h2 style="margin:0">Confirmar restauração</h2>
            <div class="banner banner-ok">Integridade verificada (SHA-256) ✓</div>
            <p style="margin:0;font-size:13px">
              Bebê: <strong>${esc(m.babyName)}</strong><br/>
              Data: ${formatDateTimeBR(m.createdAtMillis)}<br/>
              Registros: ${m.counts?.totalRecords || 0} • Fotos/Vídeos: ${m.counts?.mediaFiles || 0}
            </p>
            ${m.encrypted ? `<div class="field"><label>Senha do backup</label><input id="rp-pwd" type="password" /></div>` : ''}
            <div class="banner banner-warn">Restaurar substituirá todos os dados e mídias atuais deste aparelho.</div>
            <div class="btn-row"><button class="btn-secondary" id="mc">Cancelar</button><button class="btn-primary" id="ms">Substituir e restaurar</button></div>
          `, (c) => {
            c.querySelector('#mc').onclick = closeModal;
            c.querySelector('#ms').onclick = async () => {
              try {
                const pwd = c.querySelector('#rp-pwd')?.value || null;
                const res = await DB.restoreBackupFile(f, pwd);
                await loadAll();
                closeModal();
                showToast(`Restaurado! ${res.recordsCount} registros e ${res.mediaCount} mídias recuperadas.`);
                render();
              } catch (err) {
                showToast(err.message || 'Erro ao restaurar backup.');
              }
            };
          });
        } catch (err) {
          showToast(err.message || 'Arquivo de backup inválido.');
        }
        restoreInput.value = '';
      };
      return;
    }

    if (sec === 'privacy') {
      const s = state.settings;
      body.innerHTML = `
        <div class="pearl-card card-body">
          <div class="toggle-row">
            <div><strong>Bloqueio por PIN ao abrir</strong><div style="font-size:12px;color:var(--ink-muted)">Protege os dados do bebê neste dispositivo</div></div>
            <input type="checkbox" id="pr-lock" ${s.appLockEnabled ? 'checked' : ''} />
          </div>
          <div class="field"><label>Definir ou alterar PIN (4 dígitos)</label><input id="pr-pin" type="password" maxlength="4" inputmode="numeric" placeholder="••••" /></div>
          <button id="pr-save-pin" class="btn-primary" type="button">Salvar PIN</button>
        </div>
      `;
      body.querySelector('#pr-lock').onchange = async (e) => {
        if (e.target.checked && !state.settings.pinHash) {
          e.target.checked = false;
          showToast('Defina um PIN de 4 dígitos primeiro.');
          return;
        }
        state.settings = { ...state.settings, appLockEnabled: e.target.checked };
        await DB.setKV('settings', state.settings);
        showToast(e.target.checked ? 'Bloqueio ativado!' : 'Bloqueio desativado.');
      };
      body.querySelector('#pr-save-pin').onclick = async () => {
        const pin = body.querySelector('#pr-pin').value.replace(/\D/g, '');
        if (pin.length !== 4) { showToast('Digite exatamente 4 números.'); return; }
        const pinHash = await DB.hashPin(pin);
        state.settings = { ...state.settings, pinHash, appLockEnabled: true };
        await DB.setKV('settings', state.settings);
        showToast('PIN salvo e bloqueio ativado!');
        render();
      };
      return;
    }

    if (sec === 'appearance') {
      body.innerHTML = `
        <div class="pearl-card card-body">
          <div class="toggle-row">
            <div><strong>Mostrar "Registrar agora" ao abrir</strong><div style="font-size:12px;color:var(--ink-muted)">Mantém os atalhos de rotina visíveis na tela inicial</div></div>
            <input type="checkbox" id="ap-qr" ${state.settings.showQuickRegisterOnStart ? 'checked' : ''} />
          </div>
        </div>
      `;
      body.querySelector('#ap-qr').onchange = async (e) => {
        state.settings = { ...state.settings, showQuickRegisterOnStart: e.target.checked };
        state.quickRegisterOpen = e.target.checked;
        await DB.setKV('settings', state.settings);
      };
      return;
    }

    if (sec === 'caregivers') {
      body.innerHTML = `
        <div class="pearl-card card-body">
          <div class="field"><label>Nome do responsável</label><input id="cg-n" value="${esc(state.profile.caregiverName || '')}" /></div>
          <div class="field"><label>Parentesco</label><input id="cg-r" value="${esc(state.profile.caregiverRelation || 'Mamãe / Papai')}" /></div>
          <div class="field"><label>Telefone</label><input id="cg-p" value="${esc(state.profile.caregiverPhone || '')}" /></div>
          <div class="field"><label>E-mail</label><input id="cg-e" type="email" value="${esc(state.profile.caregiverEmail || state.settings.backupEmail || '')}" /></div>
          <button id="cg-save" class="btn-primary" type="button">Salvar responsáveis</button>
        </div>
      `;
      body.querySelector('#cg-save').onclick = async () => {
        const email = body.querySelector('#cg-e').value.trim();
        state.profile = {
          ...state.profile,
          caregiverName: body.querySelector('#cg-n').value.trim(),
          caregiverRelation: body.querySelector('#cg-r').value.trim(),
          caregiverPhone: body.querySelector('#cg-p').value.trim(),
          caregiverEmail: email
        };
        await DB.setKV('profile', state.profile);
        if (email && !state.settings.backupEmail) {
          state.settings = { ...state.settings, backupEmail: email };
          await DB.setKV('settings', state.settings);
        }
        showToast('Responsáveis atualizados!');
      };
    }
  }

  function renderLockOverlay() {
    const overlay = document.getElementById('lock-overlay');
    overlay.classList.remove('hidden');
    overlay.innerHTML = `
      <div class="pearl-card card-body" style="max-width:340px;width:100%;text-align:center">
        <div style="font-size:34px">🔒</div>
        <h2 style="margin:0">${esc(state.profile.name)} • Protegido</h2>
        <span style="font-size:13px;color:var(--ink-muted)">Digite seu PIN de 4 dígitos para entrar</span>
        <div class="field"><input id="lock-pin" type="password" maxlength="4" inputmode="numeric" style="text-align:center;font-size:22px;letter-spacing:8px" /></div>
        <button id="lock-submit" class="btn-primary" type="button">Desbloquear</button>
      </div>
    `;
    overlay.querySelector('#lock-submit').onclick = async () => {
      const val = overlay.querySelector('#lock-pin').value.trim();
      const hash = await DB.hashPin(val);
      if (hash === state.settings.pinHash) {
        state.unlocked = true;
        overlay.classList.add('hidden');
        render();
      } else {
        showToast('PIN incorreto.');
      }
    };
  }

  // --- Bootstrap ---
  async function init() {
    await loadAll();
    state.quickRegisterOpen = state.settings.showQuickRegisterOnStart !== false;
    state.unlocked = !(state.settings.appLockEnabled && state.settings.pinHash);

    document.querySelectorAll('.dock-tab').forEach((btn) => {
      btn.onclick = () => navigate(btn.getAttribute('data-tab'));
    });
    document.getElementById('center-plus-btn').onclick = () => {
      if (state.screen === 'home') {
        state.quickRegisterOpen = !state.quickRegisterOpen;
        render();
      } else {
        openQuickRoutineModal('FEEDING');
      }
    };

    if ('serviceWorker' in navigator) {
      navigator.serviceWorker.register('/sw.js').catch(() => {});
    }
    updateBottomDock();
    render();
  }

  init();
})();
