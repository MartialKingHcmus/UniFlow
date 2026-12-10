/**
 * UniFlow Main Interactions
 * Code Copy, Checklist LocalStorage, Feature Filter & UI Utils
 */

document.addEventListener('DOMContentLoaded', () => {
  document.querySelectorAll('[data-print]').forEach(b => b.addEventListener('click', () => window.print()));
  let printClosed = [];
  window.addEventListener('beforeprint', () => { printClosed = Array.from(document.querySelectorAll('details:not([open])')); printClosed.forEach(d=>d.open=true); });
  window.addEventListener('afterprint', () => { printClosed.forEach(d=>d.open=false); printClosed=[]; });
  function readLocal(k) { try { return localStorage.getItem(k); } catch { return null; } }
  function writeLocal(k,v) { try { localStorage.setItem(k,v); } catch {} }
  // 1. One-click Code Copy
  document.querySelectorAll('.btn-copy-code, [data-copy]').forEach(btn => {
    btn.addEventListener('click', async () => {
      const targetSelector = btn.getAttribute('data-copy');
      let textToCopy = '';

      if (targetSelector) {
        const targetEl = document.querySelector(targetSelector);
        textToCopy = targetEl ? targetEl.innerText : '';
      } else {
        const pre = btn.closest('.folder-tree-card, pre')?.querySelector('code, pre, .folder-tree-body');
        textToCopy = pre ? pre.innerText : '';
      }

      if (textToCopy) {
        try {
          if (navigator.clipboard && window.isSecureContext) { await navigator.clipboard.writeText(textToCopy.trim()); } else { const ta = document.createElement('textarea'); ta.value = textToCopy.trim(); document.body.appendChild(ta); ta.select(); const ok = document.execCommand('copy'); ta.remove(); if (!ok) throw new Error('Clipboard unavailable'); }
          const originalHtml = btn.innerHTML;
          btn.innerHTML = `
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" style="color: #10b981">
              <polyline points="20 6 9 17 4 12"></polyline>
            </svg>
            <span style="color: #10b981; font-weight: 600;">Đã copy!</span>
          `;
          setTimeout(() => {
            btn.innerHTML = originalHtml;
          }, 2000);
        } catch (err) {
          console.error('Failed to copy text: ', err);
        }
      }
    });
  });

  // 2. Acceptance Criteria Checklist Persistence (localStorage)
  const CHECKLIST_STORAGE_PREFIX = 'uniflow_checklist_';

  document.querySelectorAll('.checklist-item input[type="checkbox"]').forEach(box => {
    const id = box.id || box.getAttribute('data-check-id');
    if (!id) return;

    // Load saved state
    const saved = readLocal(CHECKLIST_STORAGE_PREFIX + id);
    if (saved === 'true') {
      box.checked = true;
      box.closest('.checklist-item')?.classList.add('checked');
    }

    box.addEventListener('change', () => {
      writeLocal(CHECKLIST_STORAGE_PREFIX + id, box.checked ? 'true' : 'false');
      if (box.checked) {
        box.closest('.checklist-item')?.classList.add('checked');
      } else {
        box.closest('.checklist-item')?.classList.remove('checked');
      }
    });
  });

  // 3. Dynamic Priority & Text Filter for Features (Member Pages)
  const filterButtons = document.querySelectorAll('.filter-btn');
  const featureSearchInput = document.getElementById('feature-search-input');
  const featureRows = document.querySelectorAll('.feature-row, tr[data-priority], .feature-card[data-priority]');

  // Dynamic counting of features across priorities (supporting dual-priority features)
  if (featureRows.length > 0) {
    let totalCount = featureRows.length;
    let p0Count = 0;
    let p1Count = 0;
    let p2Count = 0;

    featureRows.forEach(row => {
      const p = (row.getAttribute('data-priority') || '').toUpperCase();
      if (p.includes('P0')) p0Count++;
      if (p.includes('P1')) p1Count++;
      if (p.includes('P2')) p2Count++;
    });

    filterButtons.forEach(btn => {
      const filter = (btn.getAttribute('data-filter') || '').toLowerCase();
      if (filter === 'all') {
        btn.textContent = `Tất cả (${totalCount})`;
      } else if (filter === 'p0') {
        btn.textContent = `P0 – MVP (${p0Count})`;
      } else if (filter === 'p1') {
        btn.textContent = `P1 – Nâng cao (${p1Count})`;
      } else if (filter === 'p2') {
        btn.textContent = `P2 – Mở rộng (${p2Count})`;
      }
    });
  }

  function applyFeatureFilters() {
    const activeBtn = document.querySelector('.filter-btn.active');
    const selectedPrio = (activeBtn ? activeBtn.getAttribute('data-filter') : 'all').toUpperCase();
    const query = (featureSearchInput?.value || '').trim().toLowerCase();

    featureRows.forEach(row => {
      const prio = (row.getAttribute('data-priority') || '').toUpperCase();
      const text = row.textContent?.toLowerCase() || '';

      let matchPrio = false;
      if (selectedPrio === 'ALL') {
        matchPrio = true;
      } else {
        // Support dual priorities like "P0, P1"
        matchPrio = prio.includes(selectedPrio);
      }

      const matchText = (!query || text.includes(query));

      if (matchPrio && matchText) {
        row.style.display = '';
      } else {
        row.style.display = 'none';
      }
    });
  }

  filterButtons.forEach(btn => {
    btn.addEventListener('click', () => {
      filterButtons.forEach(b => b.classList.remove('active'));
      btn.classList.add('active');
      applyFeatureFilters();
    });
  });

  featureSearchInput?.addEventListener('input', applyFeatureFilters);
});
