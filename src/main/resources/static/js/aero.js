(function () {
  // Reloj UTC en la barra superior
  const clock = document.getElementById('utc-clock');
  if (clock) {
    const tick = () => { clock.textContent = new Date().toISOString().substring(11, 19) + ' UTC'; };
    tick();
    setInterval(tick, 1000);
  }

  // Fecha larga en el panel principal
  const fecha = document.getElementById('hero-date');
  if (fecha) {
    fecha.textContent = new Date().toLocaleDateString('es-CO', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
  }

  // Menú lateral en móviles
  const toggle = document.getElementById('nav-toggle');
  if (toggle) {
    toggle.addEventListener('click', () => document.body.classList.toggle('nav-open'));
    document.addEventListener('click', (e) => {
      if (document.body.classList.contains('nav-open') && !e.target.closest('.aero-sidebar') && !e.target.closest('#nav-toggle')) {
        document.body.classList.remove('nav-open');
      }
    });
  }

  // Contadores animados en las tarjetas
  document.querySelectorAll('[data-count]').forEach(function (el) {
    const fin = parseInt(el.dataset.count, 10);
    if (isNaN(fin) || fin <= 0) { return; }
    const dur = 900, t0 = performance.now();
    (function paso(t) {
      const p = Math.min((t - t0) / dur, 1);
      el.textContent = Math.round(fin * (1 - Math.pow(1 - p, 3)));
      if (p < 1) { requestAnimationFrame(paso); }
    })(t0);
  });

  // Aparición suave al hacer scroll
  const items = document.querySelectorAll('.aero-card, .quick-link');
  if ('IntersectionObserver' in window) {
    const io = new IntersectionObserver(function (entries) {
      entries.forEach(function (en) { if (en.isIntersecting) { en.target.classList.add('in'); io.unobserve(en.target); } });
    }, { threshold: 0.05 });
    items.forEach(function (el, i) { el.classList.add('reveal'); el.style.transitionDelay = Math.min(i * 40, 240) + 'ms'; io.observe(el); });
  }

  // Las alertas de éxito se ocultan solas
  document.querySelectorAll('.alert-success').forEach(function (a) {
    setTimeout(function () { a.style.transition = 'opacity .6s'; a.style.opacity = '0'; setTimeout(function () { a.remove(); }, 650); }, 6000);
  });

  // Validación de formularios en el cliente (Bootstrap)
  document.querySelectorAll('form.needs-validation').forEach(function (form) {
    form.addEventListener('submit', function (e) {
      if (!form.checkValidity()) { e.preventDefault(); e.stopPropagation(); }
      form.classList.add('was-validated');
    });
  });

  // Mostrar / ocultar contraseña
  document.querySelectorAll('[data-toggle-password]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      const input = document.querySelector(btn.dataset.togglePassword);
      const icon = btn.querySelector('i');
      const mostrar = input.type === 'password';
      input.type = mostrar ? 'text' : 'password';
      icon.className = mostrar ? 'bi bi-eye-slash' : 'bi bi-eye';
    });
  });

    // Accesos de demostración: completa correo y contraseña
  document.querySelectorAll('[data-demo]').forEach(function (chip) {
    chip.addEventListener('click', function () {
      const correo = document.getElementById('correo');
      const password = document.getElementById('password');

      if (correo) {
        correo.value = chip.dataset.demo + '@aerocontrol.com';
        correo.dispatchEvent(new Event('input', { bubbles: true }));
        correo.dispatchEvent(new Event('change', { bubbles: true }));
      }

      if (password) {
        password.value = 'Aero2026*';
        password.type = 'text';
        password.dispatchEvent(new Event('input', { bubbles: true }));
        password.dispatchEvent(new Event('change', { bubbles: true }));
        password.focus();
      }
    });
  });
})();
