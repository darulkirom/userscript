(function () {
  if (window.__stkRunning) { return; }
  window.__stkRunning = true;
  var cfg = __CFG__;
  var started = Date.now();
  var clicked = false, typed = false, sawCaptcha = false, lastClick = 0;
  var LOGIN_SEL = '[data-e2e="login-modal"], #login-modal, [data-e2e="login-container"], [data-e2e="top-login-button"]';

  function finish(status, msg) {
    window.__stkDone = true;
    try { Android.result(status, msg); } catch (e) {}
  }
  function log(m) { try { Android.log(m); } catch (e) {} }
  function qs(sel) {
    if (!sel) { return null; }
    try { return document.querySelector(sel); } catch (e) { return null; }
  }
  function isVisible(el) {
    return !!el && (el.offsetWidth > 0 || el.offsetHeight > 0 || el.getClientRects().length > 0);
  }
  function desc(el) {
    if (!el) { return 'null'; }
    return el.tagName.toLowerCase() +
      '[e2e=' + (el.getAttribute('data-e2e') || '') + ',aria=' + (el.getAttribute('aria-label') || '') + ']' +
      ' "' + ((el.innerText || '').trim().slice(0, 20)) + '"';
  }
  function findByText(words) {
    var els = document.querySelectorAll('button, [role="button"], a');
    for (var i = 0; i < els.length; i++) {
      var t = (els[i].innerText || '').trim().toLowerCase();
      if (t && words.indexOf(t) >= 0 && isVisible(els[i])) { return els[i]; }
    }
    return null;
  }
  function readInput(el) {
    var v = (el.value !== undefined) ? el.value : el.innerText;
    return (v || '').trim();
  }
  function setText(el, text) {
    el.focus();
    if (el.tagName === 'TEXTAREA' || el.tagName === 'INPUT') {
      var proto = el.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;
      Object.getOwnPropertyDescriptor(proto, 'value').set.call(el, text);
      el.dispatchEvent(new Event('input', { bubbles: true }));
    } else {
      document.execCommand('selectAll', false, null);
      document.execCommand('insertText', false, text);
    }
  }
  function pressEnter(el) {
    ['keydown', 'keypress', 'keyup'].forEach(function (type) {
      el.dispatchEvent(new KeyboardEvent(type, { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true, cancelable: true }));
    });
  }
  function guessSendBtn(input) {
    var re = /send|kirim/i;
    var all = document.querySelectorAll('[data-e2e], [aria-label], button');
    for (var i = 0; i < all.length; i++) {
      var el = all[i];
      var attrs = (el.getAttribute('data-e2e') || '') + ' ' + (el.getAttribute('aria-label') || '');
      if (re.test(attrs) && isVisible(el) && el !== input && !el.contains(input)) { return el; }
    }
    var node = input.parentElement;
    for (var d = 0; d < 6 && node; d++, node = node.parentElement) {
      var bs = node.querySelectorAll('button, [role="button"]');
      var last = null;
      for (var j = 0; j < bs.length; j++) {
        if (isVisible(bs[j]) && !bs[j].contains(input)) { last = bs[j]; }
      }
      if (last) { return last; }
    }
    return null;
  }
  function waitEmpty(input, ms, cb) {
    var t0 = Date.now();
    (function poll() {
      var el = qs(cfg.input) || input;
      if (readInput(el) === '') { cb(true); return; }
      if (Date.now() - t0 > ms) { cb(false); return; }
      setTimeout(poll, 300);
    })();
  }
  function sendNow(input) {
    log('input: ' + desc(input));
    if (readInput(input) === '') { finish('fail', 'Gagal mengetik pesan ke kotak input'); return; }
    var btn = qs(cfg.send);
    if (!isVisible(btn)) { btn = guessSendBtn(input); }
    if (btn) {
      log('klik tombol kirim: ' + desc(btn));
      btn.click();
    } else {
      log('tombol kirim tidak ketemu, Enter sintetis');
      pressEnter(input);
    }
    waitEmpty(input, 2500, function (ok) {
      if (ok) { finish('ok', 'Pesan terkirim'); return; }
      log('belum terkirim, coba Enter native');
      try { input.focus(); Android.nativeEnter(); } catch (e) { log('nativeEnter error'); }
      waitEmpty(input, 3500, function (ok2) {
        if (ok2) { finish('ok', 'Pesan terkirim (Enter native)'); }
        else { finish('fail', 'Pesan belum terkirim (kotak input masih terisi): ' + desc(input)); }
      });
    });
  }
  function tick() {
    if (window.__stkDone) { return; }
    var elapsed = Date.now() - started;
    var onMessages = location.pathname.indexOf('/messages') >= 0;
    if (location.pathname.indexOf('/login') >= 0) {
      finish('login', 'Cookie tidak valid atau kedaluwarsa (diarahkan ke halaman login)');
      return;
    }
    if (qs('.captcha_verify_container, [id*="captcha"], iframe[src*="captcha"]')) {
      if (!sawCaptcha) { sawCaptcha = true; log('captcha muncul'); }
    }
    var input = qs(cfg.input);
    var profileBtn = qs(cfg.profileBtn);
    var loginUi = qs(LOGIN_SEL);
    if (elapsed > 15000 && !typed && !isVisible(input) && !isVisible(profileBtn) && isVisible(loginUi)) {
      finish('login', 'Belum login: tombol/popup login terlihat (cookie tidak diterima TikTok, coba login manual)');
      return;
    }
    if (elapsed > cfg.timeoutMs - 5000 && !typed) {
      if (sawCaptcha) { finish('captcha', 'Captcha muncul, selesaikan lewat mode layar terlihat'); }
      else { finish('fail', 'Elemen tidak ditemukan di ' + location.pathname + ' (cek selector)'); }
      return;
    }
    if (onMessages) {
      if (input && isVisible(input) && !typed) {
        typed = true;
        log('mengetik pesan');
        setText(input, cfg.message);
        setTimeout(function () { sendNow(input); }, 800);
      }
    } else if (!typed) {
      var btn = profileBtn;
      if (!isVisible(btn)) { btn = findByText(['message', 'pesan', 'kirim pesan']); }
      if (btn && Date.now() - lastClick > 8000) {
        lastClick = Date.now();
        clicked = true;
        log('klik tombol pesan');
        btn.click();
      }
    }
    setTimeout(tick, 1000);
  }
  tick();
})();
