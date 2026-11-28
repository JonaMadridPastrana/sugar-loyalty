const CACHE_NAME = 'sugar-pop-pwa-v8';
const STATIC_ASSETS = [
  '/manifest-v5.json',
  '/apple-touch-icon.png',
  '/icon-192-v5.png',
  '/icon-512-v5.png',
  '/sugar-icon.svg',
  '/LogoBlanco.PNG',
  '/FondoRegistro.jpg',
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => {
      return cache.addAll(STATIC_ASSETS);
    })
  );
  self.skipWaiting();
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((cacheNames) =>
      Promise.all(
        cacheNames
          .filter((name) => name !== CACHE_NAME)
          .map((name) => caches.delete(name))
      )
    )
  );
  self.clients.claim();
});

self.addEventListener('fetch', (event) => {
  const { request } = event;
  if (request.method !== 'GET') return;

  if (request.url.includes('/api/')) {
    event.respondWith(fetch(request));
    return;
  }

  // Network-First para evitar que iOS Safari sirva un index.html viejo tras actualizar despliegues
  event.respondWith(
    fetch(request)
      .then((networkResponse) => {
        const contentType = networkResponse.headers.get('content-type') || '';
        const isAssetJsOrCss =
          request.url.endsWith('.js') || request.url.endsWith('.css');

        // Nunca guardar en caché si un archivo .js/.css devolvió HTML por error
        if (
          networkResponse &&
          networkResponse.status === 200 &&
          !(isAssetJsOrCss && contentType.includes('text/html'))
        ) {
          const responseClone = networkResponse.clone();
          caches.open(CACHE_NAME).then((cache) => {
            cache.put(request, responseClone);
          });
        }
        return networkResponse;
      })
      .catch(() => caches.match(request))
  );
});

// ─────────────────────────────────────────────────────────────────────────────
// 1. ANTENA RECEPTORA DE NOTIFICACIONES PUSH (Android & iOS 16.4+)
// ─────────────────────────────────────────────────────────────────────────────
self.addEventListener('push', (event) => {
  let data = {
    title: '🧁 Sugar Pop Repostería',
    body: '¡Tienes una nueva actualización en tu tarjeta de lealtad!',
    icon: '/icon-192-v5.png',
    badge: '/icon-192-v5.png',
    url: '/'
  };

  // Si nuestro backend Spring Boot envió el título y mensaje que escribiste en el POS, los usamos
  if (event.data) {
    try {
      const payload = event.data.json();
      data = { ...data, ...payload };
    } catch (e) {
      data.body = event.data.text();
    }
  }

  const options = {
    body: data.body,
    icon: data.icon || '/icon-192-v5.png',
    badge: data.badge || '/icon-192-v5.png',
    vibrate: [200, 100, 200],
    data: {
      url: data.url || '/'
    }
  };

  event.waitUntil(
    self.registration.showNotification(data.title, options)
  );
});

// ─────────────────────────────────────────────────────────────────────────────
// 2. ACCIÓN CUANDO EL CLIENTE TOCA LA NOTIFICACIÓN EN SU CELULAR
// ─────────────────────────────────────────────────────────────────────────────
self.addEventListener('notificationclick', (event) => {
  event.notification.close();

  const urlDestino = (event.notification.data && event.notification.data.url) || '/';

  event.waitUntil(
    clients.matchAll({ type: 'window', includeUncontrolled: true }).then((windowClients) => {
      for (const client of windowClients) {
        if (client.url.includes(self.location.origin) && 'focus' in client) {
          return client.focus();
        }
      }
      if (clients.openWindow) {
        return clients.openWindow(urlDestino);
      }
    })
  );
});