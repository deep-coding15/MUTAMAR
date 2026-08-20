(function () {
  'use strict';

  var USERS = [
    { label: 'Alice Martin',  role: 'ORGANISER',     email: 'organiser@mutamar.io',    password: 'password123', color: '#C1272D' },
    { label: 'Bob Dupont',    role: 'REVIEWER',       email: 'reviewer1@mutamar.io',    password: 'password123', color: '#1A3A5C' },
    { label: 'Eve Leclerc',   role: 'META_REVIEWER',  email: 'metareviewer@mutamar.io', password: 'password123', color: '#D97706' },
    { label: 'Frank Thomas',  role: 'REVIEWER',       email: 'reviewer2@mutamar.io',    password: 'password123', color: '#1A3A5C' },
    { label: 'Clara Bernard', role: 'AUTHOR',         email: 'author@mutamar.io',       password: 'password123', color: '#2D7A5A' },
  ];

  /* ── Injecte le token dans Swagger UI ── */
  function applyToken(token) {
    var payload = {
      bearerAuth: {
        name: 'bearerAuth',
        schema: { type: 'http', scheme: 'bearer', bearerFormat: 'JWT' },
        value: token,
      },
    };
    if (window.ui && window.ui.authActions) {
      window.ui.authActions.authorize(payload);
    } else {
      /* Fallback : localStorage + rechargement (persistAuthorization=true) */
      localStorage.setItem('authorized', JSON.stringify(payload));
      location.reload();
    }
  }

  /* ── Handler du bouton ── */
  window._mutamarQuickAuth = function (email, password, displayName) {
    var statusEl = document.getElementById('_qauth-status');
    if (statusEl) { statusEl.style.color = '#D97706'; statusEl.textContent = '⏳ Connexion…'; }

    fetch('/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: email, password: password }),
    })
      .then(function (r) { if (!r.ok) throw new Error(r.status); return r.json(); })
      .then(function (data) {
        applyToken(data.token);
        if (statusEl) {
          statusEl.style.color = '#2D7A5A';
          statusEl.textContent = '✓ ' + displayName;
          setTimeout(function () { if (statusEl) statusEl.textContent = ''; }, 5000);
        }
      })
      .catch(function () {
        if (statusEl) {
          statusEl.style.color = '#B91C1C';
          statusEl.textContent = '✗ Échec — vérifiez que le backend est démarré';
          setTimeout(function () { if (statusEl) statusEl.textContent = ''; }, 4000);
        }
      });
  };

  /* ── Construction de la barre ── */
  function buildBar() {
    var bar = document.createElement('div');
    bar.id = '_qauth-bar';
    bar.style.cssText = [
      'background:#1E1E2E',
      'padding:10px 20px',
      'border-bottom:3px solid #C1272D',
      'display:flex',
      'align-items:center',
      'flex-wrap:wrap',
      'gap:8px',
      'font-family:Inter,system-ui,sans-serif',
      'position:sticky',
      'top:0',
      'z-index:9999',
    ].join(';');

    /* Titre */
    var title = document.createElement('span');
    title.style.cssText = 'color:#D4A96A;font-size:12px;font-weight:700;white-space:nowrap;';
    title.textContent = '🔑 Authentification rapide';
    bar.appendChild(title);

    var sep = document.createElement('span');
    sep.style.cssText = 'color:rgba(250,247,242,.25);';
    sep.textContent = '|';
    bar.appendChild(sep);

    /* Boutons utilisateurs */
    USERS.forEach(function (u) {
      var btn = document.createElement('button');
      btn.style.cssText = [
        'background:' + u.color,
        'color:#fff',
        'border:none',
        'padding:5px 12px',
        'border-radius:5px',
        'cursor:pointer',
        'font-size:12px',
        'font-weight:500',
        'white-space:nowrap',
        'display:inline-flex',
        'align-items:center',
        'gap:6px',
      ].join(';');
      btn.title = u.email + ' / password123';

      var name = document.createElement('span');
      name.textContent = u.label;

      var role = document.createElement('span');
      role.style.cssText = 'opacity:.7;font-size:10px;font-weight:400;border-left:1px solid rgba(255,255,255,.3);padding-left:6px;';
      role.textContent = u.role;

      btn.appendChild(name);
      btn.appendChild(role);

      var email    = u.email;
      var password = u.password;
      var display  = u.label + ' · ' + u.role;
      btn.onclick  = function () { window._mutamarQuickAuth(email, password, display); };

      bar.appendChild(btn);
    });

    /* Status */
    var status = document.createElement('span');
    status.id = '_qauth-status';
    status.style.cssText = 'font-size:12px;font-weight:500;min-width:160px;';
    bar.appendChild(status);

    return bar;
  }

  /* ── Insertion AVANT #swagger-ui (pas à l'intérieur — Swagger UI efface son contenu) ── */
  function inject() {
    if (document.getElementById('_qauth-bar')) return; /* déjà injecté */
    var target = document.getElementById('swagger-ui');
    if (!target) return;
    target.parentNode.insertBefore(buildBar(), target);
  }

  /* Le script est chargé en fin de <body> : #swagger-ui est déjà dans le DOM. */
  inject();

  /* Fallback si le DOM n'était pas encore prêt (ex: lazy hydration) */
  if (!document.getElementById('_qauth-bar')) {
    document.addEventListener('DOMContentLoaded', inject);
  }

})();
