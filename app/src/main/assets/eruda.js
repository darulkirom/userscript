(function () {
  if (window.__stkInspectorInit) { return; }
  window.__stkInspectorInit = true;

  var active = false;
  var selected = null;
  var target = 'profile';
  var labels = { profile: 'Tombol pesan/profil', input: 'Kotak input', send: 'Tombol kirim' };

  function escapeCss(value) {
    return String(value).replace(/\\/g, '\\\\').replace(/"/g, '\\"');
  }

  function makeSelector(el) {
    if (!el || el === document.documentElement) { return 'html'; }
    if (el.id) {
      var idSel = '#' + escapeCss(el.id);
      if (document.querySelectorAll(idSel).length === 1) { return idSel; }
    }
    var preferred = ['data-e2e', 'data-testid', 'aria-label'];
    for (var i = 0; i < preferred.length; i++) {
      var name = preferred[i];
      var value = el.getAttribute(name);
      if (value) {
        var attrSel = '[' + name + '="' + escapeCss(value) + '"]';
        if (document.querySelectorAll(attrSel).length === 1) { return attrSel; }
      }
    }
    var parts = [];
    var node = el;
    while (node && node.nodeType === 1 && node !== document.documentElement) {
      var part = node.tagName.toLowerCase();
      if (node.id) {
        parts.unshift('#' + escapeCss(node.id));
        break;
      }
      var cls = Array.prototype.slice.call(node.classList).find(function (c) {
        return /^[A-Za-z_][A-Za-z0-9_-]*$/.test(c);
      });
      if (cls) {
        part += '.' + escapeCss(cls);
        var test = part;
        var parent = node.parentElement;
        if (!parent || parent.querySelectorAll(test).length === 1) {
          parts.unshift(part);
          break;
        }
      } else {
        var siblings = node.parentElement ? Array.prototype.slice.call(node.parentElement.children) : [];
        var index = siblings.indexOf(node) + 1;
        if (index > 1) { part += ':nth-child(' + index + ')'; }
      }
      parts.unshift(part);
      node = node.parentElement;
    }
    return parts.join(' > ');
  }

  function ensureUi() {
    var panel = document.getElementById('__stk_element_picker');
    if (panel) { return panel; }
    var style = document.createElement('style');
    style.textContent =
      '#__stk_element_picker{position:fixed!important;z-index:2147483647!important;left:8px!important;right:8px!important;bottom:8px!important;' +
      'background:#181818!important;color:#fff!important;border:2px solid #4caf50!important;border-radius:10px!important;' +
      'padding:10px!important;font:13px sans-serif!important;box-shadow:0 4px 18px #000!important}' +
      '#__stk_element_picker button{min-height:34px!important;margin:3px!important;padding:6px 8px!important;border:0!important;border-radius:6px!important;' +
      'background:#303030!important;color:#fff!important;font:12px sans-serif!important}' +
      '#__stk_element_picker button.__stk_save{background:#2e7d32!important}' +
      '#__stk_element_picker button.__stk_exit{background:#b71c1c!important}' +
      '#__stk_element_picker .__stk_sel{white-space:normal!important;overflow-wrap:anywhere!important;margin:6px 0!important;color:#90caf9!important}' +
      '#__stk_highlight{position:absolute!important;z-index:2147483646!important;border:3px solid #ff1744!important;background:rgba(255,23,68,.12)!important;pointer-events:none!important}' ;
    document.documentElement.appendChild(style);

    panel = document.createElement('div');
    panel.id = '__stk_element_picker';
    panel.innerHTML =
      '<div><b>Inspector elemen</b></div>' +
      '<div>Target: <button data-target="profile">Tombol pesan</button><button data-target="input">Kotak input</button><button data-target="send">Tombol kirim</button></div>' +
      '<div class="__stk_sel">Ketuk elemen di halaman.</div>' +
      '<div><button class="__stk_save">Simpan selector</button><button class="__stk_exit">Keluar</button></div>';
    document.documentElement.appendChild(panel);

    var highlight = document.createElement('div');
    highlight.id = '__stk_highlight';
    highlight.style.display = 'none';
    document.documentElement.appendChild(highlight);

    panel.querySelectorAll('[data-target]').forEach(function (button) {
      button.addEventListener('click', function (event) {
        event.stopPropagation();
        target = button.getAttribute('data-target');
      });
    });
    panel.querySelector('.__stk_save').addEventListener('click', function (event) {
      event.stopPropagation();
      if (!selected) { return; }
      var selector = makeSelector(selected);
      try { Android.saveSelector(target, selector); } catch (e) {}
      panel.querySelector('.__stk_sel').textContent = labels[target] + ': ' + selector;
    });
    panel.querySelector('.__stk_exit').addEventListener('click', function (event) {
      event.stopPropagation();
      hide();
    });
    return panel;
  }

  function show() {
    var panel = ensureUi();
    active = true;
    window.__stkDevOpen = true;
    panel.style.display = 'block';
  }

  function hide() {
    active = false;
    window.__stkDevOpen = false;
    var panel = document.getElementById('__stk_element_picker');
    if (panel) { panel.style.display = 'none'; }
    var highlight = document.getElementById('__stk_highlight');
    if (highlight) { highlight.style.display = 'none'; }
  }

  document.addEventListener('touchstart', function (event) {
    if (!active) { return; }
    var panel = document.getElementById('__stk_element_picker');
    if (panel && panel.contains(event.target)) { return; }
    var el = event.target;
    if (!el || el.nodeType !== 1) { return; }
    selected = el;
    var rect = el.getBoundingClientRect();
    var highlight = document.getElementById('__stk_highlight');
    highlight.style.display = 'block';
    highlight.style.left = (rect.left + window.scrollX) + 'px';
    highlight.style.top = (rect.top + window.scrollY) + 'px';
    highlight.style.width = rect.width + 'px';
    highlight.style.height = rect.height + 'px';
    var panel = ensureUi();
    panel.querySelector('.__stk_sel').textContent =
      labels[target] + ': ' + makeSelector(el) + '\nKetuk "Simpan selector"';
  }, true);

  window.eruda = {
    init: function () {},
    show: show,
    hide: hide,
    isActive: function () { return active; }
  };
})();
