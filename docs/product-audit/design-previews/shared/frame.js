/* Prototype frame: screen switcher, phone/desktop and light/dark toggles.
   Each direction page defines window.PROTO = {name, tag, render:{today,bible,study,pray,library,timeline,search,notes}}.
   Throwaway prototype code: not proposed for production. */
(function () {
  var SCREENS = [
    ['today', 'Today'], ['bible', 'Bible'], ['study', 'Study'], ['pray', 'Pray'],
    ['library', 'Theology library'], ['timeline', 'Timeline'], ['search', 'Search'], ['notes', 'Notebook']
  ];
  var st = { screen: 'today', phone: false, dark: false };
  try {
    var h = location.hash.replace('#', '').split('/');
    if (h[0] && SCREENS.some(function (s) { return s[0] === h[0]; })) st.screen = h[0];
    if (h[1] === 'phone') st.phone = true;
    if (h[2] === 'dark') st.dark = true;
  } catch (e) {}
  if (!location.hash && window.innerWidth < 700) st.phone = true;

  window.esc = function (s) {
    return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
      return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
    });
  };
  window.lines = function (s) { return esc(s).replace(/\n\n/g, '<br><br>').replace(/\n/g, '<br>'); };
  /* KJV marks translators' supplied words with [ ]; the app shows them in italics. */
  window.vt = function (s) { return esc(s).replace(/\[([^\]]+)\]/g, '<i>$1</i>'); };
  window.prayer = function (id) { return C.prayers.filter(function (p) { return p.id === id; })[0]; };
  window.SCREENS = SCREENS;

  function css() {
    return '' +
      'html,body{margin:0}body{background:#dcd9d3;font:14px/1.4 system-ui,-apple-system,"Segoe UI",sans-serif;color:#1d1d1d}' +
      '@media (prefers-color-scheme:dark){body{background:#151515;color:#eee}.pf-bar{background:#222!important;border-color:#333!important}.pf-bar button{color:#eee!important;border-color:#444!important}.pf-bar button[aria-pressed=true]{background:#eee!important;color:#111!important}.pf-bar a{color:#ccc!important}}' +
      '.pf-bar{position:sticky;top:0;z-index:50;display:flex;flex-wrap:wrap;gap:8px 14px;align-items:center;padding:10px 16px;background:#f7f6f3;border-bottom:1px solid #ccc}' +
      '.pf-bar b{font-size:15px}.pf-bar small{opacity:.7}.pf-bar a{color:#555;text-decoration:none;font-size:13px}' +
      '.pf-grp{display:flex;flex-wrap:wrap;gap:4px}.pf-bar button{font:inherit;font-size:12.5px;padding:5px 10px;border:1px solid #bbb;background:transparent;border-radius:999px;cursor:pointer;color:#222}' +
      '.pf-bar button[aria-pressed=true]{background:#222;color:#fff;border-color:#222}.pf-sp{flex:1}' +
      '.pf-stage{display:flex;justify-content:center;padding:20px 16px 40px}' +
      '#device{background:#fff;box-shadow:0 10px 40px rgba(0,0,0,.18);overflow:hidden;position:relative}' +
      '#device.phone{width:390px;max-width:100%;height:844px;border-radius:38px;border:10px solid #111}' +
      '#device.desktop{width:1280px;max-width:100%;height:800px;border-radius:10px;border:1px solid #999}' +
      '#app{height:100%;overflow:auto;position:relative}' +
      '@media (max-width:700px){.pf-stage{padding:0}#device.phone{border:0;border-radius:0;height:calc(100vh - 110px)}}';
  }

  function bar() {
    var P = window.PROTO;
    var s = '<div class="pf-bar" role="toolbar" aria-label="Prototype controls"><a href="index.html">← All directions</a><b>' + esc(P.name) + '</b><small>' + esc(P.tag) + '</small><span class="pf-sp"></span><div class="pf-grp" aria-label="Screen">';
    SCREENS.forEach(function (x) { s += '<button data-scr="' + x[0] + '" aria-pressed="' + (st.screen === x[0]) + '">' + x[1] + '</button>'; });
    s += '</div><div class="pf-grp"><button data-dev="phone" aria-pressed="' + st.phone + '">Phone</button><button data-dev="desktop" aria-pressed="' + !st.phone + '">Desktop</button></div>';
    s += '<div class="pf-grp"><button data-th="light" aria-pressed="' + !st.dark + '">Light</button><button data-th="dark" aria-pressed="' + st.dark + '">Dark</button></div></div>';
    return s;
  }

  function draw(keepScroll) {
    var root = document.getElementById('pf');
    var app = document.getElementById('app');
    var y = keepScroll && app ? app.scrollTop : 0;
    root.innerHTML = bar() + '<div class="pf-stage"><div id="device" class="' + (st.phone ? 'phone' : 'desktop') + '"><div id="app" class="app' + (st.phone ? ' is-phone' : ' is-desk') + '" data-theme="' + (st.dark ? 'dark' : 'light') + '">' +
      window.PROTO.render[st.screen](C, st) + '</div></div></div>';
    document.getElementById('app').scrollTop = y;
    try { history.replaceState(null, '', '#' + st.screen + '/' + (st.phone ? 'phone' : 'desktop') + '/' + (st.dark ? 'dark' : 'light')); } catch (e) {}
    if (window.PROTO.after) window.PROTO.after(st);
  }
  window.go = function (screen) { st.screen = screen; draw(false); };
  window.redraw = function () { draw(true); };
  window.PST = st;

  document.addEventListener('click', function (e) {
    var b = e.target.closest('[data-scr],[data-dev],[data-th],[data-go]');
    if (!b) return;
    if (b.dataset.scr) { st.screen = b.dataset.scr; draw(false); }
    else if (b.dataset.go) { e.preventDefault(); st.screen = b.dataset.go; draw(false); }
    else if (b.dataset.dev) { st.phone = b.dataset.dev === 'phone'; draw(false); }
    else if (b.dataset.th) { st.dark = b.dataset.th === 'dark'; draw(true); }
  });

  document.addEventListener('DOMContentLoaded', function () {
    var s = document.createElement('style'); s.textContent = css(); document.head.appendChild(s);
    draw(false);
  });
})();
