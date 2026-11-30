const LV = {
  async request(url, options = {}) {
    const response = await fetch(url, { headers: { 'Content-Type': 'application/json', ...(options.headers || {}) }, ...options });
    if (response.status === 204) return null;
    const body = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(body.message || `Request failed (${response.status})`);
    return body;
  },
  shortUrl(code) { return `${window.location.origin}/${code}`; },
  escape(value) { return String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c])); },
  date(value) { if (!value) return '—'; const d = new Date(value); return Number.isNaN(d.getTime()) ? '—' : d.toLocaleDateString(undefined, { day:'2-digit', month:'short', year:'numeric' }); },
  async copy(text) { try { await navigator.clipboard.writeText(text); this.toast('Short link copied'); } catch { const el = document.createElement('textarea'); el.value = text; document.body.appendChild(el); el.select(); document.execCommand('copy'); el.remove(); this.toast('Short link copied'); } },
  toast(message, error = false) { const el = document.getElementById('toast'); if (!el) return; el.textContent = message; el.className = `toast show${error ? ' error' : ''}`; clearTimeout(this.toastTimer); this.toastTimer = setTimeout(() => el.className = 'toast', 2600); }
};
