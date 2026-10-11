// Page 5: Student Submission Tracking
import { store } from '../data/store.ts';
import { ICONS } from '../ui/icons.ts';
import { showSubmissionDetailsModal } from '../ui/modal.ts';
import { showToast } from '../ui/toast.ts';

export function renderSubmissionTrackingView(
  container: HTMLElement, 
  navigateTo: (pageId: string, param?: string) => void,
  initialRequestId?: string
) {
  let selectedRequestId = initialRequestId || 'all';
  let selectedDept = 'All';
  let selectedYear = 'All';
  let selectedStatus: 'All' | 'Completed' | 'Pending' | 'Overdue' = 'All';
  let searchQuery = '';

  function render() {
    const requests = store.getRequests();
    const students = store.getStudents();
    const allSubmissions = store.getSubmissions();

    // Filter submissions
    const filtered = allSubmissions.filter(sub => {
      const student = store.getStudentById(sub.studentId);
      const req = store.getRequestById(sub.requestId);
      if (!student || !req) return false;

      // Request filter
      if (selectedRequestId !== 'all' && sub.requestId !== selectedRequestId) return false;

      // Status filter
      if (selectedStatus !== 'All' && sub.status !== selectedStatus) return false;

      // Department filter
      if (selectedDept !== 'All' && student.department !== selectedDept) return false;

      // Year filter
      if (selectedYear !== 'All' && student.year !== selectedYear) return false;

      // Search query (name or register number)
      if (searchQuery) {
        const q = searchQuery.toLowerCase();
        const matchesName = student.name.toLowerCase().includes(q);
        const matchesReg = student.registerNumber.toLowerCase().includes(q);
        const matchesReq = req.title.toLowerCase().includes(q);
        if (!matchesName && !matchesReg && !matchesReq) return false;
      }

      return true;
    });

    // Counts for stats banner
    const totalCount = filtered.length;
    const completedCount = filtered.filter(s => s.status === 'Completed').length;
    const pendingCount = filtered.filter(s => s.status === 'Pending').length;
    const overdueCount = filtered.filter(s => s.status === 'Overdue').length;
    const completionPercent = totalCount > 0 ? Math.round((completedCount / totalCount) * 100) : 0;

    container.innerHTML = `
      <div class="space-y-6">
        
        <!-- Header & Action -->
        <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-2 border-b border-slate-200">
          <div>
            <div class="text-xs font-semibold text-indigo-600 uppercase tracking-wider mb-1">Fulfillment & Compliance Audit</div>
            <h1 class="text-2xl font-bold tracking-tight text-slate-900">Student Submission Tracking</h1>
            <p class="text-xs text-slate-500 mt-1">
              Audit individual student responses, verify certificates, track overdue deadlines, and export tabular reports.
            </p>
          </div>
          <div class="flex items-center gap-2">
            <button id="export-csv-btn" class="px-3.5 py-2 text-xs font-semibold text-slate-700 bg-white border border-slate-300 hover:bg-slate-50 rounded-lg transition-colors cursor-pointer flex items-center gap-1.5 shadow-xs">
              ${ICONS.download} Export CSV
            </button>
            <button id="tracking-new-req-btn" class="px-4 py-2 text-xs font-semibold text-white bg-slate-900 hover:bg-slate-800 rounded-lg transition-colors cursor-pointer shadow-xs flex items-center gap-1.5">
              ${ICONS.plusCircle} New Request
            </button>
          </div>
        </div>

        <!-- Filter Toolbar -->
        <div class="bg-white rounded-xl border border-slate-200/80 p-4 shadow-xs space-y-4">
          
          <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
            
            <!-- Request Selector -->
            <div>
              <label class="block text-[11px] font-semibold text-slate-600 mb-1">Filter by Form Request</label>
              <select id="filter-request-select" class="w-full px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-300 rounded-lg focus:bg-white focus:outline-none focus:border-indigo-600 text-slate-900 font-medium">
                <option value="all">All Form Requests (${requests.length})</option>
                ${requests.map(r => `
                  <option value="${r.id}" ${selectedRequestId === r.id ? 'selected' : ''}>
                    ${r.title}
                  </option>
                `).join('')}
              </select>
            </div>

            <!-- Department Filter -->
            <div>
              <label class="block text-[11px] font-semibold text-slate-600 mb-1">Department</label>
              <select id="filter-dept-select" class="w-full px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-300 rounded-lg focus:bg-white focus:outline-none focus:border-indigo-600 text-slate-900">
                <option value="All">All Departments</option>
                <option value="Computer Science & Engineering" ${selectedDept === 'Computer Science & Engineering' ? 'selected' : ''}>Computer Science & Eng</option>
                <option value="Information Technology" ${selectedDept === 'Information Technology' ? 'selected' : ''}>Information Technology</option>
                <option value="Electronics & Communication" ${selectedDept === 'Electronics & Communication' ? 'selected' : ''}>Electronics & Comm</option>
                <option value="Mechanical Engineering" ${selectedDept === 'Mechanical Engineering' ? 'selected' : ''}>Mechanical Engineering</option>
              </select>
            </div>

            <!-- Academic Year Filter -->
            <div>
              <label class="block text-[11px] font-semibold text-slate-600 mb-1">Academic Year</label>
              <select id="filter-year-select" class="w-full px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-300 rounded-lg focus:bg-white focus:outline-none focus:border-indigo-600 text-slate-900">
                <option value="All">All Years</option>
                <option value="1st Year" ${selectedYear === '1st Year' ? 'selected' : ''}>1st Year</option>
                <option value="2nd Year" ${selectedYear === '2nd Year' ? 'selected' : ''}>2nd Year</option>
                <option value="3rd Year" ${selectedYear === '3rd Year' ? 'selected' : ''}>3rd Year</option>
                <option value="4th Year" ${selectedYear === '4th Year' ? 'selected' : ''}>4th Year</option>
              </select>
            </div>

            <!-- Status Filter -->
            <div>
              <label class="block text-[11px] font-semibold text-slate-600 mb-1">Submission Status</label>
              <select id="filter-status-select" class="w-full px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-300 rounded-lg focus:bg-white focus:outline-none focus:border-indigo-600 text-slate-900">
                <option value="All" ${selectedStatus === 'All' ? 'selected' : ''}>All Statuses</option>
                <option value="Completed" ${selectedStatus === 'Completed' ? 'selected' : ''}>Completed</option>
                <option value="Pending" ${selectedStatus === 'Pending' ? 'selected' : ''}>Pending</option>
                <option value="Overdue" ${selectedStatus === 'Overdue' ? 'selected' : ''}>Overdue</option>
              </select>
            </div>

          </div>

          <!-- Search Input & Quick Metrics Line -->
          <div class="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-3 pt-3 border-t border-slate-100">
            <div class="relative flex-1 max-w-md">
              <span class="absolute inset-y-0 left-0 flex items-center pl-3 text-slate-400">
                ${ICONS.search}
              </span>
              <input 
                type="text" 
                id="search-students-input" 
                value="${searchQuery}" 
                placeholder="Search by student name or register roll number (e.g. CS2023048)..."
                class="w-full pl-9 pr-3 py-1.5 text-xs bg-slate-50 border border-slate-300 rounded-lg focus:bg-white focus:outline-none focus:border-indigo-600 text-slate-900"
              />
            </div>

            <div class="flex items-center gap-3 text-xs font-mono">
              <span class="text-slate-600 font-medium">Progress: <strong>${completionPercent}%</strong></span>
              <span class="text-emerald-700 bg-emerald-50 px-2 py-0.5 rounded border border-emerald-200">${completedCount} Completed</span>
              <span class="text-amber-700 bg-amber-50 px-2 py-0.5 rounded border border-amber-200">${pendingCount} Pending</span>
              ${overdueCount > 0 ? `<span class="text-rose-700 bg-rose-50 px-2 py-0.5 rounded border border-rose-200">${overdueCount} Overdue</span>` : ''}
            </div>
          </div>

        </div>

        <!-- High-Density Submissions Table -->
        <div class="bg-white rounded-xl border border-slate-200/80 shadow-xs overflow-hidden">
          
          <div class="overflow-x-auto">
            <table class="w-full text-left border-collapse text-xs">
              <thead>
                <tr class="bg-slate-50/80 text-slate-500 font-semibold uppercase tracking-wider border-b border-slate-200">
                  <th class="py-3.5 px-4 font-semibold">Student Name & Roll No</th>
                  <th class="py-3.5 px-4 font-semibold">Department & Year</th>
                  <th class="py-3.5 px-4 font-semibold">Information Request</th>
                  <th class="py-3.5 px-4 font-semibold">Status</th>
                  <th class="py-3.5 px-4 font-semibold">Submission Timestamp</th>
                  <th class="py-3.5 px-4 font-semibold text-right">Actions</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                ${filtered.length === 0 ? `
                  <tr>
                    <td colspan="6" class="py-12 text-center text-slate-400">
                      <p class="text-sm font-medium text-slate-600">No submission records match this filter</p>
                      <p class="text-xs text-slate-400 mt-1">Try resetting the request selector or search query.</p>
                    </td>
                  </tr>
                ` : filtered.map(sub => renderSubmissionRow(sub)).join('')}
              </tbody>
            </table>
          </div>

          <!-- Table Summary Footer -->
          <div class="px-4 py-3 bg-slate-50 border-t border-slate-200 flex items-center justify-between text-xs text-slate-500">
            <span>Showing <strong class="text-slate-800">${filtered.length}</strong> submission records</span>
            <span class="text-slate-400 text-[11px]">Click any row or "Inspect" button to view exact key-value answers</span>
          </div>

        </div>

      </div>
    `;

    bindEvents();
  }

  function renderSubmissionRow(sub: any): string {
    const student = store.getStudentById(sub.studentId);
    const req = store.getRequestById(sub.requestId);

    const statusBadge = 
      sub.status === 'Completed' ? `
        <span class="inline-flex items-center gap-1 px-2.5 py-0.5 rounded text-[11px] font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200">
          ✓ Completed ${sub.verified ? '· Verified' : ''}
        </span>
      ` : sub.status === 'Overdue' ? `
        <span class="inline-flex items-center px-2 py-0.5 rounded text-[11px] font-semibold bg-rose-50 text-rose-700 border border-rose-200">
          Overdue
        </span>
      ` : `
        <span class="inline-flex items-center px-2 py-0.5 rounded text-[11px] font-semibold bg-amber-50 text-amber-700 border border-amber-200">
          Pending
        </span>
      `;

    return `
      <tr class="hover:bg-slate-50/70 transition-colors cursor-pointer sub-row" data-sub-id="${sub.id}">
        
        <!-- Student -->
        <td class="py-3.5 px-4">
          <div class="flex items-center gap-2.5">
            <div class="w-7 h-7 rounded-full ${student?.avatarColor || 'bg-indigo-600'} text-white flex items-center justify-center font-bold text-xs shrink-0">
              ${student ? student.name.split(' ').map(n=>n[0]).join('') : 'ST'}
            </div>
            <div>
              <div class="font-bold text-slate-900">${student?.name || 'Unknown'}</div>
              <div class="text-[11px] font-mono text-slate-500 font-semibold">${student?.registerNumber}</div>
            </div>
          </div>
        </td>

        <!-- Department -->
        <td class="py-3.5 px-4 whitespace-nowrap text-slate-700">
          <div class="font-medium">${student?.department}</div>
          <div class="text-[11px] text-slate-500 font-mono">${student?.year} · Sec ${student?.section}</div>
        </td>

        <!-- Request Title -->
        <td class="py-3.5 px-4 max-w-xs">
          <div class="font-medium text-slate-900 truncate" title="${req?.title}">${req?.title || 'Unknown Request'}</div>
          <div class="text-[11px] text-slate-400 font-mono mt-0.5">Due: ${req ? new Date(req.deadline).toLocaleDateString() : '—'}</div>
        </td>

        <!-- Status -->
        <td class="py-3.5 px-4 whitespace-nowrap">
          ${statusBadge}
        </td>

        <!-- Submission Time -->
        <td class="py-3.5 px-4 whitespace-nowrap font-mono text-slate-600 text-[11px]">
          ${sub.submittedAt ? `
            <div>${new Date(sub.submittedAt).toLocaleDateString([], { month: 'short', day: 'numeric', year: 'numeric' })}</div>
            <div class="text-slate-400">${new Date(sub.submittedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}</div>
          ` : `
            <span class="text-slate-400 italic">Not submitted yet</span>
          `}
        </td>

        <!-- Actions -->
        <td class="py-3.5 px-4 text-right whitespace-nowrap" onclick="event.stopPropagation()">
          <button 
            class="row-inspect-btn px-2.5 py-1 text-xs font-medium text-indigo-700 bg-indigo-50 hover:bg-indigo-100 rounded-md transition-colors cursor-pointer"
            data-sub-id="${sub.id}"
          >
            Inspect Response
          </button>
        </td>

      </tr>
    `;
  }

  function bindEvents() {
    // Request filter select
    const reqSelect = container.querySelector('#filter-request-select') as HTMLSelectElement;
    reqSelect?.addEventListener('change', () => {
      selectedRequestId = reqSelect.value;
      render();
    });

    // Department filter select
    const deptSelect = container.querySelector('#filter-dept-select') as HTMLSelectElement;
    deptSelect?.addEventListener('change', () => {
      selectedDept = deptSelect.value;
      render();
    });

    // Year filter select
    const yearSelect = container.querySelector('#filter-year-select') as HTMLSelectElement;
    yearSelect?.addEventListener('change', () => {
      selectedYear = yearSelect.value;
      render();
    });

    // Status filter select
    const statusSelect = container.querySelector('#filter-status-select') as HTMLSelectElement;
    statusSelect?.addEventListener('change', () => {
      selectedStatus = statusSelect.value as any;
      render();
    });

    // Search input
    const searchInput = container.querySelector('#search-students-input') as HTMLInputElement;
    searchInput?.addEventListener('input', () => {
      searchQuery = searchInput.value;
      render();
    });

    // Inspect buttons & Row click
    container.querySelectorAll('.row-inspect-btn').forEach(btn => {
      btn.addEventListener('click', (e) => {
        e.stopPropagation();
        const subId = (btn as HTMLElement).dataset.subId;
        if (subId) showSubmissionDetailsModal(subId);
      });
    });

    container.querySelectorAll('.sub-row').forEach(row => {
      row.addEventListener('click', () => {
        const subId = (row as HTMLElement).dataset.subId;
        if (subId) showSubmissionDetailsModal(subId);
      });
    });

    // Export CSV button
    container.querySelector('#export-csv-btn')?.addEventListener('click', exportCsvFile);

    // New request button
    container.querySelector('#tracking-new-req-btn')?.addEventListener('click', () => {
      navigateTo('create-request');
    });
  }

  function exportCsvFile() {
    const subs = store.getSubmissions();
    const students = store.getStudents();
    const requests = store.getRequests();

    const headers = ['Register Number', 'Student Name', 'Department', 'Academic Year', 'Request Title', 'Status', 'Submitted At', 'Receipt ID', 'Verified'];
    const rows = subs.map(sub => {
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
      ].map(v => `"${String(v).replace(/"/g, '""')}"`).join(',');
    });

    const csvContent = 'data:text/csv;charset=utf-8,' + [headers.join(','), ...rows].join('\n');
    const encodedUri = encodeURI(csvContent);
    const link = document.createElement('a');
    link.setAttribute('href', encodedUri);
    link.setAttribute('download', `flexistudent_submissions_report_${new Date().toISOString().slice(0, 10)}.csv`);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    showToast('Submissions exported to CSV file', 'success');
  }

  render();
}
