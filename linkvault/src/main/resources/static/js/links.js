let allLinks = [];
document.addEventListener('DOMContentLoaded', () => {
  const base = document.getElementById('baseUrl'); base.textContent = `${location.host}/`;
  document.getElementById('openCreate').addEventListener('click', () => { document.getElementById('originalUrl').focus(); document.getElementById('createPanel').scrollIntoView({behavior:'smooth',block:'center'}); });
  document.getElementById('emptyCreate').addEventListener('click', () => document.getElementById('originalUrl').focus());
  document.getElementById('createForm').addEventListener('submit', createLink);
  document.getElementById('searchInput').addEventListener('input', renderLinks);
  document.getElementById('editForm').addEventListener('submit', saveEdit);
  document.getElementById('closeEdit').addEventListener('click', closeEdit); document.getElementById('cancelEdit').addEventListener('click', closeEdit);
  document.getElementById('closeDelete').addEventListener('click', closeDelete); document.getElementById('cancelDelete').addEventListener('click', closeDelete);
  document.getElementById('confirmDelete').addEventListener('click', deleteLink);
  loadLinks();
});
async function loadLinks() { try { allLinks = await LV.request('/api/urls'); renderLinks(); } catch(e) { LV.toast(e.message,true); } }
async function createLink(event) {
  event.preventDefault(); const form = event.currentTarget; const button = document.getElementById('createButton'); const message = document.getElementById('formMessage');
  button.disabled = true; button.textContent = 'Creating…'; message.textContent = ''; message.className = 'form-message';
  try {
    const record = await LV.request('/api/urls',{method:'POST',body:JSON.stringify({originalUrl:form.originalUrl.value,customAlias:form.customAlias.value})});
    form.reset(); message.textContent = `Created ${LV.shortUrl(record.shortCode)}`; message.className = 'form-message success';
    await loadLinks(); LV.toast('Your short link is ready');
  } catch(e) { message.textContent = e.message; }
  finally { button.disabled = false; button.innerHTML = 'Shorten link <span>→</span>'; }
}
function renderLinks() {
  const query = document.getElementById('searchInput').value.trim().toLowerCase();
  const rows = allLinks.filter(r => r.shortCode.toLowerCase().includes(query) || r.originalUrl.toLowerCase().includes(query));
  document.getElementById('linkCount').textContent = allLinks.length;
  const body = document.getElementById('linksRows'), empty = document.getElementById('emptyState');
  if (!rows.length) { body.innerHTML = ''; empty.hidden = allLinks.length > 0; if(allLinks.length && query) body.innerHTML = '<tr><td colspan="5" class="table-empty">No links match your search.</td></tr>'; return; }
  empty.hidden = true;
  body.innerHTML = rows.map(r => `<tr><td><a class="short-link" href="/${encodeURIComponent(r.shortCode)}" target="_blank">/${LV.escape(r.shortCode)}</a><button class="icon-button" style="display:inline-grid;margin-left:6px" title="Copy" data-copy="${LV.escape(r.shortCode)}">⧉</button></td><td class="destination-cell" title="${LV.escape(r.originalUrl)}">${LV.escape(r.originalUrl)}</td><td class="click-cell">${r.clickCount.toLocaleString()}</td><td class="date-cell">${LV.date(r.createdAt)}</td><td><div class="row-actions"><button class="icon-button" title="Edit destination" data-edit="${r.id}">✎</button><button class="icon-button" title="Delete link" data-delete="${r.id}">⌫</button></div></td></tr>`).join('');
  body.querySelectorAll('[data-copy]').forEach(b=>b.addEventListener('click',()=>LV.copy(LV.shortUrl(b.dataset.copy))));
  body.querySelectorAll('[data-edit]').forEach(b=>b.addEventListener('click',()=>openEdit(b.dataset.edit)));
  body.querySelectorAll('[data-delete]').forEach(b=>b.addEventListener('click',()=>openDelete(b.dataset.delete)));
}
function openEdit(id) { const r=allLinks.find(x=>x.id===id); if(!r)return; document.getElementById('editId').value=id;document.getElementById('editOriginalUrl').value=r.originalUrl;document.getElementById('editMessage').textContent='';document.getElementById('editModal').hidden=false; }
function closeEdit(){document.getElementById('editModal').hidden=true;}
async function saveEdit(e){e.preventDefault();try{await LV.request(`/api/urls/${encodeURIComponent(document.getElementById('editId').value)}`,{method:'PUT',body:JSON.stringify({originalUrl:document.getElementById('editOriginalUrl').value})});closeEdit();await loadLinks();LV.toast('Destination updated');}catch(err){document.getElementById('editMessage').textContent=err.message;}}
function openDelete(id){document.getElementById('deleteId').value=id;document.getElementById('deleteModal').hidden=false;}
function closeDelete(){document.getElementById('deleteModal').hidden=true;}
async function deleteLink(){const id=document.getElementById('deleteId').value;try{await LV.request(`/api/urls/${encodeURIComponent(id)}`,{method:'DELETE'});closeDelete();await loadLinks();LV.toast('Link deleted');}catch(e){LV.toast(e.message,true);}}
