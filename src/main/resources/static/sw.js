/* =====================================================
   Herbit — Service Worker
   Permite uso offline y carga más rápida en celulares
   ===================================================== */

const CACHE_NAME = 'herbit-v1';

// Recursos que se cachean en la instalación
const STATIC_ASSETS = [
  '/css/herbit.css',
  '/images/herbit-icon.svg',
  '/manifest.json'
];

// ── Instalación: cachea los estáticos ───────────────
self.addEventListener('install', event => {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then(cache => cache.addAll(STATIC_ASSETS))
      .then(() => self.skipWaiting())
  );
});

// ── Activación: limpia caches viejos ────────────────
self.addEventListener('activate', event => {
  event.waitUntil(
    caches.keys().then(keys =>
      Promise.all(
        keys.filter(k => k !== CACHE_NAME).map(k => caches.delete(k))
      )
    ).then(() => self.clients.claim())
  );
});

// ── Fetch: Network-first para páginas, cache-first para estáticos ──
self.addEventListener('fetch', event => {
  const url = new URL(event.request.url);

  // Solo manejar solicitudes del mismo origen
  if (url.origin !== self.location.origin) return;

  // Para CSS, imágenes y manifest: cache-first
  if (url.pathname.startsWith('/css/') ||
      url.pathname.startsWith('/images/') ||
      url.pathname === '/manifest.json') {
    event.respondWith(
      caches.match(event.request).then(cached =>
        cached || fetch(event.request).then(response => {
          const clone = response.clone();
          caches.open(CACHE_NAME).then(c => c.put(event.request, clone));
          return response;
        })
      )
    );
    return;
  }

  // Para páginas HTML: network-first (siempre datos frescos del servidor)
  event.respondWith(
    fetch(event.request).catch(() =>
      caches.match(event.request)
    )
  );
});
