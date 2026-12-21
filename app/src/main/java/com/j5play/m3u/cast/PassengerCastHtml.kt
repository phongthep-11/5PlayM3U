package com.j5play.m3u.cast

/**
 * Self-contained responsive dark-mode mobile web remote served locally over LAN/Hotspot
 * so passengers on iPhone or Android can scan the QR code and control J5PlayM3U with zero app install
 * and zero external CDN dependencies.
 */
object PassengerCastHtml {

    fun renderPage(): String = """
<!DOCTYPE html>
<html lang="th">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<title>J5PlayM3U — รีโมทผู้โดยสาร</title>
<style>
  :root {
    --bg: #eef2f7;
    --card: #ffffff;
    --card2: #f4f7fb;
    --input-bg: #f8fafc;
    --border: #dce3ee;
    --cyan: #2563eb;
    --indigo: #4f46e5;
    --emerald: #16a34a;
    --amber: #d97706;
    --rose: #e11d48;
    --text: #0f172a;
    --muted: #475569;
  }
  @media (prefers-color-scheme: dark) {
    :root {
      --bg: #070b12;
      --card: #111927;
      --card2: #182336;
      --input-bg: #090f1a;
      --border: rgba(255,255,255,0.10);
      --cyan: #38bdf8;
      --indigo: #6366f1;
      --emerald: #34d399;
      --amber: #fbbf24;
      --rose: #fb7185;
      --text: #f1f5f9;
      --muted: #94a3b8;
    }
  }
  * { box-sizing: border-box; -webkit-tap-highlight-color: transparent; }
  body {
    margin: 0; padding: 14px 14px 36px;
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Noto Sans Thai", sans-serif;
    background: var(--bg); color: var(--text);
  }
  .wrap { max-width: 540px; margin: 0 auto; display: flex; flex-direction: column; gap: 14px; }
  .header { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
  .brand { display: flex; align-items: center; gap: 10px; }
  .logo {
    width: 38px; height: 38px; border-radius: 12px;
    background: linear-gradient(135deg, var(--cyan), var(--indigo));
    display: flex; align-items: center; justify-content: center;
    font-weight: 800; color: #fff; font-size: 15px;
  }
  .title { font-size: 17px; font-weight: 700; line-height: 1.2; }
  .sub { font-size: 12px; color: var(--muted); }
  .pill {
    display: inline-flex; align-items: center; gap: 6px;
    background: var(--card); border: 1px solid var(--border);
    border-radius: 999px; padding: 5px 10px; font-size: 12px; font-weight: 600;
  }
  .dot { width: 8px; height: 8px; border-radius: 50%; background: var(--emerald); }
  .card {
    background: var(--card); border: 1px solid var(--border);
    border-radius: 18px; padding: 14px;
    box-shadow: 0 2px 8px rgba(15,23,42,0.04);
  }
  .section-label { font-size: 13px; font-weight: 700; color: var(--muted); margin-bottom: 10px; display: flex; justify-content: space-between; align-items: center; }
  .now-title { font-size: 15px; font-weight: 700; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  .now-url { font-size: 12px; color: var(--cyan); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; margin-top: 2px; }
  .input-row { display: flex; gap: 8px; }
  input[type="text"], input[type="password"] {
    width: 100%; background: var(--input-bg); color: var(--text);
    border: 1px solid var(--border); border-radius: 14px;
    padding: 12px 14px; font-size: 15px; outline: none;
  }
  input:focus { border-color: var(--cyan); }
  .btn-row { display: flex; gap: 8px; margin-top: 10px; flex-wrap: wrap; }
  button {
    border: 0; border-radius: 13px; padding: 11px 13px;
    font-size: 14px; font-weight: 700; cursor: pointer;
    color: var(--text); background: var(--card2);
    border: 1px solid var(--border);
    transition: transform .08s ease, opacity .12s ease;
  }
  button:active { transform: scale(0.96); opacity: 0.85; }
  .btn-primary { background: linear-gradient(135deg, #2563eb, #1d4ed8); border-color: transparent; color: #fff; flex: 1; }
  .btn-karaoke { background: rgba(217,119,6,0.12); border-color: rgba(217,119,6,0.32); color: var(--amber); }
  .btn-split { background: rgba(22,163,74,0.12); border-color: rgba(22,163,74,0.32); color: var(--emerald); }
  .grid-4 { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; }
  .grid-3 { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; }
  .portal {
    display: flex; flex-direction: column; align-items: center; justify-content: center;
    padding: 10px 6px; border-radius: 14px; background: var(--card2);
    border: 1px solid var(--border); font-size: 12px; font-weight: 600; gap: 4px;
  }
  .portal span { font-size: 18px; }
  .ctrl-btn { padding: 12px 6px; font-size: 13px; display: flex; flex-direction: column; align-items: center; gap: 3px; }
  .ctrl-btn b { font-size: 16px; }
  .list { display: flex; flex-direction: column; gap: 7px; max-height: 300px; overflow-y: auto; margin-top: 8px; }
  .row-item {
    display: flex; align-items: center; justify-content: space-between; gap: 10px;
    background: var(--card2); border: 1px solid var(--border); border-radius: 13px;
    padding: 10px 12px; text-align: left; width: 100%;
  }
  .row-item .name { font-size: 14px; font-weight: 600; color: var(--text); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  .row-item .meta { font-size: 11px; color: var(--muted); }
  .chips { display: flex; gap: 6px; overflow-x: auto; padding-bottom: 4px; }
  .chip { padding: 6px 12px; border-radius: 999px; font-size: 12px; white-space: nowrap; }
  .chip.active { background: var(--cyan); border-color: var(--cyan); color: #fff; }
  .toast {
    position: fixed; left: 50%; bottom: 18px; transform: translateX(-50%);
    background: rgba(15,23,42,0.96); border: 1px solid rgba(56,189,248,0.45);
    color: #fff; padding: 10px 16px; border-radius: 999px; font-size: 13px; font-weight: 600;
    opacity: 0; pointer-events: none; transition: opacity .2s ease; z-index: 99; max-width: 90vw;
    white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
  }
  .toast.show { opacity: 1; }
  .hidden { display: none !important; }
  .pin-box { text-align: center; padding: 24px 16px; }
  .pin-box h2 { margin: 0 0 8px; font-size: 18px; }
  .pin-box p { margin: 0 0 16px; font-size: 13px; color: var(--muted); }
</style>
</head>
<body>
<div class="wrap">
  <div class="header">
    <div class="brand">
      <div class="logo">J5</div>
      <div>
        <div class="title">J5PlayM3U รีโมทผู้โดยสาร</div>
        <div class="sub">ส่งคลิป หนัง &amp; ช่องทีวีขึ้นจอรถทันที</div>
      </div>
    </div>
    <div class="pill"><span class="dot" id="statusDot"></span><span id="statusBadge">เชื่อมต่อแล้ว</span></div>
  </div>

  <div id="pinGate" class="card pin-box hidden">
    <h2>ใส่รหัส PIN 4 หลักบนจอรถ</h2>
    <p>ดูรหัส PIN ที่หน้าต่าง QR Code บนหน้าจอรถ หรือสแกน QR ใหม่เพื่อเข้าอัตโนมัติ</p>
    <div class="input-row">
      <input id="pinInput" type="password" inputmode="numeric" maxlength="6" placeholder="เช่น 1234">
      <button class="btn-primary" style="flex:0 0 110px" onclick="submitPin()">เข้าใช้งาน</button>
    </div>
  </div>

  <div id="mainApp" class="hidden" style="display:flex;flex-direction:column;gap:14px;">
    <div class="card">
      <div class="section-label">
        <span>กำลังแสดงบนจอรถ</span>
        <span id="extraBadges" style="color:var(--amber)"></span>
      </div>
      <div class="now-title" id="nowTitle">กำลังซิงก์สถานะ...</div>
      <div class="now-url" id="nowSub">—</div>
    </div>

    <div class="card">
      <div class="section-label">ค้นหา YouTube / วางลิงก์เว็บหนัง</div>
      <input id="queryInput" type="text" placeholder="พิมพ์ชื่อคลิป ชื่อเพลง หรือวางลิงก์ https://..." onkeydown="if(event.key==='Enter'){sendPrimary();}">
      <div class="btn-row">
        <button class="btn-primary" onclick="sendPrimary()">▶ เปิดบนจอรถ</button>
        <button class="btn-karaoke" onclick="sendKaraoke()">🎤 คาราโอเกะ</button>
        <button class="btn-split" onclick="sendSecondary()">⬇ ส่งลงจอล่าง</button>
      </div>
    </div>

    <div class="card">
      <div class="section-label">ทางลัดเว็บหนัง &amp; บริการยอดนิยม</div>
      <div class="grid-4">
        <button class="portal" onclick="openPortal('https://m.youtube.com','YouTube',false)"><span>▶</span>YouTube</button>
        <button class="portal" onclick="openPortal('https://www.viu.com','Viu',false)"><span>🎬</span>Viu</button>
        <button class="portal" onclick="openPortal('https://www.iq.com','iQIYI',false)"><span>🎞</span>iQIYI</button>
        <button class="portal" onclick="openPortal('https://wetv.vip','WeTV',false)"><span>📺</span>WeTV</button>
        <button class="portal" onclick="openPortal('https://www.bilibili.tv','Bilibili',false)"><span>✨</span>Bilibili</button>
        <button class="portal" onclick="openPortal('https://movie.trueid.net','TrueID',false)"><span>🍿</span>TrueID</button>
        <button class="portal" onclick="openPortal('https://www.google.com/maps','Google Maps',false)"><span>🗺</span>Maps</button>
        <button class="portal" onclick="openEvChargers()"><span>⚡</span>ชาร์จ EV</button>
      </div>
    </div>

    <div class="card">
      <div class="section-label">รีโมทควบคุมจอรถ</div>
      <div class="grid-4">
        <button class="ctrl-btn" onclick="sendCtrl('seek_back')"><b>⏪</b>-10 วิ</button>
        <button class="ctrl-btn" onclick="sendCtrl('play_pause')" style="color:var(--cyan)"><b>⏯</b>เล่น/หยุด</button>
        <button class="ctrl-btn" onclick="sendCtrl('seek_fwd')"><b>⏩</b>+10 วิ</button>
        <button class="ctrl-btn" onclick="sendCtrl('fullscreen')"><b>⛶</b>เต็มจอ</button>
        <button class="ctrl-btn" onclick="sendCtrl('prev_channel')"><b>⏮</b>ช่องก่อน</button>
        <button class="ctrl-btn" onclick="sendCtrl('next_channel')"><b>⏭</b>ช่องถัดไป</button>
        <button class="ctrl-btn" onclick="sendCtrl('split_toggle')"><b>⊞</b>2 จอ</button>
        <button class="ctrl-btn" onclick="sendCtrl('dimmer_cycle')"><b>🌙</b>ลดแสง</button>
      </div>
      <div class="btn-row" style="margin-top:8px;">
        <button style="flex:1" onclick="sendCtrl('back')">◀ ย้อนกลับ</button>
        <button style="flex:1" onclick="sendCtrl('reload')">↻ รีโหลด</button>
        <button style="flex:1" onclick="sendCtrl('home')">🏠 หน้าแรก</button>
      </div>
    </div>

    <div id="cwCard" class="card hidden">
      <div class="section-label">ดูต่อจากที่ค้างไว้ (Continue Watching)</div>
      <div id="cwList" class="list"></div>
    </div>

    <div class="card">
      <div class="section-label">
        <span>เปลี่ยนช่องทีวี M3U</span>
        <span id="chCount" style="color:var(--cyan)">0 ช่อง</span>
      </div>
      <div class="chips">
        <button id="chipAll" class="chip active" onclick="setFavOnly(false)">ทั้งหมด</button>
        <button id="chipFav" class="chip" onclick="setFavOnly(true)">★ ช่องโปรด</button>
      </div>
      <input id="chSearch" type="text" placeholder="ค้นหาชื่อช่องทีวี..." oninput="renderChannels()" style="margin-top:6px;">
      <div id="chList" class="list"></div>
    </div>
  </div>
</div>
<div id="toast" class="toast"></div>

<script>
  let pin = new URLSearchParams(location.search).get('pin') || sessionStorage.getItem('j5_pin') || '';
  if (pin) sessionStorage.setItem('j5_pin', pin);
  let allChannels = [];
  let favOnly = false;
  let toastTimer = null;

  function showToast(msg) {
    const el = document.getElementById('toast');
    el.textContent = msg;
    el.classList.add('show');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.remove('show'), 2600);
  }

  function showPinGate(show) {
    document.getElementById('pinGate').classList.toggle('hidden', !show);
    document.getElementById('mainApp').classList.toggle('hidden', show);
  }

  function submitPin() {
    const val = document.getElementById('pinInput').value.trim();
    if (!val) return;
    pin = val;
    sessionStorage.setItem('j5_pin', pin);
    refreshStatus();
  }

  async function apiFetch(path, options = {}) {
    const headers = Object.assign({ 'X-J5-Pin': pin }, options.headers || {});
    const res = await fetch(path, Object.assign({}, options, { headers }));
    if (res.status === 401) {
      showPinGate(true);
      document.getElementById('statusBadge').textContent = 'ต้องใส่ PIN';
      document.getElementById('statusDot').style.background = '#fbbf24';
      throw new Error('unauthorized');
    }
    return res.json();
  }

  async function postAction(payload, okMsg) {
    try {
      const data = await apiFetch('/api/action', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });
      showToast(data.message || okMsg || 'ส่งคำสั่งขึ้นจอรถแล้ว');
      setTimeout(refreshStatus, 400);
    } catch (e) {
      if (e.message !== 'unauthorized') showToast('เชื่อมต่อจอรถไม่ได้ ลองเช็ก Wi-Fi/Hotspot');
    }
  }

  function sendPrimary() {
    const q = document.getElementById('queryInput').value.trim();
    if (!q) return showToast('กรุณาพิมพ์คำค้นหาหรือวางลิงก์ก่อน');
    postAction({ action: 'open_url', url: q, targetPane: 'primary' }, 'ส่งขึ้นจอรถแล้ว');
    document.getElementById('queryInput').value = '';
  }

  function sendSecondary() {
    const q = document.getElementById('queryInput').value.trim();
    if (!q) return showToast('กรุณาพิมพ์คำค้นหาหรือวางลิงก์ก่อน');
    postAction({ action: 'open_url', url: q, targetPane: 'secondary' }, 'ส่งลงจอล่าง (2 จอ) แล้ว');
    document.getElementById('queryInput').value = '';
  }

  function sendKaraoke() {
    const q = document.getElementById('queryInput').value.trim();
    if (!q) return showToast('กรุณาพิมพ์ชื่อเพลงคาราโอเกะก่อน');
    postAction({ action: 'karaoke', query: q }, 'เปิดคาราโอเกะบนจอรถแล้ว');
    document.getElementById('queryInput').value = '';
  }

  function openPortal(url, title, desktop) {
    postAction({ action: 'open_url', url, title, desktopMode: desktop, targetPane: 'primary' }, 'เปิด ' + title + ' บนจอรถแล้ว');
  }

  function openEvChargers() {
    postAction({
      action: 'open_url',
      url: 'https://www.google.com/maps/search/EV+charging+station/',
      title: 'สถานีชาร์จ EV ใกล้ฉัน',
      targetPane: 'secondary'
    }, 'เปิดแผนที่สถานีชาร์จ EV บนจอล่างแล้ว');
  }

  function sendCtrl(cmd) {
    postAction({ action: 'control', command: cmd }, 'ส่งคำสั่งแล้ว');
  }

  function setFavOnly(v) {
    favOnly = v;
    document.getElementById('chipAll').classList.toggle('active', !v);
    document.getElementById('chipFav').classList.toggle('active', v);
    renderChannels();
  }

  function escHtml(s) {
    return String(s || '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  }

  function formatSec(sec) {
    sec = Math.max(0, Math.floor(sec || 0));
    const h = Math.floor(sec / 3600), m = Math.floor((sec % 3600) / 60), s = sec % 60;
    const pad = n => String(n).padStart(2, '0');
    return h > 0 ? h + ':' + pad(m) + ':' + pad(s) : m + ':' + pad(s);
  }

  function renderChannels() {
    const q = (document.getElementById('chSearch').value || '').trim().toLowerCase();
    const filtered = allChannels.filter(ch => {
      if (favOnly && !ch.favorite) return false;
      if (!q) return true;
      return (ch.name || '').toLowerCase().includes(q) || (ch.group || '').toLowerCase().includes(q);
    });
    const list = document.getElementById('chList');
    if (!filtered.length) {
      list.innerHTML = '<div style="color:var(--muted);font-size:13px;padding:8px;">ไม่พบช่องทีวี</div>';
      return;
    }
    list.innerHTML = filtered.slice(0, 80).map(ch =>
      '<button class="row-item" onclick="playChannel(\'' + escHtml(ch.id) + '\')">' +
      '<div style="min-width:0;flex:1"><div class="name">' + (ch.favorite ? '★ ' : '') + escHtml(ch.name) + '</div>' +
      '<div class="meta">' + escHtml(ch.group) + '</div></div>' +
      '<span style="color:var(--cyan);font-size:13px;font-weight:700">▶</span></button>'
    ).join('');
  }

  function playChannel(id) {
    postAction({ action: 'play_channel', channelId: id }, 'กำลังเปลี่ยนช่องบนจอรถ');
  }

  function resumeContinue(id) {
    postAction({ action: 'resume_continue', id }, 'เปิดดูต่อบนจอรถแล้ว');
  }

  async function refreshStatus() {
    try {
      const s = await apiFetch('/api/status');
      showPinGate(false);
      document.getElementById('statusBadge').textContent = 'เชื่อมต่อแล้ว';
      document.getElementById('statusDot').style.background = '#34d399';
      document.getElementById('nowTitle').textContent = s.title || 'J5PlayM3U';
      document.getElementById('nowSub').textContent = s.mode === 'M3U_PLAYER' ? 'กำลังเล่นทีวี / วิดีโอ M3U' : (s.url || '');
      const badges = [];
      if (s.splitScreenEnabled) badges.push('2 จอ');
      if (s.nightDimmer && s.nightDimmer !== 'OFF') badges.push('ลดแสง');
      if (s.sleepTimerRemainingSec > 0) badges.push('⏱ ' + formatSec(s.sleepTimerRemainingSec));
      document.getElementById('extraBadges').textContent = badges.join(' • ');

      allChannels = s.channels || [];
      document.getElementById('chCount').textContent = allChannels.length + ' ช่อง';
      renderChannels();

      const cw = s.continueWatching || [];
      const cwCard = document.getElementById('cwCard');
      if (cw.length > 0) {
        cwCard.classList.remove('hidden');
        document.getElementById('cwList').innerHTML = cw.slice(0, 6).map(item =>
          '<button class="row-item" onclick="resumeContinue(\'' + escHtml(item.id) + '\')">' +
          '<div style="min-width:0;flex:1"><div class="name">' + escHtml(item.title) + '</div>' +
          '<div class="meta">' + (item.positionSeconds > 0 ? 'ค้างที่ ' + formatSec(item.positionSeconds) : 'แตะเพื่อดูต่อ') + '</div></div>' +
          '<span style="color:var(--amber);font-size:13px;font-weight:700">▶ ดูต่อ</span></button>'
        ).join('');
      } else {
        cwCard.classList.add('hidden');
      }
    } catch (e) {
      if (e.message !== 'unauthorized') {
        document.getElementById('statusBadge').textContent = 'ขาดการเชื่อมต่อ';
        document.getElementById('statusDot').style.background = '#fb7185';
      }
    }
  }

  refreshStatus();
  setInterval(refreshStatus, 3000);
</script>
</body>
</html>
    """.trimIndent()
}
