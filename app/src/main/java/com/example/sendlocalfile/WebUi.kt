package com.example.sendlocalfile

/**
 * HTML giao diện web giống app Android, phục vụ tại GET /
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
html,body{height:100%;overflow:hidden;background:#f5f5f5}
body{display:flex;justify-content:center}
#app{display:flex;flex-direction:column;width:100%;max-width:900px;height:100vh;background:white;box-shadow:0 0 30px rgba(0,0,0,.1)}
header{background:#1976d2;color:white;padding:12px 16px;box-shadow:0 2px 4px rgba(0,0,0,.1)}
header h1{font-size:16px;font-weight:600}
header .sub{font-size:11px;opacity:.85;margin-top:2px;word-break:break-all}
.tabs{display:flex;background:white;border-bottom:1px solid #e0e0e0}
.tab{flex:1;padding:14px;text-align:center;cursor:pointer;font-size:14px;font-weight:500;border-bottom:3px solid transparent;transition:all .2s}
.tab:hover{background:#f5f5f5}
.tab.active{color:#1976d2;border-bottom-color:#1976d2}
.panel{display:none;flex:1;flex-direction:column;overflow:hidden}
.panel.active{display:flex}
#messages{flex:1;overflow-y:auto;padding:16px}
.msg{margin-bottom:12px;display:flex;flex-direction:column;max-width:75%}
.msg.mine{margin-left:auto;align-items:flex-end}
.msg.theirs{align-items:flex-start}
.msg .sender{font-size:11px;color:#666;margin-bottom:2px;padding:0 12px}
.msg .bubble{padding:10px 14px;border-radius:18px;font-size:15px;word-wrap:break-word;position:relative}
.msg.mine .bubble{background:#0084ff;color:white}
.msg.theirs .bubble{background:#e4e6eb;color:black}
.msg .time{font-size:10px;color:#888;margin-top:2px;padding:0 4px}
.msg .file-bubble a{text-decoration:none;color:inherit;font-weight:600;display:block;margin-bottom:2px}
.msg .file-bubble small{opacity:.8;font-size:11px}
.msg .copy-btn-mini{position:absolute;top:-6px;right:-6px;background:white;border:1px solid #ddd;border-radius:50%;width:24px;height:24px;cursor:pointer;font-size:12px;display:none;align-items:center;justify-content:center;box-shadow:0 1px 3px rgba(0,0,0,.15)}
.msg:hover .copy-btn-mini{display:flex}
.input-bar{display:flex;gap:8px;padding:8px;border-top:1px solid #e0e0e0;background:white;align-items:center}
.input-bar textarea{flex:1;padding:10px 14px;border:1px solid #ddd;border-radius:24px;resize:none;font-size:15px;outline:none;max-height:100px;font-family:inherit}
.input-bar textarea:focus{border-color:#1976d2}
.icon-btn{background:none;border:none;font-size:22px;cursor:pointer;padding:8px;border-radius:50%;transition:background .2s}
.icon-btn:hover{background:#f0f0f0}
.icon-btn:disabled{opacity:.4;cursor:not-allowed}
.send-btn{background:#1976d2;color:white;border:none;width:44px;height:44px;border-radius:50%;cursor:pointer;font-size:20px;display:flex;align-items:center;justify-content:center;transition:background .2s}
.send-btn:hover{background:#1565c0}
.send-btn:disabled{background:#ccc;cursor:not-allowed}
.share-panel{padding:24px;overflow-y:auto}
.card{background:white;border:1px solid #e0e0e0;border-radius:12px;padding:16px;margin-bottom:16px;box-shadow:0 1px 3px rgba(0,0,0,.05)}
.card h3{font-size:13px;color:#666;margin-bottom:8px;font-weight:500}
.card .url{font-size:16px;font-weight:600;word-break:break-all;margin-bottom:12px}
.copy-btn{width:100%;padding:12px;background:#1976d2;color:white;border:none;border-radius:8px;cursor:pointer;font-size:15px;font-weight:500}
.copy-btn:hover{background:#1565c0}
.copy-btn.copied{background:#4caf50}
.qr-container{text-align:center;padding:16px}
.qr-container img{max-width:280px;width:100%;border:1px solid #e0e0e0;border-radius:12px;padding:12px;background:white}
.qr-container p{font-size:12px;color:#666;margin-top:8px}
.uploading{height:3px;background:linear-gradient(90deg,#1976d2 0%,#1976d2 50%,transparent 50%);background-size:200% 100%;animation:slide 1s linear infinite;display:none}
@keyframes slide{0%{background-position:200% 0}100%{background-position:-200% 0}}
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
        <button class="copy-btn" id="copyBtn">📋 Copy link</button>
      </div>
      <div class="card">
        <div class="qr-container">
          <h3 style="font-size:15px;color:#000;margin-bottom:12px">📱 Mã QR</h3>
          <img id="qrImg" src="" alt="QR" style="display:none">
          <p>Người khác quét QR này để mở app web</p>
        </div>
      </div>
    </div>
  </div>
</div>
<script>
var ws = null;
var myName = '';
var serverUrl = location.origin;

(function initName(){
  var saved = localStorage.getItem('slf_web_name');
  if (saved && saved.length > 0) {
    myName = saved;
  } else {
    myName = 'Web-' + Math.floor(Math.random()*9000+1000);
    localStorage.setItem('slf_web_name', myName);
  }
})();

document.getElementById('headerTitle').textContent = '📱 Web Client';
document.getElementById('headerSub').textContent = serverUrl + '  •  ' + myName;
document.getElementById('shareUrl').textContent = serverUrl;

// Vẽ QR bằng endpoint /qr của server
function renderQR() {
  var img = document.getElementById('qrImg');
  img.src = '/qr?text=' + encodeURIComponent(serverUrl) + '&t=' + Date.now();
  img.style.display = 'block';
}
renderQR();

connect();

function connect() {
  var proto = location.protocol === 'https:' ? 'wss:' : 'ws:';
  ws = new WebSocket(proto + '//' + location.host + '/ws');

  ws.onopen = function() {
    document.getElementById('sendBtn').disabled = false;
  };

  ws.onmessage = function(ev) {
    try {
      var d = JSON.parse(ev.data);
      if (d.type === 'message') addMessage(d);
    } catch (e) {}
  };

  ws.onclose = function() {
    document.getElementById('sendBtn').disabled = true;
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

  // Nút copy góc trên bên phải của bubble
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
    } else {
      var ta = document.createElement('textarea');
      ta.value = copyText;
      document.body.appendChild(ta);
      ta.select();
      document.execCommand('copy');
      document.body.removeChild(ta);
      copyBtn.textContent = '✓';
      setTimeout(function(){ copyBtn.textContent = '📋'; }, 1000);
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
