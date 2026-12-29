/* Athilla — Meu Pequeno Universo (Aplicativo Web Progressivo) */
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
    shoppingItems: [],
    homeInventory: [],
    purchaseHistory: [],
    shoppingTab: 'lista',
    shoppingCategoryFilter: null,
    historyPeriod: 'this_month',
    storage: { usedBytes: 0, photoCount: 0, videoCount: 0, availableBytes: 0, mediaList: [] },
    lastGeneratedBackup: null,
    previewAudio: null,
    playingSoundId: null,
    audioCtx: null,
    playingTimer: null
  };

  const SOUND_OPTIONS = [
    { id: 'sininho', label: 'Sininho delicado', src: '/sounds/sound_sininho.wav' },
    { id: 'estrelinha', label: 'Estrelinha', src: '/sounds/sound_estrelinha.wav' },
    { id: 'caixinha', label: 'Caixinha musical', src: '/sounds/sound_caixinha.wav' },
    { id: 'classico', label: 'Toque clássico', src: '/sounds/sound_classico.wav' },
    { id: 'default', label: 'Som padrão do aparelho', src: null, synthDefault: true },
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

  function isLeapYear(year) {
    return (year % 4 === 0 && year % 100 !== 0) || year % 400 === 0;
  }

  function daysInMonth(year, month1To12) {
    if (month1To12 === 2) return isLeapYear(year) ? 29 : 28;
    if ([4, 6, 9, 11].includes(month1To12)) return 30;
    return 31;
  }

  function toEpochDay(y, m, d) {
    const yy = y - (m <= 2 ? 1 : 0);
    const era = Math.floor((yy >= 0 ? yy : yy - 399) / 400);
    const yoe = yy - era * 400;
    const doy = Math.floor((153 * (m + (m > 2 ? -3 : 9)) + 2) / 5) + d - 1;
    const doe = yoe * 365 + Math.floor(yoe / 4) - Math.floor(yoe / 100) + doy;
    return era * 146097 + doe - 719468;
  }

  function addCalendarMonthsClamped(y, m, d, monthsToAdd) {
    const zeroBased = (m - 1) + monthsToAdd;
    const yearOffset = Math.floor(zeroBased / 12);
    const targetYear = y + yearOffset;
    const targetMonth = ((zeroBased % 12) + 12) % 12 + 1;
    const targetDay = Math.min(d, daysInMonth(targetYear, targetMonth));
    return { y: targetYear, m: targetMonth, d: targetDay };
  }

  function compareYmd(a, b) {
    if (a.y !== b.y) return a.y - b.y;
    if (a.m !== b.m) return a.m - b.m;
    return a.d - b.d;
  }

  /**
   * Single centralized baby age calculator using device local calendar date.
   * Respects exact days in each month and leap years; formats anos/meses/dias >= 1 ano.
   */
  function calculateBabyAge(birthMs, nowDate = new Date()) {
    const bDate = new Date(birthMs || nowDate.getTime());
    const birth = { y: bDate.getFullYear(), m: bDate.getMonth() + 1, d: bDate.getDate() };
    const today = { y: nowDate.getFullYear(), m: nowDate.getMonth() + 1, d: nowDate.getDate() };

    if (compareYmd(today, birth) < 0) {
      const daysUntilBirth = Math.max(1, toEpochDay(birth.y, birth.m, birth.d) - toEpochDay(today.y, today.m, today.d));
      return {
        years: 0,
        months: 0,
        days: 0,
        totalMonths: 0,
        isFuture: true,
        daysUntilBirth,
        label: daysUntilBirth === 1 ? 'Chega amanhã' : `Faltam ${daysUntilBirth} dias`
      };
    }

    let totalMonths = (today.y - birth.y) * 12 + (today.m - birth.m);
    let anchor = addCalendarMonthsClamped(birth.y, birth.m, birth.d, totalMonths);
    if (compareYmd(anchor, today) > 0) {
      totalMonths -= 1;
      anchor = addCalendarMonthsClamped(birth.y, birth.m, birth.d, totalMonths);
    }

    const safeTotalMonths = Math.max(0, totalMonths);
    const years = Math.floor(safeTotalMonths / 12);
    const months = safeTotalMonths % 12;
    const days = Math.max(0, toEpochDay(today.y, today.m, today.d) - toEpochDay(anchor.y, anchor.m, anchor.d));

    const parts = [];
    if (years > 0) parts.push(years === 1 ? '1 ano' : `${years} anos`);
    if (months > 0) parts.push(months === 1 ? '1 mês' : `${months} meses`);
    if (days > 0) parts.push(days === 1 ? '1 dia' : `${days} dias`);

    let label = 'Recém-nascido';
    if (parts.length === 1) label = parts[0];
    else if (parts.length === 2) label = `${parts[0]} e ${parts[1]}`;
    else if (parts.length === 3) label = `${parts[0]}, ${parts[1]} e ${parts[2]}`;

    return { years, months, days, totalMonths: safeTotalMonths, isFuture: false, daysUntilBirth: 0, label };
  }

  function calcBabyAge(birthMs) {
    return calculateBabyAge(birthMs).label;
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

  function updateSoundPlayButtons() {
    document.querySelectorAll('[data-play]').forEach((btn) => {
      const id = btn.getAttribute('data-play');
      const isPlaying = state.playingSoundId === id;
      btn.textContent = isPlaying ? '⏹ Tocando...' : '▶ Ouvir';
      btn.classList.toggle('active', isPlaying);
    });
    const statusEl = document.getElementById('sound-playback-status');
    if (statusEl) {
      if (state.playingSoundId) {
        const opt = SOUND_OPTIONS.find((s) => s.id === state.playingSoundId);
        statusEl.textContent = `♪ Reproduzindo: ${opt ? opt.label : state.playingSoundId}`;
        statusEl.classList.remove('hidden');
      } else {
        statusEl.classList.add('hidden');
      }
    }
  }

  function stopSound() {
    clearTimeout(state.playingTimer);
    state.playingTimer = null;
    if (state.previewAudio) {
      try {
        state.previewAudio.pause();
        state.previewAudio.currentTime = 0;
      } catch (_) {}
      state.previewAudio = null;
    }
    state.playingSoundId = null;
    updateSoundPlayButtons();
  }

  function playWebAudioFallback(soundId) {
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return false;
    try {
      if (!state.audioCtx) state.audioCtx = new AudioCtx();
      if (state.audioCtx.state === 'suspended') state.audioCtx.resume();
      const ctx = state.audioCtx;
      const now = ctx.currentTime + 0.02;
      const patterns = {
        sininho: [[1046.5, 0, 0.45], [1318.5, 0.2, 0.55], [1568.0, 0.42, 0.65]],
        estrelinha: [[1046.5, 0, 0.3], [1174.7, 0.22, 0.3], [1318.5, 0.44, 0.3], [1568.0, 0.66, 0.6]],
        caixinha: [[784.0, 0, 0.35], [987.8, 0.24, 0.35], [1174.7, 0.48, 0.35], [1568.0, 0.72, 0.65]],
        classico: [[880.0, 0, 0.35], [1108.7, 0.28, 0.55]],
        default: [[784.0, 0, 0.22], [1046.5, 0.2, 0.42]]
      };
      const notes = patterns[soundId] || patterns.default;
      let maxEnd = 0.7;
      notes.forEach(([freq, offset, dur]) => {
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(freq, now + offset);
        gain.gain.setValueAtTime(0.0001, now + offset);
        gain.gain.linearRampToValueAtTime(0.28, now + offset + 0.02);
        gain.gain.exponentialRampToValueAtTime(0.0001, now + offset + dur);
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start(now + offset);
        osc.stop(now + offset + dur + 0.03);
        maxEnd = Math.max(maxEnd, offset + dur);
      });
      state.playingSoundId = soundId;
      updateSoundPlayButtons();
      state.playingTimer = setTimeout(() => {
        if (state.playingSoundId === soundId) {
          state.playingSoundId = null;
          updateSoundPlayButtons();
        }
      }, Math.ceil((maxEnd + 0.15) * 1000));
      return true;
    } catch (_) {
      return false;
    }
  }

  function playSound(soundId, { toggle = false } = {}) {
    const wasSame = state.playingSoundId === soundId;
    stopSound();
    if (toggle && wasSame) {
      showToast('Reprodução interrompida.');
      return;
    }
    const opt = SOUND_OPTIONS.find((s) => s.id === soundId) || SOUND_OPTIONS[0];
    if (opt.id === 'silent') {
      showToast('Sem som selecionado — os lembretes serão silenciosos.');
      return;
    }
    if (opt.synthDefault || !opt.src) {
      const ok = playWebAudioFallback(opt.id);
      showToast(ok ? `Reproduzindo: ${opt.label}` : 'Não foi possível reproduzir o som neste navegador.');
      return;
    }
    const audio = new Audio(`${opt.src}?v=3`);
    audio.volume = 1.0;
    state.previewAudio = audio;
    state.playingSoundId = opt.id;
    updateSoundPlayButtons();
    audio.onended = () => {
      if (state.previewAudio === audio) {
        state.previewAudio = null;
        state.playingSoundId = null;
        updateSoundPlayButtons();
      }
    };
    audio.onerror = () => {
      if (state.previewAudio === audio) {
        state.previewAudio = null;
        const ok = playWebAudioFallback(opt.id);
        if (!ok) {
          state.playingSoundId = null;
          updateSoundPlayButtons();
          showToast(`Erro ao carregar áudio: ${opt.label}`);
        }
      }
    };
    audio.play().then(() => {
      showToast(`Reproduzindo: ${opt.label}`);
    }).catch(() => {
      state.previewAudio = null;
      const ok = playWebAudioFallback(opt.id);
      if (ok) {
        showToast(`Reproduzindo: ${opt.label}`);
      } else {
        state.playingSoundId = null;
        updateSoundPlayButtons();
        showToast('Toque novamente para permitir a reprodução de som no navegador.');
      }
    });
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
    state.shoppingItems = (await DB.getAll('shoppingItems')).sort((a, b) => Number(a.isPurchased) - Number(b.isPurchased) || (b.createdAtMillis || 0) - (a.createdAtMillis || 0));
    state.homeInventory = (await DB.getAll('homeInventory')).sort((a, b) => Number((b.quantity <= b.minQuantity)) - Number((a.quantity <= a.minQuantity)) || (a.name || '').localeCompare(b.name || ''));
    state.purchaseHistory = (await DB.getAll('purchaseHistory')).sort((a, b) => (b.purchaseDateMillis || 0) - (a.purchaseDateMillis || 0));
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
      const active = tab === state.screen;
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
      case 'shopping': renderShopping(root); break;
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

    const rawProfileName = (state.profile.caregiverName || state.profile.name || '').trim();
    const nameParts = rawProfileName.split(/\s+/).filter(Boolean);
    const initials = nameParts.length === 0
      ? ''
      : nameParts.length === 1
        ? nameParts[0].slice(0, 2).toUpperCase()
        : (nameParts[0][0] + nameParts[nameParts.length - 1][0]).toUpperCase();
    const profileAvatarInner = state.profile.photoMediaId
      ? `<img data-media-id="${esc(state.profile.photoMediaId)}" src="/assets/img_athilla_header_clean.png" alt="Perfil" />`
      : initials
        ? `<span>${esc(initials)}</span>`
        : `<svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M12 12a4.5 4.5 0 1 0-4.5-4.5A4.5 4.5 0 0 0 12 12zm0 2c-4.2 0-7.5 2.1-7.5 4.6V20h15v-1.4C19.5 16.1 16.2 14 12 14z"/></svg>`;

    root.innerHTML = `
      <header class="home-hero">
        <img src="/assets/img_athilla_header_clean.png" alt="Athilla — Meu pequeno universo" class="home-hero-img" />
        <div class="home-header-actions">
          <button id="home-bell-btn" class="bell-btn" type="button" aria-label="Notificações">
            <svg viewBox="0 0 24 24" width="21" height="21" fill="none" stroke="currentColor" stroke-width="2.1">
              <path d="M18 8a6 6 0 1 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/>
              <path d="M13.73 21a2 2 0 0 1-3.46 0"/>
            </svg>
            ${state.settings.notificationsEnabled && pendingAlerts > 0 ? '<span class="bell-dot"></span>' : ''}
          </button>
          <button id="home-profile-btn" class="profile-avatar-btn" type="button" aria-label="Abrir perfil">
            ${profileAvatarInner}
          </button>
        </div>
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
              ${mealsPlateSvg(34)}
              <strong>Refeições</strong>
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
                ${mealsPlateSvg(32)}<span>Refeições</span>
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
    root.querySelector('#home-profile-btn').onclick = () => navigate('profile');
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

  const MEAL_CATEGORIES = [
    { key: 'LEITE_MATERNO', label: 'Leite materno', defaultUnit: 'ml' },
    { key: 'FORMULA', label: 'Fórmula infantil', defaultUnit: 'ml' },
    { key: 'MAMADEIRA', label: 'Mamadeira', defaultUnit: 'ml' },
    { key: 'PAPINHAS', label: 'Papinhas', defaultUnit: 'gramas' },
    { key: 'FRUTAS', label: 'Frutas', defaultUnit: 'unidade' },
    { key: 'LEGUMES_VERDURAS', label: 'Legumes e verduras', defaultUnit: 'gramas' },
    { key: 'REFEICOES_COMPLETAS', label: 'Refeições completas', defaultUnit: 'porção' },
    { key: 'AGUA', label: 'Água', defaultUnit: 'ml' },
    { key: 'OUTROS', label: 'Outros alimentos', defaultUnit: 'porção' }
  ];

  function mealsPlateSvg(size = 34) {
    return `<svg viewBox="0 0 40 40" width="${size}" height="${size}" aria-hidden="true" style="display:block;flex-shrink:0">
      <line x1="6" y1="16" x2="6" y2="33" stroke="#0E2B6C" stroke-width="2.4" stroke-linecap="round"/>
      <line x1="4" y1="8.5" x2="4" y2="15" stroke="#0E2B6C" stroke-width="1.5" stroke-linecap="round"/>
      <line x1="6" y1="8.5" x2="6" y2="15" stroke="#0E2B6C" stroke-width="1.5" stroke-linecap="round"/>
      <line x1="8" y1="8.5" x2="8" y2="15" stroke="#0E2B6C" stroke-width="1.5" stroke-linecap="round"/>
      <line x1="4" y1="15" x2="8" y2="15" stroke="#0E2B6C" stroke-width="1.7" stroke-linecap="round"/>
      <line x1="34" y1="18" x2="34" y2="33" stroke="#0E2B6C" stroke-width="2.4" stroke-linecap="round"/>
      <ellipse cx="34" cy="12.5" rx="2.9" ry="4.7" fill="#FFD864" stroke="#0E2B6C" stroke-width="1.6"/>
      <circle cx="20" cy="21" r="12" fill="#F6F9FF" stroke="#0E2B6C" stroke-width="2.3"/>
      <circle cx="20" cy="21" r="8.4" fill="none" stroke="#FFD864" stroke-width="1.5"/>
      <path d="M20 25.5 C20 25.5 15.6 22.6 15.6 19.8 C15.6 18.2 16.8 17.2 18.1 17.2 C19.1 17.2 19.7 17.7 20 18.4 C20.3 17.7 20.9 17.2 21.9 17.2 C23.2 17.2 24.4 18.2 24.4 19.8 C24.4 22.6 20 25.5 20 25.5 Z" fill="#F2B422"/>
    </svg>`;
  }

  function calcBabyAgeMonths(birthMs) {
    return calculateBabyAge(birthMs).totalMonths;
  }

  function primaryMealCatsForMonths(ageMonths) {
    if (ageMonths < 6) return ['LEITE_MATERNO', 'FORMULA', 'MAMADEIRA'];
    if (ageMonths < 9) return ['LEITE_MATERNO', 'FORMULA', 'MAMADEIRA', 'AGUA', 'FRUTAS', 'PAPINHAS', 'LEGUMES_VERDURAS'];
    return MEAL_CATEGORIES.map((c) => c.key);
  }

  function resolveMealCategory(rec) {
    if (rec && MEAL_CATEGORIES.some((c) => c.key === rec.mealCategory)) return rec.mealCategory;
    const sub = String(rec?.subtype || '').toLowerCase();
    if (sub.includes('fórmula') || sub.includes('formula')) return 'FORMULA';
    if (sub.includes('mamadeira')) return 'MAMADEIRA';
    if (sub.includes('papinha')) return 'PAPINHAS';
    if (sub.includes('fruta')) return 'FRUTAS';
    if (sub.includes('legume') || sub.includes('verdura')) return 'LEGUMES_VERDURAS';
    if (sub.includes('completa')) return 'REFEICOES_COMPLETAS';
    if (sub.includes('água') || sub.includes('agua')) return 'AGUA';
    return 'LEITE_MATERNO';
  }

  function mealCatLabel(key) {
    return (MEAL_CATEGORIES.find((c) => c.key === key) || MEAL_CATEGORIES[8]).label;
  }

  function openQuickRoutineModal(type, existing = null) {
    if (type === 'FEEDING') {
      openMealModal(existing);
      return;
    }
    const labels = { SLEEP: 'Sono', DIAPER: 'Fralda', BATH: 'Banho', MEDICATION: 'Medicamento' };
    openModal(`
      <h2 style="margin:0">${existing ? 'Editar' : 'Registrar'} ${labels[type] || 'Rotina'}</h2>
      ${type === 'SLEEP' || type === 'BATH' ? `<div class="field"><label>Duração (minutos)</label><input id="r-dur" type="number" value="${existing?.durationMinutes ?? (type === 'SLEEP' ? 60 : 15)}" /></div>` : ''}
      ${type === 'MEDICATION' ? `<div class="field"><label>Dose (ml ou gotas)</label><input id="r-vol" type="number" value="${existing?.volumeMl ?? 5}" /></div>` : ''}
      <div class="field"><label>Detalhes / Observações</label><input id="r-notes" type="text" value="${esc(existing?.notes || '')}" placeholder="Ex: Dormiu tranquilo..." /></div>
      <div class="btn-row">
        <button class="btn-secondary" id="m-cancel" type="button">Cancelar</button>
        <button class="btn-primary" id="m-save" type="button">Salvar</button>
      </div>
    `, (card) => {
      card.querySelector('#m-cancel').onclick = closeModal;
      card.querySelector('#m-save').onclick = async () => {
        await DB.put('routines', {
          ...(existing || {}),
          type,
          timestampMillis: existing?.timestampMillis || Date.now(),
          volumeMl: Number(card.querySelector('#r-vol')?.value || 0),
          durationMinutes: Number(card.querySelector('#r-dur')?.value || 0),
          notes: card.querySelector('#r-notes').value.trim()
        });
        await loadAll();
        closeModal();
        showToast(`${labels[type]} registrado!`);
        render();
      };
    });
  }

  function openMealModal(existing = null) {
    const ageMonths = calcBabyAgeMonths(state.profile.birthDateMillis);
    const primary = primaryMealCatsForMonths(ageMonths);
    const secondary = MEAL_CATEGORIES.map((c) => c.key).filter((k) => !primary.includes(k));
    const phaseNote = ageMonths < 6
      ? `Fase de aleitamento (${ageMonths <= 0 ? 'recém-nascido' : ageMonths + (ageMonths === 1 ? ' mês' : ' meses')}) • Opções adaptadas à idade. Para orientação alimentar, consulte o pediatra.`
      : ageMonths < 9
        ? `Fase de introdução alimentar (${ageMonths} meses) • Categorias organizadas para a fase atual. Acompanhe sempre com o pediatra.`
        : `Fase de alimentação variada (${ageMonths} meses) • Todas as categorias disponíveis para registro diário.`;

    let selCat = existing ? resolveMealCategory(existing) : primary[0];
    let showAll = secondary.includes(selCat);
    let breastMode = existing?.breastfeedingMode || 'DIRETA';
    let selUnit = existing?.quantityUnit || (MEAL_CATEGORIES.find((c) => c.key === selCat)?.defaultUnit || 'ml');

    const baseDate = new Date(existing?.timestampMillis || Date.now());
    const defaultDateStr = `${baseDate.getFullYear()}-${String(baseDate.getMonth() + 1).padStart(2, '0')}-${String(baseDate.getDate()).padStart(2, '0')}`;
    const defaultTimeStr = `${String(baseDate.getHours()).padStart(2, '0')}:${String(baseDate.getMinutes()).padStart(2, '0')}`;

    const renderBody = () => {
      const cats = showAll ? MEAL_CATEGORIES.map((c) => c.key) : primary;
      openModal(`
        <div style="display:flex;align-items:center;gap:8px">
          ${mealsPlateSvg(28)}
          <h2 style="margin:0">${existing ? 'Editar Refeição' : 'Registrar Refeição'}</h2>
        </div>
        <div style="font-size:12px;background:#FFF7DA;border:1px solid #FFD864;border-radius:12px;padding:8px 10px;color:#0D204C">${esc(phaseNote)}</div>
        <div class="field">
          <label>Tipo de alimento</label>
          <div style="display:flex;flex-wrap:wrap;gap:6px">
            ${cats.map((k) => `<button type="button" class="chip ${selCat === k ? 'active' : ''}" data-mcat="${k}">${esc(mealCatLabel(k))}</button>`).join('')}
          </div>
          ${secondary.length ? `<button type="button" id="m-toggle-cats" class="chip" style="margin-top:6px">${showAll ? 'Mostrar apenas fase atual' : `Ver outras categorias (+${secondary.length})`}</button>` : ''}
        </div>
        ${selCat === 'LEITE_MATERNO' ? `
          <div class="field">
            <label>Forma de oferta</label>
            <div style="display:flex;gap:6px">
              <button type="button" class="chip ${breastMode === 'DIRETA' ? 'active' : ''}" data-bmode="DIRETA">Amamentação direta</button>
              <button type="button" class="chip ${breastMode === 'ORDENHADO' ? 'active' : ''}" data-bmode="ORDENHADO">Leite ordenhado</button>
            </div>
          </div>
          ${breastMode === 'DIRETA' ? `<div class="field"><label>Duração (minutos - opcional)</label><input id="m-dur" type="number" value="${existing?.durationMinutes || ''}" placeholder="Ex: 15" /></div>` : ''}
        ` : ''}
        ${selCat === 'MAMADEIRA' ? `
          <div style="display:flex;gap:8px">
            <div class="field" style="flex:1"><label>Oferecido (ml)</label><input id="m-off" type="number" value="${existing?.offeredVolumeMl || ''}" placeholder="150" /></div>
            <div class="field" style="flex:1"><label>Consumido (ml)</label><input id="m-qty" type="number" step="0.1" value="${existing?.quantity || existing?.volumeMl || ''}" placeholder="120" /></div>
          </div>
        ` : `
          <div style="display:flex;gap:8px">
            <div class="field" style="flex:1"><label>Quantidade consumida</label><input id="m-qty" type="number" step="0.1" value="${existing?.quantity || existing?.volumeMl || ''}" placeholder="Ex: 120" /></div>
            <div class="field" style="flex:1"><label>Unidade</label>
              <select id="m-unit">
                ${['ml', 'gramas', 'unidade', 'porção'].map((u) => `<option value="${u}" ${selUnit === u ? 'selected' : ''}>${u}</option>`).join('')}
              </select>
            </div>
          </div>
        `}
        <div class="field"><label>Nome do alimento (opcional)</label><input id="m-food" value="${esc(existing?.foodName || '')}" placeholder="Ex: Banana amassada, Papinha de abóbora, Fórmula..." /></div>
        <div style="display:flex;gap:8px">
          <div class="field" style="flex:1"><label>Data</label><input id="m-date" type="date" value="${defaultDateStr}" /></div>
          <div class="field" style="flex:1"><label>Horário</label><input id="m-time" type="time" value="${defaultTimeStr}" /></div>
        </div>
        <div class="field"><label>Reações ou dificuldades alimentares (opcional)</label><input id="m-react" value="${esc(existing?.reactions || '')}" placeholder="Ex: Aceitou bem, Recusou, Gases..." /></div>
        <div class="field"><label>Observações</label><input id="m-notes" value="${esc(existing?.notes || '')}" placeholder="Observações sobre a refeição..." /></div>
        <div class="btn-row">
          <button class="btn-secondary" id="m-cancel" type="button">Cancelar</button>
          <button class="btn-primary" id="m-save" type="button">Salvar</button>
        </div>
      `, (card) => {
        card.querySelectorAll('[data-mcat]').forEach((b) => {
          b.onclick = () => {
            selCat = b.getAttribute('data-mcat');
            selUnit = MEAL_CATEGORIES.find((c) => c.key === selCat)?.defaultUnit || 'ml';
            renderBody();
          };
        });
        const tog = card.querySelector('#m-toggle-cats');
        if (tog) tog.onclick = () => { showAll = !showAll; renderBody(); };
        card.querySelectorAll('[data-bmode]').forEach((b) => {
          b.onclick = () => { breastMode = b.getAttribute('data-bmode'); renderBody(); };
        });
        card.querySelector('#m-cancel').onclick = closeModal;
        card.querySelector('#m-save').onclick = async () => {
          const dVal = card.querySelector('#m-date').value || defaultDateStr;
          const tVal = card.querySelector('#m-time').value || defaultTimeStr;
          const ts = new Date(`${dVal}T${tVal}`).getTime() || Date.now();
          const qty = Math.max(0, parseFloat(card.querySelector('#m-qty')?.value || '0') || 0);
          const unit = selCat === 'MAMADEIRA' ? 'ml' : (card.querySelector('#m-unit')?.value || selUnit);
          const offered = selCat === 'MAMADEIRA' ? Math.max(0, parseInt(card.querySelector('#m-off')?.value || '0', 10) || 0) : 0;
          const dur = selCat === 'LEITE_MATERNO' && breastMode === 'DIRETA' ? Math.max(0, parseInt(card.querySelector('#m-dur')?.value || '0', 10) || 0) : 0;
          const food = card.querySelector('#m-food').value.trim();
          const react = card.querySelector('#m-react').value.trim();
          const notes = card.querySelector('#m-notes').value.trim();
          const label = mealCatLabel(selCat);
          const subtype = label + (selCat === 'LEITE_MATERNO' ? ` (${breastMode === 'ORDENHADO' ? 'Leite ordenhado' : 'Amamentação direta'})` : '') + (food ? ` • ${food}` : '');
          await DB.put('routines', {
            ...(existing || {}),
            type: 'FEEDING',
            timestampMillis: ts,
            durationMinutes: dur,
            volumeMl: unit === 'ml' ? Math.round(qty) : 0,
            subtype,
            notes,
            mealCategory: selCat,
            foodName: food,
            quantity: qty,
            quantityUnit: unit,
            breastfeedingMode: selCat === 'LEITE_MATERNO' ? breastMode : '',
            offeredVolumeMl: offered,
            reactions: react
          });
          await loadAll();
          closeModal();
          showToast('Refeição registrada ♡');
          render();
        };
      });
    };
    renderBody();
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
    const names = { FEEDING: 'Refeições', SLEEP: 'Sono', DIAPER: 'Fralda', BATH: 'Banho', MEDICATION: 'Medicamento' };
    const typeFilter = state.routineTypeFilter || 'ALL';
    const periodFilter = state.routinePeriodFilter || 'ALL';
    const now = Date.now();
    const list = state.routines.filter((r) => {
      if (typeFilter !== 'ALL' && r.type !== typeFilter) return false;
      if (periodFilter === 'DAY') return isToday(r.timestampMillis);
      if (periodFilter === 'WEEK') return r.timestampMillis >= now - 7 * 86400000;
      if (periodFilter === 'MONTH') return r.timestampMillis >= now - 30 * 86400000;
      return true;
    });

    root.innerHTML = `
      ${topBarHtml('Rotina Diária', 'Histórico completo de refeições, sono e cuidados')}
      <div class="content-pad">
        <div class="cool-tray quick-panel">
          <div class="quick-grid">
            <button class="quick-item" data-rq="FEEDING" type="button">${mealsPlateSvg(30)}<span>Refeições</span></button>
            <button class="quick-item" data-rq="SLEEP" type="button"><img src="/assets/ic_ref_sleep_moon.png" alt="" /><span>Sono</span></button>
            <button class="quick-item" data-rq="DIAPER" type="button"><img src="/assets/ic_ref_diaper.png" alt="" /><span>Fralda</span></button>
            <button class="quick-item" data-rq="BATH" type="button"><img src="/assets/ic_ref_bathtub.png" alt="" /><span>Banho</span></button>
            <button class="quick-item" data-rq="MEDICATION" type="button"><img src="/assets/ic_ref_medicine.png" alt="" /><span>Medicam.</span></button>
          </div>
        </div>
        <div style="display:flex;gap:6px;overflow-x:auto;padding-bottom:2px">
          ${[['ALL', 'Todas'], ['FEEDING', 'Refeições'], ['SLEEP', 'Sono'], ['DIAPER', 'Fraldas'], ['BATH', 'Banhos'], ['MEDICATION', 'Medicamentos']].map(([k, l]) =>
            `<button class="chip ${typeFilter === k ? 'active' : ''}" data-rtype="${k}" type="button">${l}</button>`
          ).join('')}
        </div>
        <div style="display:flex;gap:6px;overflow-x:auto">
          ${[['DAY', 'Dia'], ['WEEK', 'Semana'], ['MONTH', 'Mês'], ['ALL', 'Tudo']].map(([k, l]) =>
            `<button class="chip ${periodFilter === k ? 'active' : ''}" data-rper="${k}" type="button">${l}</button>`
          ).join('')}
        </div>
        ${list.length === 0 ? `<div class="pearl-card card-body">Nenhum registro encontrado para este filtro.</div>` : list.map((r) => {
          const isMeal = r.type === 'FEEDING';
          const cat = isMeal ? resolveMealCategory(r) : '';
          const title = isMeal
            ? mealCatLabel(cat)
              + (cat === 'LEITE_MATERNO' && r.breastfeedingMode ? ` (${r.breastfeedingMode === 'ORDENHADO' ? 'Leite ordenhado' : 'Amamentação direta'})` : '')
              + (r.foodName ? ` • ${r.foodName}` : '')
            : (names[r.type] || r.type);
          const qty = Number(r.quantity || r.volumeMl || 0);
          const unit = r.quantityUnit || 'ml';
          const qtyText = isMeal
            ? (cat === 'MAMADEIRA' && r.offeredVolumeMl > 0
                ? (qty > 0 ? `Consumido ${Math.round(qty)} ml de ${r.offeredVolumeMl} ml` : `Oferecido ${r.offeredVolumeMl} ml`)
                : (qty > 0 ? `${qty} ${unit}` : ''))
            : (r.volumeMl ? `Dose: ${r.volumeMl}` : '');
          return `
            <div class="pearl-card card-body">
              <div class="item-row">
                <div style="flex:1">
                  <strong>${esc(title)}</strong>
                  <div style="font-size:12px;color:var(--ink-muted)">
                    ${[qtyText, r.durationMinutes ? `${r.durationMinutes} min` : '', formatDateTimeBR(r.timestampMillis)].filter(Boolean).join(' • ')}
                  </div>
                  ${isMeal && r.reactions ? `<div style="font-size:12px;color:var(--night-royal);font-weight:700">Reação / dificuldade: ${esc(r.reactions)}</div>` : ''}
                  ${r.notes ? `<div style="font-size:12.5px">${esc(r.notes)}</div>` : ''}
                </div>
                <div style="display:flex;gap:6px">
                  <button class="chip" data-edit-r="${r.id}" type="button">Editar</button>
                  <button class="btn-danger-sm" data-del-r="${r.id}" type="button">Excluir</button>
                </div>
              </div>
            </div>
          `;
        }).join('')}
      </div>
    `;
    root.querySelector('#sub-back').onclick = () => navigate('home');
    root.querySelectorAll('[data-rq]').forEach((b) => { b.onclick = () => openQuickRoutineModal(b.getAttribute('data-rq')); });
    root.querySelectorAll('[data-rtype]').forEach((b) => { b.onclick = () => { state.routineTypeFilter = b.getAttribute('data-rtype'); render(); }; });
    root.querySelectorAll('[data-rper]').forEach((b) => { b.onclick = () => { state.routinePeriodFilter = b.getAttribute('data-rper'); render(); }; });
    root.querySelectorAll('[data-edit-r]').forEach((b) => {
      b.onclick = () => {
        const rec = state.routines.find((x) => x.id === Number(b.getAttribute('data-edit-r')));
        if (rec) openQuickRoutineModal(rec.type, rec);
      };
    });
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

  const SHOPPING_CATEGORIES = [
    { key: 'FRALDAS', label: 'Fraldas', icon: '🩲' },
    { key: 'HIGIENE', label: 'Higiene e Cuidados', icon: '🧴' },
    { key: 'ROUPINHAS', label: 'Roupinhas', icon: '👕' },
    { key: 'ALIMENTACAO', label: 'Alimentação', icon: '🍯' },
    { key: 'FARMACIA', label: 'Farmácia', icon: '💊' },
    { key: 'ENXOVAL', label: 'Enxoval', icon: '🧺' },
    { key: 'BRINQUEDOS', label: 'Brinquedos', icon: '🧸' },
    { key: 'OUTROS', label: 'Outros', icon: '•••' }
  ];

  function shopCatLabel(k) {
    return (SHOPPING_CATEGORIES.find((c) => c.key === k) || SHOPPING_CATEGORIES[7]).label;
  }

  function shopCatIcon(k) {
    return (SHOPPING_CATEGORIES.find((c) => c.key === k) || SHOPPING_CATEGORIES[7]).icon;
  }

  function fmtQty(qty, unit) {
    const q = Number(qty || 0);
    const qStr = q % 1 === 0 ? String(q) : q.toFixed(1).replace('.', ',');
    const u = (unit || 'unidade').trim();
    if (q === 1) return `${qStr} ${u}`;
    const map = { unidade: 'unidades', pacote: 'pacotes', caixa: 'caixas', frasco: 'frascos', lata: 'latas', par: 'pares' };
    return `${qStr} ${map[u.toLowerCase()] || u}`;
  }

  function normKey(s) {
    return String(s || '').trim().toLowerCase().replace(/\s+/g, ' ');
  }

  function renderShopping(root) {
    const tab = state.shoppingTab || 'lista';
    const lowStock = state.homeInventory.filter((i) => Number(i.quantity) <= Number(i.minQuantity));
    const filteredList = state.shoppingCategoryFilter
      ? state.shoppingItems.filter((i) => i.category === state.shoppingCategoryFilter)
      : state.shoppingItems;

    const tabsHtml = [
      { id: 'lista', label: 'Lista de Compras', icon: '📋' },
      { id: 'estoque', label: 'Estoque em Casa', icon: '📦' },
      { id: 'historico', label: 'Histórico', icon: '🕒' },
      { id: 'reposicao', label: `Reposição${lowStock.length ? ' •' : ''}`, icon: '🔔' }
    ].map((t) => `
      <button class="chip ${tab === t.id ? 'active' : ''}" data-shtab="${t.id}" type="button"
        style="flex:1;padding:10px 4px;border-radius:16px;display:flex;flex-direction:column;align-items:center;gap:4px;font-size:11px;font-weight:800;${tab === t.id ? 'background:linear-gradient(180deg,#FFFBE6,#FDE6A2);color:#0D204C;border:1.5px solid #FFD864;' : ''}">
        <span style="font-size:18px">${t.icon}</span>
        <span>${t.label}</span>
      </button>
    `).join('');

    let bodyHtml = '';

    if (tab === 'lista') {
      bodyHtml = `
        <div class="pearl-card card-body" style="background:linear-gradient(180deg,#2C5EC9,#163E95);color:#fff;border:1.2px solid rgba(168,200,255,0.5)">
          <div style="display:flex;align-items:center;justify-content:space-between;gap:8px">
            <strong style="font-size:16px;color:#fff">☰ Minha Lista de Compras ♡</strong>
            <button id="sh-add-btn" class="btn-primary" type="button" style="border:1.5px solid #FFD864;padding:7px 14px;border-radius:20px;font-size:12.5px">+ Adicionar</button>
          </div>
          ${state.shoppingCategoryFilter ? `
            <div><button id="sh-clear-cat" class="chip active" type="button">Filtrando: ${esc(shopCatLabel(state.shoppingCategoryFilter))} ✕</button></div>
          ` : ''}
          <div style="background:#F7F9FE;border-radius:18px;padding:10px;color:var(--ink-dark)">
            ${filteredList.length ? filteredList.map((item) => `
              <div class="item-row" style="padding:8px 4px;border-bottom:1px solid rgba(158,178,216,0.3)">
                <input type="checkbox" data-sh-chk="${item.id}" ${item.isPurchased ? 'checked' : ''} style="width:20px;height:20px;cursor:pointer" />
                <span style="font-size:22px">${shopCatIcon(item.category)}</span>
                <div style="flex:1;min-width:0">
                  <strong style="${item.isPurchased ? 'text-decoration:line-through;opacity:0.6' : ''}">${esc(item.name)}</strong>
                  <div style="font-size:11.5px;color:var(--ink-muted)">${item.estimatedPriceCents > 0 ? `Est. ${formatMoney(item.estimatedPriceCents)}` : shopCatLabel(item.category)}${item.notes ? ' • ' + esc(item.notes) : ''}</div>
                </div>
                <span style="font-size:12px;font-weight:800;white-space:nowrap">${esc(fmtQty(item.quantity, item.unit))}</span>
                <button class="chip" data-sh-edit="${item.id}" type="button" aria-label="Editar">✏️</button>
                <button class="chip" data-sh-del="${item.id}" type="button" aria-label="Excluir">🗑️</button>
              </div>
            `).join('') : `
              <div style="text-align:center;padding:18px 8px;color:var(--ink-muted);font-size:13px">
                Sua lista de compras está vazia. Toque em <strong>+ Adicionar</strong> para cadastrar o que o Athilla precisa.
              </div>
            `}
          </div>
        </div>

        <strong style="color:#fff;font-size:16px;padding:2px 4px">Categorias</strong>
        <div style="display:grid;grid-template-columns:repeat(4,1fr);gap:8px">
          ${SHOPPING_CATEGORIES.map((c) => `
            <button class="pearl-card" data-sh-cat="${c.key}" type="button"
              style="padding:10px 4px;display:flex;flex-direction:column;align-items:center;gap:4px;border:${state.shoppingCategoryFilter === c.key ? '2px solid #FFD864' : '1px solid #fff'};cursor:pointer">
              <span style="font-size:24px">${c.icon}</span>
              <span style="font-size:10.5px;font-weight:800;color:var(--ink-dark);text-align:center;line-height:1.15">${c.label}</span>
            </button>
          `).join('')}
        </div>

        <div class="pearl-card card-body">
          <div style="display:flex;align-items:center;justify-content:space-between">
            <strong>📦 Estoque em Casa</strong>
            <button id="sh-ver-estoque" class="chip" type="button">Ver tudo ›</button>
          </div>
          ${state.homeInventory.length ? `
            <div style="display:grid;grid-template-columns:repeat(auto-fill,minmax(92px,1fr));gap:8px">
              ${state.homeInventory.slice(0, 4).map((inv) => {
                const low = Number(inv.quantity) <= Number(inv.minQuantity);
                return `
                  <div style="background:#fff;border-radius:14px;padding:8px 6px;text-align:center;border:1px solid ${low ? '#D48A1E' : '#e6eefc'}">
                    <div style="font-size:22px">${shopCatIcon(inv.category)}</div>
                    <div style="font-size:11px;font-weight:800;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${esc(inv.name)}</div>
                    <span style="display:inline-block;margin-top:4px;padding:2px 7px;border-radius:10px;font-size:10px;font-weight:800;background:${low ? '#FFF3DC' : '#C8F1BA'};color:${low ? '#B56E08' : '#1D5E2A'}">${esc(fmtQty(inv.quantity, inv.unit))}</span>
                  </div>
                `;
              }).join('')}
            </div>
          ` : `<div style="font-size:12.5px;color:var(--ink-muted)">Nenhum produto cadastrado no estoque em casa ainda.</div>`}
        </div>
      `;
    } else if (tab === 'estoque') {
      bodyHtml = `
        <div class="pearl-card card-body">
          <div style="display:flex;align-items:center;justify-content:space-between">
            <div><strong>Estoque em Casa</strong><div style="font-size:12px;color:var(--ink-muted)">${state.homeInventory.length} produto(s) • ${lowStock.length} em estoque baixo</div></div>
            <button id="inv-add-btn" class="btn-primary" type="button">+ Adicionar</button>
          </div>
        </div>
        ${state.homeInventory.length ? state.homeInventory.map((inv) => {
          const low = Number(inv.quantity) <= Number(inv.minQuantity);
          return `
            <div class="pearl-card card-body">
              <div class="item-row">
                <span style="font-size:24px">${shopCatIcon(inv.category)}</span>
                <div style="flex:1">
                  <strong>${esc(inv.name)}</strong>
                  <div style="font-size:12px;color:var(--ink-muted)">${shopCatLabel(inv.category)} • Mínimo: ${esc(fmtQty(inv.minQuantity, inv.unit))}${inv.expirationDateMillis ? ' • Validade: ' + formatDateBR(inv.expirationDateMillis) : ''}</div>
                  ${low ? `<span style="display:inline-block;margin-top:3px;padding:2px 8px;border-radius:10px;font-size:11px;font-weight:800;background:#FFF3DC;color:#B56E08">${inv.quantity <= 0 ? 'Esgotado' : 'Estoque baixo'}</span>` : ''}
                </div>
                <button class="chip" data-inv-dec="${inv.id}" type="button">−</button>
                <strong style="min-width:58px;text-align:center;font-size:12.5px">${esc(fmtQty(inv.quantity, inv.unit))}</strong>
                <button class="chip" data-inv-inc="${inv.id}" type="button">+</button>
                <button class="chip" data-inv-edit="${inv.id}" type="button">✏️</button>
                <button class="chip" data-inv-del="${inv.id}" type="button">🗑️</button>
              </div>
            </div>
          `;
        }).join('') : `<div class="pearl-card card-body" style="text-align:center;color:var(--ink-muted)">Nenhum produto cadastrado no estoque em casa.</div>`}
      `;
    } else if (tab === 'historico') {
      const now = new Date();
      const filteredHist = state.purchaseHistory.filter((h) => {
        const d = new Date(h.purchaseDateMillis);
        if (state.historyPeriod === 'this_month') return d.getFullYear() === now.getFullYear() && d.getMonth() === now.getMonth();
        if (state.historyPeriod === 'this_year') return d.getFullYear() === now.getFullYear();
        return true;
      });
      const totalCents = filteredHist.reduce((sum, h) => sum + Number(h.amountPaidCents || 0), 0);
      bodyHtml = `
        <div class="pearl-card card-body" style="background:linear-gradient(180deg,#2556C0,#10307A);color:#fff">
          <div style="display:flex;justify-content:space-between;align-items:center">
            <div>
              <div style="font-size:12px;color:#DCE8FF">Total gasto no período</div>
              <div style="font-size:26px;font-weight:900;color:#FFF5C3">${formatMoney(totalCents)}</div>
              <div style="font-size:12px;color:#DCE8FF">${filteredHist.length} compra(s) registrada(s)</div>
            </div>
            <button id="hist-add-btn" class="btn-primary" type="button" style="border:1.5px solid #FFD864">+ Registrar</button>
          </div>
          <div style="display:flex;gap:6px;flex-wrap:wrap">
            ${[['this_month', 'Este mês'], ['this_year', 'Este ano'], ['all', 'Todo período']].map(([id, lbl]) => `
              <button class="chip ${state.historyPeriod === id ? 'active' : ''}" data-hp="${id}" type="button">${lbl}</button>
            `).join('')}
          </div>
        </div>
        ${filteredHist.length ? filteredHist.map((h) => `
          <div class="pearl-card card-body">
            <div class="item-row">
              <span style="font-size:22px">${shopCatIcon(h.category)}</span>
              <div style="flex:1">
                <strong>${esc(h.productName)}</strong>
                <div style="font-size:12px;color:var(--ink-muted)">${esc(fmtQty(h.quantity, h.unit))} • ${shopCatLabel(h.category)} • ${formatDateBR(h.purchaseDateMillis)}</div>
              </div>
              <strong style="color:var(--night-royal)">${formatMoney(h.amountPaidCents)}</strong>
              <button class="chip" data-hist-del="${h.id}" type="button">🗑️</button>
            </div>
          </div>
        `).join('') : `<div class="pearl-card card-body" style="text-align:center;color:var(--ink-muted)">Nenhuma compra registrada neste período.</div>`}
      `;
    } else {
      bodyHtml = `
        <div class="pearl-card card-body">
          <div class="toggle-row">
            <div><strong>Lembretes de Reposição</strong><div style="font-size:12px;color:var(--ink-muted)">Avisar quando produtos do Athilla estiverem acabando</div></div>
            <input type="checkbox" id="rep-toggle" ${state.settings.restockRemindersEnabled !== false ? 'checked' : ''} />
          </div>
          <button id="rep-test" class="btn-secondary" type="button">🔔 Testar lembrete de reposição</button>
        </div>
        ${lowStock.length ? lowStock.map((inv) => `
          <div class="pearl-card card-body">
            <div class="item-row">
              <span style="font-size:24px">${shopCatIcon(inv.category)}</span>
              <div style="flex:1">
                <strong>${esc(inv.name)}</strong>
                <div style="font-size:12px;color:#B56E08">Atual: ${esc(fmtQty(inv.quantity, inv.unit))} • Mínimo: ${esc(fmtQty(inv.minQuantity, inv.unit))}</div>
              </div>
              <button class="btn-primary" data-rep-add="${inv.id}" type="button">+ Lista</button>
            </div>
          </div>
        `).join('') : `<div class="pearl-card card-body" style="text-align:center;color:var(--ink-muted)">Nenhum produto em estoque baixo no momento ♡</div>`}
      `;
    }

    root.innerHTML = `
      ${topBarHtml('Compras ♡', 'Tudo o que o Athilla precisa, sempre em dia.', true)}
      <div class="content-pad" style="display:flex;flex-direction:column;gap:12px">
        <div style="display:flex;gap:6px">${tabsHtml}</div>
        ${bodyHtml}
      </div>
    `;

    bindBackBtn(root, 'home');
    root.querySelectorAll('[data-shtab]').forEach((b) => {
      b.onclick = () => { state.shoppingTab = b.getAttribute('data-shtab'); render(); };
    });
    root.querySelectorAll('[data-sh-cat]').forEach((b) => {
      b.onclick = () => {
        const k = b.getAttribute('data-sh-cat');
        state.shoppingCategoryFilter = state.shoppingCategoryFilter === k ? null : k;
        render();
      };
    });
    const clrCat = root.querySelector('#sh-clear-cat');
    if (clrCat) clrCat.onclick = () => { state.shoppingCategoryFilter = null; render(); };
    const verEst = root.querySelector('#sh-ver-estoque');
    if (verEst) verEst.onclick = () => { state.shoppingTab = 'estoque'; render(); };

    const openShoppingModal = (existing = null) => openModal(`
      <h2 style="margin:0">${existing ? 'Editar Produto' : 'Adicionar à Lista'}</h2>
      <div class="field"><label>Nome</label><input id="si-n" value="${esc(existing?.name || '')}" placeholder="Ex.: Fralda M" /></div>
      <div class="field"><label>Categoria</label><select id="si-c">${SHOPPING_CATEGORIES.map((c) => `<option value="${c.key}" ${(existing?.category || state.shoppingCategoryFilter || 'FRALDAS') === c.key ? 'selected' : ''}>${c.label}</option>`).join('')}</select></div>
      <div class="field"><label>Quantidade</label><input id="si-q" type="number" step="0.5" value="${existing?.quantity ?? 1}" /></div>
      <div class="field"><label>Unidade</label><input id="si-u" value="${esc(existing?.unit || 'unidade')}" placeholder="pacote, unidade, frasco..." /></div>
      <div class="field"><label>Preço estimado (R$)</label><input id="si-p" type="number" step="0.01" value="${existing?.estimatedPriceCents ? (existing.estimatedPriceCents / 100).toFixed(2) : ''}" /></div>
      <div class="field"><label>Observação (opcional)</label><input id="si-o" value="${esc(existing?.notes || '')}" /></div>
      <div class="btn-row"><button class="btn-secondary" id="mc">Cancelar</button><button class="btn-primary" id="ms">Salvar</button></div>
    `, (c) => {
      c.querySelector('#mc').onclick = closeModal;
      c.querySelector('#ms').onclick = async () => {
        const name = c.querySelector('#si-n').value.trim();
        if (!name) return;
        const rec = {
          ...(existing ? { id: existing.id } : {}),
          name,
          category: c.querySelector('#si-c').value,
          quantity: Math.max(0.1, Number(c.querySelector('#si-q').value || 1)),
          unit: c.querySelector('#si-u').value.trim() || 'unidade',
          estimatedPriceCents: Math.round(Math.max(0, Number(c.querySelector('#si-p').value || 0)) * 100),
          notes: c.querySelector('#si-o').value.trim(),
          isPurchased: existing?.isPurchased || false,
          createdAtMillis: existing?.createdAtMillis || Date.now()
        };
        await DB.put('shoppingItems', rec);
        await loadAll(); closeModal(); render(); showToast('Lista de compras atualizada ♡');
      };
    });

    const addSh = root.querySelector('#sh-add-btn');
    if (addSh) addSh.onclick = () => openShoppingModal(null);

    root.querySelectorAll('[data-sh-edit]').forEach((b) => {
      b.onclick = () => {
        const item = state.shoppingItems.find((x) => x.id === Number(b.getAttribute('data-sh-edit')));
        if (item) openShoppingModal(item);
      };
    });
    root.querySelectorAll('[data-sh-del]').forEach((b) => {
      b.onclick = async () => {
        await DB.remove('shoppingItems', Number(b.getAttribute('data-sh-del')));
        await loadAll(); render(); showToast('Produto excluído da lista.');
      };
    });
    root.querySelectorAll('[data-sh-chk]').forEach((cb) => {
      cb.onchange = async () => {
        const item = state.shoppingItems.find((x) => x.id === Number(cb.getAttribute('data-sh-chk')));
        if (!item) return;
        if (!cb.checked) {
          await DB.put('shoppingItems', { ...item, isPurchased: false });
          await loadAll(); render();
          return;
        }
        openModal(`
          <h2 style="margin:0">Confirmar compra</h2>
          <p style="margin:4px 0;font-size:13px">${esc(item.name)} (${esc(fmtQty(item.quantity, item.unit))})</p>
          <div class="field"><label>Valor pago (R$)</label><input id="cp-v" type="number" step="0.01" value="${item.estimatedPriceCents ? (item.estimatedPriceCents / 100).toFixed(2) : ''}" /></div>
          <label style="display:flex;align-items:center;gap:8px;font-size:13px"><input type="checkbox" id="cp-inv" checked /> Adicionar/somar ao Estoque em Casa (sem duplicar)</label>
          <div class="btn-row"><button class="btn-secondary" id="mc">Cancelar</button><button class="btn-primary" id="ms">Confirmar</button></div>
        `, (c) => {
          c.querySelector('#mc').onclick = () => { closeModal(); render(); };
          c.querySelector('#ms').onclick = async () => {
            const paidCents = Math.round(Math.max(0, Number(c.querySelector('#cp-v').value || 0)) * 100);
            const toInv = c.querySelector('#cp-inv').checked;
            await DB.put('shoppingItems', { ...item, isPurchased: true });
            await DB.put('purchaseHistory', {
              productName: item.name, category: item.category, quantity: item.quantity,
              unit: item.unit, amountPaidCents: paidCents, purchaseDateMillis: Date.now(), notes: item.notes || ''
            });
            if (toInv) {
              const ex = state.homeInventory.find((x) => normKey(x.name) === normKey(item.name) && normKey(x.unit) === normKey(item.unit));
              if (ex) {
                await DB.put('homeInventory', { ...ex, quantity: Number(ex.quantity) + Number(item.quantity), updatedAtMillis: Date.now() });
              } else {
                await DB.put('homeInventory', {
                  name: item.name, category: item.category, quantity: item.quantity, minQuantity: 1,
                  unit: item.unit, expirationDateMillis: null, notes: item.notes || '', updatedAtMillis: Date.now()
                });
              }
            }
            await loadAll(); closeModal(); render(); showToast('Compra registrada ♡');
          };
        });
      };
    });

    const openInvModal = (existing = null) => openModal(`
      <h2 style="margin:0">${existing ? 'Editar Estoque' : 'Novo item no Estoque'}</h2>
      <div class="field"><label>Nome</label><input id="iv-n" value="${esc(existing?.name || '')}" /></div>
      <div class="field"><label>Categoria</label><select id="iv-c">${SHOPPING_CATEGORIES.map((c) => `<option value="${c.key}" ${(existing?.category || 'FRALDAS') === c.key ? 'selected' : ''}>${c.label}</option>`).join('')}</select></div>
      <div class="field"><label>Quantidade em casa</label><input id="iv-q" type="number" step="0.5" value="${existing?.quantity ?? 1}" /></div>
      <div class="field"><label>Quantidade mínima (reposição)</label><input id="iv-m" type="number" step="0.5" value="${existing?.minQuantity ?? 1}" /></div>
      <div class="field"><label>Unidade</label><input id="iv-u" value="${esc(existing?.unit || 'unidade')}" /></div>
      <div class="field"><label>Validade (opcional)</label><input id="iv-e" type="date" value="${existing?.expirationDateMillis ? new Date(existing.expirationDateMillis).toISOString().slice(0, 10) : ''}" /></div>
      <div class="btn-row"><button class="btn-secondary" id="mc">Cancelar</button><button class="btn-primary" id="ms">Salvar</button></div>
    `, (c) => {
      c.querySelector('#mc').onclick = closeModal;
      c.querySelector('#ms').onclick = async () => {
        const name = c.querySelector('#iv-n').value.trim();
        if (!name) return;
        const expVal = c.querySelector('#iv-e').value;
        await DB.put('homeInventory', {
          ...(existing ? { id: existing.id } : {}),
          name,
          category: c.querySelector('#iv-c').value,
          quantity: Math.max(0, Number(c.querySelector('#iv-q').value || 0)),
          minQuantity: Math.max(0, Number(c.querySelector('#iv-m').value || 1)),
          unit: c.querySelector('#iv-u').value.trim() || 'unidade',
          expirationDateMillis: expVal ? new Date(expVal + 'T12:00').getTime() : null,
          updatedAtMillis: Date.now()
        });
        await loadAll(); closeModal(); render(); showToast('Estoque salvo ♡');
      };
    });

    const addInv = root.querySelector('#inv-add-btn');
    if (addInv) addInv.onclick = () => openInvModal(null);
    root.querySelectorAll('[data-inv-edit]').forEach((b) => {
      b.onclick = () => {
        const it = state.homeInventory.find((x) => x.id === Number(b.getAttribute('data-inv-edit')));
        if (it) openInvModal(it);
      };
    });
    root.querySelectorAll('[data-inv-del]').forEach((b) => {
      b.onclick = async () => {
        await DB.remove('homeInventory', Number(b.getAttribute('data-inv-del')));
        await loadAll(); render();
      };
    });
    root.querySelectorAll('[data-inv-dec]').forEach((b) => {
      b.onclick = async () => {
        const it = state.homeInventory.find((x) => x.id === Number(b.getAttribute('data-inv-dec')));
        if (it) { await DB.put('homeInventory', { ...it, quantity: Math.max(0, Number(it.quantity) - 1), updatedAtMillis: Date.now() }); await loadAll(); render(); }
      };
    });
    root.querySelectorAll('[data-inv-inc]').forEach((b) => {
      b.onclick = async () => {
        const it = state.homeInventory.find((x) => x.id === Number(b.getAttribute('data-inv-inc')));
        if (it) { await DB.put('homeInventory', { ...it, quantity: Number(it.quantity) + 1, updatedAtMillis: Date.now() }); await loadAll(); render(); }
      };
    });

    root.querySelectorAll('[data-hp]').forEach((b) => {
      b.onclick = () => { state.historyPeriod = b.getAttribute('data-hp'); render(); };
    });
    const addHist = root.querySelector('#hist-add-btn');
    if (addHist) {
      addHist.onclick = () => openModal(`
        <h2 style="margin:0">Registrar Compra</h2>
        <div class="field"><label>Produto</label><input id="hi-n" /></div>
        <div class="field"><label>Categoria</label><select id="hi-c">${SHOPPING_CATEGORIES.map((c) => `<option value="${c.key}">${c.label}</option>`).join('')}</select></div>
        <div class="field"><label>Quantidade</label><input id="hi-q" type="number" step="0.5" value="1" /></div>
        <div class="field"><label>Unidade</label><input id="hi-u" value="unidade" /></div>
        <div class="field"><label>Valor pago (R$)</label><input id="hi-v" type="number" step="0.01" /></div>
        <div class="field"><label>Data</label><input id="hi-d" type="date" value="${new Date().toISOString().slice(0, 10)}" /></div>
        <div class="btn-row"><button class="btn-secondary" id="mc">Cancelar</button><button class="btn-primary" id="ms">Salvar</button></div>
      `, (c) => {
        c.querySelector('#mc').onclick = closeModal;
        c.querySelector('#ms').onclick = async () => {
          const productName = c.querySelector('#hi-n').value.trim();
          if (!productName) return;
          const dt = c.querySelector('#hi-d').value ? new Date(c.querySelector('#hi-d').value + 'T12:00').getTime() : Date.now();
          await DB.put('purchaseHistory', {
            productName, category: c.querySelector('#hi-c').value,
            quantity: Math.max(0.1, Number(c.querySelector('#hi-q').value || 1)),
            unit: c.querySelector('#hi-u').value.trim() || 'unidade',
            amountPaidCents: Math.round(Math.max(0, Number(c.querySelector('#hi-v').value || 0)) * 100),
            purchaseDateMillis: dt, notes: ''
          });
          await loadAll(); closeModal(); render(); showToast('Compra salva no histórico ♡');
        };
      });
    }
    root.querySelectorAll('[data-hist-del]').forEach((b) => {
      b.onclick = async () => {
        await DB.remove('purchaseHistory', Number(b.getAttribute('data-hist-del')));
        await loadAll(); render();
      };
    });

    const repToggle = root.querySelector('#rep-toggle');
    if (repToggle) {
      repToggle.onchange = async () => {
        state.settings = { ...state.settings, restockRemindersEnabled: repToggle.checked };
        await DB.setKV('settings', state.settings);
        showToast(repToggle.checked ? 'Lembretes de reposição ativados!' : 'Lembretes de reposição desativados.');
      };
    }
    const repTest = root.querySelector('#rep-test');
    if (repTest) {
      repTest.onclick = () => {
        playSound(state.settings.globalSound);
        const msg = lowStock.length ? `Estoque baixo: ${lowStock.map((x) => x.name).join(', ')}` : 'Lembretes de reposição ativos para o Athilla!';
        showToast(msg);
      };
    }
    root.querySelectorAll('[data-rep-add]').forEach((b) => {
      b.onclick = async () => {
        const inv = state.homeInventory.find((x) => x.id === Number(b.getAttribute('data-rep-add')));
        if (!inv) return;
        const exists = state.shoppingItems.some((s) => !s.isPurchased && normKey(s.name) === normKey(inv.name) && normKey(s.unit) === normKey(inv.unit));
        if (exists) { showToast(`"${inv.name}" já está na Lista de Compras.`); return; }
        await DB.put('shoppingItems', {
          name: inv.name, category: inv.category,
          quantity: Math.max(1, Number(inv.minQuantity) - Number(inv.quantity)),
          unit: inv.unit, estimatedPriceCents: 0, notes: inv.notes || '', isPurchased: false, createdAtMillis: Date.now()
        });
        await loadAll(); render(); showToast(`"${inv.name}" adicionado à Lista de Compras ♡`);
      };
    });
  }

  function renderSavings(root) {
    const totalCents = state.savings.reduce((acc, t) => acc + (Number(t.amountCents) || 0), 0);
    const goalCents = Math.max(100, Number(state.profile.savingsGoalCents) || 1000000);
    const pct = Math.min(100, Math.max(0, Math.round((Math.max(0, totalCents) / goalCents) * 100)));

    root.innerHTML = `
      ${topBarHtml('Poupança', `Futuro e reserva financeira do ${state.profile.name}`, false)}
      <div class="content-pad">
        <div class="pearl-card card-body">
          <div style="display:flex;align-items:center;gap:10px">
            <img src="/assets/ic_ref_savings.png" alt="" style="width:36px;height:36px;object-fit:contain" />
            <div style="flex:1">
              <div style="font-size:12px;color:var(--ink-muted);font-weight:700">Saldo Acumulado</div>
              <strong style="font-size:24px;color:var(--ink-dark)">${esc(formatMoney(totalCents))}</strong>
            </div>
            <button id="sav-goal-btn" class="chip" type="button">Editar meta</button>
          </div>
          <div style="display:flex;justify-content:space-between;font-size:12px;color:var(--ink-muted);margin-top:8px">
            <span>Meta: ${esc(formatMoney(goalCents))}</span>
            <strong style="color:var(--night-royal)">${pct}%</strong>
          </div>
          <div style="height:10px;border-radius:8px;background:#E5ECFB;overflow:hidden;margin-top:4px">
            <div style="height:100%;width:${pct}%;background:linear-gradient(90deg,var(--gold-rich),var(--gold-bright));border-radius:8px"></div>
          </div>
          <div class="btn-row" style="margin-top:12px">
            <button id="sav-dep-btn" class="btn-primary" type="button">+ Depositar</button>
            <button id="sav-wd-btn" class="btn-secondary" type="button">− Retirada</button>
          </div>
        </div>

        ${state.savings.length ? state.savings.map((tx) => {
          const isDeposit = Number(tx.amountCents) >= 0;
          return `
            <div class="pearl-card card-body">
              <div class="item-row">
                <div style="flex:1">
                  <strong>${esc(tx.title || (isDeposit ? 'Depósito' : 'Retirada'))}</strong>
                  <div style="font-size:12px;color:var(--ink-muted)">${formatDateBR(tx.dateMillis)}${tx.contributor ? ` • ${esc(tx.contributor)}` : ''}</div>
                </div>
                <strong style="color:${isDeposit ? '#16794B' : '#B42318'}">${isDeposit ? '+' : ''}${esc(formatMoney(tx.amountCents))}</strong>
                <button class="chip" data-del-sav="${tx.id}" type="button" aria-label="Excluir movimentação">✕</button>
              </div>
            </div>
          `;
        }).join('') : `
          <div class="pearl-card card-body" style="text-align:center;color:var(--ink-muted)">
            <strong>Comece o cofrinho do ${esc(state.profile.name)}</strong>
            <span style="font-size:13px">Registre depósitos e acompanhe a evolução rumo à meta financeira.</span>
          </div>
        `}
      </div>
    `;

    const openTxModal = (isDeposit) => openModal(`
      <h2 style="margin:0">${isDeposit ? 'Novo Depósito' : 'Nova Retirada'}</h2>
      <div class="field"><label>Descrição</label><input id="sv-t" placeholder="${isDeposit ? 'Ex: Depósito mensal' : 'Ex: Compra especial'}" /></div>
      <div class="field"><label>Valor (R$)</label><input id="sv-v" type="number" step="0.01" min="0.01" placeholder="100,00" /></div>
      <div class="field"><label>Responsável / Origem (opcional)</label><input id="sv-c" placeholder="Ex: Mamãe e Papai" /></div>
      <div class="btn-row"><button class="btn-secondary" id="mc">Cancelar</button><button class="btn-primary" id="ms">Salvar</button></div>
    `, (c) => {
      c.querySelector('#mc').onclick = closeModal;
      c.querySelector('#ms').onclick = async () => {
        const val = parseFloat(String(c.querySelector('#sv-v').value || '0').replace(',', '.'));
        if (!val || val <= 0) return;
        const cents = Math.round(val * 100) * (isDeposit ? 1 : -1);
        await DB.put('savings', {
          title: c.querySelector('#sv-t').value.trim() || (isDeposit ? 'Depósito' : 'Retirada'),
          amountCents: cents,
          dateMillis: Date.now(),
          contributor: c.querySelector('#sv-c').value.trim()
        });
        await loadAll(); closeModal(); render();
      };
    });

    root.querySelector('#sav-dep-btn').onclick = () => openTxModal(true);
    root.querySelector('#sav-wd-btn').onclick = () => openTxModal(false);
    root.querySelector('#sav-goal-btn').onclick = () => openModal(`
      <h2 style="margin:0">Meta Financeira</h2>
      <div class="field"><label>Valor da meta (R$)</label><input id="sg-v" type="number" step="0.01" value="${(goalCents / 100).toFixed(2)}" /></div>
      <div class="btn-row"><button class="btn-secondary" id="mc">Cancelar</button><button class="btn-primary" id="ms">Atualizar</button></div>
    `, (c) => {
      c.querySelector('#mc').onclick = closeModal;
      c.querySelector('#ms').onclick = async () => {
        const val = parseFloat(String(c.querySelector('#sg-v').value || '0').replace(',', '.'));
        if (!val || val <= 0) return;
        state.profile = { ...state.profile, savingsGoalCents: Math.round(val * 100) };
        await DB.setKV('profile', state.profile);
        await loadAll(); closeModal(); render();
      };
    });
    root.querySelectorAll('[data-del-sav]').forEach((b) => {
      b.onclick = async () => {
        await DB.remove('savings', Number(b.getAttribute('data-del-sav')));
        await loadAll(); render();
      };
    });
  }

  // --- 4. PROFILE SCREEN WITH PROMINENT CONFIGURAÇÕES ENTRY ---
  function renderProfile(root) {
    root.innerHTML = `
      ${topBarHtml('Perfil do Bebê', `Dados do ${state.profile.name} e configurações`, true)}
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

    const backBtn = root.querySelector('#sub-back');
    if (backBtn) backBtn.onclick = () => navigate('home');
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
          <div id="sound-playback-status" class="banner banner-info hidden" style="margin:6px 0"></div>
          ${SOUND_OPTIONS.map((o) => `
            <div class="item-row">
              <label style="display:flex;align-items:center;gap:8px;flex:1;cursor:pointer">
                <input type="radio" name="n-sound" value="${o.id}" ${s.globalSound === o.id ? 'checked' : ''} />
                <strong>${o.label}</strong>
              </label>
              ${o.id !== 'silent' ? `<button class="chip" data-play="${o.id}" type="button">${state.playingSoundId === o.id ? '⏹ Tocando...' : '▶ Ouvir'}</button>` : ''}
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
      body.querySelectorAll('[data-play]').forEach((b) => { b.onclick = () => playSound(b.getAttribute('data-play'), { toggle: true }); });
      body.querySelectorAll('[data-test]').forEach((b) => { b.onclick = () => sendBrowserTestNotification(b.getAttribute('data-test')); });
      updateSoundPlayButtons();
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

  function isHostingOverlayNode(node) {
    if (!node || node.nodeType !== 1) return false;
    if (node.closest && node.closest('#app-shell, #modal-backdrop, #lock-overlay, #toast')) return false;
    const id = String(node.id || '').toLowerCase();
    const cls = typeof node.className === 'string' ? node.className.toLowerCase() : '';
    const src = String(node.getAttribute?.('src') || '').toLowerCase();
    const href = String(node.getAttribute?.('href') || '').toLowerCase();
    const txt = (node.textContent || '').toLowerCase();
    if (
      id.includes('netlify') ||
      cls.includes('netlify') ||
      src.includes('netlify') ||
      href.includes('netlify.com') ||
      node.hasAttribute?.('data-netlify-deploy-id') ||
      node.hasAttribute?.('data-netlify-drawer')
    ) {
      return true;
    }
    if (
      txt.length < 180 &&
      (txt.includes('made with netlify') ||
        txt.includes('deployed with netlify') ||
        txt.includes('powered by netlify'))
    ) {
      return true;
    }
    return false;
  }

  function stripHostingOverlays() {
    document.querySelectorAll(
      '[id*="netlify" i], [class*="netlify" i], [data-netlify-deploy-id], [data-netlify-drawer], iframe[src*="netlify" i], a[href*="netlify.com" i]'
    ).forEach((el) => {
      if (!el.closest('#app-shell, #modal-backdrop, #lock-overlay, #toast')) {
        el.remove();
      }
    });
    Array.from(document.body.children).forEach((child) => {
      if (isHostingOverlayNode(child)) child.remove();
    });
  }

  function installOverlayGuard() {
    stripHostingOverlays();
    const observer = new MutationObserver((mutations) => {
      for (const m of mutations) {
        m.addedNodes.forEach((n) => {
          if (isHostingOverlayNode(n)) n.remove();
        });
      }
    });
    observer.observe(document.documentElement, { childList: true, subtree: true });
  }

  function getLocalDateKey(d = new Date()) {
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }

  function installDailyAgeRefresh() {
    let lastDateKey = getLocalDateKey();
    let midnightTimer = null;

    const refreshIfNewDay = () => {
      const currentKey = getLocalDateKey();
      if (currentKey !== lastDateKey) {
        lastDateKey = currentKey;
        render();
      }
    };

    const scheduleMidnight = () => {
      clearTimeout(midnightTimer);
      const now = new Date();
      const nextMidnight = new Date(now.getFullYear(), now.getMonth(), now.getDate() + 1, 0, 0, 1, 0);
      const waitMs = Math.max(1000, nextMidnight.getTime() - now.getTime());
      midnightTimer = setTimeout(() => {
        refreshIfNewDay();
        scheduleMidnight();
      }, waitMs);
    };

    scheduleMidnight();
    document.addEventListener('visibilitychange', () => {
      if (!document.hidden) {
        refreshIfNewDay();
        scheduleMidnight();
      }
    });
    window.addEventListener('focus', refreshIfNewDay);
  }

  // --- Bootstrap ---
  async function init() {
    installOverlayGuard();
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
    installDailyAgeRefresh();
    updateBottomDock();
    render();
  }

  init();
})();
