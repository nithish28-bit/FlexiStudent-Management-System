// Toast notification engine with smooth auto-dismiss and accessibility
export function showToast(message: string, type: 'success' | 'error' | 'info' | 'warning' = 'success') {
  const container = document.getElementById('toast-container');
  if (!container) return;

  const toast = document.createElement('div');
  toast.className = `pointer-events-auto flex items-center gap-3 px-4 py-3 rounded-lg border text-sm font-medium shadow-md transition-all duration-200 transform translate-y-2 opacity-0 ${
    type === 'success' ? 'bg-white border-emerald-200 text-slate-800' :
    type === 'error' ? 'bg-white border-rose-200 text-slate-800' :
    type === 'warning' ? 'bg-white border-amber-200 text-slate-800' :
    'bg-white border-indigo-200 text-slate-800'
  }`;

  const iconBg = 
    type === 'success' ? 'bg-emerald-50 text-emerald-600' :
    type === 'error' ? 'bg-rose-50 text-rose-600' :
    type === 'warning' ? 'bg-amber-50 text-amber-600' :
    'bg-indigo-50 text-indigo-600';

  const iconSvg = 
    type === 'success' ? `<svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><polyline points="20 6 9 17 4 12"/></svg>` :
    type === 'error' ? `<svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>` :
    type === 'warning' ? `<svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><polygon points="12 2 2 22 22 22 12 2"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>` :
    `<svg class="w-4 h-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/></svg>`;

  toast.innerHTML = `
    <span class="p-1 rounded-md ${iconBg} shrink-0">
      ${iconSvg}
    </span>
    <span class="flex-1">${message}</span>
    <button class="text-slate-400 hover:text-slate-600 transition-colors p-1" aria-label="Close notification">
      <svg class="w-3.5 h-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
    </button>
  `;

  const closeBtn = toast.querySelector('button');
  const dismiss = () => {
    toast.classList.add('opacity-0', 'translate-y-2');
    setTimeout(() => toast.remove(), 200);
  };

  closeBtn?.addEventListener('click', dismiss);

  container.appendChild(toast);
  requestAnimationFrame(() => {
    toast.classList.remove('opacity-0', 'translate-y-2');
  });

  setTimeout(dismiss, 4000);
}
