package com.example.sendlocalfile

/**
 * HTML giao diện giống app Android, serve tại GET /
 * Tự động responsive theo kích thước trình duyệt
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
.msg .bubble{padding:10px 14px;border-radius:18px;font-size:15px;word-wrap:break-word}
.msg.mine .bubble{background:#0084ff;color:white}
.msg.theirs .bubble{background:#e4e6eb;color:black}
.msg .time{font-size:10px;color:#888;margin-top:2px;padding:0 4px}
.msg .file-bubble a{text-decoration:none;color:inherit;font-weight:600;display:block;margin-bottom:2px}
.msg .file-bubble small{opacity:.8;font-size:11px}
.input-bar{display:flex;gap:8px;padding:8px;border-top:1px solid #e0e0e0;background:white;align-items:center}
.input-bar textarea{flex:1;padding:10px 14px;border:1px solid #ddd;border-radius:24px;resize:none;font-size:15px;outline:none;max-height:100px;font-family:inherit}
.input-bar textarea:focus{border-color:#1976d2}
.icon-btn{background:none;border:none;font-size:22px;cursor:pointer;padding:8px;border-radius:50%;transition:background .2s}
.icon-btn:hover{background:#f0f0f0}
.send-btn{background:#1976d2;color:white;border:none;width:44px;height:44px;border-radius:50%;cursor:pointer;font-size:20px;display:flex;align-items:center;justify-content:center;transition:background .2s}
.send-btn:hover{background:#1565c0}
.send-btn:disabled{background:#ccc;cursor:not-allowed}
.share-panel{padding:24px;overflow-y:auto}
.card{background:white;border:1px solid #e0e0e0;border-radius:12px;padding:16px;margin-bottom:16px}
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
    <div class="sub" id="headerSub"></div>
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
      <button class="send-btn" id="sendBtn">➤</button>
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
          <img id="qrImg" src="" alt="QR">
          <p>Người khác quét QR này để mở app web</p>
        </div>
      </div>
    </div>
  </div>
</div>
<script>
let ws=null;
let myName="Web-"+Math.floor(Math.random()*9000+1000);
const serverUrl=location.origin;
document.getElementById('headerTitle').textContent='📱 Web Client';
document.getElementById('headerSub').textContent=serverUrl+' • '+myName;
document.getElementById('shareUrl').textContent=serverUrl;

function connect(){
  ws=new WebSocket((location.protocol==='https:'?'wss:':'ws:')+'//'+location.host+'/ws');
  ws.onopen=()=>{console.log('WS open');document.getElementById('sendBtn').disabled=false;};
  ws.onmessage=(ev)=>{
    try{
      const d=JSON.parse(ev.data);
      if(d.type==='message')addMessage(d);
    }catch(e){}
  };
  ws.onclose=()=>{document.getElementById('sendBtn').disabled=true;setTimeout(connect,2000);};
  ws.onerror=(e)=>{};
}
function addMessage(msg){
  const box=document.getElementById('messages');
  const isMine=msg.sender===myName;
  const div=document.createElement('div');
  div.className='msg '+(isMine?'mine':'theirs');
  if(!isMine){
    const s=document.createElement('div');s.className='sender';s.textContent=msg.sender;div.appendChild(s);
  }
  const bubble=document.createElement('div');bubble.className='bubble';
  if(msg.fileUrl){
    bubble.classList.add('file-bubble');
    const a=document.createElement('a');
    a.href=msg.fileUrl.startsWith('http')?msg.fileUrl:location.origin+msg.fileUrl;
    a.target='_blank';
    a.textContent='📎 '+msg.fileName;
    const sz=document.createElement('small');sz.textContent=Math.floor(msg.fileSize/1024)+' KB';
    bubble.appendChild(a);bubble.appendChild(sz);
  }else{
    bubble.textContent=msg.text;
  }
  div.appendChild(bubble);
  const t=document.createElement('div');t.className='time';t.textContent=fmtTime(msg.timestamp);div.appendChild(t);
  box.appendChild(div);box.scrollTop=box.scrollHeight;
}
function fmtTime(ts){try{const d=new Date(ts);return d.get
