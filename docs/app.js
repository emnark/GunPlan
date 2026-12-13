(() => {
  'use strict';

  const STORAGE_DATA_KEY = 'gunplan_app_data_v1';
  const STORAGE_SYNC_KEY = 'gunplan_sync_cfg_v1';
  const GIST_FILENAME = 'gunplan_data.json';
  const GIST_DESCRIPTION = 'GünPlan Sync Data (Otomatik Eşitleme - Silmeyin)';

  const MONTHS_TR = ['Ocak','Şubat','Mart','Nisan','Mayıs','Haziran','Temmuz','Ağustos','Eylül','Ekim','Kasım','Aralık'];
  const DAYS_FULL_TR = ['Pazartesi','Salı','Çarşamba','Perşembe','Cuma','Cumartesi','Pazar'];
  const DAYS_SHORT_TR = ['Pzt','Sal','Çar','Per','Cum','Cmt','Paz'];

  const CATEGORIES = {
    WORK:     { label: 'İş',      color: '#3B82F6' },
    STUDY:    { label: 'Ders',    color: '#8B5CF6' },
    SPORT:    { label: 'Spor',    color: '#10B981' },
    PERSONAL: { label: 'Kişisel', color: '#F59E0B' },
    HEALTH:   { label: 'Sağlık',  color: '#EC4899' },
    PROJECT:  { label: 'Proje',   color: '#06B6D4' },
    OTHER:    { label: 'Diğer',   color: '#64748B' }
  };

  const PRIORITIES = {
    CRITICAL: { label: 'Kritik', color: '#EF4444' },
    HIGH:     { label: 'Yüksek', color: '#F97316' },
    MEDIUM:   { label: 'Orta',   color: '#6366F1' },
    LOW:      { label: 'Düşük',  color: '#10B981' }
  };

  const STUDY_PALETTE = [
    0xFF8B5CF6, 0xFF3B82F6, 0xFF10B981, 0xFFF59E0B,
    0xFFEC4899, 0xFF06B6D4, 0xFFEF4444, 0xFF6366F1
  ];

  const QUICK_SUBJECTS = [
    'Matematik','Fizik','Kimya','Biyoloji',
    'Türkçe','Tarih','İngilizce','Yazılım',
    'Geometri','Edebiyat','Coğrafya','Soru Çözümü'
  ];

  // --- Helpers ---
  function uuid() {
    if (crypto && crypto.randomUUID) return crypto.randomUUID();
    return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, c => {
      const r = Math.random() * 16 | 0;
      return (c === 'x' ? r : (r & 0x3 | 0x8)).toString(16);
    });
  }

  function hexFromArgbLong(num) {
    if (typeof num === 'string' && num.startsWith('#')) return num;
    const hex = (Number(num || 0xFF8B5CF6) & 0xFFFFFF).toString(16).padStart(6, '0');
    return '#' + hex;
  }

  function pad2(n) { return String(n).padStart(2, '0'); }

  function formatIso(d) {
    return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`;
  }

  function parseIso(iso) {
    const [y, m, d] = (iso || '').split('-').map(Number);
    if (!y || !m || !d) return new Date();
    return new Date(y, m - 1, d);
  }

  function todayIso() { return formatIso(new Date()); }

  function jsDowToIso(d) {
    const g = d.getDay();
    return g === 0 ? 7 : g; // 1=Mon .. 7=Sun
  }

  function formatDateFullTr(iso) {
    const d = parseIso(iso);
    return `${d.getDate()} ${MONTHS_TR[d.getMonth()]} ${DAYS_FULL_TR[jsDowToIso(d) - 1]}`;
  }

  function formatDateYearTr(iso) {
    const d = parseIso(iso);
    return `${d.getDate()} ${MONTHS_TR[d.getMonth()]} ${d.getFullYear()}`;
  }

  function formatMinute(min) {
    const c = Math.max(0, Math.min(1439, Number(min) || 0));
    return `${pad2(Math.floor(c / 60))}:${pad2(c % 60)}`;
  }

  function parseTimeStrToMin(str) {
    const [h, m] = (str || '09:00').split(':').map(Number);
    return ((h || 0) * 60 + (m || 0));
  }

  function formatDuration(mins) {
    const safe = Math.max(0, Number(mins) || 0);
    const h = Math.floor(safe / 60);
    const m = safe % 60;
    if (h > 0 && m > 0) return `${h} sa ${m} dk`;
    if (h > 0) return `${h} saat`;
    return `${m} dk`;
  }

  function toEpochMillis(dateIso, minuteOfDay) {
    const d = parseIso(dateIso);
    const c = Math.max(0, Math.min(1439, Number(minuteOfDay) || 0));
    d.setHours(Math.floor(c / 60), c % 60, 0, 0);
    return d.getTime();
  }

  function dateIsoForCurrentWeekDay(dow) {
    const now = new Date();
    const monday = new Date(now.getFullYear(), now.getMonth(), now.getDate() - (jsDowToIso(now) - 1));
    monday.setDate(monday.getDate() + (dow - 1));
    return formatIso(monday);
  }

  function greeting() {
    const h = new Date().getHours();
    if (h >= 5 && h <= 11) return 'Günaydın';
    if (h >= 12 && h <= 17) return 'İyi günler';
    if (h >= 18 && h <= 22) return 'İyi akşamlar';
    return 'İyi geceler';
  }

  function computeCountdown(dateIso, timeMinute) {
    const now = new Date();
    const targetMs = toEpochMillis(dateIso, timeMinute);
    const diffMs = targetMs - now.getTime();
    const targetDate = parseIso(dateIso);
    const todayMid = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
    const targetMid = new Date(targetDate.getFullYear(), targetDate.getMonth(), targetDate.getDate()).getTime();
    const calDays = Math.round((targetMid - todayMid) / 86400000);

    if (diffMs < 0) {
      const pastDays = Math.max(0, -calDays);
      const pastHours = Math.max(1, Math.floor(-diffMs / 3600000));
      const label = pastDays === 0 ? `${pastHours} sa önce` : pastDays === 1 ? 'Dün geçti' : `${pastDays} gün önce`;
      return { badgeTitle: 'GEÇTİ', badgeSubtitle: label, isPast: true, isUrgent: false, diffMs };
    }

    const totalMins = Math.floor(diffMs / 60000);
    const totalHours = Math.floor(diffMs / 3600000);

    if (totalMins < 60) {
      return { badgeTitle: String(Math.max(1, totalMins)), badgeSubtitle: 'DK KALDI', isPast: false, isUrgent: true, diffMs };
    }
    if (calDays === 0) {
      return { badgeTitle: String(totalHours), badgeSubtitle: 'SAAT', isPast: false, isUrgent: true, diffMs };
    }
    if (calDays === 1) {
      return { badgeTitle: 'YARIN', badgeSubtitle: formatMinute(timeMinute), isPast: false, isUrgent: true, diffMs };
    }
    return { badgeTitle: String(calDays), badgeSubtitle: 'GÜN', isPast: false, isUrgent: calDays <= 3, diffMs };
  }

  function esc(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  // --- State ---
  function defaultData() {
    return {
      version: 1,
      themeMode: 'DARK',
      hourlyTasks: [],
      importantEvents: [],
      studyBlocks: [],
      lastUpdatedMillis: 0
    };
  }

  function loadLocalData() {
    try {
      const raw = localStorage.getItem(STORAGE_DATA_KEY);
      if (!raw) return defaultData();
      const parsed = JSON.parse(raw);
      return { ...defaultData(), ...parsed };
    } catch {
      return defaultData();
    }
  }

  function loadSyncCfg() {
    try {
      const raw = localStorage.getItem(STORAGE_SYNC_KEY);
      if (!raw) return { token: '', gistId: '', autoSync: true, lastSyncMillis: 0, lastMsg: '' };
      return { token: '', gistId: '', autoSync: true, lastSyncMillis: 0, lastMsg: '', ...JSON.parse(raw) };
    } catch {
      return { token: '', gistId: '', autoSync: true, lastSyncMillis: 0, lastMsg: '' };
    }
  }

  let appData = loadLocalData();
  let syncCfg = loadSyncCfg();
  let isSyncing = false;
  let autoSyncTimer = null;

  let activeTab = 'home';
  let selectedDateIso = todayIso();
  let selectedCategoryFilter = null;
  let showFull24Hours = true;
  let selectedStudyDay = jsDowToIso(new Date());
  let eventTabFilter = 'UPCOMING';
  let eventPriorityFilter = null;

  function applyTheme() {
    let mode = appData.themeMode || 'DARK';
    if (mode === 'SYSTEM') {
      mode = window.matchMedia('(prefers-color-scheme: light)').matches ? 'LIGHT' : 'DARK';
    }
    document.documentElement.setAttribute('data-theme', mode === 'LIGHT' ? 'light' : 'dark');
    const tBtn = document.getElementById('themeToggleBtn');
    if (tBtn) tBtn.textContent = mode === 'LIGHT' ? '🌙' : '☀️';
  }

  function saveLocalData({ preserveTimestamp = false, triggerSync = true } = {}) {
    if (!preserveTimestamp) {
      appData.lastUpdatedMillis = Date.now();
    }
    localStorage.setItem(STORAGE_DATA_KEY, JSON.stringify(appData));
    applyTheme();
    render();
    if (triggerSync && syncCfg.token && syncCfg.autoSync) {
      clearTimeout(autoSyncTimer);
      autoSyncTimer = setTimeout(() => syncWithCloud('SMART', true), 1400);
    }
  }

  function saveSyncCfg() {
    localStorage.setItem(STORAGE_SYNC_KEY, JSON.stringify(syncCfg));
    updateSyncPill();
  }

  function showToast(msg) {
    const el = document.getElementById('toast');
    el.textContent = msg;
    el.classList.remove('hidden');
    clearTimeout(el._timer);
    el._timer = setTimeout(() => el.classList.add('hidden'), 3200);
  }

  function updateSyncPill() {
    const dot = document.getElementById('syncDot');
    const txt = document.getElementById('syncPillText');
    if (!dot || !txt) return;
    dot.className = 'sync-dot';
    if (isSyncing) {
      dot.classList.add('syncing');
      txt.textContent = 'Eşitleniyor...';
    } else if (syncCfg.token) {
      dot.classList.add('connected');
      if (syncCfg.lastSyncMillis) {
        const d = new Date(syncCfg.lastSyncMillis);
        txt.textContent = `Eşitli • ${pad2(d.getHours())}:${pad2(d.getMinutes())}`;
      } else {
        txt.textContent = 'Buluta Bağlı';
      }
    } else {
      txt.textContent = 'Bulut Bağlı Değil';
    }
  }

  // --- GitHub Gist Cloud Sync (100% compatible with Android app!) ---
  async function ghFetch(url, token, method = 'GET', bodyObj = null) {
    const opts = {
      method,
      headers: {
        'Authorization': `Bearer ${token}`,
        'Accept': 'application/vnd.github+json',
        'X-GitHub-Api-Version': '2022-11-28'
      }
    };
    if (bodyObj !== null) {
      opts.headers['Content-Type'] = 'application/json';
      opts.body = JSON.stringify(bodyObj);
    }
    const res = await fetch(url, opts);
    const text = await res.text();
    let json = null;
    try { json = text ? JSON.parse(text) : null; } catch {}
    return { status: res.status, ok: res.ok, json, text };
  }

  async function findGunPlanGist(token) {
    const res = await ghFetch('https://api.github.com/gists?per_page=100', token);
    if (res.status === 401 || res.status === 403) {
      throw new Error(`Token geçersiz veya 'gist' yetkisi eksik (HTTP ${res.status})`);
    }
    if (!res.ok || !Array.isArray(res.json)) {
      throw new Error(`GitHub API hatası (HTTP ${res.status})`);
    }
    const match = res.json.find(g =>
      (g.files && g.files[GIST_FILENAME]) ||
      (g.description && g.description.startsWith('GünPlan Sync Data'))
    );
    return match ? match.id : null;
  }

  async function fetchGistData(token, gistId) {
    const res = await ghFetch(`https://api.github.com/gists/${gistId}`, token);
    if (res.status === 404) return null;
    if (res.status === 401 || res.status === 403) {
      throw new Error(`Token geçersiz veya 'gist' yetkisi eksik (HTTP ${res.status})`);
    }
    if (!res.ok) throw new Error(`Gist okunamadı (HTTP ${res.status})`);
    const file = res.json?.files?.[GIST_FILENAME];
    if (!file) return null;
    if (file.truncated && file.raw_url) {
      const rawRes = await fetch(file.raw_url);
      if (rawRes.ok) return await rawRes.text();
    }
    return file.content || null;
  }

  async function createSecretGist(token, contentStr) {
    const res = await ghFetch('https://api.github.com/gists', token, 'POST', {
      description: GIST_DESCRIPTION,
      public: false,
      files: { [GIST_FILENAME]: { content: contentStr } }
    });
    if (!res.ok || !res.json?.id) throw new Error(`Gizli Gist oluşturulamadı (HTTP ${res.status})`);
    return res.json.id;
  }

  async function updateSecretGist(token, gistId, contentStr) {
    const res = await ghFetch(`https://api.github.com/gists/${gistId}`, token, 'PATCH', {
      description: GIST_DESCRIPTION,
      files: { [GIST_FILENAME]: { content: contentStr } }
    });
    if (!res.ok) throw new Error(`Bulut güncellenemedi (HTTP ${res.status})`);
  }

  async function syncWithCloud(direction = 'SMART', silent = false) {
    if (isSyncing) return;
    const token = (syncCfg.token || '').trim();
    if (!token) {
      if (!silent) showToast('Önce Bulut & Ayarlar sekmesinden GitHub Token gir.');
      return;
    }

    isSyncing = true;
    updateSyncPill();
    if (activeTab === 'sync') render();

    try {
      let gistId = (syncCfg.gistId || '').trim();
      let remoteRaw = null;

      if (gistId) {
        remoteRaw = await fetchGistData(token, gistId);
        if (remoteRaw === null) gistId = '';
      }
      if (!gistId) {
        const found = await findGunPlanGist(token);
        if (found) {
          gistId = found;
          remoteRaw = await fetchGistData(token, gistId);
        }
      }

      if (!gistId) {
        if (!appData.lastUpdatedMillis) appData.lastUpdatedMillis = Date.now();
        gistId = await createSecretGist(token, JSON.stringify(appData, null, 2));
        syncCfg.gistId = gistId;
        syncCfg.lastSyncMillis = Date.now();
        syncCfg.lastMsg = 'Gizli bulut yedeği oluşturuldu ve gönderildi';
        saveSyncCfg();
        saveLocalData({ preserveTimestamp: true, triggerSync: false });
        if (!silent) showToast(syncCfg.lastMsg);
        return;
      }

      let remoteData = null;
      if (remoteRaw) {
        try { remoteData = { ...defaultData(), ...JSON.parse(remoteRaw) }; } catch {}
      }

      const localHas = appData.hourlyTasks.length || appData.importantEvents.length || appData.studyBlocks.length;
      const remoteHas = remoteData && (remoteData.hourlyTasks.length || remoteData.importantEvents.length || remoteData.studyBlocks.length);

      if (direction === 'FORCE_PULL') {
        if (!remoteData) throw new Error('Bulutta geçerli veri bulunamadı');
        appData = remoteData;
        syncCfg.gistId = gistId;
        syncCfg.lastSyncMillis = Date.now();
        syncCfg.lastMsg = 'Buluttaki veriler PC\'ye indirildi';
        saveSyncCfg();
        saveLocalData({ preserveTimestamp: true, triggerSync: false });
        if (!silent) showToast(syncCfg.lastMsg);
      } else if (direction === 'FORCE_PUSH') {
        appData.lastUpdatedMillis = Date.now();
        await updateSecretGist(token, gistId, JSON.stringify(appData, null, 2));
        syncCfg.gistId = gistId;
        syncCfg.lastSyncMillis = Date.now();
        syncCfg.lastMsg = 'PC\'deki veriler buluta gönderildi';
        saveSyncCfg();
        saveLocalData({ preserveTimestamp: true, triggerSync: false });
        if (!silent) showToast(syncCfg.lastMsg);
      } else {
        // SMART two-way sync
        if (!remoteData) {
          appData.lastUpdatedMillis = Date.now();
          await updateSecretGist(token, gistId, JSON.stringify(appData, null, 2));
          syncCfg.lastMsg = 'Veriler buluta gönderildi';
        } else if (!localHas && remoteHas) {
          appData = remoteData;
          syncCfg.lastMsg = 'Buluttaki veriler indirildi';
        } else if ((remoteData.lastUpdatedMillis || 0) > (appData.lastUpdatedMillis || 0)) {
          appData = remoteData;
          syncCfg.lastMsg = 'Güncel veriler buluttan indirildi';
        } else if ((appData.lastUpdatedMillis || 0) > (remoteData.lastUpdatedMillis || 0)) {
          await updateSecretGist(token, gistId, JSON.stringify(appData, null, 2));
          syncCfg.lastMsg = 'Değişiklikler buluta gönderildi';
        } else {
          syncCfg.lastMsg = 'Her şey güncel';
        }
        syncCfg.gistId = gistId;
        syncCfg.lastSyncMillis = Date.now();
        saveSyncCfg();
        saveLocalData({ preserveTimestamp: true, triggerSync: false });
        if (!silent) showToast(syncCfg.lastMsg);
      }
    } catch (err) {
      syncCfg.lastMsg = err.message || 'Bağlantı hatası';
      saveSyncCfg();
      if (!silent) showToast('Eşitleme hatası: ' + syncCfg.lastMsg);
    } finally {
      isSyncing = false;
      updateSyncPill();
      render();
    }
  }

  // --- Render Views ---
  function render() {
    document.querySelectorAll('.nav-btn, .mnav-btn').forEach(btn => {
      btn.classList.toggle('active', btn.dataset.tab === activeTab);
    });
    const container = document.getElementById('viewContainer');
    if (activeTab === 'home') container.innerHTML = renderHome();
    else if (activeTab === 'daily') container.innerHTML = renderDaily();
    else if (activeTab === 'study') container.innerHTML = renderStudy();
    else if (activeTab === 'events') container.innerHTML = renderEvents();
    else if (activeTab === 'sync') container.innerHTML = renderSyncSettings();
    bindViewEvents();
  }

  function renderHome() {
    const today = todayIso();
    const todayDow = jsDowToIso(new Date());
    const nowMin = new Date().getHours() * 60 + new Date().getMinutes();

    const todayTasks = appData.hourlyTasks
      .filter(t => t.dateIso === today)
      .sort((a, b) => a.startMinute - b.startMinute);
    const doneTasks = todayTasks.filter(t => t.isCompleted).length;
    const ratio = todayTasks.length ? doneTasks / todayTasks.length : 0;
    const pct = Math.round(ratio * 100);
    const dashOffset = 188.5 * (1 - ratio);

    const nextTask = todayTasks.find(t => !t.isCompleted && t.endMinute >= nowMin)
      || todayTasks.find(t => !t.isCompleted);

    const todayStudy = appData.studyBlocks
      .filter(b => b.dayOfWeek === todayDow)
      .sort((a, b) => a.startMinute - b.startMinute);
    const todayStudyMins = todayStudy.reduce((s, b) => s + Math.max(0, b.endMinute - b.startMinute), 0);
    const todayStudyDone = todayStudy.filter(b => (b.completedDates || []).includes(today)).length;

    const nowMs = Date.now();
    const upcoming = appData.importantEvents
      .filter(e => !e.isDone && toEpochMillis(e.dateIso, e.timeMinute) >= nowMs - 3600000)
      .sort((a, b) => toEpochMillis(a.dateIso, a.timeMinute) - toEpochMillis(b.dateIso, b.timeMinute))
      .slice(0, 5);

    return `
      <div class="stack">
        <div class="page-header" style="margin-bottom:4px">
          <div>
            <div class="page-title">${greeting()} 👋</div>
            <div class="page-sub">${formatDateFullTr(today)}</div>
          </div>
          <div class="row">
            <button class="btn btn-outline" data-action="sync-now">${isSyncing ? '⏳ Eşitleniyor...' : '☁️ Eşitle'}</button>
            <button class="btn btn-primary" data-action="add-task">+ Saatlik Görev</button>
          </div>
        </div>

        <div class="grid-4">
          <button class="qa-tile" data-action="add-task">
            <div class="qa-icon" style="background:rgba(99,102,241,0.16);color:#818cf8">⏰</div>
            <span>Görev Ekle</span>
          </button>
          <button class="qa-tile" data-action="add-event">
            <div class="qa-icon" style="background:rgba(249,115,22,0.16);color:#f97316">⏳</div>
            <span>Önemli Gün</span>
          </button>
          <button class="qa-tile" data-action="add-study">
            <div class="qa-icon" style="background:rgba(139,92,246,0.16);color:#a78bfa">📚</div>
            <span>Ders Ekle</span>
          </button>
          <button class="qa-tile" data-action="export-json">
            <div class="qa-icon" style="background:rgba(16,185,129,0.16);color:#34d399">💾</div>
            <span>Yedek Al</span>
          </button>
        </div>

        <div class="hero-card stack">
          <div class="row-between">
            <div>
              <div style="font-size:19px;font-weight:800">Bugünkü İlerleme</div>
              <div class="page-sub">${todayTasks.length ? `${doneTasks} / ${todayTasks.length} saatlik görev tamamlandı` : 'Bugün henüz saatlik görev planlamadın.'}</div>
              <div style="font-size:13px;font-weight:700;color:var(--success);margin-top:6px">
                ${todayStudy.length ? `Ders: ${todayStudyDone}/${todayStudy.length} oturum • ${formatDuration(todayStudyMins)}` : 'Ders programı: Bugün boş'}
              </div>
            </div>
            <div class="progress-ring-wrap">
              <svg width="78" height="78" viewBox="0 0 72 72">
                <circle cx="36" cy="36" r="30" fill="none" stroke="var(--border)" stroke-width="7"></circle>
                <circle cx="36" cy="36" r="30" fill="none" stroke="var(--primary)" stroke-width="7"
                  stroke-linecap="round" stroke-dasharray="188.5" stroke-dashoffset="${dashOffset}"
                  transform="rotate(-90 36 36)"></circle>
              </svg>
              <div class="progress-ring-text">%${pct}</div>
            </div>
          </div>

          ${nextTask ? `
            <div class="item-card" style="background:var(--surface)" data-edit-task="${nextTask.id}">
              <div class="stripe" style="background:${(CATEGORIES[nextTask.category] || CATEGORIES.OTHER).color}"></div>
              <div class="item-body">
                <div style="font-size:12px;font-weight:800;color:${(CATEGORIES[nextTask.category] || CATEGORIES.OTHER).color}">
                  Sıradaki • ${formatMinute(nextTask.startMinute)} - ${formatMinute(nextTask.endMinute)}
                </div>
                <div class="item-title">${esc(nextTask.title)}</div>
              </div>
              <button class="check-circle" data-toggle-task="${nextTask.id}" title="Tamamla">✓</button>
            </div>
          ` : ''}
        </div>

        <div class="grid-2">
          <div class="stack">
            <div class="section-header">
              <div class="section-title">Yaklaşan Geri Sayımlar</div>
              <button class="link-btn" data-goto="events">Tümünü Gör →</button>
            </div>
            ${upcoming.length === 0 ? `
              <div class="empty-box">
                <div style="font-size:28px">⏳</div>
                <h3>Yaklaşan önemli gün yok</h3>
                <p>Sınav, teslim tarihi veya randevularını ekle; en yakından en uzağa burada takip et.</p>
                <button class="btn btn-primary" data-action="add-event">+ Önemli Gün Ekle</button>
              </div>
            ` : upcoming.map(ev => renderEventCardHtml(ev, false)).join('')}
          </div>

          <div class="stack">
            <div class="section-header">
              <div class="section-title">Bugünün Ders Programı</div>
              <button class="link-btn" data-goto="study">Tüm Hafta →</button>
            </div>
            ${todayStudy.length === 0 ? `
              <div class="empty-box">
                <div style="font-size:28px">📚</div>
                <h3>${DAYS_FULL_TR[todayDow - 1]} için ders planı yok</h3>
                <p>Ders Programı sekmesinden hangi saatte hangi derse çalışacağını planlayabilirsin.</p>
                <button class="btn btn-primary" data-action="add-study">+ Ders Bloğu Ekle</button>
              </div>
            ` : todayStudy.map(b => renderStudyCardHtml(b, today)).join('')}
          </div>
        </div>
      </div>
    `;
  }

  function renderDaily() {
    const selDate = parseIso(selectedDateIso);
    const today = todayIso();
    const isToday = selectedDateIso === today;
    const nowHour = new Date().getHours();

    const monday = new Date(selDate.getFullYear(), selDate.getMonth(), selDate.getDate() - (jsDowToIso(selDate) - 1));
    const weekDates = Array.from({ length: 7 }, (_, i) => {
      const d = new Date(monday);
      d.setDate(monday.getDate() + i);
      return d;
    });

    const allDayTasks = appData.hourlyTasks
      .filter(t => t.dateIso === selectedDateIso)
      .sort((a, b) => a.startMinute - b.startMinute);
    const filtered = selectedCategoryFilter
      ? allDayTasks.filter(t => t.category === selectedCategoryFilter)
      : allDayTasks;
    const done = allDayTasks.filter(t => t.isCompleted).length;
    const pct = allDayTasks.length ? Math.round((done / allDayTasks.length) * 100) : 0;

    let bodyHtml = '';
    if (showFull24Hours) {
      const byHour = {};
      filtered.forEach(t => {
        const h = Math.max(0, Math.min(23, Math.floor(t.startMinute / 60)));
        (byHour[h] = byHour[h] || []).push(t);
      });
      bodyHtml = Array.from({ length: 24 }, (_, h) => {
        const isNow = isToday && h === nowHour;
        const list = byHour[h] || [];
        return `
          <div class="hour-row">
            <div class="hour-label ${isNow ? 'now' : ''}">
              ${pad2(h)}:00${isNow ? '<div style="font-size:9px">ŞİMDİ</div>' : ''}
            </div>
            <div class="hour-slot ${isNow ? 'now' : ''}">
              ${list.length
                ? list.map(renderTaskCardHtml).join('')
                : `<div class="empty-slot" data-add-task-hour="${h}">+ Saat ${pad2(h)}:00 için ekle</div>`}
            </div>
          </div>
        `;
      }).join('');
    } else {
      bodyHtml = filtered.length
        ? `<div class="stack">${filtered.map(renderTaskCardHtml).join('')}</div>`
        : `<div class="empty-box"><div style="font-size:28px">🕒</div><h3>Bu gün için planlı görev yok</h3><p>Yeni bir saatlik görev ekleyerek gününü planla.</p><button class="btn btn-primary" data-action="add-task">+ Saatlik Görev Ekle</button></div>`;
    }

    return `
      <div class="stack">
        <div class="page-header" style="margin-bottom:0">
          <div>
            <div class="page-title">Günlük Program</div>
            <div class="page-sub">${formatDateFullTr(selectedDateIso)}</div>
          </div>
          <div class="row">
            ${!isToday ? `<button class="btn btn-outline" data-select-date="${today}">Bugün</button>` : ''}
            <input type="date" id="dailyDateInput" class="input" style="width:auto" value="${selectedDateIso}" />
            <button class="btn btn-primary" data-action="add-task">+ Görev Ekle</button>
          </div>
        </div>

        <div class="week-strip">
          ${weekDates.map(d => {
            const iso = formatIso(d);
            const cnt = appData.hourlyTasks.filter(t => t.dateIso === iso).length;
            return `
              <button class="day-pill ${iso === selectedDateIso ? 'active' : (iso === today ? 'today' : '')}" data-select-date="${iso}">
                <div class="d-name">${DAYS_SHORT_TR[jsDowToIso(d) - 1]}</div>
                <div class="d-num">${d.getDate()}</div>
                <div class="d-dot">${cnt > 0 ? `${cnt} görev` : '·'}</div>
              </button>
            `;
          }).join('')}
        </div>

        <div class="card stack" style="gap:10px">
          <div class="row">
            <div class="pbar-track"><div class="pbar-fill" style="width:${pct}%;background:var(--success)"></div></div>
            <span style="font-size:12px;font-weight:700;color:var(--muted)">${allDayTasks.length ? `${done}/${allDayTasks.length} (%${pct})` : '0 görev'}</span>
          </div>
          <div class="row">
            <button class="chip ${showFull24Hours ? 'active' : ''}" data-toggle-24h="1">${showFull24Hours ? '24 Saat Çizelgesi' : 'Planlı Bloklar'}</button>
            <button class="chip ${!selectedCategoryFilter ? 'active' : ''}" data-cat-filter="">Tümü</button>
            ${Object.entries(CATEGORIES).map(([k, v]) => `
              <button class="chip ${selectedCategoryFilter === k ? 'active' : ''}" data-cat-filter="${k}">${v.label}</button>
            `).join('')}
          </div>
        </div>

        <div>${bodyHtml}</div>
      </div>
    `;
  }

  function renderTaskCardHtml(t) {
    const cat = CATEGORIES[t.category] || CATEGORIES.OTHER;
    const dur = Math.max(15, t.endMinute - t.startMinute);
    return `
      <div class="item-card ${t.isCompleted ? 'done' : ''}" data-edit-task="${t.id}">
        <div class="stripe" style="background:${cat.color}"></div>
        <div class="item-body">
          <div class="row" style="gap:6px;margin-bottom:3px">
            <span style="font-size:12px;font-weight:800;color:${cat.color}">${formatMinute(t.startMinute)} - ${formatMinute(t.endMinute)}</span>
            <span style="font-size:11px;color:var(--muted)">• ${formatDuration(dur)}</span>
            <span class="badge" style="background:${cat.color}26;color:${cat.color}">${cat.label}</span>
            ${t.reminderEnabled ? '<span title="Bildirim açık" style="font-size:11px">🔔</span>' : ''}
          </div>
          <div class="item-title">${esc(t.title)}</div>
          ${t.notes ? `<div class="item-meta">${esc(t.notes)}</div>` : ''}
        </div>
        <button class="check-circle" style="${t.isCompleted ? `background:${cat.color};border-color:${cat.color}` : ''}"
          data-toggle-task="${t.id}" title="Tamamlandı">${t.isCompleted ? '✓' : ''}</button>
      </div>
    `;
  }

  function renderStudy() {
    const todayDow = jsDowToIso(new Date());
    const activeWeekDate = dateIsoForCurrentWeekDay(selectedStudyDay);
    const dayBlocks = appData.studyBlocks
      .filter(b => b.dayOfWeek === selectedStudyDay)
      .sort((a, b) => a.startMinute - b.startMinute);

    const dayMins = dayBlocks.reduce((s, b) => s + Math.max(0, b.endMinute - b.startMinute), 0);
    const dayDone = dayBlocks.filter(b => (b.completedDates || []).includes(activeWeekDate)).length;
    const weekMins = appData.studyBlocks.reduce((s, b) => s + Math.max(0, b.endMinute - b.startMinute), 0);

    return `
      <div class="stack">
        <div class="page-header" style="margin-bottom:0">
          <div>
            <div class="page-title">Ders Çalışma Programı</div>
            <div class="page-sub">${DAYS_FULL_TR[selectedStudyDay - 1]} • Haftalık ${formatDuration(weekMins)}</div>
          </div>
          <div class="row">
            ${dayBlocks.length ? `<button class="btn btn-outline" data-action="copy-study-day">📋 Günü Kopyala</button>` : ''}
            <button class="btn btn-primary" data-action="add-study">+ Ders Bloğu Ekle</button>
          </div>
        </div>

        <div class="week-strip">
          ${[1,2,3,4,5,6,7].map(dow => {
            const cnt = appData.studyBlocks.filter(b => b.dayOfWeek === dow).length;
            return `
              <button class="day-pill ${dow === selectedStudyDay ? 'active' : (dow === todayDow ? 'today' : '')}" data-select-study-day="${dow}">
                <div class="d-name">${DAYS_SHORT_TR[dow - 1]}</div>
                <div class="d-num">${cnt}</div>
                <div class="d-dot">oturum</div>
              </button>
            `;
          }).join('')}
        </div>

        <div class="grid-3">
          <div class="card">
            <div class="form-label">Seçili Gün Süresi</div>
            <div style="font-size:20px;font-weight:800;color:#8b5cf6;margin-top:4px">${formatDuration(dayMins)}</div>
          </div>
          <div class="card">
            <div class="form-label">Tamamlanan Oturum</div>
            <div style="font-size:20px;font-weight:800;color:var(--success);margin-top:4px">${dayDone} / ${dayBlocks.length}</div>
          </div>
          <div class="card">
            <div class="form-label">Haftalık Toplam</div>
            <div style="font-size:20px;font-weight:800;color:#3b82f6;margin-top:4px">${formatDuration(weekMins)}</div>
          </div>
        </div>

        <div class="stack">
          ${dayBlocks.length === 0 ? `
            <div class="empty-box">
              <div style="font-size:28px">📚</div>
              <h3>${DAYS_FULL_TR[selectedStudyDay - 1]} için ders bloğu yok</h3>
              <p>Hangi saatte hangi derse çalışacağını ekle; telefonunla otomatik eşitlensin ve vakti gelince bildirim gelsin.</p>
              <button class="btn btn-primary" data-action="add-study">+ Ders Bloğu Ekle</button>
            </div>
          ` : dayBlocks.map(b => renderStudyCardHtml(b, activeWeekDate)).join('')}
        </div>
      </div>
    `;
  }

  function renderStudyCardHtml(b, dateIso) {
    const color = hexFromArgbLong(b.colorHex);
    const isDone = (b.completedDates || []).includes(dateIso);
    const dur = Math.max(15, b.endMinute - b.startMinute);
    return `
      <div class="item-card ${isDone ? 'done' : ''}" data-edit-study="${b.id}">
        <div class="cd-box" style="background:${color}22;color:${color}">
          <div style="font-size:15px;font-weight:800">${formatMinute(b.startMinute)}</div>
          <div style="font-size:11px;font-weight:700;opacity:.85">${formatMinute(b.endMinute)}</div>
        </div>
        <div class="item-body">
          <div class="item-title">${esc(b.subject)}</div>
          ${b.topic ? `<div class="item-meta">${esc(b.topic)}</div>` : ''}
          <div class="item-meta">⏱ ${formatDuration(dur)} ${b.reminderEnabled ? `• 🔔 ${b.reminderMinutesBefore} dk önce` : ''}</div>
        </div>
        <button class="check-circle" style="${isDone ? `background:${color};border-color:${color}` : ''}"
          data-toggle-study="${b.id}" data-study-date="${dateIso}" title="Tamamlandı">${isDone ? '✓' : ''}</button>
      </div>
    `;
  }

  function renderEvents() {
    const nowMs = Date.now();
    let list = appData.importantEvents.slice();
    if (eventTabFilter === 'UPCOMING') {
      list = list
        .filter(e => !e.isDone && toEpochMillis(e.dateIso, e.timeMinute) >= nowMs - 3600000)
        .sort((a, b) => toEpochMillis(a.dateIso, a.timeMinute) - toEpochMillis(b.dateIso, b.timeMinute));
    } else if (eventTabFilter === 'PAST') {
      list = list
        .filter(e => !e.isDone && toEpochMillis(e.dateIso, e.timeMinute) < nowMs - 3600000)
        .sort((a, b) => toEpochMillis(b.dateIso, b.timeMinute) - toEpochMillis(a.dateIso, a.timeMinute));
    } else {
      list = list
        .filter(e => e.isDone)
        .sort((a, b) => toEpochMillis(b.dateIso, b.timeMinute) - toEpochMillis(a.dateIso, a.timeMinute));
    }
    if (eventPriorityFilter) {
      list = list.filter(e => e.priority === eventPriorityFilter);
    }

    const upcomingCount = appData.importantEvents.filter(e => !e.isDone && toEpochMillis(e.dateIso, e.timeMinute) >= nowMs - 3600000).length;

    return `
      <div class="stack">
        <div class="page-header" style="margin-bottom:0">
          <div>
            <div class="page-title">Önemli Günler & Geri Sayım</div>
            <div class="page-sub">${upcomingCount} yaklaşan etkinlik • En yakından en uzağa sıralı</div>
          </div>
          <button class="btn btn-primary" data-action="add-event">+ Önemli Gün Ekle</button>
        </div>

        <div class="card stack" style="gap:10px">
          <div class="row">
            <button class="chip ${eventTabFilter === 'UPCOMING' ? 'active' : ''}" data-ev-tab="UPCOMING">Yaklaşanlar</button>
            <button class="chip ${eventTabFilter === 'PAST' ? 'active' : ''}" data-ev-tab="PAST">Geçmiş</button>
            <button class="chip ${eventTabFilter === 'DONE' ? 'active' : ''}" data-ev-tab="DONE">Tamamlanan</button>
          </div>
          <div class="row">
            <button class="chip ${!eventPriorityFilter ? 'active' : ''}" data-ev-prio="">Tüm Öncelikler</button>
            ${Object.entries(PRIORITIES).map(([k, v]) => `
              <button class="chip ${eventPriorityFilter === k ? 'active' : ''}" data-ev-prio="${k}">${v.label}</button>
            `).join('')}
          </div>
        </div>

        <div class="stack">
          ${list.length === 0 ? `
            <div class="empty-box">
              <div style="font-size:28px">⏳</div>
              <h3>Kayıtlı etkinlik yok</h3>
              <p>Sınav, proje teslimi, toplantı veya özel günlerini ekle; geri sayımı takip et.</p>
              <button class="btn btn-primary" data-action="add-event">+ Önemli Gün Ekle</button>
            </div>
          ` : list.map(ev => renderEventCardHtml(ev, true)).join('')}
        </div>
      </div>
    `;
  }

  function renderEventCardHtml(ev, showCheck) {
    const cd = computeCountdown(ev.dateIso, ev.timeMinute);
    const pr = PRIORITIES[ev.priority] || PRIORITIES.MEDIUM;
    const cat = CATEGORIES[ev.category] || CATEGORIES.OTHER;
    const accent = ev.isDone ? '#10B981' : pr.color;

    return `
      <div class="item-card ${ev.isDone ? 'done' : ''}" style="${!ev.isDone && cd.isUrgent ? `border-color:${accent}77` : ''}" data-edit-event="${ev.id}">
        <div class="cd-box" style="background:${accent}24;color:${accent}">
          <div class="cd-main">${ev.isDone ? 'BİTTİ' : cd.badgeTitle}</div>
          <div class="cd-sub">${ev.isDone ? 'Tamam' : cd.badgeSubtitle}</div>
        </div>
        <div class="item-body">
          <div class="row" style="gap:6px;margin-bottom:4px">
            <span class="badge" style="background:${pr.color}26;color:${pr.color}">${pr.label}</span>
            <span class="badge" style="background:${cat.color}26;color:${cat.color}">${cat.label}</span>
          </div>
          <div class="item-title">${esc(ev.title)}</div>
          ${ev.notes ? `<div class="item-meta">${esc(ev.notes)}</div>` : ''}
          <div class="item-meta">📅 ${formatDateYearTr(ev.dateIso)} • ${formatMinute(ev.timeMinute)} ${ev.reminderEnabled && !ev.isDone ? '• 🔔' : ''}</div>
        </div>
        ${showCheck ? `
          <button class="check-circle" style="${ev.isDone ? `background:${accent};border-color:${accent}` : ''}"
            data-toggle-event="${ev.id}" title="Tamamlandı">${ev.isDone ? '✓' : ''}</button>
        ` : ''}
      </div>
    `;
  }

  function renderSyncSettings() {
    const lastSyncText = syncCfg.lastSyncMillis
      ? new Date(syncCfg.lastSyncMillis).toLocaleString('tr-TR')
      : 'Henüz eşitlenmedi';

    // Last 7 days stats
    const today = new Date();
    const last7 = Array.from({ length: 7 }, (_, i) => {
      const d = new Date(today.getFullYear(), today.getMonth(), today.getDate() - (6 - i));
      const iso = formatIso(d);
      const tasks = appData.hourlyTasks.filter(t => t.dateIso === iso);
      const done = tasks.filter(t => t.isCompleted).length;
      const pct = tasks.length ? Math.round((done / tasks.length) * 100) : 0;
      return { label: DAYS_SHORT_TR[jsDowToIso(d) - 1], pct };
    });

    const weekStudyMins = appData.studyBlocks.reduce((s, b) => s + Math.max(0, b.endMinute - b.startMinute), 0);

    return `
      <div class="stack">
        <div class="page-header" style="margin-bottom:0">
          <div>
            <div class="page-title">Bulut Eşitleme, İstatistik & Yedek</div>
            <div class="page-sub">PC ve telefon arasında Gizli GitHub Gist ile otomatik senkronizasyon</div>
          </div>
        </div>

        <div class="grid-2">
          <div class="card stack">
            <div class="row-between">
              <div>
                <div style="font-size:17px;font-weight:800">☁️ Gizli GitHub Gist Senkronizasyonu</div>
                <div class="item-meta">${syncCfg.token ? `Bağlı • Son eşitleme: ${lastSyncText}` : 'Henüz bağlanmadı'}</div>
              </div>
              <a class="link-btn" href="https://github.com/settings/tokens/new?scopes=gist&description=GunPlan-Sync" target="_blank" rel="noopener">🔑 Token Oluştur →</a>
            </div>

            <div class="item-meta" style="line-height:1.55">
              1) Yukarıdaki <b>Token Oluştur</b> linkinden sadece <code>gist</code> kutucuğu işaretli bir GitHub Token oluştur.<br/>
              2) Aynı token'ı hem buraya hem telefondaki <b>GünPlan &gt; Ayarlar</b> kısmına yapıştır.<br/>
              3) Gizli Gist (sadece senin görebileceğin) otomatik oluşturulur ve iki cihaz anında eşitlenir!
            </div>

            <div class="form-group" style="margin-bottom:0">
              <label class="form-label">GitHub Token (gist yetkili)</label>
              <input type="password" id="syncTokenInput" class="input" placeholder="ghp_... veya github_pat_..." value="${esc(syncCfg.token)}" />
            </div>

            <div class="form-group" style="margin-bottom:0">
              <label class="form-label">Gist ID (boş bırakabilirsin, otomatik bulunur)</label>
              <input type="text" id="syncGistInput" class="input" placeholder="Otomatik bulunur..." value="${esc(syncCfg.gistId)}" />
            </div>

            <label class="row" style="cursor:pointer;font-size:13px;font-weight:600">
              <input type="checkbox" id="syncAutoCheck" ${syncCfg.autoSync ? 'checked' : ''} />
              Değişikliklerde otomatik buluta gönder & sayfa açılınca çek
            </label>

            <div class="row">
              <button class="btn btn-primary" style="flex:1" id="saveSyncBtn" ${isSyncing ? 'disabled' : ''}>
                ${isSyncing ? '⏳ Eşitleniyor...' : '🔄 Kaydet & Şimdi Eşitle'}
              </button>
            </div>

            ${syncCfg.token ? `
              <div class="row">
                <button class="btn btn-outline" style="flex:1" data-action="force-pull" ${isSyncing ? 'disabled' : ''}>⬇️ Buluttan Al</button>
                <button class="btn btn-outline" style="flex:1" data-action="force-push" ${isSyncing ? 'disabled' : ''}>⬆️ Buluta Gönder</button>
                <button class="btn btn-danger" data-action="disconnect-sync">Bağlantıyı Kes</button>
              </div>
              ${syncCfg.lastMsg ? `<div class="item-meta">Son durum: ${esc(syncCfg.lastMsg)}</div>` : ''}
            ` : ''}
          </div>

          <div class="stack">
            <div class="card stack">
              <div style="font-size:17px;font-weight:800">📊 Son 7 Gün Tamamlanma</div>
              <div class="chart-bars">
                ${last7.map(d => `
                  <div class="chart-col">
                    <div style="font-size:11px;color:var(--muted)">%${d.pct}</div>
                    <div class="chart-track">
                      <div class="chart-fill" style="height:${d.pct > 0 ? Math.max(10, d.pct) : 0}%"></div>
                    </div>
                    <div style="font-size:11px;font-weight:700">${d.label}</div>
                  </div>
                `).join('')}
              </div>
              <div style="font-size:13px;font-weight:700;color:var(--success)">
                Haftalık Ders Planı: ${formatDuration(weekStudyMins)} (${appData.studyBlocks.length} oturum)
              </div>
            </div>

            <div class="card stack">
              <div style="font-size:17px;font-weight:800">🎨 Tema & Offline JSON Yedek</div>
              <div class="row">
                ${[['DARK','Koyu'], ['LIGHT','Açık'], ['SYSTEM','Sistem']].map(([k, lbl]) => `
                  <button class="chip ${(appData.themeMode || 'DARK') === k ? 'active' : ''}" data-set-theme="${k}">${lbl}</button>
                `).join('')}
              </div>
              <div class="row" style="margin-top:4px">
                <button class="btn btn-primary" style="flex:1" data-action="export-json">💾 JSON Yedek İndir</button>
                <button class="btn btn-outline" style="flex:1" data-action="import-json">📂 JSON Yükle</button>
              </div>
            </div>
          </div>
        </div>
      </div>
    `;
  }

  // --- Modals ---
  function openModal(html) {
    const overlay = document.getElementById('modalOverlay');
    const card = document.getElementById('modalCard');
    card.innerHTML = html;
    overlay.classList.remove('hidden');
  }

  function closeModal() {
    document.getElementById('modalOverlay').classList.add('hidden');
  }

  function openTaskModal(task = null, presetHour = null) {
    const startMin = task ? task.startMinute : (presetHour !== null ? presetHour * 60 : 9 * 60);
    const endMin = task ? task.endMinute : Math.min(1439, startMin + 60);
    openModal(`
      <div class="row-between" style="margin-bottom:14px">
        <div style="font-size:19px;font-weight:800">${task ? 'Görevi Düzenle' : 'Saatlik Görev Ekle'}</div>
        ${task ? `<button class="btn btn-danger" id="mDeleteBtn">🗑 Sil</button>` : ''}
      </div>
      <form id="taskForm">
        <div class="form-group">
          <label class="form-label">Görev başlığı</label>
          <input class="input" id="tfTitle" required placeholder="Örn: Spor, Proje toplantısı, Kitap okuma" value="${esc(task?.title || '')}" />
        </div>
        <div class="form-group">
          <label class="form-label">Not (isteğe bağlı)</label>
          <textarea id="tfNotes" rows="2">${esc(task?.notes || '')}</textarea>
        </div>
        <div class="form-group">
          <label class="form-label">Tarih</label>
          <input type="date" class="input" id="tfDate" value="${task?.dateIso || selectedDateIso}" required />
        </div>
        <div class="grid-2">
          <div class="form-group">
            <label class="form-label">Başlangıç</label>
            <input type="time" class="input" id="tfStart" value="${formatMinute(startMin)}" required />
          </div>
          <div class="form-group">
            <label class="form-label">Bitiş</label>
            <input type="time" class="input" id="tfEnd" value="${formatMinute(endMin)}" required />
          </div>
        </div>
        <div class="grid-2">
          <div class="form-group">
            <label class="form-label">Kategori</label>
            <select id="tfCat">
              ${Object.entries(CATEGORIES).map(([k, v]) => `<option value="${k}" ${(task?.category || 'PERSONAL') === k ? 'selected' : ''}>${v.label}</option>`).join('')}
            </select>
          </div>
          <div class="form-group">
            <label class="form-label">Hatırlatma (Telefon bildirimi)</label>
            <select id="tfRem">
              <option value="-1" ${task && !task.reminderEnabled ? 'selected' : ''}>Kapalı</option>
              <option value="0" ${task?.reminderEnabled && task.reminderMinutesBefore === 0 ? 'selected' : ''}>Tam saatinde</option>
              <option value="10" ${!task || (task.reminderEnabled && task.reminderMinutesBefore === 10) ? 'selected' : ''}>10 dk önce</option>
              <option value="30" ${task?.reminderEnabled && task.reminderMinutesBefore === 30 ? 'selected' : ''}>30 dk önce</option>
              <option value="60" ${task?.reminderEnabled && task.reminderMinutesBefore === 60 ? 'selected' : ''}>1 saat önce</option>
            </select>
          </div>
        </div>
        <div class="row" style="justify-content:flex-end;margin-top:8px">
          <button type="button" class="btn btn-outline" id="mCancelBtn">İptal</button>
          <button type="submit" class="btn btn-primary">Kaydet</button>
        </div>
      </form>
    `);

    document.getElementById('mCancelBtn').onclick = closeModal;
    const delBtn = document.getElementById('mDeleteBtn');
    if (delBtn) {
      delBtn.onclick = () => {
        appData.hourlyTasks = appData.hourlyTasks.filter(t => t.id !== task.id);
        saveLocalData();
        closeModal();
      };
    }
    document.getElementById('taskForm').onsubmit = (e) => {
      e.preventDefault();
      const sMin = parseTimeStrToMin(document.getElementById('tfStart').value);
      let eMin = parseTimeStrToMin(document.getElementById('tfEnd').value);
      if (eMin <= sMin) eMin = Math.min(1439, sMin + 30);
      const remVal = Number(document.getElementById('tfRem').value);
      const obj = {
        id: task?.id || uuid(),
        dateIso: document.getElementById('tfDate').value,
        startMinute: sMin,
        endMinute: eMin,
        title: document.getElementById('tfTitle').value.trim(),
        notes: document.getElementById('tfNotes').value.trim(),
        category: document.getElementById('tfCat').value,
        isCompleted: task?.isCompleted || false,
        reminderEnabled: remVal >= 0,
        reminderMinutesBefore: remVal >= 0 ? remVal : 10
      };
      const idx = appData.hourlyTasks.findIndex(x => x.id === obj.id);
      if (idx >= 0) appData.hourlyTasks[idx] = obj;
      else appData.hourlyTasks.push(obj);
      saveLocalData();
      closeModal();
    };
  }

  function openEventModal(ev = null) {
    const defDate = (() => {
      const d = new Date();
      d.setDate(d.getDate() + 3);
      return formatIso(d);
    })();
    openModal(`
      <div class="row-between" style="margin-bottom:14px">
        <div style="font-size:19px;font-weight:800">${ev ? 'Etkinliği Düzenle' : 'Önemli Gün Ekle'}</div>
        ${ev ? `<button class="btn btn-danger" id="mDeleteBtn">🗑 Sil</button>` : ''}
      </div>
      <form id="eventForm">
        <div class="form-group">
          <label class="form-label">Etkinlik başlığı</label>
          <input class="input" id="efTitle" required placeholder="Örn: Vize Sınavı, Proje Teslimi, Doğum Günü" value="${esc(ev?.title || '')}" />
        </div>
        <div class="form-group">
          <label class="form-label">Detay / Not</label>
          <textarea id="efNotes" rows="2">${esc(ev?.notes || '')}</textarea>
        </div>
        <div class="grid-2">
          <div class="form-group">
            <label class="form-label">Tarih</label>
            <input type="date" class="input" id="efDate" value="${ev?.dateIso || defDate}" required />
          </div>
          <div class="form-group">
            <label class="form-label">Saat</label>
            <input type="time" class="input" id="efTime" value="${formatMinute(ev?.timeMinute ?? 540)}" required />
          </div>
        </div>
        <div class="grid-2">
          <div class="form-group">
            <label class="form-label">Önem Derecesi</label>
            <select id="efPrio">
              ${Object.entries(PRIORITIES).map(([k, v]) => `<option value="${k}" ${(ev?.priority || 'HIGH') === k ? 'selected' : ''}>${v.label}</option>`).join('')}
            </select>
          </div>
          <div class="form-group">
            <label class="form-label">Kategori</label>
            <select id="efCat">
              ${Object.entries(CATEGORIES).map(([k, v]) => `<option value="${k}" ${(ev?.category || 'PERSONAL') === k ? 'selected' : ''}>${v.label}</option>`).join('')}
            </select>
          </div>
        </div>
        <div class="form-group">
          <label class="form-label">Telefon Bildirim Hatırlatıcısı</label>
          <select id="efRem">
            <option value="-1" ${ev && !ev.reminderEnabled ? 'selected' : ''}>Kapalı</option>
            <option value="0" ${ev?.reminderEnabled && ev.reminderHoursBefore === 0 ? 'selected' : ''}>Tam saatinde</option>
            <option value="1" ${ev?.reminderEnabled && ev.reminderHoursBefore === 1 ? 'selected' : ''}>1 saat önce</option>
            <option value="24" ${!ev || (ev.reminderEnabled && ev.reminderHoursBefore === 24) ? 'selected' : ''}>1 gün önce</option>
            <option value="72" ${ev?.reminderEnabled && ev.reminderHoursBefore === 72 ? 'selected' : ''}>3 gün önce</option>
          </select>
        </div>
        <div class="row" style="justify-content:flex-end;margin-top:8px">
          <button type="button" class="btn btn-outline" id="mCancelBtn">İptal</button>
          <button type="submit" class="btn btn-primary">Kaydet</button>
        </div>
      </form>
    `);

    document.getElementById('mCancelBtn').onclick = closeModal;
    const delBtn = document.getElementById('mDeleteBtn');
    if (delBtn) {
      delBtn.onclick = () => {
        appData.importantEvents = appData.importantEvents.filter(x => x.id !== ev.id);
        saveLocalData();
        closeModal();
      };
    }
    document.getElementById('eventForm').onsubmit = (e) => {
      e.preventDefault();
      const remVal = Number(document.getElementById('efRem').value);
      const obj = {
        id: ev?.id || uuid(),
        title: document.getElementById('efTitle').value.trim(),
        notes: document.getElementById('efNotes').value.trim(),
        dateIso: document.getElementById('efDate').value,
        timeMinute: parseTimeStrToMin(document.getElementById('efTime').value),
        priority: document.getElementById('efPrio').value,
        category: document.getElementById('efCat').value,
        isDone: ev?.isDone || false,
        reminderEnabled: remVal >= 0,
        reminderHoursBefore: remVal >= 0 ? remVal : 24
      };
      const idx = appData.importantEvents.findIndex(x => x.id === obj.id);
      if (idx >= 0) appData.importantEvents[idx] = obj;
      else appData.importantEvents.push(obj);
      saveLocalData();
      closeModal();
    };
  }

  function openStudyModal(block = null) {
    let chosenColor = block?.colorHex || STUDY_PALETTE[0];
    const chosenDays = new Set([block ? block.dayOfWeek : selectedStudyDay]);

    openModal(`
      <div class="row-between" style="margin-bottom:14px">
        <div style="font-size:19px;font-weight:800">${block ? 'Ders Bloğunu Düzenle' : 'Ders Çalışma Bloğu Ekle'}</div>
        ${block ? `<button class="btn btn-danger" id="mDeleteBtn">🗑 Sil</button>` : ''}
      </div>
      <form id="studyForm">
        <div class="form-group">
          <label class="form-label">Ders adı</label>
          <input class="input" id="sfSubject" required placeholder="Örn: Matematik, Fizik, Yazılım" value="${esc(block?.subject || '')}" />
          <div class="row" style="gap:5px;margin-top:4px">
            ${QUICK_SUBJECTS.map(s => `<button type="button" class="chip" data-quick-sub="${s}">${s}</button>`).join('')}
          </div>
        </div>
        <div class="form-group">
          <label class="form-label">Konu / Hedef (isteğe bağlı)</label>
          <input class="input" id="sfTopic" placeholder="Örn: Türev tekrar + 40 soru" value="${esc(block?.topic || '')}" />
        </div>
        <div class="form-group">
          <label class="form-label">${block ? 'Gün' : 'Hangi Günler? (Birden fazla seçebilirsin)'}</label>
          <div class="row" id="sfDaysRow">
            ${[1,2,3,4,5,6,7].map(dow => `
              <button type="button" class="chip ${chosenDays.has(dow) ? 'active' : ''}" data-pick-dow="${dow}">${DAYS_SHORT_TR[dow - 1]}</button>
            `).join('')}
          </div>
        </div>
        <div class="grid-2">
          <div class="form-group">
            <label class="form-label">Başlangıç</label>
            <input type="time" class="input" id="sfStart" value="${formatMinute(block?.startMinute ?? 16 * 60)}" required />
          </div>
          <div class="form-group">
            <label class="form-label">Bitiş</label>
            <input type="time" class="input" id="sfEnd" value="${formatMinute(block?.endMinute ?? 17 * 60 + 30)}" required />
          </div>
        </div>
        <div class="form-group">
          <label class="form-label">Renk</label>
          <div class="swatch-row" id="sfSwatches">
            ${STUDY_PALETTE.map(c => `
              <div class="swatch ${c === chosenColor ? 'active' : ''}" data-pick-color="${c}" style="background:${hexFromArgbLong(c)}"></div>
            `).join('')}
          </div>
        </div>
        <label class="row" style="cursor:pointer;font-size:13px;font-weight:600;margin-bottom:12px">
          <input type="checkbox" id="sfRem" ${block === null || block.reminderEnabled ? 'checked' : ''} />
          Ders hatırlatıcısı (telefona 10 dk önce bildirim gönder)
        </label>
        <div class="row" style="justify-content:flex-end">
          <button type="button" class="btn btn-outline" id="mCancelBtn">İptal</button>
          <button type="submit" class="btn btn-primary">Kaydet</button>
        </div>
      </form>
    `);

    document.getElementById('mCancelBtn').onclick = closeModal;
    document.querySelectorAll('[data-quick-sub]').forEach(btn => {
      btn.onclick = () => { document.getElementById('sfSubject').value = btn.dataset.quickSub; };
    });
    document.querySelectorAll('[data-pick-dow]').forEach(btn => {
      btn.onclick = () => {
        const dow = Number(btn.dataset.pickDow);
        if (block) {
          chosenDays.clear();
          chosenDays.add(dow);
        } else {
          if (chosenDays.has(dow) && chosenDays.size > 1) chosenDays.delete(dow);
          else chosenDays.add(dow);
        }
        document.querySelectorAll('[data-pick-dow]').forEach(b =>
          b.classList.toggle('active', chosenDays.has(Number(b.dataset.pickDow)))
        );
      };
    });
    document.querySelectorAll('[data-pick-color]').forEach(sw => {
      sw.onclick = () => {
        chosenColor = Number(sw.dataset.pickColor);
        document.querySelectorAll('[data-pick-color]').forEach(s =>
          s.classList.toggle('active', Number(s.dataset.pickColor) === chosenColor)
        );
      };
    });
    const delBtn = document.getElementById('mDeleteBtn');
    if (delBtn) {
      delBtn.onclick = () => {
        appData.studyBlocks = appData.studyBlocks.filter(x => x.id !== block.id);
        saveLocalData();
        closeModal();
      };
    }
    document.getElementById('studyForm').onsubmit = (e) => {
      e.preventDefault();
      const sMin = parseTimeStrToMin(document.getElementById('sfStart').value);
      let eMin = parseTimeStrToMin(document.getElementById('sfEnd').value);
      if (eMin <= sMin) eMin = Math.min(1439, sMin + 45);
      const base = {
        startMinute: sMin,
        endMinute: eMin,
        subject: document.getElementById('sfSubject').value.trim(),
        topic: document.getElementById('sfTopic').value.trim(),
        colorHex: chosenColor,
        reminderEnabled: document.getElementById('sfRem').checked,
        reminderMinutesBefore: 10,
        completedDates: block?.completedDates || []
      };
      if (block) {
        const idx = appData.studyBlocks.findIndex(x => x.id === block.id);
        if (idx >= 0) appData.studyBlocks[idx] = { ...base, id: block.id, dayOfWeek: [...chosenDays][0] };
      } else {
        [...chosenDays].forEach(dow => {
          appData.studyBlocks.push({ ...base, id: uuid(), dayOfWeek: dow, completedDates: [] });
        });
      }
      saveLocalData();
      closeModal();
    };
  }

  function openCopyStudyDayModal() {
    openModal(`
      <div style="font-size:18px;font-weight:800;margin-bottom:8px">${DAYS_FULL_TR[selectedStudyDay - 1]} Programını Kopyala</div>
      <div class="item-meta" style="margin-bottom:14px">Bu gündeki tüm ders bloklarını hangi güne kopyalamak istiyorsun?</div>
      <div class="stack" style="gap:8px">
        ${[1,2,3,4,5,6,7].filter(d => d !== selectedStudyDay).map(d => `
          <button class="btn btn-outline" style="justify-content:flex-start" data-copy-target="${d}">${DAYS_FULL_TR[d - 1]}</button>
        `).join('')}
      </div>
      <div class="row" style="justify-content:flex-end;margin-top:14px">
        <button class="btn btn-outline" id="mCancelBtn">İptal</button>
      </div>
    `);
    document.getElementById('mCancelBtn').onclick = closeModal;
    document.querySelectorAll('[data-copy-target]').forEach(btn => {
      btn.onclick = () => {
        const targetDow = Number(btn.dataset.copyTarget);
        const src = appData.studyBlocks.filter(b => b.dayOfWeek === selectedStudyDay);
        src.forEach(b => appData.studyBlocks.push({ ...b, id: uuid(), dayOfWeek: targetDow, completedDates: [] }));
        saveLocalData();
        closeModal();
        showToast(`${DAYS_FULL_TR[selectedStudyDay - 1]} programı ${DAYS_FULL_TR[targetDow - 1]} gününe kopyalandı.`);
      };
    });
  }

  // --- JSON Export / Import ---
  function exportJsonFile() {
    const blob = new Blob([JSON.stringify(appData, null, 2)], { type: 'application/json' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = `gunplan_yedek_${todayIso().replace(/-/g, '')}.json`;
    a.click();
    URL.revokeObjectURL(a.href);
    showToast('JSON yedeği indirildi!');
  }

  // --- Event Binding ---
  function bindViewEvents() {
    document.querySelectorAll('[data-goto]').forEach(el => {
      el.onclick = () => { activeTab = el.dataset.goto; render(); };
    });

    document.querySelectorAll('[data-action]').forEach(el => {
      el.onclick = () => {
        const a = el.dataset.action;
        if (a === 'add-task') openTaskModal(null);
        else if (a === 'add-event') openEventModal(null);
        else if (a === 'add-study') openStudyModal(null);
        else if (a === 'copy-study-day') openCopyStudyDayModal();
        else if (a === 'export-json') exportJsonFile();
        else if (a === 'import-json') document.getElementById('jsonImportInput').click();
        else if (a === 'sync-now') {
          if (!syncCfg.token) { activeTab = 'sync'; render(); }
          else syncWithCloud('SMART', false);
        }
        else if (a === 'force-pull') syncWithCloud('FORCE_PULL', false);
        else if (a === 'force-push') syncWithCloud('FORCE_PUSH', false);
        else if (a === 'disconnect-sync') {
          syncCfg = { token: '', gistId: '', autoSync: true, lastSyncMillis: 0, lastMsg: '' };
          saveSyncCfg();
          render();
          showToast('Bulut bağlantısı kesildi.');
        }
      };
    });

    // Daily screen
    const dailyInput = document.getElementById('dailyDateInput');
    if (dailyInput) {
      dailyInput.onchange = () => { selectedDateIso = dailyInput.value || todayIso(); render(); };
    }
    document.querySelectorAll('[data-select-date]').forEach(el => {
      el.onclick = () => { selectedDateIso = el.dataset.selectDate; render(); };
    });
    document.querySelectorAll('[data-toggle-24h]').forEach(el => {
      el.onclick = () => { showFull24Hours = !showFull24Hours; render(); };
    });
    document.querySelectorAll('[data-cat-filter]').forEach(el => {
      el.onclick = () => { selectedCategoryFilter = el.dataset.catFilter || null; render(); };
    });
    document.querySelectorAll('[data-add-task-hour]').forEach(el => {
      el.onclick = () => openTaskModal(null, Number(el.dataset.addTaskHour));
    });

    // Task toggle / edit
    document.querySelectorAll('[data-toggle-task]').forEach(el => {
      el.onclick = (e) => {
        e.stopPropagation();
        const t = appData.hourlyTasks.find(x => x.id === el.dataset.toggleTask);
        if (t) { t.isCompleted = !t.isCompleted; saveLocalData(); }
      };
    });
    document.querySelectorAll('[data-edit-task]').forEach(el => {
      el.onclick = () => {
        const t = appData.hourlyTasks.find(x => x.id === el.dataset.editTask);
        if (t) openTaskModal(t);
      };
    });

    // Study screen
    document.querySelectorAll('[data-select-study-day]').forEach(el => {
      el.onclick = () => { selectedStudyDay = Number(el.dataset.selectStudyDay); render(); };
    });
    document.querySelectorAll('[data-toggle-study]').forEach(el => {
      el.onclick = (e) => {
        e.stopPropagation();
        const b = appData.studyBlocks.find(x => x.id === el.dataset.toggleStudy);
        const dt = el.dataset.studyDate;
        if (b) {
          b.completedDates = b.completedDates || [];
          const idx = b.completedDates.indexOf(dt);
          if (idx >= 0) b.completedDates.splice(idx, 1);
          else b.completedDates.push(dt);
          saveLocalData();
        }
      };
    });
    document.querySelectorAll('[data-edit-study]').forEach(el => {
      el.onclick = () => {
        const b = appData.studyBlocks.find(x => x.id === el.dataset.editStudy);
        if (b) openStudyModal(b);
      };
    });

    // Events screen
    document.querySelectorAll('[data-ev-tab]').forEach(el => {
      el.onclick = () => { eventTabFilter = el.dataset.evTab; render(); };
    });
    document.querySelectorAll('[data-ev-prio]').forEach(el => {
      el.onclick = () => { eventPriorityFilter = el.dataset.evPrio || null; render(); };
    });
    document.querySelectorAll('[data-toggle-event]').forEach(el => {
      el.onclick = (e) => {
        e.stopPropagation();
        const ev = appData.importantEvents.find(x => x.id === el.dataset.toggleEvent);
        if (ev) { ev.isDone = !ev.isDone; saveLocalData(); }
      };
    });
    document.querySelectorAll('[data-edit-event]').forEach(el => {
      el.onclick = () => {
        const ev = appData.importantEvents.find(x => x.id === el.dataset.editEvent);
        if (ev) openEventModal(ev);
      };
    });

    // Sync & Settings screen
    const saveSyncBtn = document.getElementById('saveSyncBtn');
    if (saveSyncBtn) {
      saveSyncBtn.onclick = () => {
        syncCfg.token = document.getElementById('syncTokenInput').value.trim();
        syncCfg.gistId = document.getElementById('syncGistInput').value.trim();
        syncCfg.autoSync = document.getElementById('syncAutoCheck').checked;
        saveSyncCfg();
        syncWithCloud('SMART', false);
      };
    }
    document.querySelectorAll('[data-set-theme]').forEach(el => {
      el.onclick = () => {
        appData.themeMode = el.dataset.setTheme;
        saveLocalData();
      };
    });
  }

  // --- Global Listeners ---
  document.querySelectorAll('.nav-btn, .mnav-btn').forEach(btn => {
    btn.onclick = () => { activeTab = btn.dataset.tab; render(); };
  });

  document.getElementById('themeToggleBtn').onclick = () => {
    appData.themeMode = appData.themeMode === 'LIGHT' ? 'DARK' : 'LIGHT';
    saveLocalData();
  };

  document.getElementById('sidebarSyncBtn').onclick = () => {
    if (!syncCfg.token) { activeTab = 'sync'; render(); }
    else syncWithCloud('SMART', false);
  };

  document.getElementById('modalOverlay').onclick = (e) => {
    if (e.target.id === 'modalOverlay') closeModal();
  };
  window.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') closeModal();
  });

  document.getElementById('jsonImportInput').onchange = (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const parsed = JSON.parse(String(reader.result));
        appData = { ...defaultData(), ...parsed };
        saveLocalData();
        showToast('JSON yedeği başarıyla geri yüklendi!');
      } catch {
        showToast('Geçersiz JSON yedek dosyası.');
      }
      e.target.value = '';
    };
    reader.readAsText(file);
  };

  // Auto-pull when returning to browser tab
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible' && syncCfg.token && syncCfg.autoSync) {
      syncWithCloud('SMART', true);
    }
  });

  // Init
  applyTheme();
  updateSyncPill();
  render();
  if (syncCfg.token && syncCfg.autoSync) {
    syncWithCloud('SMART', true);
  }
})();
