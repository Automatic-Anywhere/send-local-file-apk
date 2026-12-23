package com.example.sendlocalfile

/**
 * HTML giao diện web giống app Android — palette cao cấp Indigo/Purple
 */
const val WEB_UI_HTML = """
<!DOCTYPE html>
<html lang="vi">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>Send Local File</title>
<style>
*{margin:0;padding:0;box-sizing:border-box;font-family:-apple-system,Roboto,Segoe UI,sans-serif}
html,body{height:100%;overflow:hidden;background:#F8FAFC}
body{display:flex;justify-content:center;height:100dvh}
#app{display:flex;flex-direction:column;width:100%;max-width:900px;height:100%;background:white;box-shadow:0 0 40px rgba(99,102,241,.15);overflow:hidden}
header{background:linear-gradient(135deg,#6366F1,#8B5CF6);color:white;padding:14px 18px;box-shadow:0 2px 6px rgba(99,102,241,.25);flex-shrink:0}
header h1{font-size:17px;font-weight:700}
header .sub{font-size:11px;opacity:.9;margin-top:3px;word-break:break-all}
.tabs{display:flex;background:#6366F1;box-shadow:0 2px 4px rgba(99,102,241,.25);flex-shrink:0}
.tab{flex:1;padding:14px;text-align:center;cursor:pointer;font-size:14px;font-weight:500;color:rgba(255,255,255,.75);border-bottom:3px solid transparent;transition:all .2s}
.tab:hover{background:rgba(255,255,255,.1)}
.tab.active{color:white;border-bottom-color:white;font-weight:700}
.panel{display:none;flex:1;flex-direction:column;overflow:hidden;min-height:0}
.panel.active{display:flex}
#messages{flex:1;overflow-y:auto;padding:16px;background:#F8FAFC;-webkit-overflow-scrolling:touch;min-height:0}
.msg{margin-bottom:14px;display:flex;flex-direction:column;max-width:75%}
.msg.mine{margin-left:auto;align-items:flex-end}
.msg.theirs{align-items:flex-start}
.msg .sender{font-size:11px;color:#64748B;margin-bottom:3px;padding:0 12px;font-weight:600}
.msg .bubble{padding:10px 14px;border-radius:18px;font-size:15px;word-wrap:break-word;position:relative;box-shadow:0 1px 3px rgba(15,23,42,.08)}
.msg.mine .bubble{background:#6366F1;color:white}
.msg.theirs .bubble{background:white;color:#0F172A}
.msg .time{font-size:10px;color:#94A3B8;margin-top:3px;padding:0 4px}
.msg .file-bubble a{text-decoration:none;color:inherit;font-weight:600;display:block;margin-bottom:2px}
.msg .file-bubble small{opacity:.8;font-size:11px}
.msg .copy-btn-mini{position:absolute;top:-8px;right:-8px;background:white;border:1px solid #E2E8F0;border-radius:50%;width:26px;height:26px;cursor:pointer;font-size:12px;display:none;align-items:center;justify-content:center;box-shadow:0 2px 4px rgba(15,23,42,.15);padding:0}
.msg:hover .copy-btn-mini{display:flex}
.input-bar{display:flex;gap:8px;padding:10px;border-top:1px solid #E2E8F0;background:white;align-items:center;box-shadow:0 -2px 6px rgba(15,23,42,.05);flex-shrink:0}
.input-bar textarea{flex:1;padding:12px 16px;border:1px solid #E2E8F0;border-radius:24px;resize:none;font-size:15px;outline:none;max-height:100px;font-family:inherit;min-width:0;background:#F8FAFC}
.input-bar textarea:focus{border-color:#6366F1}
.icon-btn{background:none;border:none;font-size:22px;cursor:pointer;padding:8px;border-radius:50%;transition:background .2s;width:44px;height:44px;display:flex;align-items:center;justify-content:center;flex-shrink:0}
.icon-btn:hover{background:#F1F5F9}
.icon-btn:disabled{opacity:.4;cursor:not-allowed}
.send-btn{background:#6366F1;color:white;border:none;width:44px;height:44px;border-radius:50%;cursor:pointer;font-size:20px;display:flex;align-items:center;justify-content:center;transition:background .2s;flex-shrink:0}
.send-btn:hover{background:#4F46E5}
.send-btn:disabled{background:#CBD5E1;cursor:not-allowed}
.share-panel{flex:1;overflow-y:auto;padding:20px;background:#F8FAFC;-webkit-overflow-scrolling:touch}
.card{background:white;border-radius
.share-panel{flex:1;overflow-y:auto;padding:20px;background:#F8FAFC;-webkit-overflow-scrolling:touch}
.card{background:white;border-radius:20px;padding:20px;margin-bottom:16px;box-shadow:0 2px 10px rgba(15,23,42,.08)}
.card h3{font-size:13px;color:#64748B;margin-bottom:10px;font-weight:600}
.card .url{font-size:16px;font-weight:700;word-break:break-all;margin-bottom:10px;color:#6366F1}
.card .sub{font-size:11px;color:#94A3B8;margin-bottom:14px}
.copy-btn{width:100%;padding:14px;background:#6366F1;color:white;border:none;border-radius:12px;cursor:pointer;font-size:15px;font-weight:600;transition:background .2s}
.copy-btn:hover{background:#4F46E5}
.copy-btn.copied{background:#10B981}
.apk-btn{width:100%;padding:14px;background:#10B981;color:white;border:none;border-radius:12px;cursor:pointer;font-size:15px;font-weight:600;transition:background .2s;text-decoration:none;display:block;text-align:center}
.apk-btn:hover{background:#059669}
.qr-container{text-align:center;padding:12px 0}
.qr-container img{max-width:260px;width:100%;border-radius:14px;padding:10px;background:white;border:1px solid #E2E8F0}
.qr-container p{font-size:12px;color:#94A3B8;margin-top:10px}
.uploading{height:3px;background:#6366F1;display:none}
</style>
</head>
<body>
<div id="app">
  <header>
    <h1 id="headerTitle">Send Local File</h1>
    <div class="sub" id="headerSub">Loading...</div>
  </header>
  <div class="tabs">
    <div class="tab active" data-tab="0">💬 Chat</div>
    <div class="tab" data-tab="1">📤 Chia sẻ</div>
  </div>
  <div class="panel active" id="panel-0">
    <div id="messages"></div>
    <div class="uploading" id="uploadingBar"></div>
    <div class="input-bar">
      <button class="icon-btn" id="fileBtn" title="Gửi file">📎</button>
      <input type="file" id="fileInput" style="display:none" multiple>
      <textarea id="msgInput" rows="1" placeholder="Nhập tin nhắn..."></textarea>
      <button class="send-btn" id="sendBtn" disabled>➤</button>
    </div>
  </div>
  <div class="panel" id="panel-1">
    <div class="share-panel">
      <div class="card">
        <h3>🔗 Link local</h3>
        <div class="url" id="shareUrl">—</div>
        <div class="sub">Mở link này trên browser (cùng WiFi) hoặc app Android</div>
        <button class="copy-btn" id="copyBtn">📋 Copy link</button>
      </div>
      <div class="card">
        <h3>📱 Mã QR</h3>
        <div class="qr-container">
          <img id="qrImg" src="" alt="QR">
          <p>Quét QR này để mở app web</p>
        </div>
      </div>
      <div class="card">
        <h3>📲 Tải app Android (APK)</h3>
        <div class="sub">Cài đặt app để chat đầy đủ tính năng</div>
        <a class="apk-btn" id="downloadApkBtn" href="https://github.com/Automatic-Anywhere/send-local-file-apk/releases/download/latest/app-debug.apk" target="_blank">⬇️ Tải APK</a>
      </div>
    </div>
  </div>
</div>
<script>
var ws = null;
var myName = '';
var serverUrl = location.origin;

(function(){
  var saved = localStorage.getItem('slf_web_name');
  if (saved && saved.length > 0) {
    myName = saved;
  } else {
    myName = 'Web-' + Math.floor(Math.random()*9000+1000);
    localStorage.setItem('slf_web_name', myName);
  }
})();

document.getElementById('headerSub').textContent = serverUrl + '  •  ' + myName;
document.getElementById('shareUrl').textContent = serverUrl;
document.getElementById('qrImg').src = '/qr?text=' + encodeURIComponent(serverUrl) + '&t=' + Date.now();

connect();

function connect() {
  var proto = location.protocol === 'https:' ? 'wss:' : 'ws:';
  ws = new WebSocket(proto + '//' + location.host + '/ws');
  ws.onopen = function() {
    document.getElementById('sendBtn').disabled = false;
    document.getElementById('headerSub').textContent = serverUrl + '  •  ' + myName + '  •  ✅ Connected';
  };
  ws.onmessage = function(ev) {
    try {
      var d = JSON.parse(ev.data);
      if (d.type === 'message') addMessage(d);
    } catch (e) {}
  };
  ws.onclose = function() {
    document.getElementById('sendBtn').disabled = true;
    document.getElementById('headerSub').textContent = serverUrl + '  •  ' + myName + '  •  ❌ Disconnected';
    setTimeout(connect, 2000);
  };
  ws.onerror = function() {};
}

function addMessage(msg) {
  var box = document.getElementById('messages');
  var isMine = msg.sender === myName;
  var div = document.createElement('div');
  div.className = 'msg ' + (isMine ? 'mine' : 'theirs');
  if (!isMine) {
    var s = document.createElement('div');
    s.className = 'sender';
    s.textContent = msg.sender;
    div.appendChild(s);
  }
  var bubble = document.createElement('div');
  bubble.className = 'bubble';
  if (msg.fileUrl) {
    bubble.className += ' file-bubble';
    var a = document.createElement('a');
    a.href = msg.fileUrl.startsWith('http') ? msg.fileUrl : location.origin + msg.fileUrl;
    a.target = '_blank';
    a.textContent = '📎 ' + msg.fileName;
    var sz = document.createElement('small');
    sz.textContent = Math.floor(msg.fileSize/1024) + ' KB';
    bubble.appendChild(a);
    bubble.appendChild(sz);
  } else {
    bubble.textContent = msg.text;
  }
  var copyBtn = document.createElement('button');
  copyBtn.className = 'copy-btn-mini';
  copyBtn.title = 'Copy';
  copyBtn.textContent = '📋';
  var copyText = msg.fileUrl
    ? (msg.fileUrl.startsWith('http') ? msg.fileUrl : location.origin + msg.fileUrl)
    : msg.text;
  copyBtn.onclick = function(ev) {
    ev.stopPropagation();
    if (navigator.clipboard) {
      navigator.clipboard.writeText(copyText).then(function() {
        copyBtn.textContent = '✓';
        setTimeout(function(){ copyBtn.textContent = '📋'; }, 1000);
      });
    }
  };
  bubble.appendChild(copyBtn);
  div.appendChild(bubble);
  var t = document.createElement('div');
  t.className = 'time';
  t.textContent = fmtTime(msg.timestamp);
  div.appendChild(t);
  box.appendChild(div);
  box.scrollTop = box.scrollHeight;
}

function fmtTime(ts) {
  try {
    var d = new Date(ts);
    return String(d.getHours()).padStart(2,'0') + ':' + String(d.getMinutes()).padStart(2,'0');
  } catch (e) { return ''; }
}

function sendText() {
  var inp = document.getElementById('msgInput');
  var text = inp.value.trim();
  if (!text || !ws || ws.readyState !== 1) return;
  ws.send(JSON.stringify({
    sender: myName,
    text: text,
    timestamp: Date.now(),
    fileUrl: '',
    fileName: '',
    fileSize: 0
  }));
  inp.value = '';
  inp.style.height = 'auto';
}

document.getElementById('sendBtn').onclick = sendText;
document.getElementById('msgInput').addEventListener('keydown', function(e) {
  if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); sendText(); }
});
document.getElementById('msgInput').addEventListener('input', function(e) {
  e.target.style.height = 'auto';
  e.target.style.height = Math.min(e.target.scrollHeight, 100) + 'px';
});

document.getElementById('fileBtn').onclick = function() {
  document.getElementById('fileInput').click();
};

document.getElementById('fileInput').onchange = async function(e) {
  var files = Array.from(e.target.files);
  if (files.length === 0) return;
  var bar = document.getElementById('uploadingBar');
  bar.style.display = 'block';
  for (var i = 0; i < files.length; i++) {
    var file = files[i];
    try {
      var fd = new FormData();
      fd.append('file', file, file.name);
      var resp = await fetch(location.origin + '/upload', { method: 'POST', body: fd });
      if (!resp.ok) continue;
      var url = (await resp.text()).trim();
      ws.send(JSON.stringify({
        sender: myName,
        text: '',
        timestamp: Date.now(),
        fileUrl: url,
        fileName: file.name,
        fileSize: file.size
      }));
    } catch (err) { console.error(err); }
  }
  bar.style.display = 'none';
  e.target.value = '';
};

document.querySelectorAll('.tab').forEach(function(t) {
  t.onclick = function() {
    document.querySelectorAll('.tab').forEach(function(x) { x.classList.remove('active'); });
    document.querySelectorAll('.panel').forEach(function(x) { x.classList.remove('active'); });
    t.classList.add('active');
    document.getElementById('panel-' + t.dataset.tab).classList.add('active');
  };
});

document.getElementById('copyBtn').onclick = async function() {
  try {
    await navigator.clipboard.writeText(serverUrl);
    var b = document.getElementById('copyBtn');
    b.textContent = '✅ Copied!';
    b.classList.add('copied');
    setTimeout(function() {
      b.textContent = '📋 Copy link';
      b.classList.remove('copied');
    }, 1500);
  } catch (e) { alert('Copy failed: ' + serverUrl); }
};
</script>
</body>
</html>
"""
