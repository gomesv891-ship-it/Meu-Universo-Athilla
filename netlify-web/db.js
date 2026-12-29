/* Athilla — 100% Local Offline IndexedDB Storage + ZIP/SHA-256/AES-256-GCM Backup Engine */
window.AthillaDB = (() => {
  const DB_NAME = 'athilla_universe_web_v1';
  const DB_VERSION = 2;
  const STORES = [
    'kv',
    'media',
    'routines',
    'diaries',
    'albums',
    'monthCovers',
    'growth',
    'health',
    'milestones',
    'agenda',
    'vaccines',
    'savings',
    'medicationReminders',
    'shoppingItems',
    'homeInventory',
    'purchaseHistory'
  ];

  let dbPromise = null;

  function openDB() {
    if (dbPromise) return dbPromise;
    dbPromise = new Promise((resolve, reject) => {
      const req = indexedDB.open(DB_NAME, DB_VERSION);
      req.onupgradeneeded = () => {
        const db = req.result;
        STORES.forEach((name) => {
          if (!db.objectStoreNames.contains(name)) {
            if (name === 'kv' || name === 'media') {
              db.createObjectStore(name, { keyPath: 'id' });
            } else if (name === 'monthCovers') {
              db.createObjectStore(name, { keyPath: 'monthKey' });
            } else {
              db.createObjectStore(name, { keyPath: 'id', autoIncrement: true });
            }
          }
        });
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error);
    });
    return dbPromise;
  }

  async function txStore(storeName, mode, fn) {
    const db = await openDB();
    return new Promise((resolve, reject) => {
      const tx = db.transaction(storeName, mode);
      const store = tx.objectStore(storeName);
      const result = fn(store);
      tx.oncomplete = () => resolve(result && 'result' in result ? result.result : result);
      tx.onerror = () => reject(tx.error);
    });
  }

  async function getAll(storeName) {
    return txStore(storeName, 'readonly', (s) => s.getAll());
  }

  async function put(storeName, item) {
    return txStore(storeName, 'readwrite', (s) => s.put(item));
  }

  async function remove(storeName, key) {
    return txStore(storeName, 'readwrite', (s) => s.delete(key));
  }

  async function clearStore(storeName) {
    return txStore(storeName, 'readwrite', (s) => s.clear());
  }

  async function getKV(id, fallback) {
    const rec = await txStore('kv', 'readonly', (s) => s.get(id));
    return rec ? rec.value : fallback;
  }

  async function setKV(id, value) {
    return put('kv', { id, value });
  }

  function defaultBirthDateMillis() {
    return new Date(2026, 9, 15, 0, 0, 0, 0).getTime();
  }

  function defaultProfile() {
    return {
      name: 'Athilla',
      subtitle: 'Meu pequeno universo ♡',
      birthDateMillis: defaultBirthDateMillis(),
      photoMediaId: null,
      bloodType: '',
      pediatricianName: '',
      pediatricianPhone: '',
      savingsGoalCents: 1000000,
      caregiverName: '',
      caregiverRelation: 'Mamãe / Papai',
      caregiverPhone: '',
      caregiverEmail: ''
    };
  }

  function defaultSettings() {
    return {
      notificationsEnabled: true,
      vaccinesEnabled: true,
      agendaEnabled: true,
      medicationsEnabled: true,
      specialDatesEnabled: true,
      restockRemindersEnabled: true,
      restockReminderTime: '10:00',
      leadTimeDays: 1,
      reminderTime: '09:00',
      globalSound: 'sininho',
      vibrationEnabled: true,
      appLockEnabled: false,
      pinHash: '',
      showQuickRegisterOnStart: true,
      backupEmail: '',
      lastBackupMillis: 0,
      lastBackupSizeBytes: 0,
      lastRestoreMillis: 0,
      backupHistory: []
    };
  }

  function buildPniVaccines(birthMillis) {
    const addM = (m) => {
      const d = new Date(birthMillis);
      d.setMonth(d.getMonth() + m);
      return d.getTime();
    };
    return [
      { name: 'BCG', dose: 'Dose única', recommendedAge: 'Ao nascer', scheduledDateMillis: addM(0), applied: false, lotNumber: '', notes: '' },
      { name: 'Hepatite B', dose: 'Dose ao nascer', recommendedAge: 'Ao nascer', scheduledDateMillis: addM(0), applied: false, lotNumber: '', notes: '' },
      { name: 'Pentavalente (DTP + Hib + HB)', dose: '1ª dose', recommendedAge: '2 meses', scheduledDateMillis: addM(2), applied: false, lotNumber: '', notes: '' },
      { name: 'VIP (Poliomielite)', dose: '1ª dose', recommendedAge: '2 meses', scheduledDateMillis: addM(2), applied: false, lotNumber: '', notes: '' },
      { name: 'Pneumocócica 10V', dose: '1ª dose', recommendedAge: '2 meses', scheduledDateMillis: addM(2), applied: false, lotNumber: '', notes: '' },
      { name: 'Rotavírus Humano', dose: '1ª dose', recommendedAge: '2 meses', scheduledDateMillis: addM(2), applied: false, lotNumber: '', notes: '' },
      { name: 'Meningocócica C', dose: '1ª dose', recommendedAge: '3 meses', scheduledDateMillis: addM(3), applied: false, lotNumber: '', notes: '' },
      { name: 'Pentavalente (DTP + Hib + HB)', dose: '2ª dose', recommendedAge: '4 meses', scheduledDateMillis: addM(4), applied: false, lotNumber: '', notes: '' },
      { name: 'Febre Amarela', dose: '1ª dose', recommendedAge: '9 meses', scheduledDateMillis: addM(9), applied: false, lotNumber: '', notes: '' },
      { name: 'Tríplice Viral (SCR)', dose: '1ª dose', recommendedAge: '12 meses', scheduledDateMillis: addM(12), applied: false, lotNumber: '', notes: '' }
    ];
  }

  async function ensureInitialized() {
    let profile = await getKV('profile', null);
    if (!profile) {
      profile = defaultProfile();
      await setKV('profile', profile);
    }
    let settings = await getKV('settings', null);
    if (!settings) {
      settings = defaultSettings();
      await setKV('settings', settings);
    }
    const vaccines = await getAll('vaccines');
    if (vaccines.length === 0) {
      for (const v of buildPniVaccines(profile.birthDateMillis)) {
        await put('vaccines', v);
      }
    }
  }

  // --- Media storage (private IndexedDB Blobs) ---
  async function saveMediaFile(file) {
    const id = 'media_' + Date.now() + '_' + Math.random().toString(36).slice(2, 8);
    const isVideo = (file.type || '').startsWith('video/');
    const buf = await file.arrayBuffer();
    const record = {
      id,
      name: file.name || (isVideo ? `${id}.mp4` : `${id}.jpg`),
      mimeType: file.type || (isVideo ? 'video/mp4' : 'image/jpeg'),
      isVideo,
      sizeBytes: buf.byteLength,
      createdAt: Date.now(),
      data: buf
    };
    await put('media', record);
    return id;
  }

  const objectUrlCache = new Map();
  async function getMediaObjectUrl(mediaId) {
    if (!mediaId) return null;
    if (objectUrlCache.has(mediaId)) return objectUrlCache.get(mediaId);
    const rec = await txStore('media', 'readonly', (s) => s.get(mediaId));
    if (!rec || !rec.data) return null;
    const url = URL.createObjectURL(new Blob([rec.data], { type: rec.mimeType || 'image/jpeg' }));
    objectUrlCache.set(mediaId, url);
    return url;
  }

  async function deleteMedia(mediaId) {
    if (objectUrlCache.has(mediaId)) {
      URL.revokeObjectURL(objectUrlCache.get(mediaId));
      objectUrlCache.delete(mediaId);
    }
    await remove('media', mediaId);
  }

  async function inspectStorage() {
    const media = await getAll('media');
    const mediaBytes = media.reduce((acc, m) => acc + (m.sizeBytes || 0), 0);
    let quota = 0;
    let usage = mediaBytes;
    if (navigator.storage && navigator.storage.estimate) {
      const est = await navigator.storage.estimate().catch(() => null);
      if (est) {
        quota = est.quota || 0;
        usage = Math.max(mediaBytes, est.usage || 0);
      }
    }
    return {
      usedBytes: usage,
      mediaBytes,
      availableBytes: Math.max(0, quota - usage),
      photoCount: media.filter((m) => !m.isVideo).length,
      videoCount: media.filter((m) => m.isVideo).length,
      mediaList: media.sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0))
    };
  }

  // --- Crypto helpers (SHA-256 + AES-256-GCM via Web Crypto API) ---
  async function sha256Hex(uint8) {
    const hash = await crypto.subtle.digest('SHA-256', uint8);
    return Array.from(new Uint8Array(hash)).map((b) => b.toString(16).padStart(2, '0')).join('');
  }

  async function hashPin(pin) {
    return sha256Hex(new TextEncoder().encode('athilla_web_pin_' + pin));
  }

  async function deriveAesKey(password, saltBytes) {
    const keyMat = await crypto.subtle.importKey(
      'raw',
      new TextEncoder().encode(password),
      'PBKDF2',
      false,
      ['deriveKey']
    );
    return crypto.subtle.deriveKey(
      { name: 'PBKDF2', salt: saltBytes, iterations: 65536, hash: 'SHA-256' },
      keyMat,
      { name: 'AES-GCM', length: 256 },
      false,
      ['encrypt', 'decrypt']
    );
  }

  async function encryptBytes(plainUint8, key) {
    const iv = crypto.getRandomValues(new Uint8Array(12));
    const cipherBuf = await crypto.subtle.encrypt({ name: 'AES-GCM', iv }, key, plainUint8);
    const out = new Uint8Array(12 + cipherBuf.byteLength);
    out.set(iv, 0);
    out.set(new Uint8Array(cipherBuf), 12);
    return out;
  }

  async function decryptBytes(blobUint8, key) {
    const iv = blobUint8.slice(0, 12);
    const ct = blobUint8.slice(12);
    const plainBuf = await crypto.subtle.decrypt({ name: 'AES-GCM', iv }, key, ct);
    return new Uint8Array(plainBuf);
  }

  // --- Minimal Standard ZIP Writer & Reader (STORE method with CRC32) ---
  const CRC_TABLE = (() => {
    const t = new Uint32Array(256);
    for (let n = 0; n < 256; n++) {
      let c = n;
      for (let k = 0; k < 8; k++) c = (c & 1) ? (0xEDB88320 ^ (c >>> 1)) : (c >>> 1);
      t[n] = c >>> 0;
    }
    return t;
  })();

  function crc32(bytes) {
    let c = 0xFFFFFFFF;
    for (let i = 0; i < bytes.length; i++) c = CRC_TABLE[(c ^ bytes[i]) & 0xFF] ^ (c >>> 8);
    return (c ^ 0xFFFFFFFF) >>> 0;
  }

  function buildZipBlob(entries) {
    const enc = new TextEncoder();
    const localParts = [];
    const centralParts = [];
    let offset = 0;

    for (const { name, data } of entries) {
      const nameBytes = enc.encode(name);
      const crc = crc32(data);
      const size = data.length;

      const lh = new Uint8Array(30 + nameBytes.length);
      const lv = new DataView(lh.buffer);
      lv.setUint32(0, 0x04034B50, true);
      lv.setUint16(4, 20, true);
      lv.setUint16(6, 0x0800, true); // UTF-8
      lv.setUint16(8, 0, true); // STORE
      lv.setUint32(14, crc, true);
      lv.setUint32(18, size, true);
      lv.setUint32(22, size, true);
      lv.setUint16(26, nameBytes.length, true);
      lh.set(nameBytes, 30);

      localParts.push(lh, data);

      const ch = new Uint8Array(46 + nameBytes.length);
      const cv = new DataView(ch.buffer);
      cv.setUint32(0, 0x02014B50, true);
      cv.setUint16(4, 20, true);
      cv.setUint16(6, 20, true);
      cv.setUint16(8, 0x0800, true);
      cv.setUint16(10, 0, true);
      cv.setUint32(16, crc, true);
      cv.setUint32(20, size, true);
      cv.setUint32(24, size, true);
      cv.setUint16(28, nameBytes.length, true);
      cv.setUint32(42, offset, true);
      ch.set(nameBytes, 46);
      centralParts.push(ch);

      offset += lh.length + size;
    }

    const centralSize = centralParts.reduce((a, p) => a + p.length, 0);
    const eocd = new Uint8Array(22);
    const ev = new DataView(eocd.buffer);
    ev.setUint32(0, 0x06054B50, true);
    ev.setUint16(8, entries.length, true);
    ev.setUint16(10, entries.length, true);
    ev.setUint32(12, centralSize, true);
    ev.setUint32(16, offset, true);

    return new Blob([...localParts, ...centralParts, eocd], { type: 'application/zip' });
  }

  function parseZipBytes(buf) {
    const bytes = new Uint8Array(buf);
    const dv = new DataView(buf);
    const dec = new TextDecoder();
    const map = new Map();
    let eocdOffset = -1;
    for (let i = bytes.length - 22; i >= Math.max(0, bytes.length - 65558); i--) {
      if (dv.getUint32(i, true) === 0x06054B50) { eocdOffset = i; break; }
    }
    if (eocdOffset < 0) throw new Error('Arquivo ZIP inválido.');
    const total = dv.getUint16(eocdOffset + 10, true);
    let cdPos = dv.getUint32(eocdOffset + 16, true);
    for (let i = 0; i < total; i++) {
      if (dv.getUint32(cdPos, true) !== 0x02014B50) throw new Error('Estrutura ZIP corrompida.');
      const method = dv.getUint16(cdPos + 10, true);
      if (method !== 0) throw new Error('Use um arquivo ZIP gerado pelo Athilla Web.');
      const compSize = dv.getUint32(cdPos + 20, true);
      const nameLen = dv.getUint16(cdPos + 28, true);
      const extraLen = dv.getUint16(cdPos + 30, true);
      const commentLen = dv.getUint16(cdPos + 32, true);
      const localOff = dv.getUint32(cdPos + 42, true);
      const name = dec.decode(bytes.slice(cdPos + 46, cdPos + 46 + nameLen));
      const lNameLen = dv.getUint16(localOff + 26, true);
      const lExtraLen = dv.getUint16(localOff + 28, true);
      const dataStart = localOff + 30 + lNameLen + lExtraLen;
      map.set(name, bytes.slice(dataStart, dataStart + compSize));
      cdPos += 46 + nameLen + extraLen + commentLen;
    }
    return map;
  }

  // --- Full Complete Backup Export & Restore ---
  async function generateCompleteBackup(password) {
    const now = Date.now();
    const profile = await getKV('profile', defaultProfile());
    const settings = await getKV('settings', defaultSettings());
    const payloadObj = {
      schemaVersion: 2,
      createdAtMillis: now,
      profile,
      settings: { ...settings, pinHash: '', appLockEnabled: false },
      routines: await getAll('routines'),
      diaries: await getAll('diaries'),
      albums: await getAll('albums'),
      monthCovers: await getAll('monthCovers'),
      growth: await getAll('growth'),
      health: await getAll('health'),
      milestones: await getAll('milestones'),
      agenda: await getAll('agenda'),
      vaccines: await getAll('vaccines'),
      savings: await getAll('savings'),
      medicationReminders: await getAll('medicationReminders'),
      shoppingItems: await getAll('shoppingItems'),
      homeInventory: await getAll('homeInventory'),
      purchaseHistory: await getAll('purchaseHistory')
    };

    const mediaRecords = await getAll('media');
    payloadObj.mediaIndex = mediaRecords.map((m) => ({
      id: m.id, name: m.name, mimeType: m.mimeType, isVideo: m.isVideo, sizeBytes: m.sizeBytes, createdAt: m.createdAt
    }));

    const isEncrypted = Boolean(password && password.trim().length > 0);
    const salt = isEncrypted ? crypto.getRandomValues(new Uint8Array(16)) : null;
    const key = isEncrypted ? await deriveAesKey(password.trim(), salt) : null;

    const plainPayloadBytes = new TextEncoder().encode(JSON.stringify(payloadObj));
    const payloadBytes = key ? await encryptBytes(plainPayloadBytes, key) : plainPayloadBytes;
    const payloadEntry = isEncrypted ? 'athilla_backup.enc' : 'athilla_backup.json';
    const payloadSha256 = await sha256Hex(payloadBytes);

    const zipEntries = [{ name: payloadEntry, data: payloadBytes }];
    const mediaHashes = {};

    for (const m of mediaRecords) {
      const raw = new Uint8Array(m.data);
      const finalBytes = key ? await encryptBytes(raw, key) : raw;
      const entryName = isEncrypted ? `media/${m.id}.enc` : `media/${m.id}`;
      mediaHashes[entryName] = await sha256Hex(finalBytes);
      zipEntries.push({ name: entryName, data: finalBytes });
    }

    const totalRecords =
      payloadObj.routines.length + payloadObj.diaries.length + payloadObj.albums.length +
      payloadObj.monthCovers.length + payloadObj.growth.length + payloadObj.health.length +
      payloadObj.milestones.length + payloadObj.agenda.length + payloadObj.vaccines.length +
      payloadObj.savings.length + payloadObj.medicationReminders.length +
      payloadObj.shoppingItems.length + payloadObj.homeInventory.length + payloadObj.purchaseHistory.length;

    const manifest = {
      schemaVersion: 2,
      appName: 'Athilla - Meu Pequeno Universo',
      createdAtMillis: now,
      babyName: profile.name || 'Athilla',
      encrypted: isEncrypted,
      encryptionSaltB64: salt ? btoa(String.fromCharCode(...salt)) : null,
      payloadEntry,
      payloadSha256,
      mediaSha256: mediaHashes,
      counts: {
        diaries: payloadObj.diaries.length,
        vaccines: payloadObj.vaccines.length,
        totalRecords,
        mediaFiles: mediaRecords.length
      }
    };

    zipEntries.push({
      name: 'manifest.json',
      data: new TextEncoder().encode(JSON.stringify(manifest, null, 2))
    });

    const blob = buildZipBlob(zipEntries);
    const d = new Date(now);
    const pad = (n) => String(n).padStart(2, '0');
    const fileName = `athilla_backup_${d.getFullYear()}${pad(d.getMonth() + 1)}${pad(d.getDate())}_${pad(d.getHours())}${pad(d.getMinutes())}.zip`;

    const historyEntry = {
      timestampMillis: now,
      type: 'BACKUP',
      fileName,
      sizeBytes: blob.size,
      encrypted: isEncrypted,
      recordsCount: totalRecords,
      mediaCount: mediaRecords.length,
      emailTarget: settings.backupEmail || ''
    };
    const nextSettings = {
      ...settings,
      lastBackupMillis: now,
      lastBackupSizeBytes: blob.size,
      backupHistory: [historyEntry, ...(settings.backupHistory || [])].slice(0, 20)
    };
    await setKV('settings', nextSettings);

    return {
      blob,
      fileName,
      sizeBytes: blob.size,
      exceedsEmailLimit: blob.size > 20 * 1024 * 1024,
      encrypted: isEncrypted,
      manifest
    };
  }

  async function inspectBackupFile(file) {
    const buf = await file.arrayBuffer();
    const map = parseZipBytes(buf);
    const manifestBytes = map.get('manifest.json');
    if (!manifestBytes) throw new Error('Arquivo inválido: não é um backup completo do Athilla.');
    const manifest = JSON.parse(new TextDecoder().decode(manifestBytes));

    const payloadBytes = map.get(manifest.payloadEntry);
    if (!payloadBytes) throw new Error('Dados principais ausentes no arquivo ZIP.');
    if (manifest.payloadSha256 && (await sha256Hex(payloadBytes)) !== manifest.payloadSha256) {
      throw new Error('Falha na verificação SHA-256: o backup está corrompido.');
    }
    for (const [k, expected] of Object.entries(manifest.mediaSha256 || {})) {
      const mb = map.get(k);
      if (!mb || (await sha256Hex(mb)) !== expected) {
        throw new Error(`Integridade comprometida na mídia (${k}).`);
      }
    }
    return { manifest, file, sizeBytes: buf.byteLength };
  }

  async function restoreBackupFile(file, password) {
    const { manifest } = await inspectBackupFile(file);
    const buf = await file.arrayBuffer();
    const map = parseZipBytes(buf);

    let key = null;
    if (manifest.encrypted) {
      if (!password) throw new Error('Digite a senha deste backup para restaurar.');
      const saltStr = atob(manifest.encryptionSaltB64);
      const salt = Uint8Array.from(saltStr, (c) => c.charCodeAt(0));
      key = await deriveAesKey(password, salt);
    }

    let payloadBytes = map.get(manifest.payloadEntry);
    if (key) {
      try {
        payloadBytes = await decryptBytes(payloadBytes, key);
      } catch {
        throw new Error('Senha incorreta. Nenhum dado local foi alterado.');
      }
    }
    const payload = JSON.parse(new TextDecoder().decode(payloadBytes));

    // Decrypt all media first before clearing current local data
    const restoredMedia = [];
    for (const meta of (payload.mediaIndex || [])) {
      const entryName = manifest.encrypted ? `media/${meta.id}.enc` : `media/${meta.id}`;
      const raw = map.get(entryName);
      if (!raw) continue;
      const plain = key ? await decryptBytes(raw, key) : raw;
      restoredMedia.push({ ...meta, data: plain.buffer.slice(plain.byteOffset, plain.byteOffset + plain.byteLength) });
    }

    // Clear caches & stores and restore everything atomically
    objectUrlCache.forEach((url) => URL.revokeObjectURL(url));
    objectUrlCache.clear();

    const tableNames = ['media', 'routines', 'diaries', 'albums', 'monthCovers', 'growth', 'health', 'milestones', 'agenda', 'vaccines', 'savings', 'medicationReminders', 'shoppingItems', 'homeInventory', 'purchaseHistory'];
    for (const t of tableNames) await clearStore(t);

    for (const m of restoredMedia) await put('media', m);
    for (const t of tableNames.filter((x) => x !== 'media')) {
      for (const item of (payload[t] || [])) await put(t, item);
    }

    await setKV('profile', payload.profile || defaultProfile());
    const currentSettings = await getKV('settings', defaultSettings());
    const now = Date.now();
    const restoredHistory = {
      timestampMillis: now,
      type: 'RESTORE',
      fileName: file.name || 'backup.zip',
      sizeBytes: buf.byteLength,
      encrypted: Boolean(manifest.encrypted),
      recordsCount: manifest.counts?.totalRecords || 0,
      mediaCount: restoredMedia.length,
      emailTarget: currentSettings.backupEmail || ''
    };
    const mergedSettings = {
      ...currentSettings,
      ...(payload.settings || {}),
      appLockEnabled: currentSettings.appLockEnabled,
      pinHash: currentSettings.pinHash,
      lastRestoreMillis: now,
      backupHistory: [restoredHistory, ...(currentSettings.backupHistory || [])].slice(0, 20)
    };
    await setKV('settings', mergedSettings);

    return { recordsCount: manifest.counts?.totalRecords || 0, mediaCount: restoredMedia.length };
  }

  return {
    ensureInitialized,
    getAll,
    put,
    remove,
    getKV,
    setKV,
    defaultProfile,
    defaultSettings,
    saveMediaFile,
    getMediaObjectUrl,
    deleteMedia,
    inspectStorage,
    hashPin,
    generateCompleteBackup,
    inspectBackupFile,
    restoreBackupFile
  };
})();
