const CACHE_NAME = 'athilla-universe-v6';
const CORE_ASSETS = [
  '/',
  '/index.html',
  '/styles.css',
  '/db.js',
  '/app.js',
  '/manifest.json',
  '/assets/img_athilla_header_clean.png',
  '/assets/img_diary_header_clean.png',
  '/assets/img_athilla_icon_1798504016496.jpg',
  '/assets/ic_ref_calendar_heart.png',
  '/assets/ic_ref_cake.png',
  '/assets/ic_ref_diary_camera.png',
  '/assets/ic_ref_growth_chart.png',
  '/assets/ic_ref_health_heart.png',
  '/assets/ic_ref_bottle.png',
  '/assets/ic_ref_footprints.png',
  '/assets/ic_ref_agenda_cal.png',
  '/assets/ic_ref_sun.png',
  '/assets/ic_ref_sleep_moon.png',
  '/assets/ic_ref_diaper.png',
  '/assets/ic_ref_bathtub.png',
  '/assets/ic_ref_medicine.png',
  '/assets/ic_ref_vaccines.png',
  '/assets/ic_ref_savings.png',
  '/assets/ic_ref_profile.png',
  '/assets/ic_diary_cat_photos.png',
  '/assets/ic_diary_cat_moments.png',
  '/assets/ic_diary_cat_firsts.png',
  '/assets/ic_diary_cat_dates.png',
  '/assets/ic_diary_cat_videos.png',
  '/assets/ic_diary_cat_notes.png',
  '/assets/ic_diary_memories_stack.png',
  '/assets/ic_diary_blue_camera.png',
  '/assets/ic_diary_cal_star.png',
  '/sounds/sound_sininho.wav',
  '/sounds/sound_estrelinha.wav',
  '/sounds/sound_caixinha.wav',
  '/sounds/sound_classico.wav'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(CORE_ASSETS)).then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
    ).then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  if (event.request.method !== 'GET') return;
  event.respondWith(
    caches.match(event.request).then((cached) => {
      if (cached) return cached;
      return fetch(event.request)
        .then((res) => {
          if (res && res.status === 200 && res.type === 'basic') {
            const clone = res.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(event.request, clone));
          }
          return res;
        })
        .catch(() => caches.match('/index.html'));
    })
  );
});
