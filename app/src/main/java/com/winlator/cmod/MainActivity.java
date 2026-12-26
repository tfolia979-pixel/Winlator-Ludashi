<!DOCTYPE html>
<html lang="ru">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>The Sims 4 Mobile — Предпросмотр</title>
<style>
*{box-sizing:border-box;margin:0;padding:0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;-webkit-tap-highlight-color:transparent;}
body{background:#0b1618;color:#eaf7f5;padding-bottom:84px;user-select:none;max-width:720px;margin:0 auto;}
.header{padding:20px 18px 10px;display:flex;align-items:center;gap:12px;}
.plumbob{width:34px;height:34px;background:linear-gradient(135deg,#4df08b,#13a854);clip-path:polygon(50% 0%,100% 50%,50% 100%,0% 50%);box-shadow:0 0 18px rgba(45,224,116,.45);flex-shrink:0;}
.title{font-size:21px;font-weight:800;letter-spacing:.3px;}
.sub{font-size:12px;color:#8cb3ad;margin-top:2px;}
.card{background:#122427;border:1px solid #1e3b40;border-radius:18px;padding:16px;margin:10px 16px;}
.play-btn{width:100%;background:linear-gradient(90deg,#25d366,#16b877);color:#052113;border:none;border-radius:14px;padding:16px;font-size:17px;font-weight:800;letter-spacing:.8px;box-shadow:0 6px 20px rgba(37,211,102,.3);cursor:pointer;}
.play-btn:active{transform:scale(.98);}
.grid3{display:grid;grid-template-columns:1fr 1fr 1fr;gap:10px;margin:0 16px;}
.mini-card{background:#122427;border:1px solid #1e3b40;border-radius:14px;padding:12px;}
.mini-lbl{font-size:11px;color:#8cb3ad;margin-bottom:4px;}
.mini-val{font-size:14px;font-weight:700;color:#4df08b;}
.row{display:flex;justify-content:space-between;align-items:center;padding:10px 0;border-bottom:1px solid #1a3338;}
.row:last-child{border:none;}
.pill{background:#193439;color:#cfeae6;border:1px solid #285158;border-radius:10px;padding:7px 12px;font-size:12px;font-weight:600;margin-left:6px;cursor:pointer;}
.pill.active{background:#25d366;color:#052113;border-color:#25d366;}
.nav{position:fixed;bottom:0;left:0;right:0;height:68px;background:#0e1d20;border-top:1px solid #1e3b40;display:flex;justify-content:space-around;align-items:center;max-width:720px;margin:0 auto;}
.nav-item{display:flex;flex-direction:column;align-items:center;font-size:11px;color:#7ca19b;gap:4px;padding:8px 16px;border-radius:12px;cursor:pointer;}
.nav-item.active{color:#4df08b;background:rgba(77,240,139,.1);font-weight:700;}
.tab{display:none;}.tab.active{display:block;}
</style>
</head>
<body>

<div class="header">
  <div class="plumbob"></div>
  <div>
    <div class="title">The Sims 4 Mobile</div>
    <div class="sub">Готово к запуску • Сенсорное управление</div>
  </div>
</div>

<div id="tab-home" class="tab active">
  <div class="card">
    <button class="play-btn" onclick="alert('Запуск TS4_x64.exe в контейнере DisplayX!')">▶ ИГРАТЬ</button>
    <div style="font-size:11px;color:#7ca19b;margin-top:10px;text-align:center;">/storage/emulated/0/Download/The Sims 4</div>
  </div>

  <div class="grid3">
    <div class="mini-card"><div class="mini-lbl">Дополнения</div><div class="mini-val" id="dlcCount">3 вкл.</div></div>
    <div class="mini-card"><div class="mini-lbl">Моды</div><div class="mini-val">14 файлов</div></div>
    <div class="mini-card"><div class="mini-lbl">Память</div><div class="mini-val">31.4 ГБ</div></div>
  </div>

  <div class="card">
    <div style="font-size:14px;font-weight:700;margin-bottom:8px;">Графика и FPS (движок X++)</div>
    <div class="row">
      <span style="font-size:13px;">Рендерер</span>
      <div>
        <button class="pill active" onclick="setPill(this, 'r')">DisplayX</button>
        <button class="pill" onclick="setPill(this, 'r')">Vulkan</button>
      </div>
    </div>
    <div class="row">
      <span style="font-size:13px;">Лимит кадров</span>
      <div>
        <button class="pill active" onclick="setPill(this, 'f')">30</button>
        <button class="pill" onclick="setPill(this, 'f')">60</button>
        <button class="pill" onclick="setPill(this, 'f')">Макс</button>
      </div>
    </div>
  </div>
</div>

<div id="tab-dlc" class="tab">
  <div class="card">
    <div style="font-size:15px;font-weight:700;margin-bottom:4px;">Дополнения и наборы</div>
    <div style="font-size:11px;color:#7ca19b;margin-bottom:10px;">Отключайте лишние наборы для экономии ОЗУ</div>
    <div class="row">
      <div><div style="font-size:13px;font-weight:600;">Времена года (Seasons)</div><div style="font-size:11px;color:#7ca19b;">EP05</div></div>
      <button class="pill active" onclick="toggleBtn(this)">Вкл</button>
    </div>
    <div class="row">
      <div><div style="font-size:13px;font-weight:600;">Жизнь в городе (City Living)</div><div style="font-size:11px;color:#7ca19b;">EP03</div></div>
      <button class="pill active" onclick="toggleBtn(this)">Вкл</button>
    </div>
    <div class="row">
      <div><div style="font-size:13px;font-weight:600;">Жизнь на острове (Island Living)</div><div style="font-size:11px;color:#7ca19b;">EP07</div></div>
      <button class="pill active" onclick="toggleBtn(this)">Вкл</button>
    </div>
    <div class="row">
      <div><div style="font-size:13px;font-weight:600;">Кошки и собаки (Cats & Dogs)</div><div style="font-size:11px;color:#7ca19b;">EP04</div></div>
      <button class="pill" onclick="toggleBtn(this)">Выкл</button>
    </div>
  </div>
</div>

<div id="tab-mods" class="tab">
  <div class="card">
    <div style="font-size:15px;font-weight:700;margin-bottom:8px;">Моды и сохранения</div>
    <div style="font-size:12px;color:#8cb3ad;margin-bottom:12px;">Путь к модам: .../Electronic Arts/The Sims 4/Mods</div>
    <button class="play-btn" style="font-size:14px;padding:12px;" onclick="alert('Резервная копия сохранений создана в Download!')">Создать резервную копию сейвов</button>
  </div>
</div>

<div id="tab-sys" class="tab">
  <div class="card">
    <div style="font-size:15px;font-weight:700;margin-bottom:8px;">Система Ludashi 5.1</div>
    <div style="font-size:12px;color:#8cb3ad;margin-bottom:12px;">Управление драйверами Turnip, DXVK и версиями FEXCore/Box64</div>
    <button class="pill" style="width:100%;margin:0;padding:12px;text-align:center;" onclick="alert('Открытие менеджера компонентов Ludashi')">Открыть менеджер компонентов</button>
  </div>
</div>

<div class="nav">
  <div id="n-home" class="nav-item active" onclick="switchTab('home')">Главная</div>
  <div id="n-dlc" class="nav-item" onclick="switchTab('dlc')">Дополнения</div>
  <div id="n-mods" class="nav-item" onclick="switchTab('mods')">Моды</div>
  <div id="n-sys" class="nav-item" onclick="switchTab('sys')">Система</div>
</div>

<script>
function switchTab(t){
  document.querySelectorAll('.tab').forEach(e=>e.classList.remove('active'));
  document.querySelectorAll('.nav-item').forEach(e=>e.classList.remove('active'));
  document.getElementById('tab-'+t).classList.add('active');
  document.getElementById('n-'+t).classList.add('active');
}
function setPill(el){
  el.parentElement.querySelectorAll('.pill').forEach(p=>p.classList.remove('active'));
  el.classList.add('active');
}
function toggleBtn(btn){
  btn.classList.toggle('active');
  btn.innerText = btn.classList.contains('active') ? 'Вкл' : 'Выкл';
}
</script>
</body>
</html>
