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
  function sendNow(input) {
    if (readInput(input) === '') { finish('fail', 'Gagal mengetik pesan ke kotak input'); return; }
    var btn = qs(cfg.send);
    if (btn && isVisible(btn)) { btn.click(); } else { pressEnter(input); }
    setTimeout(function () {
      var again = qs(cfg.input) || input;
      if (readInput(again) === '') { finish('ok', 'Pesan terkirim'); }
      else { finish('fail', 'Pesan belum terkirim (kotak input masih terisi)'); }
    }, 2000);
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
    if (elapsed > cfg.timeoutMs - 5000) {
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
    } else {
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
