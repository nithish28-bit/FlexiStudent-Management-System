// Admin Reports View: Analytics & Compliance Auditing
import { store } from '../data/store.ts';
import { ICONS } from '../ui/icons.ts';
import { showToast } from '../ui/toast.ts';

export function renderReportsView(container: HTMLElement) {
  const requests = store.getRequests();
  const students = store.getStudents();
  const submissions = store.getSubmissions();

  const totalPossible = submissions.length || 1;
  const completed = submissions.filter(s => s.status === 'Completed').length;
  const verified = submissions.filter(s => s.verified).length;
  const overdue = submissions.filter(s => s.status === 'Overdue').length;

  container.innerHTML = `
    <div class="space-y-6">
      
      <!-- Header -->
      <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-2 border-b border-slate-200">
        <div>
          <div class="text-xs font-semibold text-indigo-600 uppercase tracking-wider mb-1">Administrative Intelligence</div>
          <h1 class="text-2xl font-bold tracking-tight text-slate-900">Institutional Reports & Analytics</h1>
          <p class="text-xs text-slate-500 mt-1">
            Summary metrics, form turnaround times, and accreditation compliance stats.
          </p>
        </div>
        <button id="print-report-btn" class="px-4 py-2 text-xs font-semibold text-slate-700 bg-white border border-slate-300 hover:bg-slate-50 rounded-lg transition-colors cursor-pointer flex items-center gap-1.5 shadow-xs">
          ${ICONS.download} Export PDF Summary
        </button>
      </div>

      <!-- Compliance Metrics Strip -->
      <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div class="bg-white p-5 rounded-xl border border-slate-200/80 shadow-xs">
          <div class="text-xs font-semibold text-slate-500">Overall Response Rate</div>
          <div class="text-2xl font-bold text-slate-900 font-mono mt-2">${Math.round((completed / totalPossible) * 100)}%</div>
          <div class="text-[11px] text-emerald-600 font-medium mt-1">${completed} of ${totalPossible} submitted</div>
        </div>

        <div class="bg-white p-5 rounded-xl border border-slate-200/80 shadow-xs">
          <div class="text-xs font-semibold text-slate-500">Faculty Audit Verification</div>
          <div class="text-2xl font-bold text-indigo-700 font-mono mt-2">${Math.round((verified / (completed || 1)) * 100)}%</div>
          <div class="text-[11px] text-slate-500 mt-1">${verified} verified submissions</div>
        </div>

        <div class="bg-white p-5 rounded-xl border border-slate-200/80 shadow-xs">
          <div class="text-xs font-semibold text-slate-500">Delinquent / Overdue Submissions</div>
          <div class="text-2xl font-bold text-rose-600 font-mono mt-2">${overdue}</div>
          <div class="text-[11px] text-rose-600 font-medium mt-1">Requires automated notification reminder</div>
        </div>
      </div>

      <!-- Request-by-Request Breakdown -->
      <div class="bg-white rounded-xl border border-slate-200/80 shadow-xs overflow-hidden">
        <div class="p-5 border-b border-slate-100 flex items-center justify-between">
          <h3 class="text-sm font-bold text-slate-900">Per-Request Compliance Breakdown</h3>
        </div>

        <div class="overflow-x-auto">
          <table class="w-full text-left border-collapse text-xs">
            <thead>
              <tr class="bg-slate-50/80 text-slate-500 font-semibold uppercase tracking-wider border-b border-slate-200">
                <th class="py-3 px-4 font-semibold">Request Title</th>
                <th class="py-3 px-4 font-semibold">Category</th>
                <th class="py-3 px-4 font-semibold">Field Count</th>
                <th class="py-3 px-4 font-semibold">Submissions</th>
                <th class="py-3 px-4 font-semibold">Completion %</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              ${requests.map(req => {
                const subs = submissions.filter(s => s.requestId === req.id);
                const comp = subs.filter(s => s.status === 'Completed').length;
                const pct = subs.length > 0 ? Math.round((comp / subs.length) * 100) : 0;
                return `
                  <tr class="hover:bg-slate-50/70">
                    <td class="py-3.5 px-4 font-bold text-slate-900">${req.title}</td>
                    <td class="py-3.5 px-4 font-mono text-slate-600">${req.category}</td>
                    <td class="py-3.5 px-4 font-mono text-slate-600">${req.fields.length} dynamic fields</td>
                    <td class="py-3.5 px-4 font-mono text-slate-900">${comp} / ${subs.length}</td>
                    <td class="py-3.5 px-4 whitespace-nowrap">
                      <div class="flex items-center gap-2">
                        <div class="w-20 bg-slate-100 h-2 rounded-full overflow-hidden">
                          <div class="bg-indigo-600 h-2 rounded-full" style="width: ${pct}%"></div>
                        </div>
                        <span class="font-mono font-bold text-slate-700">${pct}%</span>
                      </div>
                    </td>
                  </tr>
                `;
              }).join('')}
            </tbody>
          </table>
        </div>
      </div>

    </div>
  `;

  container.querySelector('#print-report-btn')?.addEventListener('click', () => {
    window.print();
  });
}
