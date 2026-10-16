// Admin Reports View: Analytics & Compliance Auditing
import { store } from '../data/store.ts';
import { ICONS } from '../ui/icons.ts';
import { showToast } from '../ui/toast.ts';

export function renderReportsView(container: HTMLElement) {
  const requests = store.getRequests();
  const students = store.getStudents();
  const submissions = store.getSubmissions();

  const totalSubmissions = submissions.length;
  const completed = submissions.filter(s => s.status === 'Completed').length;
  const verified = submissions.filter(s => s.verified).length;
  const overdue = submissions.filter(s => s.status === 'Overdue').length;
  const overallRate = totalSubmissions > 0 ? Math.round((completed / totalSubmissions) * 100) : 0;
  const auditRate = completed > 0 ? Math.round((verified / completed) * 100) : 0;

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
        <div class="flex items-center gap-2">
          <button id="export-master-csv-btn" class="px-3.5 py-2 text-xs font-semibold text-slate-700 bg-white border border-slate-300 hover:bg-slate-50 rounded-lg transition-colors cursor-pointer flex items-center gap-1.5 shadow-xs">
            ${ICONS.download} Export Master CSV
          </button>
          <button id="print-report-btn" class="px-4 py-2 text-xs font-semibold text-white bg-slate-900 hover:bg-slate-800 rounded-lg transition-colors cursor-pointer flex items-center gap-1.5 shadow-xs">
            ${ICONS.download} Export PDF Summary
          </button>
        </div>
      </div>

      <!-- Compliance Metrics Strip -->
      <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div class="bg-white p-5 rounded-xl border border-slate-200/80 shadow-xs">
          <div class="text-xs font-semibold text-slate-500">Overall Response Rate</div>
          <div class="text-2xl font-bold text-slate-900 font-mono mt-2">${overallRate}%</div>
          <div class="text-[11px] text-emerald-600 font-medium mt-1">${completed} of ${totalSubmissions} submitted</div>
        </div>

        <div class="bg-white p-5 rounded-xl border border-slate-200/80 shadow-xs">
          <div class="text-xs font-semibold text-slate-500">Faculty Audit Verification</div>
          <div class="text-2xl font-bold text-indigo-700 font-mono mt-2">${auditRate}%</div>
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
                <th class="py-3 px-4 font-semibold text-right">Actions</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              ${requests.length === 0 ? `
                <tr>
                  <td colspan="6" class="py-8 text-center text-slate-400">No requests found. Create a request to see compliance analytics.</td>
                </tr>
              ` : requests.map(req => {
                const subs = submissions.filter(s => s.requestId === req.id);
                const comp = subs.filter(s => s.status === 'Completed').length;
                const pct = subs.length > 0 ? Math.round((comp / subs.length) * 100) : 0;
                return `
                  <tr class="hover:bg-slate-50/70">
                    <td class="py-3.5 px-4 font-bold text-slate-900">${req.title}</td>
                    <td class="py-3.5 px-4 font-mono text-slate-600">${req.category}</td>
                    <td class="py-3.5 px-4 font-mono text-slate-600">${(req.fields || []).length} dynamic fields</td>
                    <td class="py-3.5 px-4 font-mono text-slate-900">${comp} / ${subs.length}</td>
                    <td class="py-3.5 px-4 whitespace-nowrap">
                      <div class="flex items-center gap-2">
                        <div class="w-20 bg-slate-100 h-2 rounded-full overflow-hidden">
                          <div class="bg-indigo-600 h-2 rounded-full" style="width: ${pct}%"></div>
                        </div>
                        <span class="font-mono font-bold text-slate-700">${pct}%</span>
                      </div>
                    </td>
                    <td class="py-3.5 px-4 text-right whitespace-nowrap">
                      <button
                        class="export-row-csv-btn px-2.5 py-1 text-[11px] font-semibold text-indigo-700 bg-indigo-50 hover:bg-indigo-100 rounded-md transition-colors cursor-pointer inline-flex items-center gap-1"
                        data-req-id="${req.id}"
                        data-req-title="${req.title}"
                      >
                        ${ICONS.download} CSV
                      </button>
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

  // Print PDF
  container.querySelector('#print-report-btn')?.addEventListener('click', () => {
    window.print();
  });

  // Export Master CSV
  container.querySelector('#export-master-csv-btn')?.addEventListener('click', () => {
    triggerCsvDownload('/flexistudent/api/reports/csv', 'flexistudent_all_submissions.csv', () => {
      exportMasterCsvFallback();
    });
  });

  // Export Individual Request CSV
  container.querySelectorAll('.export-row-csv-btn').forEach(btn => {
    btn.addEventListener('click', (e) => {
      const target = e.currentTarget as HTMLElement;
      const reqId = target.dataset.reqId;
      const reqTitle = target.dataset.reqTitle || 'responses';
      if (!reqId) return;

      const filename = `flexistudent_request_${reqId}_responses.csv`;
      triggerCsvDownload(`/flexistudent/api/reports/csv?requestId=${reqId}`, filename, () => {
        exportSingleRequestCsvFallback(reqId, reqTitle);
      });
    });
  });

  function triggerCsvDownload(url: string, filename: string, fallbackFn: () => void) {
    showToast('Preparing CSV download...', 'info');
    fetch(url)
      .then(res => {
        if (!res.ok) throw new Error('Backend export unavailable');
        return res.blob();
      })
      .then(blob => {
        const downloadUrl = window.URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = downloadUrl;
        a.download = filename;
        document.body.appendChild(a);
        a.click();
        document.body.removeChild(a);
        window.URL.revokeObjectURL(downloadUrl);
        showToast('CSV downloaded successfully', 'success');
      })
      .catch(() => {
        fallbackFn();
      });
  }

  function exportMasterCsvFallback() {
    const headers = ['Register Number', 'Student Name', 'Department', 'Academic Year', 'Request Title', 'Status', 'Submitted At', 'Receipt ID', 'Verified'];
    const rows = submissions.map(sub => {
      const student = students.find(s => s.id === sub.studentId);
      const req = requests.find(r => r.id === sub.requestId);
      return [
        student?.registerNumber || '',
        student?.name || '',
        student?.department || '',
        student?.year || '',
        req?.title || '',
        sub.status,
        sub.submittedAt || '',
        sub.receiptId || '',
        sub.verified ? 'YES' : 'NO'
      ].map(escapeCsvValue).join(',');
    });

    downloadCsvBlob([headers.join(','), ...rows].join('\n'), 'flexistudent_all_submissions.csv');
  }

  function exportSingleRequestCsvFallback(requestId: string, requestTitle: string) {
    const req = requests.find(r => r.id === requestId);
    const reqSubs = submissions.filter(s => s.requestId === requestId);
    const dynamicFields = req?.fields || [];

    const headers = ['Register Number', 'Student Name', 'Department', 'Academic Year', 'Status', 'Submitted At', 'Receipt ID', 'Verified', ...dynamicFields.map(f => f.label || f.name)];
    const rows = reqSubs.map(sub => {
      const student = students.find(s => s.id === sub.studentId);
      const answers = sub.answers || {};
      const answerCols = dynamicFields.map(f => answers[f.name] || answers[f.id] || '');
      return [
        student?.registerNumber || '',
        student?.name || '',
        student?.department || '',
        student?.year || '',
        sub.status,
        sub.submittedAt || '',
        sub.receiptId || '',
        sub.verified ? 'YES' : 'NO',
        ...answerCols
      ].map(escapeCsvValue).join(',');
    });

    downloadCsvBlob([headers.join(','), ...rows].join('\n'), `flexistudent_request_${requestId}_${requestTitle.replace(/[^a-zA-Z0-9]/g, '_').substring(0, 20)}.csv`);
  }

  function escapeCsvValue(val: string): string {
    let str = String(val || '');
    if (str.startsWith('=') || str.startsWith('+') || str.startsWith('-') || str.startsWith('@')) {
      str = "'" + str;
    }
    return `"${str.replace(/"/g, '""')}"`;
  }

  function downloadCsvBlob(csvText: string, filename: string) {
    const blob = new Blob(['\uFEFF' + csvText], { type: 'text/csv;charset=utf-8;' });
    const link = document.createElement('a');
    link.href = URL.createObjectURL(blob);
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    showToast('CSV downloaded successfully', 'success');
  }
}
