/* AeroControl · Landing: reloj UTC, menú, contadores, revelado y gráficas (datos del servidor) */
(function () {
  'use strict';
  var reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  // Reloj UTC
  var clock = document.getElementById('utc-clock');
  function tick() { if (clock) { clock.textContent = new Date().toISOString().substring(11, 19); } }
  tick(); setInterval(tick, 1000);

  // Menú sólido al hacer scroll
  var nav = document.getElementById('lp-nav');
  function onScroll() { nav.classList.toggle('solid', window.scrollY > 30); }
  window.addEventListener('scroll', onScroll, { passive: true }); onScroll();

  // Contadores animados
  function contar(el) {
    var meta = parseInt(el.getAttribute('data-count'), 10) || 0;
    if (reduce || meta === 0) { el.textContent = meta; return; }
    var ini = performance.now(), dur = 1400;
    (function paso(t) {
      var p = Math.min(1, (t - ini) / dur), e = 1 - Math.pow(1 - p, 3);
      el.textContent = Math.round(meta * e);
      if (p < 1) { requestAnimationFrame(paso); }
    })(ini);
  }

  // Revelado al entrar en pantalla
  var io = 'IntersectionObserver' in window ? new IntersectionObserver(function (es) {
    es.forEach(function (e) {
      if (!e.isIntersecting) { return; }
      e.target.classList.add('in');
      e.target.querySelectorAll('[data-count]').forEach(contar);
      io.unobserve(e.target);
    });
  }, { threshold: .15 }) : null;
  document.querySelectorAll('.rv, .stats-band').forEach(function (n) {
    if (io) { io.observe(n); } else { n.classList.add('in'); n.querySelectorAll('[data-count]').forEach(contar); }
  });

  // Gráficas
  if (!window.Chart || !window.AERO) { return; }
  var D = window.AERO;
  Chart.defaults.font.family = "'Plus Jakarta Sans', system-ui, sans-serif";
  Chart.defaults.color = '#5b6b82';
  Chart.defaults.animation = reduce ? false : { duration: 1100, easing: 'easeOutQuart' };
  Chart.defaults.plugins.tooltip.backgroundColor = '#071a33';
  Chart.defaults.plugins.tooltip.cornerRadius = 10;
  Chart.defaults.plugins.legend.labels.usePointStyle = true;
  var COL = { 'Programados': '#1769e0', 'En validación': '#f59e0b', 'Retenidos': '#dc2626', 'Aprobados': '#16a34a', 'Cancelados': '#cbd5e1', 'Vigentes': '#16a34a', 'Por vencer': '#f59e0b', 'Vencidas': '#dc2626' };

  function vacio(canvas, hay) {
    var previo = canvas.parentNode.querySelector('.chart-empty-lp');
    if (previo) { previo.remove(); }
    canvas.style.display = 'block';
    if (hay) { return false; }
    var p = document.createElement('div');
    p.className = 'chart-empty-lp text-center text-secondary small position-absolute top-50 start-50 translate-middle';
    p.textContent = 'Sin registros todavía';
    canvas.parentNode.appendChild(p); canvas.style.display = 'none'; return true;
  }
  function suma(a) { return a.reduce(function (x, y) { return x + y; }, 0); }

  var c1 = document.getElementById('c-semana');
  if (c1 && !vacio(c1, suma(D.semana.valores) > 0)) {
    new Chart(c1, { type: 'bar', data: { labels: D.semana.labels, datasets: [{ label: 'Vuelos', data: D.semana.valores, backgroundColor: '#1769e0', borderRadius: 8 }] },
      options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } }, scales: { y: { beginAtZero: true, ticks: { precision: 0 }, grid: { color: '#eef2f8' } }, x: { grid: { display: false } } } } });
  }
  function rosca(id, d) {
    var c = document.getElementById(id);
    if (!c || vacio(c, suma(d.valores) > 0)) { return; }
    new Chart(c, { type: 'doughnut', data: { labels: d.labels, datasets: [{ data: d.valores, backgroundColor: d.labels.map(function (l) { return COL[l] || '#94a3b8'; }), borderWidth: 3, borderColor: '#fff', hoverOffset: 8 }] },
      options: { responsive: true, maintainAspectRatio: false, cutout: '64%', plugins: { legend: { position: 'bottom', labels: { boxWidth: 8, font: { size: 11 } } } } } });
  }
  rosca('c-estados', D.estados); rosca('c-lic', D.licencias);
})();
