document.addEventListener('DOMContentLoaded', async () => {
  try {
    const [stats, links] = await Promise.all([LV.request('/api/analytics'), LV.request('/api/urls')]);
    document.getElementById('totalUrls').textContent = stats.totalUrls.toLocaleString();
    document.getElementById('totalClicks').textContent = stats.totalClicks.toLocaleString();
    document.getElementById('averageClicks').textContent = Number(stats.averageClicks).toLocaleString();
    const popular = stats.popularUrl;
    document.getElementById('popularUrl').textContent = popular ? `/${popular.shortCode}` : '—';
    document.getElementById('popularClicks').textContent = popular ? `${popular.clickCount.toLocaleString()} total clicks` : 'No links created yet';
    renderActivity(stats.activity);
    renderTop(stats.topLinks || []);
    renderRecent(links.slice(0, 5));
  } catch (error) { LV.toast(error.message, true); }
});
function renderRecent(records) {
  const body = document.getElementById('recentRows');
  if (!records.length) { body.innerHTML = '<tr><td colspan="5" class="table-empty">No links yet. Create your first short link.</td></tr>'; return; }
  body.innerHTML = records.map(r => `<tr><td><a class="short-link" href="/${encodeURIComponent(r.shortCode)}" target="_blank">/${LV.escape(r.shortCode)}</a></td><td class="destination-cell" title="${LV.escape(r.originalUrl)}">${LV.escape(r.originalUrl)}</td><td class="click-cell">${r.clickCount.toLocaleString()}</td><td class="date-cell">${LV.date(r.createdAt)}</td><td><div class="row-actions"><button class="icon-button" title="Copy short link" data-copy="${LV.escape(r.shortCode)}">⧉</button></div></td></tr>`).join('');
  body.querySelectorAll('[data-copy]').forEach(b => b.addEventListener('click', () => LV.copy(LV.shortUrl(b.dataset.copy))));
}
function renderTop(records) {
  const el = document.getElementById('topLinks');
  if (!records.length) { el.innerHTML = '<div class="loading-line">Your most-clicked links will appear here.</div>'; return; }
  el.innerHTML = records.map((r, i) => `<div class="top-link-row"><span class="rank">${String(i + 1).padStart(2,'0')}</span><div class="top-link-main"><strong>/${LV.escape(r.shortCode)}</strong><span>${LV.escape(r.originalUrl)}</span></div><span class="top-link-clicks">${r.clickCount.toLocaleString()} clicks</span></div>`).join('');
}
function renderActivity(points) {
  const canvas = document.getElementById('activityChart'); const empty = document.getElementById('chartEmpty');
  if (!points || points.every(p => !p.clicks)) { empty.hidden = false; canvas.style.opacity = '.25'; }
  const draw = () => {
    const rect = canvas.getBoundingClientRect(); if (!rect.width) return;
    const ratio = window.devicePixelRatio || 1; canvas.width = rect.width * ratio; canvas.height = rect.height * ratio;
    const ctx = canvas.getContext('2d'); ctx.scale(ratio, ratio);
    const w = rect.width, h = rect.height, pad = {l:27,r:10,t:12,b:27};
    const values = (points || []).map(p => p.clicks || 0); const max = Math.max(4, ...values); const chartH = h-pad.t-pad.b, chartW = w-pad.l-pad.r;
    ctx.font = '9px DM Sans, sans-serif'; ctx.textAlign = 'right'; ctx.fillStyle = '#a6aab6'; ctx.strokeStyle = '#eff0f5'; ctx.lineWidth = 1;
    for(let i=0;i<=3;i++){const y=pad.t+chartH*i/3;ctx.beginPath();ctx.moveTo(pad.l,y);ctx.lineTo(w-pad.r,y);ctx.stroke();ctx.fillText(Math.round(max*(1-i/3)),pad.l-8,y+3);}
    const coords=values.map((v,i)=>({x:pad.l+(values.length===1?chartW/2:i*chartW/(values.length-1)),y:pad.t+chartH-(v/max)*chartH}));
    if(coords.length){const grad=ctx.createLinearGradient(0,pad.t,0,h-pad.b);grad.addColorStop(0,'rgba(111,96,216,.18)');grad.addColorStop(1,'rgba(111,96,216,0)');ctx.beginPath();ctx.moveTo(coords[0].x,h-pad.b);coords.forEach(p=>ctx.lineTo(p.x,p.y));ctx.lineTo(coords[coords.length-1].x,h-pad.b);ctx.closePath();ctx.fillStyle=grad;ctx.fill();ctx.beginPath();coords.forEach((p,i)=>i?ctx.lineTo(p.x,p.y):ctx.moveTo(p.x,p.y));ctx.strokeStyle='#7466d7';ctx.lineWidth=2;ctx.lineJoin='round';ctx.stroke();coords.forEach(p=>{ctx.beginPath();ctx.arc(p.x,p.y,3,0,Math.PI*2);ctx.fillStyle='#fff';ctx.fill();ctx.lineWidth=2;ctx.strokeStyle='#7466d7';ctx.stroke();});}
    ctx.textAlign='center';ctx.fillStyle='#9da2af';(points||[]).forEach((p,i)=>ctx.fillText(p.label,pad.l+(values.length===1?chartW/2:i*chartW/(Math.max(1,values.length-1))),h-7));
  };
  draw(); window.addEventListener('resize', draw);
}
