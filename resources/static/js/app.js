/* SmartWaste AI - shared front-end helpers. Exposes window.App */
(function () {
  'use strict';

  // ------------------------------------------------------------------ constants
  const CATEGORIES = [
    ['HOUSEHOLD', 'Household Waste'], ['PLASTIC', 'Plastic Waste'], ['FOOD', 'Food Waste'],
    ['CONSTRUCTION', 'Construction Waste'], ['E_WASTE', 'E-Waste'], ['MEDICAL', 'Medical Waste'],
    ['OVERFLOWING_BIN', 'Overflowing Bin'], ['ILLEGAL_DUMPING', 'Illegal Dumping'],
    ['STREET', 'Street Waste'], ['OTHER', 'Other']
  ];
  const CATEGORY_LABEL = Object.fromEntries(CATEGORIES);
  const STATUS_LABEL = {
    SUBMITTED: 'Submitted', UNDER_REVIEW: 'Under Review', ASSIGNED: 'Assigned',
    IN_PROGRESS: 'In Progress', RESOLVED: 'Resolved', REJECTED: 'Rejected'
  };
  const STATUS_ORDER = ['SUBMITTED', 'UNDER_REVIEW', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED'];
  const PRIORITY_LABEL = { LOW: 'Low', MEDIUM: 'Medium', HIGH: 'High', CRITICAL: 'Critical' };
  const PRIORITY_COLOR = { CRITICAL: '#b3261e', HIGH: '#e0682b', MEDIUM: '#f2b705', LOW: '#8db29a' };
  const AREAS = ['Adyar', 'Ambattur', 'Anna Nagar', 'Avadi', 'Chromepet', 'Egmore', 'Guindy', 'Kilpauk',
    'Kodambakkam', 'Medavakkam', 'Mylapore', 'Nungambakkam', 'Pallavaram', 'Perambur', 'Porur',
    'Sholinganallur', 'T. Nagar', 'Tambaram', 'Thiruvanmiyur', 'Velachery'];

  const LOGO = '<svg viewBox="0 0 32 32" aria-hidden="true"><rect width="32" height="32" rx="8" fill="#2f7d4f"/>' +
    '<path d="M9 23c0-8 5-13 14-14 0 9-5 14-14 14Z" fill="#fff"/>' +
    '<path d="M9 23l7-7" stroke="#2f7d4f" stroke-width="2" stroke-linecap="round"/></svg>';

  const ICONS = {
    dashboard: '<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/>',
    report: '<circle cx="12" cy="12" r="9"/><path d="M12 8v8M8 12h8"/>',
    list: '<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>',
    track: '<circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/>',
    chat: '<path d="M21 12a8 8 0 0 1-11.6 7.1L4 20l1-4.6A8 8 0 1 1 21 12Z"/>',
    bell: '<path d="M6 8a6 6 0 1 1 12 0c0 7 3 8 3 8H3s3-1 3-8"/><path d="M10 20a2 2 0 0 0 4 0"/>',
    user: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
    chart: '<path d="M4 20V10M10 20V4M16 20v-7M22 20H2"/>',
    compass: '<circle cx="12" cy="12" r="9"/><path d="m15.5 8.5-2 5-5 2 2-5z"/>',
    users: '<circle cx="9" cy="8" r="3.5"/><path d="M2 20a7 7 0 0 1 14 0M16 4.5a3.5 3.5 0 0 1 0 7M22 20a7 7 0 0 0-4-6.3"/>',
    logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4M16 17l5-5-5-5M21 12H9"/>',
    menu: '<path d="M3 6h18M3 12h18M3 18h18"/>'
  };
  const icon = (name) => '<svg viewBox="0 0 24 24" aria-hidden="true">' + ICONS[name] + '</svg>';

  const USER_NAV = [
    ['dashboard', '/dashboard', 'Dashboard', 'dashboard'], ['report', '/report', 'Report waste', 'report'],
    ['complaints', '/complaints', 'My complaints', 'list'], ['track', '/track', 'Track complaint', 'track'],
    ['assistant', '/assistant', 'AI assistant', 'chat'], ['notifications', '/notifications', 'Notifications', 'bell'],
    ['profile', '/profile', 'Profile', 'user']
  ];
  const ADMIN_NAV = [
    ['dashboard', '/admin/dashboard', 'Dashboard', 'dashboard'], ['complaints', '/admin/complaints', 'Complaints', 'list'],
    ['analytics', '/admin/analytics', 'Analytics', 'chart'], ['decision', '/admin/decision-support', 'Decision support', 'compass'],
    ['officers', '/admin/officers', 'Staff', 'users']
  ];

  // ------------------------------------------------------------------ basics
  function esc(value) {
    return String(value === null || value === undefined ? '' : value).replace(/[&<>"']/g, function (c) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  }
  const $ = (selector, root) => (root || document).querySelector(selector);
  const $$ = (selector, root) => Array.from((root || document).querySelectorAll(selector));
  const param = (name) => new URLSearchParams(location.search).get(name);
  const idFromPath = () => location.pathname.split('/').filter(Boolean).pop();
  function debounce(fn, ms) {
    let t;
    return function () { const a = arguments; clearTimeout(t); t = setTimeout(function () { fn.apply(null, a); }, ms); };
  }

  // ------------------------------------------------------------------ API
  class ApiError extends Error {
    constructor(message, status, fieldErrors) {
      super(message);
      this.status = status;
      this.fieldErrors = fieldErrors || null;
    }
  }

  async function api(method, url, body) {
    const options = { method: method, credentials: 'same-origin', headers: { 'X-Requested-With': 'XMLHttpRequest' } };
    if (body instanceof FormData) {
      options.body = body;
    } else if (body !== undefined) {
      options.headers['Content-Type'] = 'application/json';
      options.body = JSON.stringify(body);
    }
    let response;
    try {
      response = await fetch(url, options);
    } catch (e) {
      throw new ApiError('Cannot reach the server. Check your connection and try again.', 0);
    }
    let data = null;
    if ((response.headers.get('content-type') || '').indexOf('json') >= 0) {
      try { data = await response.json(); } catch (e) { data = null; }
    }
    if (!response.ok) {
      throw new ApiError((data && data.error) || 'Something went wrong. Please try again.', response.status, data && data.fieldErrors);
    }
    return data;
  }
  const get = (url) => api('GET', url);
  const post = (url, body) => api('POST', url, body === undefined ? {} : body);
  const put = (url, body) => api('PUT', url, body);
  const del = (url) => api('DELETE', url);

  // ------------------------------------------------------------------ formatting
  function parseDate(value) {
    if (!value) return null;
    const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
    return m ? new Date(+m[1], +m[2] - 1, +m[3]) : new Date(value);
  }
  function fmtDate(value) {
    const d = parseDate(value);
    return d && !isNaN(d) ? d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }) : '—';
  }
  function fmtDateTime(value) {
    const d = parseDate(value);
    return d && !isNaN(d)
      ? d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' }) + ', ' +
        d.toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' })
      : '—';
  }
  const categoryLabel = (c) => CATEGORY_LABEL[c] || c || '—';
  const statusLabel = (s) => STATUS_LABEL[s] || s || '—';
  const statusBadge = (s) => '<span class="badge st-' + esc(s) + '">' + esc(statusLabel(s)) + '</span>';
  const priorityPill = (p) => '<span class="pill pr-' + esc(p) + '">' + esc(PRIORITY_LABEL[p] || p) + '</span>';
  const sourceLabel = (s) => (s === 'AI_MODEL' ? 'AI model' : s === 'RULE_BASED_FALLBACK' ? 'Rule-Based Fallback' : s || '—');

  // ------------------------------------------------------------------ UI helpers
  function toast(message, type) {
    let host = $('#toast-host');
    if (!host) {
      host = document.createElement('div');
      host.id = 'toast-host';
      host.className = 'toast-host';
      host.setAttribute('role', 'status');
      document.body.appendChild(host);
    }
    const t = document.createElement('div');
    t.className = 'toast' + (type === 'error' ? ' error' : '');
    t.textContent = message;
    host.appendChild(t);
    setTimeout(function () { t.remove(); }, 4500);
  }

  function setBusy(button, busy, label) {
    if (!button) return;
    if (busy) {
      button.dataset.label = button.innerHTML;
      button.disabled = true;
      button.innerHTML = '<span class="spinner"></span> ' + esc(label || 'Please wait');
    } else {
      button.disabled = false;
      if (button.dataset.label) button.innerHTML = button.dataset.label;
    }
  }

  function clearErrors(form) {
    $$('.field-error', form).forEach(function (e) { e.remove(); });
    $$('.invalid', form).forEach(function (e) { e.classList.remove('invalid'); });
  }
  function showErrors(form, error, alertBox) {
    clearErrors(form);
    if (alertBox) {
      alertBox.className = 'alert alert-error';
      alertBox.textContent = error.message;
      alertBox.classList.remove('hide');
    }
    const fields = error.fieldErrors || {};
    Object.keys(fields).forEach(function (name) {
      const input = form.querySelector('[name="' + name + '"]');
      if (!input) return;
      input.classList.add('invalid');
      const holder = input.closest('.field') || input.parentElement;
      const msg = document.createElement('div');
      msg.className = 'field-error';
      msg.textContent = fields[name];
      holder.appendChild(msg);
    });
    const first = form.querySelector('.invalid');
    if (first) first.focus();
  }
  function showAlert(box, type, message) {
    box.className = 'alert alert-' + type;
    box.textContent = message;
    box.classList.remove('hide');
  }
  const skeletonRows = (n) => new Array(n).fill('<div class="skeleton" style="height:22px;margin:12px 0"></div>').join('');
  const emptyState = (title, text, actionHtml) =>
    '<div class="empty"><strong>' + esc(title) + '</strong>' + (text ? '<div>' + esc(text) + '</div>' : '') +
    (actionHtml ? '<div style="margin-top:14px">' + actionHtml + '</div>' : '') + '</div>';

  function fillCategorySelect(select, withAll) {
    select.innerHTML = (withAll ? '<option value="">All categories</option>' : '<option value="">Choose a category</option>') +
      CATEGORIES.map(function (c) { return '<option value="' + c[0] + '">' + esc(c[1]) + '</option>'; }).join('');
  }

  // ------------------------------------------------------------------ components
  function timelineHtml(history, current) {
    const reached = {};
    (history || []).forEach(function (h) { if (!reached[h.newStatus]) reached[h.newStatus] = h.createdAt; });
    const rejected = current === 'REJECTED';
    let html = '';
    STATUS_ORDER.forEach(function (s) {
      let cls = 'pending';
      let mark = '○';
      if (s === current) { cls = current === 'RESOLVED' ? 'done' : 'current'; mark = cls === 'done' ? '✓' : '●'; }
      else if (reached[s]) { cls = 'done'; mark = '✓'; }
      if (rejected && !reached[s]) return;
      html += '<li class="' + cls + '"><span class="dot">' + mark + '</span><div class="name">' + esc(STATUS_LABEL[s]) +
        '</div><div class="when">' + (reached[s] ? esc(fmtDateTime(reached[s])) : 'Not reached yet') + '</div></li>';
    });
    if (rejected) {
      html += '<li class="rejected"><span class="dot">✕</span><div class="name">Rejected</div><div class="when">' +
        esc(fmtDateTime(reached.REJECTED)) + '</div></li>';
    }
    return '<ol class="timeline" aria-label="Complaint progress">' + html + '</ol>';
  }

  function historyHtml(history) {
    if (!history || !history.length) return '<div class="muted small">No history yet.</div>';
    return '<ul class="history">' + history.map(function (h) {
      return '<li><strong>' + esc(statusLabel(h.newStatus)) + '</strong>' +
        (h.remarks ? ' — ' + esc(h.remarks) : '') +
        '<div class="meta">' + esc(fmtDateTime(h.createdAt)) + (h.changedBy ? ' · ' + esc(h.changedBy) : '') + '</div></li>';
    }).join('') + '</ul>';
  }

  function aiPanel(a) {
    if (!a) return '<div class="muted small">No analysis has been stored for this complaint.</div>';
    const conf = a.confidence ? esc(a.confidence) + ' <span class="muted small">(reported by the AI model)</span>'
      : '<span class="muted">Not available (rule-based)</span>';
    return '<div class="ai-box"><dl class="facts">' +
      '<dt>AI category</dt><dd>' + esc(categoryLabel(a.aiCategory)) + '</dd>' +
      '<dt>AI priority</dt><dd>' + priorityPill(a.aiPriority) + '</dd>' +
      '<dt>Summary</dt><dd>' + esc(a.aiSummary) + '</dd>' +
      '<dt>Suggested action</dt><dd>' + esc(a.suggestedAction) + '</dd>' +
      (a.reason ? '<dt>Reason</dt><dd>' + esc(a.reason) + '</dd>' : '') +
      '<dt>Confidence</dt><dd>' + conf + '</dd>' +
      '<dt>Source</dt><dd><span class="tag' + (a.source === 'AI_MODEL' ? '' : ' tag-warn') + '">' + esc(sourceLabel(a.source)) + '</span></dd>' +
      '</dl><p class="muted small" style="margin:12px 0 0">This analysis is advice only. Staff make the final decision.</p></div>';
  }

  function complaintTable(items, options) {
    const admin = options && options.admin;
    const base = admin ? '/admin/complaints/' : '/complaints/';
    const head = '<tr><th>Complaint ID</th><th>Category</th><th>Location</th>' + (admin ? '<th>Citizen</th>' : '') +
      '<th>Priority</th><th>Status</th>' + (admin ? '<th>Assigned to</th>' : '') + '<th>Date</th><th>Action</th></tr>';
    const rows = items.map(function (c) {
      return '<tr><td><a class="code" href="' + base + c.id + '">' + esc(c.complaintCode) + '</a><div class="sub">' + esc(c.title) + '</div></td>' +
        '<td>' + esc(categoryLabel(c.category)) + '</td>' +
        '<td>' + esc(c.location) + '<div class="sub">' + esc(c.area) + '</div></td>' +
        (admin ? '<td>' + esc(c.userName) + '</td>' : '') +
        '<td>' + priorityPill(c.priority) + '</td><td>' + statusBadge(c.status) + '</td>' +
        (admin ? '<td>' + esc(c.assignedOfficer || '—') + '</td>' : '') +
        '<td>' + esc(fmtDate(c.createdAt)) + '</td>' +
        '<td><a class="btn btn-secondary btn-sm" href="' + base + c.id + '">View</a></td></tr>';
    }).join('');
    return '<div class="table-wrap"><table><thead>' + head + '</thead><tbody>' + rows + '</tbody></table></div>';
  }

  function pager(el, info, onPage) {
    const pages = Math.max(1, Math.ceil(info.total / info.size));
    if (info.total === 0) { el.innerHTML = ''; return; }
    const from = (info.page - 1) * info.size + 1;
    const to = Math.min(info.total, info.page * info.size);
    el.innerHTML = '<div class="pager"><span>Showing ' + from + '–' + to + ' of ' + info.total + '</span><span class="row">' +
      '<button class="btn btn-secondary btn-sm" data-go="' + (info.page - 1) + '"' + (info.page <= 1 ? ' disabled' : '') + '>Previous</button>' +
      '<span>Page ' + info.page + ' of ' + pages + '</span>' +
      '<button class="btn btn-secondary btn-sm" data-go="' + (info.page + 1) + '"' + (info.page >= pages ? ' disabled' : '') + '>Next</button></span></div>';
    $$('[data-go]', el).forEach(function (b) { b.addEventListener('click', function () { onPage(+b.dataset.go); }); });
  }

  // ------------------------------------------------------------------ charts (plain SVG / CSS, no libraries)
  function barList(el, items, options) {
    const opts = options || {};
    if (!items || !items.length) { el.innerHTML = '<div class="empty">Not enough data available.</div>'; return; }
    const max = Math.max.apply(null, items.map(function (i) { return i.count; }).concat([1]));
    el.innerHTML = '<div class="bars">' + items.map(function (i) {
      const label = opts.labelFn ? opts.labelFn(i.label) : i.label;
      const color = opts.colorFn ? opts.colorFn(i.label) : '';
      return '<div class="bar-row"><span>' + esc(label) + '</span><span class="track"><span class="fill" style="width:' +
        (i.count / max * 100).toFixed(1) + '%' + (color ? ';background:' + color : '') + '"></span></span><span class="val">' + i.count + '</span></div>';
    }).join('') + '</div>';
  }

  function lineChart(el, points, labelFn) {
    const total = (points || []).reduce(function (s, p) { return s + p.count; }, 0);
    if (!points || points.length < 2 || total === 0) { el.innerHTML = '<div class="empty">Not enough data available.</div>'; return; }
    const W = 640, H = 230, L = 34, R = 12, T = 12, B = 28;
    const max = Math.max.apply(null, points.map(function (p) { return p.count; }));
    const top = max <= 4 ? 4 : Math.ceil(max / 4) * 4;
    const x = function (i) { return L + i * (W - L - R) / (points.length - 1); };
    const y = function (v) { return T + (H - T - B) * (1 - v / top); };
    const line = points.map(function (p, i) { return (i ? 'L' : 'M') + x(i).toFixed(1) + ' ' + y(p.count).toFixed(1); }).join(' ');
    const area = line + ' L' + x(points.length - 1).toFixed(1) + ' ' + y(0) + ' L' + x(0).toFixed(1) + ' ' + y(0) + ' Z';
    let grid = '';
    [0, 0.5, 1].forEach(function (f) {
      const v = Math.round(top * f);
      grid += '<line x1="' + L + '" x2="' + (W - R) + '" y1="' + y(v).toFixed(1) + '" y2="' + y(v).toFixed(1) + '" stroke="#d8e2db"/>' +
        '<text x="' + (L - 6) + '" y="' + (y(v) + 4).toFixed(1) + '" text-anchor="end">' + v + '</text>';
    });
    const idx = [0, Math.floor((points.length - 1) / 2), points.length - 1];
    const xl = idx.map(function (i, k) {
      return '<text x="' + x(i).toFixed(1) + '" y="' + (H - 8) + '" text-anchor="' + (k === 0 ? 'start' : k === 2 ? 'end' : 'middle') + '">' +
        esc(labelFn ? labelFn(points[i].label) : points[i].label) + '</text>';
    }).join('');
    const dots = points.map(function (p, i) {
      return '<circle cx="' + x(i).toFixed(1) + '" cy="' + y(p.count).toFixed(1) + '" r="3" fill="#2f7d4f"><title>' +
        esc((labelFn ? labelFn(p.label) : p.label) + ': ' + p.count) + '</title></circle>';
    }).join('');
    el.innerHTML = '<svg class="line-chart" viewBox="0 0 ' + W + ' ' + H + '" role="img" aria-label="Complaints over time">' + grid +
      '<path d="' + area + '" fill="#e7f1ea"/><path d="' + line + '" fill="none" stroke="#2f7d4f" stroke-width="2.5" stroke-linejoin="round"/>' + dots + xl + '</svg>';
  }

  function donut(el, items, labelFn, colorFn) {
    const total = (items || []).reduce(function (s, i) { return s + i.count; }, 0);
    if (!total) { el.innerHTML = '<div class="empty">Not enough data available.</div>'; return; }
    let offset = 25;
    const segs = items.filter(function (i) { return i.count > 0; }).map(function (i) {
      const pct = i.count / total * 100;
      const s = '<circle cx="21" cy="21" r="15.915" fill="none" stroke="' + colorFn(i.label) + '" stroke-width="6" stroke-dasharray="' +
        pct.toFixed(2) + ' ' + (100 - pct).toFixed(2) + '" stroke-dashoffset="' + offset.toFixed(2) + '"/>';
      offset = (offset - pct + 100) % 100;
      return s;
    }).join('');
    el.innerHTML = '<div class="donut-wrap"><svg class="donut" viewBox="0 0 42 42" role="img" aria-label="Distribution chart">' +
      '<circle cx="21" cy="21" r="15.915" fill="none" stroke="#eef3ef" stroke-width="6"/>' + segs +
      '<text x="21" y="22.5" text-anchor="middle" style="font:700 7px var(--font-display);fill:#123524">' + total + '</text></svg>' +
      '<ul class="legend">' + items.map(function (i) {
        return '<li><i style="background:' + colorFn(i.label) + '"></i>' + esc(labelFn(i.label)) + ' — <strong>' + i.count + '</strong></li>';
      }).join('') + '</ul></div>';
  }

  // ------------------------------------------------------------------ layout
  function footerHtml() {
    return '<div class="container"><div><a class="brand" href="/">' + LOGO + '<span>SmartWaste AI</span></a>' +
      '<p style="margin:10px 0 0;max-width:30em">AI-Powered Smart Waste Management Reporting, Tracking and Decision Support System.</p></div>' +
      '<div><p style="margin:0 0 6px"><a href="/report">Report waste</a> · <a href="/track">Track complaint</a> · <a href="/login">Login</a></p>' +
      '<p style="margin:0">A 2nd-year CSE mini project, Chennai Institute of Technology.</p></div></div>';
  }

  function mountPublic() {
    const header = $('#site-header');
    if (header) {
      const nav = function (auth) {
        return '<div class="container"><a class="brand" href="/">' + LOGO + '<span>SmartWaste AI</span></a>' +
          '<button class="btn btn-ghost btn-sm nav-toggle" id="nav-toggle" aria-label="Menu" aria-expanded="false">' + icon('menu') + '</button>' +
          '<nav class="site-nav" id="site-nav" aria-label="Main"><a href="/#how">How it works</a><a href="/#features">Features</a><a href="/track">Track complaint</a>' +
          (auth && auth.authenticated
            ? '<a class="btn btn-primary btn-sm" href="' + (auth.role === 'ADMIN' ? '/admin/dashboard' : '/dashboard') + '">Go to dashboard</a>'
            : '<a href="/login">Login</a><a class="btn btn-primary btn-sm" href="/register">Register</a>') +
          '</nav></div>';
      };
      const draw = function (auth) {
        header.className = 'site-header';
        header.innerHTML = nav(auth);
        const toggle = $('#nav-toggle');
        toggle.innerHTML = '<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round">' + ICONS.menu + '</svg>';
        toggle.addEventListener('click', function () {
          const open = $('#site-nav').classList.toggle('open');
          toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
        });
      };
      draw(null);
      get('/api/auth/me').then(draw).catch(function () { });
    }
    const footer = $('#site-footer');
    if (footer) { footer.className = 'site-footer'; footer.innerHTML = footerHtml(); }
  }

  async function currentUser() {
    try { return await get('/api/auth/me'); } catch (e) { return { authenticated: false }; }
  }

  async function mountShell(options) {
    const role = options.role;
    const me = await currentUser();
    if (!me.authenticated) {
      location.replace((role === 'ADMIN' ? '/admin/login' : '/login') + '?next=' + encodeURIComponent(location.pathname + location.search));
      return null;
    }
    if (me.role !== role) {
      location.replace(me.role === 'ADMIN' ? '/admin/dashboard' : '/dashboard');
      return null;
    }
    const page = $('#page');
    const nav = role === 'ADMIN' ? ADMIN_NAV : USER_NAV;
    const links = nav.map(function (n) {
      return '<a href="' + n[1] + '"' + (n[0] === options.active ? ' aria-current="page"' : '') + '>' + icon(n[3]) + '<span>' + esc(n[2]) + '</span></a>';
    }).join('');
    const shell = document.createElement('div');
    shell.className = 'shell';
    shell.innerHTML =
      '<aside class="sidebar" id="sidebar"><a class="brand" href="' + (role === 'ADMIN' ? '/admin/dashboard' : '/dashboard') + '">' + LOGO + '<span>SmartWaste AI</span></a>' +
      (role === 'ADMIN' ? '<div class="side-label">Staff area</div>' : '') +
      '<nav class="nav" aria-label="Main">' + links + '</nav><div class="spacer"></div>' +
      '<nav class="nav"><a href="/" >' + icon('track') + '<span>Public website</span></a><a href="#" id="logout-link">' + icon('logout') + '<span>Log out</span></a></nav></aside>' +
      '<div class="scrim" id="scrim"></div>' +
      '<div class="shell-main"><header class="topbar"><button class="btn btn-ghost btn-sm menu-btn" id="menu-btn" aria-label="Open menu">' + icon('menu') + '</button>' +
      '<span class="topbar-title">' + esc(options.title || '') + '</span><div class="who">' +
      (role === 'USER' ? '<a class="bell" href="/notifications" aria-label="Notifications">' + icon('bell') + '<span class="dotc hide" id="bell-count">0</span></a>' : '') +
      '<span class="avatar">' + esc((me.name || '?').trim().charAt(0).toUpperCase()) + '</span><span class="name">' + esc(me.name) + '</span></div></header></div>';
    page.parentNode.insertBefore(shell, page);
    $('.shell-main', shell).appendChild(page);
    const menu = $('#menu-btn');
    menu.innerHTML = '<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round">' + ICONS.menu + '</svg>';
    menu.addEventListener('click', function () { shell.classList.toggle('nav-open'); });
    $('#scrim').addEventListener('click', function () { shell.classList.remove('nav-open'); });
    $('#logout-link').addEventListener('click', async function (e) {
      e.preventDefault();
      try { await post('/api/auth/logout'); } catch (err) { /* ignore */ }
      location.href = role === 'ADMIN' ? '/admin/login' : '/';
    });
    if (role === 'USER') {
      get('/api/notifications').then(function (d) { setBell(d.unread); }).catch(function () { });
    }
    document.body.classList.add('ready');
    return me;
  }

  function setBell(count) {
    const b = $('#bell-count');
    if (!b) return;
    b.textContent = count > 99 ? '99+' : count;
    b.classList.toggle('hide', !count);
  }

  function mountAuthPage() { mountPublic(); }

  window.App = {
    CATEGORIES: CATEGORIES, STATUS_LABEL: STATUS_LABEL, STATUS_ORDER: STATUS_ORDER, PRIORITY_LABEL: PRIORITY_LABEL,
    PRIORITY_COLOR: PRIORITY_COLOR, AREAS: AREAS,
    esc: esc, $: $, $$: $$, param: param, idFromPath: idFromPath, debounce: debounce,
    api: api, get: get, post: post, put: put, del: del, ApiError: ApiError,
    fmtDate: fmtDate, fmtDateTime: fmtDateTime, categoryLabel: categoryLabel, statusLabel: statusLabel,
    statusBadge: statusBadge, priorityPill: priorityPill, sourceLabel: sourceLabel,
    toast: toast, setBusy: setBusy, clearErrors: clearErrors, showErrors: showErrors, showAlert: showAlert,
    skeletonRows: skeletonRows, emptyState: emptyState, fillCategorySelect: fillCategorySelect,
    timelineHtml: timelineHtml, historyHtml: historyHtml, aiPanel: aiPanel, complaintTable: complaintTable, pager: pager,
    barList: barList, lineChart: lineChart, donut: donut,
    mountPublic: mountPublic, mountShell: mountShell, mountAuthPage: mountAuthPage, currentUser: currentUser, setBell: setBell,
    LOGO: LOGO
  };
})();
