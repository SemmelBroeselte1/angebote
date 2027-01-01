const CACHE = "angebote-v315";
const ASSETS = ['games/worms-of-the-sky.html','games/wurm-imperium.html','games/wurm-gott.html','games/wurm-arena.html','games/mahjong.html','games/baum-wurm.html','games/burg-wuermer.html','games/becher-wuermer.html','games/wurm-rettung.html','games/suessigkeiten-tausch.html','games/blasen-werfer.html','games/sandwurm-orbit.html','games/gluecks-slots.html','games/wallachen.html','games/schafkopf.html','games/wurm-lauf.html','games/farb-sortierer.html','games/wurm-minigolf.html','games/papierflieger-wurf.html','games/wurm-bus-out.html','games/wurm-tower-defense.html','games/wurm-labyrinth.html','games/mauer-quest.html','games/stapel-turm.html','games/wurm-weltall.html','games/ball-shooter.html',
  "./",
  "./index.html",
  "./supermarkt.html", "./games.html", "./info.html", "./rezepte.html", "./landkreis.html",
  "./games/hausbau.html", "./games/vogel-schleuder.html", "./games/handball.html", "./games/wasserpistolen-shooter.html", "./games/haeuser-malen.html", "./games/geschenke-regen.html", "./games/3d-bilder.html", "./games/kopfrechnen-duell.html", "./games/history-explorer.html", "./games/wuermer-duell.html", "./games/brick-stacker.html", "./games/physik-labor.html", "./games/3d-bauwerke.html", "./games/stromkreis.html", "./games/brettspiele.html", "./games/jumpy.html", "./games/ball-retter.html", "./games/klavier.html", "./games/spur-halter.html",
  "./manifest.webmanifest",
  "./icons/icon-192.png",
  "./icons/icon-512.png",
  "./icons/maskable-512.png",
  "./icons/apple-touch-icon.png"
];

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches.open(CACHE).then((cache) => cache.addAll(ASSETS)).then(() => self.skipWaiting())
  );
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k))))
      .then(() => self.clients.claim())
  );
});

self.addEventListener("fetch", (event) => {
  if (event.request.method !== "GET") return;
  event.respondWith(
    fetch(event.request)
      .then((response) => {
        const copy = response.clone();
        caches.open(CACHE).then((cache) => cache.put(event.request, copy));
        return response;
      })
      .catch(() => caches.match(event.request, { ignoreSearch: true })
        .then((cached) => cached || caches.match("./index.html")))
  );
});
