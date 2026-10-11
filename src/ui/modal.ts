// Reusable accessible modal controller for dialogs and detail views
import { store } from '../data/store.ts';
import { ICONS } from './icons.ts';
import { showToast } from './toast.ts';

export function closeModal() {
  const container = document.getElementById('modal-container');
  if (container) {
    container.innerHTML = '';
  }
}

export function showConfirmDialog({
  title,
  message,
  confirmText = 'Confirm',
  cancelText = 'Cancel',
  isDanger = false,
  onConfirm
}: {
  title: string;
  message: string;
  confirmText?: string;
  cancelText?: string;
  isDanger?: boolean;
  onConfirm: () => void;
}) {
  const container = document.getElementById('modal-container');
  if (!container) return;

  const btnStyle = isDanger
    ? 'bg-rose-600 hover:bg-rose-700 text-white'
    : 'bg-indigo-600 hover:bg-indigo-700 text-white';

  container.innerHTML = `
    <div class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs transition-opacity">
      <div class="bg-white rounded-xl shadow-xl max-w-md w-full border border-slate-200 overflow-hidden transform transition-all p-6">
        <div class="flex items-start gap-4">
          <div class="p-2.5 rounded-full ${isDanger ? 'bg-rose-50 text-rose-600' : 'bg-indigo-50 text-indigo-600'} shrink-0">
            ${isDanger ? ICONS.trash : ICONS.alertTriangle}
          </div>
          <div class="flex-1">
            <h3 class="text-base font-semibold text-slate-900">${title}</h3>
            <p class="text-sm text-slate-600 mt-1 leading-relaxed">${message}</p>
          </div>
        </div>
        <div class="mt-6 flex items-center justify-end gap-3 pt-4 border-t border-slate-100">
          <button id="modal-cancel-btn" class="px-4 py-2 text-xs font-medium text-slate-700 bg-white border border-slate-300 rounded-lg hover:bg-slate-50 transition-colors cursor-pointer">
            ${cancelText}
          </button>
          <button id="modal-confirm-btn" class="px-4 py-2 text-xs font-medium rounded-lg transition-colors cursor-pointer shadow-xs ${btnStyle}">
            ${confirmText}
          </button>
        </div>
      </div>
    </div>
  `;

  document.getElementById('modal-cancel-btn')?.addEventListener('click', closeModal);
  document.getElementById('modal-confirm-btn')?.addEventListener('click', () => {
    closeModal();
    onConfirm();
  });
}

export function showSubmissionDetailsModal(submissionId: string) {
  const container = document.getElementById('modal-container');
  if (!container) return;

  const sub = store.getSubmissions().find(s => s.id === submissionId);
  if (!sub) {
    showToast('Submission not found', 'error');
    return;
  }

  const student = store.getStudentById(sub.studentId);
  const request = store.getRequestById(sub.requestId);

  const fields = request ? request.fields : [];
  const entriesHtml = fields.map(field => {
    const val = sub.answers[field.name] || '—';
    const isUrl = typeof val === 'string' && (val.startsWith('http://') || val.startsWith('https://'));
    return `
      <div class="py-3 border-b border-slate-100 last:border-b-0">
        <div class="text-xs font-semibold text-slate-500 uppercase tracking-wider mb-1">${field.label}</div>
        <div class="text-sm text-slate-900 font-medium break-words">
          ${isUrl ? `<a href="${val}" target="_blank" rel="noopener noreferrer" class="text-indigo-600 hover:underline flex items-center gap-1">${val} <span class="text-xs font-normal">↗</span></a>` : val}
        </div>
      </div>
    `;
  }).join('');

  container.innerHTML = `
    <div class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs">
      <div class="bg-white rounded-xl shadow-xl max-w-2xl w-full border border-slate-200 overflow-hidden flex flex-col max-h-[90vh]">
        
        <div class="px-6 py-4 border-b border-slate-100 flex items-center justify-between bg-slate-50">
          <div>
            <div class="text-xs font-medium text-indigo-600 uppercase tracking-wide">Student Response Record</div>
            <h3 class="text-lg font-bold text-slate-900">${request ? request.title : 'Dynamic Request'}</h3>
          </div>
          <button id="modal-close-x" class="p-1.5 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-200/50 transition-colors cursor-pointer">
            ${ICONS.x}
          </button>
        </div>

        <div class="p-6 overflow-y-auto space-y-6">
          <!-- Student Banner -->
          <div class="flex items-center justify-between p-4 bg-slate-50 rounded-lg border border-slate-200">
            <div class="flex items-center gap-3">
              <div class="w-10 h-10 rounded-full ${student?.avatarColor || 'bg-indigo-600'} text-white flex items-center justify-center font-bold text-sm">
                ${student ? student.name.split(' ').map(n=>n[0]).join('') : 'ST'}
              </div>
              <div>
                <h4 class="text-sm font-semibold text-slate-900">${student?.name || 'Unknown Student'}</h4>
                <div class="text-xs text-slate-500 flex items-center gap-2 mt-0.5">
                  <span class="font-mono font-medium">${student?.registerNumber}</span>
                  <span>·</span>
                  <span>${student?.department}</span>
                  <span>·</span>
                  <span>${student?.year}</span>
                </div>
              </div>
            </div>
            <div class="text-right">
              <div class="text-xs text-slate-500">Status</div>
              <span class="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md text-xs font-medium ${sub.status === 'Completed' ? 'bg-emerald-50 text-emerald-700 border border-emerald-200' : 'bg-amber-50 text-amber-700 border border-amber-200'}">
                ${sub.status}
              </span>
            </div>
          </div>

          <!-- Metadata info -->
          <div class="grid grid-cols-2 sm:grid-cols-3 gap-3 text-xs bg-white p-3 rounded-lg border border-slate-100">
            <div>
              <span class="text-slate-400 block">Submitted At</span>
              <span class="font-medium text-slate-700 font-mono">${sub.submittedAt ? new Date(sub.submittedAt).toLocaleString() : 'Not submitted yet'}</span>
            </div>
            <div>
              <span class="text-slate-400 block">Receipt ID</span>
              <span class="font-medium text-slate-700 font-mono">${sub.receiptId || 'PENDING'}</span>
            </div>
            <div>
              <span class="text-slate-400 block">Audit Verification</span>
              <span class="font-medium ${sub.verified ? 'text-emerald-600' : 'text-slate-500'}">
                ${sub.verified ? '✓ Verified by Dean' : 'Pending Verification'}
              </span>
            </div>
          </div>

          <!-- Dynamic Answers -->
          <div>
            <h4 class="text-xs font-bold text-slate-800 uppercase tracking-wider mb-2">Submitted Field Responses</h4>
            <div class="bg-slate-50/50 rounded-lg p-4 border border-slate-200">
              ${entriesHtml || '<p class="text-sm text-slate-400 italic">No responses recorded yet.</p>'}
            </div>
          </div>
        </div>

        <div class="px-6 py-4 border-t border-slate-100 bg-slate-50 flex items-center justify-between">
          <button id="modal-verify-toggle-btn" class="px-3 py-1.5 text-xs font-medium rounded-lg border transition-colors cursor-pointer ${sub.verified ? 'bg-white border-slate-200 text-slate-600 hover:bg-slate-100' : 'bg-emerald-600 border-emerald-600 text-white hover:bg-emerald-700'}">
            ${sub.verified ? 'Mark as Unverified' : 'Mark as Faculty Verified'}
          </button>
          <div class="flex items-center gap-2">
            <button id="modal-print-btn" class="px-3 py-1.5 text-xs font-medium text-slate-700 bg-white border border-slate-200 rounded-lg hover:bg-slate-100 transition-colors flex items-center gap-1.5 cursor-pointer">
              ${ICONS.download} Print / PDF
            </button>
            <button id="modal-dismiss-btn" class="px-4 py-1.5 text-xs font-medium text-slate-700 bg-white border border-slate-300 rounded-lg hover:bg-slate-50 transition-colors cursor-pointer">
              Close
            </button>
          </div>
        </div>

      </div>
    </div>
  `;

  document.getElementById('modal-close-x')?.addEventListener('click', closeModal);
  document.getElementById('modal-dismiss-btn')?.addEventListener('click', closeModal);
  
  document.getElementById('modal-verify-toggle-btn')?.addEventListener('click', () => {
    store.setSubmissionVerified(sub.id, !sub.verified);
    showToast(sub.verified ? 'Marked as unverified' : 'Submission verified successfully', 'success');
    closeModal();
  });

  document.getElementById('modal-print-btn')?.addEventListener('click', () => {
    window.print();
  });
}

export function showSubmissionSuccessReceiptModal(receiptId: string, requestTitle: string, submittedAt: string) {
  const container = document.getElementById('modal-container');
  if (!container) return;

  container.innerHTML = `
    <div class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs">
      <div id="printable-receipt" class="bg-white rounded-xl shadow-xl max-w-lg w-full border border-slate-200 overflow-hidden p-6 sm:p-8">
        
        <div class="text-center pb-6 border-b border-slate-100">
          <div class="w-12 h-12 bg-emerald-50 text-emerald-600 rounded-full flex items-center justify-center mx-auto mb-3">
            <svg class="w-6 h-6" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5"><polyline points="20 6 9 17 4 12"/></svg>
          </div>
          <h3 class="text-lg font-bold text-slate-900">Response Submitted Successfully</h3>
          <p class="text-xs text-slate-500 mt-1">Your responses have been validated and saved to the institutional database.</p>
        </div>

        <div class="py-6 space-y-4 text-xs">
          <div class="p-3 bg-slate-50 rounded-lg border border-slate-200 space-y-2">
            <div class="flex justify-between items-center">
              <span class="text-slate-500">Transaction / Receipt ID</span>
              <span class="font-mono font-bold text-indigo-700">${receiptId}</span>
            </div>
            <div class="flex justify-between items-center">
              <span class="text-slate-500">Form Request</span>
              <span class="font-medium text-slate-800 text-right truncate max-w-[240px]">${requestTitle}</span>
            </div>
            <div class="flex justify-between items-center">
              <span class="text-slate-500">Timestamp</span>
              <span class="font-mono text-slate-700">${new Date(submittedAt).toLocaleString()}</span>
            </div>
            <div class="flex justify-between items-center">
              <span class="text-slate-500">Status</span>
              <span class="px-2 py-0.5 rounded font-semibold bg-emerald-100 text-emerald-800">Recorded & Locked</span>
            </div>
          </div>
          <p class="text-[11px] text-slate-500 leading-normal text-center">
            A copy of this digital submission receipt is preserved in your student submission history for faculty audit and credit validation.
          </p>
        </div>

        <div class="pt-4 border-t border-slate-100 flex items-center justify-end gap-3">
          <button id="receipt-print-btn" class="px-4 py-2 text-xs font-medium text-slate-700 bg-white border border-slate-300 rounded-lg hover:bg-slate-50 transition-colors flex items-center gap-1.5 cursor-pointer">
            ${ICONS.download} Download / Print Receipt
          </button>
          <button id="receipt-done-btn" class="px-4 py-2 text-xs font-medium text-white bg-indigo-600 rounded-lg hover:bg-indigo-700 transition-colors cursor-pointer shadow-xs">
            Done
          </button>
        </div>

      </div>
    </div>
  `;

  document.getElementById('receipt-done-btn')?.addEventListener('click', closeModal);
  document.getElementById('receipt-print-btn')?.addEventListener('click', () => {
    window.print();
  });
}
