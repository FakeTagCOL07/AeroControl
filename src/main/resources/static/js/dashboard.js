/* AeroControl · gráficas (Chart.js) y calendario. Todo viene de /api/*; nada está inventado. */
(function () {
  'use strict';
  var root = document.getElementById('stats-root');

  var COLORES = {
    'Programados': '#1769e0', 'En validación': '#f59e0b', 'Aprobados': '#16a34a', 'En vuelo': '#0ea5e9',
    'Aterrizados': '#64748b', 'Retenidos': '#dc2626', 'Cancelados': '#cbd5e1',
    'Vigentes': '#16a34a', 'Por vencer': '#f59e0b', 'Vencidas': '#dc2626', 'Sin validar': '#94a3b8'
  };
  var charts = {};

  function el(id) { return document.getElementById(id); }
  function suma(a) { return (a || []).reduce(function (x, y) { return x + y; }, 0); }
  function empty(id, vacio) { var e = el('empty-' + id); if (e) { e.classList.toggle('show', vacio); } }
  function delta(node, pct, textoSin) {
    if (!node) { return; }
    node.className = 'delta ' + (pct == null ? 'flat' : pct > 0 ? 'up' : pct < 0 ? 'down' : 'flat');
    node.textContent = pct == null ? (textoSin || 'sin comparación')
      : (pct > 0 ? '▲ +' : pct < 0 ? '▼ ' : '= ') + pct + '%';
  }
  function draw(id, config) {
    var canvas = el('chart-' + id);
    if (!canvas || !window.Chart) { return; }
    config.type = config.type || 'bar'; // Mixed charts use bar as the base type; datasets retain their own types.
    config.options = Object.assign({ responsive: true, maintainAspectRatio: false }, config.options || {});
    if (charts[id]) {
      charts[id].data = config.data;
      charts[id].options = config.options;
      charts[id].update();
    } else {
      var existing = Chart.getChart(canvas);
      if (existing) { existing.destroy(); }
      charts[id] = new Chart(canvas, config);
    }
  }

  if (window.Chart) {
    Chart.defaults.font.family = "'Plus Jakarta Sans', system-ui, sans-serif";
    Chart.defaults.color = '#64748b';
    Chart.defaults.animation = { duration: 900, easing: 'easeOutQuart' };
    Chart.defaults.plugins.tooltip.backgroundColor = '#071a33';
    Chart.defaults.plugins.tooltip.padding = 10;
    Chart.defaults.plugins.tooltip.cornerRadius = 10;
    Chart.defaults.plugins.legend.labels.usePointStyle = true;
  }

  // Texto central de las rosquillas
  var centro = {
    id: 'centro',
    afterDraw: function (c, a, o) {
      if (!o || !o.texto) { return; }
      var ctx = c.ctx, a0 = c.chartArea, x = (a0.left + a0.right) / 2, y = (a0.top + a0.bottom) / 2;
      ctx.save(); ctx.textAlign = 'center'; ctx.textBaseline = 'middle';
      ctx.fillStyle = '#14243d'; ctx.font = '800 26px "Plus Jakarta Sans", sans-serif'; ctx.fillText(o.texto, x, y - 6);
      ctx.fillStyle = '#64748b'; ctx.font = '600 11px "Plus Jakarta Sans", sans-serif'; ctx.fillText(o.sub || '', x, y + 16);
      ctx.restore();
    }
  };

  function rosquilla(id, labels, valores, texto, sub) {
    var total = suma(valores);
    empty(id, total === 0);
    draw(id, {
      type: 'doughnut',
      plugins: [centro],
      data: { labels: labels, datasets: [{ data: valores, backgroundColor: labels.map(function (l) { return COLORES[l] || '#94a3b8'; }), borderWidth: 3, borderColor: '#fff', hoverOffset: 8 }] },
      options: {
        maintainAspectRatio: false, cutout: '68%',
        plugins: {
          centro: { texto: texto, sub: sub },
          legend: { position: 'bottom' },
          tooltip: { callbacks: { label: function (c) { var p = total ? Math.round(c.raw * 100 / total) : 0; return ' ' + c.label + ': ' + c.raw + ' (' + p + '%)'; } } }
        }
      }
    });
  }

  function pintar(d) {
    var up = el('stats-updated'); if (up) { up.textContent = d.generado; }
    var err = el('stats-error'); if (err) { err.classList.add('d-none'); }

    // KPIs
    var v = d.vuelos, rend = d.rendimiento;
    if (el('kpi-vuelos')) {
      el('kpi-vuelos').textContent = v.totalActual;
      delta(el('kpi-vuelos-delta'), v.variacion, 'sin periodo previo');
      el('kpi-aprobados').textContent = rend.actual.aprobados + '%';
      delta(el('kpi-aprobados-delta'), rend.anterior.total ? Math.round((rend.actual.aprobados - rend.anterior.aprobados) * 10) / 10 : null, 'sin periodo previo');
    }
    el('kpi-licencias').textContent = d.licencias.cumplimiento + '%';
    el('kpi-licencias-sub').textContent = d.licencias.total + ' licencias';
    el('kpi-aptos').textContent = d.kpis.aptosPct + '%';
    el('kpi-aptos-sub').textContent = d.kpis.tripulantesAptos + ' de ' + d.kpis.tripulantes;

    // Vuelos por periodo
    if (el('chart-vuelos')) {
      empty('vuelos', v.totalActual === 0 && v.totalAnterior === 0);
      delta(el('vuelos-delta'), v.variacion, 'sin periodo previo');
      el('vuelos-sub').textContent = v.nombreActual + ': ' + v.totalActual + ' · ' + v.nombreAnterior + ': ' + v.totalAnterior;
      draw('vuelos', {
        data: {
          labels: v.labels,
          datasets: [
            { type: 'bar', label: v.nombreActual, data: v.actual, backgroundColor: '#1769e0', borderRadius: 8, order: 2 },
            { type: 'line', label: v.nombreAnterior, data: v.anterior, borderColor: '#94a3b8', borderDash: [6, 5], pointRadius: 3, tension: .35, order: 1 }
          ]
        },
        options: {
          maintainAspectRatio: false, interaction: { mode: 'index', intersect: false },
          scales: { y: { beginAtZero: true, ticks: { precision: 0 }, grid: { color: '#eef2f8' } }, x: { grid: { display: false } } }
        }
      });
    }

    // Estados
    rosquilla('estados', d.estados.labels, d.estados.valores, String(d.estados.total), 'vuelos');

    // Rendimiento (periodo actual vs anterior)
    if (el('chart-rend')) {
      empty('rend', rend.actual.total === 0 && rend.anterior.total === 0);
      el('rend-sub').textContent = rend.actual.total + ' vuelos en ' + rend.nombreActual.toLowerCase();
      draw('rend', {
        type: 'bar',
        data: {
          labels: ['Aprobados', 'Completados', 'Retenidos'],
          datasets: [
            { label: rend.nombreActual, data: [rend.actual.aprobados, rend.actual.completados, rend.actual.retenidos], backgroundColor: ['#16a34a', '#0ea5e9', '#dc2626'], borderRadius: 8 },
            { label: rend.nombreAnterior, data: [rend.anterior.aprobados, rend.anterior.completados, rend.anterior.retenidos], backgroundColor: '#cbd5e1', borderRadius: 8 }
          ]
        },
        options: {
          maintainAspectRatio: false,
          scales: { y: { beginAtZero: true, max: 100, ticks: { callback: function (x) { return x + '%'; } }, grid: { color: '#eef2f8' } }, x: { grid: { display: false } } },
          plugins: { tooltip: { callbacks: { label: function (c) { return ' ' + c.dataset.label + ': ' + c.raw + '%'; } } } }
        }
      });
    }

    // Licencias
    if (el('chart-lic')) { rosquilla('lic', d.licencias.labels, d.licencias.valores, d.licencias.cumplimiento + '%', 'vigentes'); }

    // Usuarios por rol (admin)
    if (el('chart-roles') && d.usuariosPorRol) {
      var tot = suma(d.usuariosPorRol.valores);
      empty('roles', tot === 0);
      draw('roles', {
        type: 'polarArea',
        data: { labels: d.usuariosPorRol.labels, datasets: [{ data: d.usuariosPorRol.valores, backgroundColor: ['#071a33cc', '#1769e0cc', '#0ea5e9cc', '#16a34acc', '#f59e0bcc'] }] },
        options: { maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } }, scales: { r: { ticks: { precision: 0, backdropColor: 'transparent' } } } }
      });
    }

    // Horas de vuelo
    if (el('chart-horas')) {
      var h = d.horas;
      empty('horas', suma(h.horas365) === 0);
      draw('horas', {
        data: {
          labels: h.labels,
          datasets: [
            { type: 'bar', label: 'Últimos 28 días (h)', data: h.horas28, backgroundColor: '#1769e0', borderRadius: 8, yAxisID: 'y' },
            { type: 'bar', label: 'Últimos 365 días (h)', data: h.horas365, backgroundColor: '#7dd3fc', borderRadius: 8, yAxisID: 'y1' },
            { type: 'line', label: 'Límite 28 días (' + h.limite28 + ' h)', data: h.labels.map(function () { return h.limite28; }), borderColor: '#dc2626', borderDash: [6, 5], pointRadius: 0, yAxisID: 'y' }
          ]
        },
        options: {
          maintainAspectRatio: false, interaction: { mode: 'index', intersect: false },
          scales: {
            y: { beginAtZero: true, suggestedMax: h.limite28, title: { display: true, text: '28 días' }, grid: { color: '#eef2f8' } },
            y1: { beginAtZero: true, suggestedMax: h.limite365, position: 'right', title: { display: true, text: '365 días' }, grid: { display: false } },
            x: { grid: { display: false } }
          }
        }
      });
    }

    // Clima
    if (el('chart-clima')) {
      var c = d.clima;
      empty('clima', c.length === 0);
      draw('clima', {
        data: {
          labels: c.map(function (x) { return x.codigo; }),
          datasets: [
            { type: 'bar', label: 'Viento (km/h)', data: c.map(function (x) { return x.viento; }), backgroundColor: c.map(function (x) { return x.apto ? '#1769e0' : '#dc2626'; }), borderRadius: 8, yAxisID: 'y' },
            { type: 'line', label: 'Temperatura (°C)', data: c.map(function (x) { return x.temperatura; }), borderColor: '#f59e0b', backgroundColor: '#f59e0b', pointRadius: 4, tension: .3, yAxisID: 'y1' }
          ]
        },
        options: {
          maintainAspectRatio: false,
          scales: { y: { beginAtZero: true, title: { display: true, text: 'km/h' }, grid: { color: '#eef2f8' } }, y1: { position: 'right', title: { display: true, text: '°C' }, grid: { display: false } }, x: { grid: { display: false } } },
          plugins: { tooltip: { callbacks: { afterBody: function (items) { var x = c[items[0].dataIndex]; return x.condicion + ' · vis. ' + x.visibilidad + ' km · ' + (x.apto ? 'APTO' : 'NO APTO'); } } } }
        }
      });
    }

    // Tarjetas de clima (despachador)
    var wx = el('wx-tiles');
    if (wx) {
      wx.textContent = '';
      d.clima.forEach(function (x) {
        var col = document.createElement('div'); col.className = 'col-6 col-lg-3 col-xl';
        var card = document.createElement('div'); card.className = 'aero-card p-3 h-100';
        card.style.borderTop = '4px solid ' + (x.apto ? '#16a34a' : '#dc2626');
        var t = document.createElement('div'); t.className = 'fw-bold'; t.textContent = x.codigo + ' · ' + x.ciudad;
        var s = document.createElement('div'); s.className = 'small text-secondary';
        s.textContent = x.condicion + ' · ' + (x.temperatura != null ? x.temperatura + ' °C · ' : '') + x.viento + ' km/h · vis. ' + x.visibilidad + ' km';
        var b = document.createElement('span'); b.className = 'badge mt-2 ' + (x.apto ? 'text-bg-success' : 'text-bg-danger'); b.textContent = x.apto ? 'Apto' : 'No apto';
        card.appendChild(t); card.appendChild(s); card.appendChild(b); col.appendChild(card); wx.appendChild(col);
      });
    }

    // Alertas
    var feed = el('alert-feed');
    if (feed) {
      feed.textContent = '';
      var cnt = el('alert-count');
      if (cnt) { cnt.textContent = d.alertas.length; cnt.classList.toggle('d-none', d.alertas.length === 0); }
      if (!d.alertas.length) {
        var ok = document.createElement('div'); ok.className = 'alert-empty';
        ok.innerHTML = '<i class="bi bi-shield-check"></i>Sin alertas. Todo en orden.';
        feed.appendChild(ok);
      }
      d.alertas.forEach(function (a) {
        var item = document.createElement(a.enlace ? 'a' : 'div');
        item.className = 'alert-item ' + a.nivel;
        if (a.enlace) { item.href = a.enlace; }
        var ic = document.createElement('div'); ic.className = 'ic';
        var i = document.createElement('i'); i.className = 'bi bi-' + a.icono; ic.appendChild(i);
        var tx = document.createElement('div');
        var t = document.createElement('div'); t.className = 't'; t.textContent = a.titulo;
        var dd = document.createElement('div'); dd.className = 'd'; dd.textContent = a.detalle;
        tx.appendChild(t); tx.appendChild(dd); item.appendChild(ic); item.appendChild(tx); feed.appendChild(item);
      });
    }
  }

  function error(msg) {
    var e = el('stats-error'); if (!e) { return; }
    e.querySelector('span').textContent = msg; e.classList.remove('d-none');
  }

  if (root) {
    var periodo = sessionStorage.getItem('ac-periodo') || 'semana';
    var botones = root.querySelectorAll('[data-periodo]');
    function marcar() { botones.forEach(function (b) { b.classList.toggle('active', b.dataset.periodo === periodo); }); }
    function cargar() {
      fetch(root.dataset.api + '?periodo=' + periodo, { credentials: 'same-origin', headers: { Accept: 'application/json' } })
        .then(function (r) {
          if (r.redirected || !r.ok) { throw new Error('Tu sesión expiró o no se pudieron consultar los datos. Vuelve a iniciar sesión.'); }
          return r.json();
        })
        .then(pintar)
        .catch(function (e) { error(e.message); });
    }
    botones.forEach(function (b) {
      b.addEventListener('click', function () { periodo = b.dataset.periodo; sessionStorage.setItem('ac-periodo', periodo); marcar(); cargar(); });
    });
    var rf = el('stats-refresh'); if (rf) { rf.addEventListener('click', cargar); }
    marcar(); cargar();
    setInterval(cargar, 60000);
    document.addEventListener('visibilitychange', function () { if (!document.hidden) { cargar(); } });
  }

  // Checklist del despachador
  var chks = document.querySelectorAll('.chk');
  if (chks.length) {
    var prog = el('check-progress');
    chks.forEach(function (c) { c.addEventListener('change', function () {
      prog.textContent = document.querySelectorAll('.chk:checked').length + ' de ' + chks.length + ' completados';
    }); });
  }

  // Calendario interactivo del planificador
  var cal = el('cal-root');
  if (cal) {
    var mes = null;
    var DOW = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom'];
    function mover(delta) {
      var p = (mes || new Date().toISOString().substring(0, 7)).split('-');
      var d = new Date(Number(p[0]), Number(p[1]) - 1 + delta, 1);
      mes = d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0');
      cargarCal();
    }
    function cargarCal() {
      fetch(cal.dataset.api + (mes ? '?mes=' + mes : ''), { credentials: 'same-origin' })
        .then(function (r) { if (r.redirected || !r.ok) { throw new Error('sesión'); } return r.json(); })
        .then(function (c) {
          mes = c.mes; el('cal-title').textContent = c.titulo;
          var g = el('cal-grid'); g.textContent = '';
          DOW.forEach(function (n) { var h = document.createElement('div'); h.className = 'cal-dow'; h.textContent = n; g.appendChild(h); });
          for (var i = 1; i < c.primerDia; i++) { var v = document.createElement('div'); v.className = 'cal-day out'; g.appendChild(v); }
          for (var dia = 1; dia <= c.diasMes; dia++) {
            var cell = document.createElement('div'); cell.className = 'cal-day' + (dia === c.hoy ? ' today' : '');
            var n = document.createElement('span'); n.className = 'n'; n.textContent = dia; cell.appendChild(n);
            var lista = c.vuelos.filter(function (f) { return f.dia === dia; });
            lista.slice(0, 3).forEach(function (f) {
              var a = document.createElement('a'); a.className = 'cal-chip ' + f.estado;
              a.href = cal.dataset.base + '/' + f.id; a.title = f.codigo + ' ' + f.ruta + ' · ' + f.fase + ' · ' + f.hora + ' UTC';
              a.textContent = f.hora + ' ' + f.codigo; cell.appendChild(a);
            });
            if (lista.length > 3) { var m = document.createElement('div'); m.className = 'cal-more'; m.textContent = '+' + (lista.length - 3) + ' más'; cell.appendChild(m); }
            g.appendChild(cell);
          }
        }).catch(function () { el('cal-title').textContent = 'No se pudo cargar el calendario'; });
    }
    el('cal-prev').addEventListener('click', function () { mover(-1); });
    el('cal-next').addEventListener('click', function () { mover(1); });
    cargarCal();
  }
})();
