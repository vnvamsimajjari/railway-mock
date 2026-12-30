// Cache only this public, static information page. Do not cache the application,
// Vaadin requests, exam pages, API responses, media, or personal data.
const CACHE = 'railmock-offline-info-v1';
const OFFLINE = '/railmock-offline.html';
self.addEventListener('install', event => {
  event.waitUntil(caches.open(CACHE).then(cache => cache.add(OFFLINE)).then(() => self.skipWaiting()));
});
self.addEventListener('activate', event => {
  event.waitUntil(caches.keys().then(keys => Promise.all(
    keys.filter(key => key.startsWith('railmock-offline-info-') && key !== CACHE).map(key => caches.delete(key))
  )).then(() => self.clients.claim()));
});
self.addEventListener('fetch', event => {
  const request = event.request, url = new URL(request.url);
  if (request.method !== 'GET' || url.origin !== self.location.origin || url.search || url.hash) return;
  if (url.pathname === OFFLINE) {
    event.respondWith(fetch(request).catch(() => caches.match(OFFLINE)));
  } else if (request.mode === 'navigate' && url.pathname === '/') {
    event.respondWith(fetch(request).catch(() => caches.match(OFFLINE)));
  }
});
