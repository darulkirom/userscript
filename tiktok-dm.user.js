// ==UserScript==
// @name         TikTok Auto DM (streak)
// @namespace    darulkirom
// @version      1.2
// @description  Kirim 1 DM otomatis ke satu teman saat halaman TikTok dibuka (maks 1x per hari)
// @match        https://www.tiktok.com/*
// @run-at       document-idle
// @grant        none
// @updateURL    https://raw.githubusercontent.com/darulkirom/userscript/main/tiktok-dm.user.js
// @downloadURL  https://raw.githubusercontent.com/darulkirom/userscript/main/tiktok-dm.user.js
// ==/UserScript==

(async function () {
  'use strict';

  // ======== KONFIGURASI ========
  const FRIEND_USERNAME = 'holy._.m0ly'; // tanpa @
  const MESSAGES = ['heyy apii', 'jangan lupa apinya', 'ciaa apiiii']; // dipilih acak
  const TANDAI_HARIAN = false; // false = TANPA batas 1x/hari (mode tes, kirim tiap halaman dibuka). Ganti true kalau sudah beres.
  // =============================

  const KEY = 'stk_last_sent_date';
  const BTN_MESSAGE = '[data-e2e="message-button"]';
  const INPUT = '[data-e2e="message-input-area"] [contenteditable="true"], div[contenteditable="true"]';
  const BTN_SEND = '[data-e2e="dm-new-send-btn"], [data-e2e="chat-send-button"]';

  const sleep = ms => new Promise(r => setTimeout(r, ms));
  const vis = e => !!e && e.getClientRects().length > 0;
  const today = () => { const d = new Date(); return d.getFullYear() + '-' + (d.getMonth() + 1) + '-' + d.getDate(); };

  // toast kecil di layar biar kelihatan di HP (tanpa buka Console)
  function toast(text) {
    console.log('[stk-userscript]', text);
    let el = document.getElementById('stk-toast');
    if (!el) {
      el = document.createElement('div');
      el.id = 'stk-toast';
      el.style.cssText = 'position:fixed;left:8px;bottom:8px;z-index:2147483647;background:#000c;color:#fff;font:12px sans-serif;padding:6px 10px;border-radius:8px;max-width:80vw;pointer-events:none';
      document.body.appendChild(el);
    }
    el.textContent = 'DM: ' + text;
  }

  async function waitFor(fn, timeout = 15000) {
    const start = Date.now();
    while (Date.now() - start < timeout) {
      const el = fn();
      if (el) return el;
      await sleep(300);
    }
    return null;
  }

  toast('script jalan (v1.2)');

  if (TANDAI_HARIAN && localStorage.getItem(KEY) === today()) {
    return toast('sudah terkirim hari ini, skip');
  }
  if (location.pathname.includes('/login')) {
    return toast('belum login, berhenti');
  }

  await sleep(1500);

  const onMessages = location.pathname.includes('/messages');
  const onProfile = location.pathname.toLowerCase().includes('/@' + FRIEND_USERNAME.toLowerCase());

  // 1. pastikan di profil teman (reload halaman, script jalan lagi di sana)
  if (!onMessages && !onProfile) {
    toast('menuju profil @' + FRIEND_USERNAME);
    location.href = 'https://www.tiktok.com/@' + FRIEND_USERNAME;
    return;
  }

  // 2. klik tombol Message (dilewati kalau sudah di halaman chat)
  if (!onMessages) {
    const btn = await waitFor(() => { const e = document.querySelector(BTN_MESSAGE); return vis(e) && e; });
    if (!btn) return toast('GAGAL: tombol Message tidak ketemu');
    toast('klik Message');
    btn.click();
  }

  // 3. ketik pesan
  const input = await waitFor(() => Array.from(document.querySelectorAll(INPUT)).find(vis));
  if (!input) return toast('GAGAL: kotak input tidak ketemu');
  const msg = MESSAGES[Math.floor(Math.random() * MESSAGES.length)];
  toast('mengetik: ' + msg);
  input.focus();
  document.execCommand('selectAll', false, null);
  document.execCommand('insertText', false, msg);
  await sleep(800);

  // 4. kirim: tombol kirim, kalau tidak ada tekan Enter
  const send = document.querySelector(BTN_SEND);
  if (vis(send)) {
    toast('klik tombol kirim');
    send.click();
  } else {
    toast('tombol kirim tidak ketemu, coba Enter');
    ['keydown', 'keypress', 'keyup'].forEach(t =>
      input.dispatchEvent(new KeyboardEvent(t, { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true }))
    );
  }

  // 5. cek hasil: kotak input kosong = terkirim
  const cleared = await waitFor(() => (input.textContent || '').trim() === '', 5000);
  if (cleared) {
    if (TANDAI_HARIAN) localStorage.setItem(KEY, today());
    toast('terkirim ✔');
  } else {
    toast('GAGAL: pesan masih di kotak input, belum terkirim');
  }
})();
