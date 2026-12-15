(function () {
  function vis(el) {
    return !!el && (el.offsetWidth > 0 || el.offsetHeight > 0 || el.getClientRects().length > 0);
  }
  function esc(s) { return String(s).replace(/"/g, '\\"'); }
  function okId(id) { return id && /^[A-Za-z][\w-]*$/.test(id); }
  function sel(el) {
    if (!el || el.nodeType !== 1) { return ''; }
    var e2e = el.getAttribute('data-e2e');
    if (e2e) { return '[data-e2e="' + esc(e2e) + '"]'; }
    if (okId(el.id)) { return '#' + el.id; }
    var al = el.getAttribute('aria-label');
    if (al) { return el.tagName.toLowerCase() + '[aria-label="' + esc(al) + '"]'; }
    var parts = [];
    var cur = el;
    var depth = 0;
    while (cur && cur.nodeType === 1 && cur.tagName !== 'BODY' && depth < 5) {
      var ce = cur.getAttribute('data-e2e');
      if (ce) { parts.unshift('[data-e2e="' + esc(ce) + '"]'); break; }
      if (okId(cur.id)) { parts.unshift('#' + cur.id); break; }
      var p = cur.tagName.toLowerCase();
      var par = cur.parentElement;
      if (par) {
        var same = [];
        for (var i = 0; i < par.children.length; i++) {
          if (par.children[i].tagName === cur.tagName) { same.push(par.children[i]); }
        }
        if (same.length > 1) { p += ':nth-of-type(' + (same.indexOf(cur) + 1) + ')'; }
      }
      parts.unshift(p);
      cur = par;
      depth++;
    }
    return parts.join(' > ');
  }
  function label(el) {
    var t = (el.innerText || el.value || '').trim().replace(/\s+/g, ' ').slice(0, 24);
    return el.tagName.toLowerCase() + (t ? ' "' + t + '"' : '');
  }
  function info(el) {
    var r = el.getBoundingClientRect();
    return 'tag: ' + el.tagName.toLowerCase() +
      '\ne2e: ' + (el.getAttribute('data-e2e') || '-') +
      '\naria: ' + (el.getAttribute('aria-label') || '-') +
      '\nrole: ' + (el.getAttribute('role') || '-') +
      '\neditable: ' + (el.isContentEditable ? 'ya' : 'tidak') +
      '\nteks: ' + ((el.innerText || el.value || '').trim().slice(0, 60) || '-') +
      '\nukuran: ' + Math.round(r.width) + 'x' + Math.round(r.height) +
      '\n\nHTML:\n' + el.outerHTML.slice(0, 500);
  }
  function send(name, text) {
    try { window.Insp[name](text); } catch (e) {}
  }
  function dump() {
    var els = document.querySelectorAll('button, [role="button"], input, textarea, [contenteditable="true"], [data-e2e]');
    var lines = ['URL: ' + location.href, ''];
    var n = 0;
    for (var i = 0; i < els.length && n < 80; i++) {
      if (!vis(els[i])) { continue; }
      n++;
      lines.push(n + '. ' + label(els[i]) + '\n    => ' + sel(els[i]));
    }
    if (n === 0) { lines.push('(tidak ada elemen terlihat, halaman mungkin belum selesai dimuat)'); }
    send('report', lines.join('\n'));
  }
  window.__stkInspect = {
    dump: dump,
    pick: function (on) { window.__stkPicking = !!on; },
    onPick: function (ev) {
      var t = ev.target;
      var el = (t.closest && t.closest('button, [role="button"], a, [contenteditable="true"], input, textarea')) || t;
      send('picked', JSON.stringify({ selector: sel(el), info: info(el) }));
    }
  };
  if (!window.__stkPickInstalled) {
    window.__stkPickInstalled = true;
    document.addEventListener('click', function (ev) {
      if (!window.__stkPicking) { return; }
      ev.preventDefault();
      ev.stopPropagation();
      ev.stopImmediatePropagation();
      window.__stkPicking = false;
      window.__stkInspect.onPick(ev);
    }, true);
  }
})();
