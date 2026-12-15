// ==UserScript==
// @name         TikTok Auto DM (streak)
// @namespace    darulkirom
// @version      1.0
// @description  Kirim 1 DM otomatis ke satu teman saat halaman TikTok dibuka (maks 1x per hari)
// @match        https://www.tiktok.com/*
// @run-at       document-idle
// @grant        none
// ==/UserScript==

(function () {
  'use strict';

  // ======== KONFIGURASI: ganti bagian ini ========
  const FRIEND_USERNAME = 'holy._.m0ly'; // tanpa @
  const MESSAGES = ['heyy apii', 'jangan lupa apinya', 'ciaa apiiii']; // dipilih acak tiap kirim
  const RANDOM = true;
  // =================================================

  const STORAGE_KEY = 'stk_last_sent_date';
  const PROFILE_BTN_SEL = '[data-e2e="message-button"]';
  // Diperbarui 2026-12-15 (dicek manual via element picker): container input yang asli
  // "message-input-area", bukan "chat-input". Fallback div[contenteditable]/textarea tetap dijaga.
  const INPUT_SEL = '[data-e2e="message-input-area"] [contenteditable="true"], [data-e2e="chat-input"] [contenteditable="true"], div[contenteditable="true"], textarea';
  const SEND_SEL = '[data-e2e="dm-new-send-btn"], [data-e2e="chat-send-button"]';

  function todayStr() {
    const d = new Date();
    return `${d.getFullYear()}-${d.getMonth() + 1}-${d.getDate()}`;
  }

  function alreadySentToday() {
    return localStorage.getItem(STORAGE_KEY) === todayStr();
  }

  function markSentToday() {
    localStorage.setItem(STORAGE_KEY, todayStr());
  }

  function pickMessage() {
    if (!MESSAGES.length) return '🔥';
    return RANDOM ? MESSAGES[Math.floor(Math.random() * MESSAGES.length)] : MESSAGES[0];
  }

  function log(...args) {
    console.log('[stk-userscript]', ...args);
  }

  function qs(sel) {
    try { return document.querySelector(sel); } catch (e) { return null; }
  }

  function isVisible(el) {
    return !!el && (el.offsetWidth > 0 || el.offsetHeight > 0 || el.getClientRects().length > 0);
  }

  function setText(el, text) {
    el.focus();
    if (el.tagName === 'TEXTAREA' || el.tagName === 'INPUT') {
      const proto = el.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;
      Object.getOwnPropertyDescriptor(proto, 'value').set.call(el, text);
      el.dispatchEvent(new Event('input', { bubbles: true }));
    } else {
      document.execCommand('selectAll', false, null);
      document.execCommand('insertText', false, text);
    }
  }

  function guessSendBtn(input) {
    const re = /send|kirim/i;
    const all = document.querySelectorAll('[data-e2e], [aria-label], button');
    for (const el of all) {
      const attrs = (el.getAttribute('data-e2e') || '') + ' ' + (el.getAttribute('aria-label') || '');
      if (re.test(attrs) && isVisible(el) && el !== input && !el.contains(input)) return el;
    }
    return findSendByPosition(input);
  }

  // Fallback paling tahan banting: cari container baris input lewat sepotong nama class
  // "InputAndSendButton" (biasanya tetap walau hash di depannya berubah), lalu ambil elemen
  // role="button"/svg paling KANAN/TERAKHIR di baris itu (ikon kirim selalu paling akhir,
  // setelah ikon gambar & emoji).
  function findSendByPosition(input) {
    let node = input.closest('[class*="InputAndSendButton"]') || input.parentElement;
    for (let d = 0; d < 6 && node; d++, node = node.parentElement) {
      const candidates = Array.from(node.querySelectorAll('svg[role="button"], button, [role="button"]'))
        .filter(el => isVisible(el) && el !== input && !el.contains(input) && !input.contains(el));
      if (candidates.length) return candidates[candidates.length - 1];
    }
    return null;
  }

  function trySend(attempt) {
    if (alreadySentToday()) { log('sudah terkirim hari ini, skip'); return; }
    if (attempt > 40) { log('timeout, elemen tidak ditemukan'); return; }

    if (location.pathname.indexOf('/login') >= 0) {
      log('belum login / cookie invalid, hentikan');
      return;
    }

    const onMessages = location.pathname.indexOf('/messages') >= 0;

    if (!onMessages) {
      // Kita di halaman profil, cari tombol "Message" lalu klik untuk masuk ke chat
      const btn = qs(PROFILE_BTN_SEL);
      if (btn && isVisible(btn)) {
        log('klik tombol Message di profil');
        btn.click();
        setTimeout(() => trySend(attempt + 1), 1500);
      } else if (location.pathname.indexOf('/@' + FRIEND_USERNAME) < 0) {
        // Belum di halaman profil teman, arahkan ke sana
        log('navigasi ke profil @' + FRIEND_USERNAME);
        location.href = 'https://www.tiktok.com/@' + FRIEND_USERNAME;
      } else {
        setTimeout(() => trySend(attempt + 1), 1000);
      }
      return;
    }

    // Kita di halaman /messages, cari kotak input
    const input = qs(INPUT_SEL);
    if (!input || !isVisible(input)) {
      setTimeout(() => trySend(attempt + 1), 1000);
      return;
    }

    const msg = pickMessage();
    log('mengetik pesan:', msg);
    setText(input, msg);

    setTimeout(() => {
      let sendBtn = qs(SEND_SEL);
      if (!isVisible(sendBtn)) sendBtn = guessSendBtn(input);
      if (sendBtn) {
        log('klik tombol kirim');
        sendBtn.click();
        markSentToday();
        log('selesai, ditandai terkirim untuk hari ini');
      } else {
        log('tombol kirim tidak ditemukan, cek selector SEND_SEL');
      }
    }, 800);
  }

  if (alreadySentToday()) {
    log('sudah terkirim hari ini (' + todayStr() + '), tidak melakukan apa-apa');
    return;
  }

  log('mulai proses kirim DM ke @' + FRIEND_USERNAME);
  setTimeout(() => trySend(0), 1500);
})();
