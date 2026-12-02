/* AeroControl · Radar de vuelos (Leaflet). Aeropuertos y vuelos vienen de /api/seguimiento/mapa. */
(function () {
  'use strict';
  var wrap = document.querySelector('.radar-wrap');
  if (!wrap || !window.L) { return; }

  var map = L.map('radar', { zoomControl: true, worldCopyJump: false }).setView([5.2, -74.5], 6);
  window.acRadar = map;
  L.tileLayer('https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png', {
    attribution: '&copy; OpenStreetMap &copy; CARTO', subdomains: 'abcd', maxZoom: 12
  }).addTo(map);

  var capaAp = L.layerGroup().addTo(map), capaRutas = L.layerGroup().addTo(map), capaAviones = L.layerGroup().addTo(map);
  var aeropuertos = {}, vuelos = [], marcadores = {};

  function color(v) {
    if (v.retenido) { return '#dc2626'; }
    if (v.estado === 'APROBADO') { return '#16a34a'; }
    if (v.estado === 'EN_VALIDACION') { return '#f59e0b'; }
    return '#1769e0';
  }
  function rumbo(a, b) {
    var y = Math.sin((b.lon - a.lon) * Math.PI / 180) * Math.cos(b.lat * Math.PI / 180);
    var x = Math.cos(a.lat * Math.PI / 180) * Math.sin(b.lat * Math.PI / 180) -
            Math.sin(a.lat * Math.PI / 180) * Math.cos(b.lat * Math.PI / 180) * Math.cos((b.lon - a.lon) * Math.PI / 180);
    return (Math.atan2(y, x) * 180 / Math.PI + 360) % 360;
  }
  function esc(t) { var d = document.createElement('div'); d.textContent = t; return d.innerHTML; }
  function progreso(v, ahora) { return Math.max(0, Math.min(1, (ahora - v.salidaMs) / (v.llegadaMs - v.salidaMs))); }

  function dibujar(datos) {
    capaAp.clearLayers(); capaRutas.clearLayers(); capaAviones.clearLayers(); marcadores = {};
    aeropuertos = {};
    datos.aeropuertos.forEach(function (a) {
      aeropuertos[a.codigo] = a;
      L.marker([a.lat, a.lon], { icon: L.divIcon({ className: '', html: '<div class="ap-dot"></div>', iconSize: [14, 14], iconAnchor: [7, 7] }) })
        .bindTooltip(a.codigo, { permanent: true, direction: 'right', offset: [10, 0], className: 'ap-label' })
        .bindPopup('<strong>' + esc(a.codigo) + '</strong><br>' + esc(a.nombre) + '<br>' + esc(a.ciudad))
        .addTo(capaAp);
    });
    vuelos = datos.vuelos.filter(function (v) { return aeropuertos[v.origen] && aeropuertos[v.destino]; });
    vuelos.forEach(function (v) {
      var o = aeropuertos[v.origen], d = aeropuertos[v.destino];
      L.polyline([[o.lat, o.lon], [d.lat, d.lon]], { color: color(v), weight: 2, opacity: .7, dashArray: v.estado === 'APROBADO' ? null : '6 8' })
        .bindPopup('<strong>' + esc(v.codigo) + '</strong> · ' + esc(v.origen) + ' → ' + esc(v.destino) + '<br>' + esc(v.fase))
        .addTo(capaRutas);
      var cuerpo = '<strong>' + esc(v.codigo) + '</strong><br>' + esc(v.origen) + ' → ' + esc(v.destino) + '<br>Estado: ' + esc(v.fase);
      var m = L.marker([o.lat, o.lon], {
        icon: L.divIcon({ className: 'plane-icon', html: '<i class="bi bi-airplane-fill" style="color:' + color(v) + '"></i>', iconSize: [24, 24], iconAnchor: [12, 12] })
      }).bindPopup(cuerpo).addTo(capaAviones);
      marcadores[v.codigo] = { m: m, v: v, rot: rumbo(o, d) - 90 };
    });
    mover();
    if (datos.aeropuertos.length) {
      map.fitBounds(L.latLngBounds(datos.aeropuertos.map(function (a) { return [a.lat, a.lon]; })), { padding: [40, 40] });
    }
  }

  // Posición interpolada entre origen y destino según la hora UTC actual
  function mover() {
    var ahora = Date.now();
    Object.keys(marcadores).forEach(function (k) {
      var x = marcadores[k], v = x.v, o = aeropuertos[v.origen], d = aeropuertos[v.destino];
      var p = progreso(v, ahora);
      x.m.setLatLng([o.lat + (d.lat - o.lat) * p, o.lon + (d.lon - o.lon) * p]);
      var i = x.m.getElement() && x.m.getElement().querySelector('i');
      if (i) { i.style.transform = 'rotate(' + x.rot + 'deg)'; }
      x.m.setOpacity(p >= 1 ? 0.55 : 1);
    });
  }

  function cargar() {
    fetch(wrap.dataset.api, { credentials: 'same-origin' })
      .then(function (r) { if (r.redirected || !r.ok) { throw new Error('sesión'); } return r.json(); })
      .then(dibujar)
      .catch(function () { /* la página se recarga sola; si la sesión expiró irá al login */ });
  }
  cargar();
  setInterval(mover, 5000);
  setInterval(cargar, 60000);
})();
