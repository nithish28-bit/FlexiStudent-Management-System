// Page 6: Student Dashboard
import { store } from '../data/store.ts';
import { ICONS } from '../ui/icons.ts';

export function renderStudentDashboardView(
  container: HTMLElement, 
  navigateTo: (pageId: string, param?: string) => void
) {
  function render() {
    const session = store.getSession();
    const currentStudent = store.getStudentById(session.studentId || '') || store.getStudents()[0];
    
    const allRequests = store.getRequests().filter(r => r.status === 'Published');
    const studentSubs = store.getSubmissionsForStudent(currentStudent.id);

function isDeptMatch(reqDept: string, studentDept: string): boolean {
  if (!reqDept || reqDept.trim().toLowerCase() === 'all') return true;
  if (!studentDept) return false;
  const d1 = reqDept.toLowerCase().trim();
  const d2 = studentDept.toLowerCase().trim();
  if (d1 === d2) return true;
  if ((d1.includes('computer') || d1 === 'cse') && (d2.includes('computer') || d2 === 'cse')) return true;
  if ((d1.includes('information') || d1 === 'it') && (d2.includes('information') || d2 === 'it')) return true;
  if ((d1.includes('electronic') || d1 === 'ece') && (d2.includes('electronic') || d2 === 'ece')) return true;
  if ((d1.includes('mechanical') || d1 === 'mech') && (d2.includes('mechanical') || d2 === 'mech')) return true;
  return false;
}

function isYearMatch(reqYear: string, studentYear: string): boolean {
  if (!reqYear || reqYear.trim().toLowerCase() === 'all' || /20\d{2}/.test(reqYear)) return true;
  if (!studentYear) return false;
  const y1 = reqYear.toLowerCase().trim();
  const y2 = studentYear.toLowerCase().trim();
  if (y1 === y2) return true;
  const n1 = y1.replace(/\D/g, '');
  const n2 = y2.replace(/\D/g, '');
  if (n1 && n2 && n1 === n2) return true;
  return false;
}

  // Match eligible requests
  const assignedRequests = allRequests.filter(req => {
    return isDeptMatch(req.department, currentStudent.department) && isYearMatch(req.academicYear, currentStudent.year);
  });

  // Calculate student statuses
  const assignedCount = assignedRequests.length;
  let completedCount = 0;
  let pendingCount = 0;
  let overdueCount = 0;

  assignedRequests.forEach(req => {
    const sub = studentSubs.find(s => s.requestId === req.id);
    const deadlineDate = new Date(req.deadline);
    const isPastDeadline = deadlineDate < new Date();

    if (sub && sub.status === 'Completed') {
      completedCount++;
    } else if (isPastDeadline) {
      overdueCount++;
    } else {
      pendingCount++;
    }
  });

  const completionPercent = assignedCount > 0 ? Math.round((completedCount / assignedCount) * 100) : 0;

  // Pending requests requiring student action
  const pendingRequestsList = assignedRequests.filter(req => {
    const sub = studentSubs.find(s => s.requestId === req.id);
    return !sub || sub.status !== 'Completed';
  });

  // Recent completed history
  const completedHistory = studentSubs
    .filter(s => s.status === 'Completed')
    .sort((a, b) => new Date(b.submittedAt || '').getTime() - new Date(a.submittedAt || '').getTime());

  container.innerHTML = `
    <div class="space-y-6">
      
      <!-- Student Banner Card -->
      <div class="bg-white rounded-xl border border-slate-200/80 p-6 shadow-xs flex flex-col md:flex-row md:items-center justify-between gap-6">
        
        <div class="flex items-center gap-4">
          <div class="w-16 h-16 rounded-2xl ${currentStudent.avatarColor} text-white flex items-center justify-center font-bold text-xl shadow-xs shrink-0">
            ${currentStudent.name.split(' ').map(n=>n[0]).join('')}
          </div>
          <div>
            <div class="flex items-center gap-2">
              <h1 class="text-xl font-bold text-slate-900">${currentStudent.name}</h1>
              <span class="px-2 py-0.5 rounded text-[11px] font-semibold bg-indigo-50 text-indigo-700 border border-indigo-200 font-mono">
                ${currentStudent.registerNumber}
              </span>
            </div>
            <p class="text-xs text-slate-500 mt-1 flex flex-wrap items-center gap-2">
              <span>${currentStudent.department}</span>
              <span>&middot;</span>
              <span>${currentStudent.year} (Section ${currentStudent.section})</span>
              <span>&middot;</span>
              <span class="font-mono text-slate-600">CGPA: ${currentStudent.cgpa}</span>
            </p>
            <p class="text-[11px] text-slate-400 mt-0.5 font-mono">
              ${currentStudent.email} &middot; Mentor: ${currentStudent.mentor}
            </p>
          </div>
        </div>

        <!-- Overall Progress Strip -->
        <div class="bg-slate-50 p-4 rounded-xl border border-slate-200 min-w-[240px]">
          <div class="flex items-center justify-between text-xs mb-1.5">
            <span class="font-semibold text-slate-700">Form Completion Rate</span>
            <span class="font-mono font-bold text-indigo-700">${completionPercent}%</span>
          </div>
          <div class="w-full bg-slate-200 rounded-full h-2 overflow-hidden mb-2">
            <div class="bg-indigo-600 h-2 rounded-full transition-all duration-500" style="width: ${completionPercent}%"></div>
          </div>
          <div class="text-[11px] text-slate-500 flex justify-between">
            <span>${completedCount} submitted</span>
            <span class="font-medium text-amber-700">${pendingCount} remaining</span>
          </div>
        </div>

      </div>

      <!-- 4 Summary Metric Cards -->
      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        
        <div class="bg-white rounded-xl p-5 border border-slate-200/80 shadow-xs">
          <div class="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>Assigned Requests</span>
            <span class="p-2 bg-slate-100 rounded-lg text-slate-600">${ICONS.fileText}</span>
          </div>
          <div class="mt-3 flex items-baseline gap-2">
            <span class="text-2xl font-bold text-slate-900 font-mono tracking-tight tabular-nums">${assignedCount}</span>
            <span class="text-[11px] text-slate-400">mandated</span>
          </div>
          <div class="mt-2 text-[11px] text-slate-400">Total assigned to your branch</div>
        </div>

        <div class="bg-white rounded-xl p-5 border border-slate-200/80 shadow-xs">
          <div class="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>Pending Forms</span>
            <span class="p-2 bg-amber-50 rounded-lg text-amber-600">${ICONS.clock}</span>
          </div>
          <div class="mt-3 flex items-baseline gap-2">
            <span class="text-2xl font-bold text-amber-600 font-mono tracking-tight tabular-nums">${pendingCount}</span>
            <span class="text-[11px] text-amber-600/80 font-medium">action required</span>
          </div>
          <div class="mt-2 text-[11px] text-slate-400">Awaiting your response</div>
        </div>

        <div class="bg-white rounded-xl p-5 border border-slate-200/80 shadow-xs">
          <div class="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>Completed Submissions</span>
            <span class="p-2 bg-emerald-50 rounded-lg text-emerald-600">${ICONS.checkCircle}</span>
          </div>
          <div class="mt-3 flex items-baseline gap-2">
            <span class="text-2xl font-bold text-emerald-600 font-mono tracking-tight tabular-nums">${completedCount}</span>
            <span class="text-[11px] text-emerald-600/80 font-medium">verified</span>
          </div>
          <div class="mt-2 text-[11px] text-slate-400">Locked and archived</div>
        </div>

        <div class="bg-white rounded-xl p-5 border border-slate-200/80 shadow-xs">
          <div class="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>Overdue Requests</span>
            <span class="p-2 bg-rose-50 rounded-lg text-rose-600">${ICONS.alertTriangle}</span>
          </div>
          <div class="mt-3 flex items-baseline gap-2">
            <span class="text-2xl font-bold text-rose-600 font-mono tracking-tight tabular-nums">${overdueCount}</span>
            <span class="text-[11px] text-rose-600/80 font-medium">past deadline</span>
          </div>
          <div class="mt-2 text-[11px] text-slate-400">Immediate attention needed</div>
        </div>

      </div>

      <!-- Action Required Section: Assigned / Pending Dynamic Requests -->
      <div class="bg-white rounded-xl border border-slate-200/80 p-6 shadow-xs space-y-4">
        
        <div class="flex items-center justify-between pb-3 border-b border-slate-100">
          <div>
            <h3 class="text-sm font-bold text-slate-900">Assigned Dynamic Requests Requiring Action</h3>
            <p class="text-xs text-slate-500 mt-0.5">Forms published by faculty mentors and administration for your batch</p>
          </div>
          <span class="text-xs font-mono font-medium text-slate-500 bg-slate-100 px-2.5 py-1 rounded-md">
            ${pendingRequestsList.length} Pending
          </span>
        </div>

        ${pendingRequestsList.length === 0 ? `
          <div class="text-center py-10 bg-slate-50/50 rounded-xl border border-slate-100">
            <div class="w-12 h-12 bg-emerald-50 text-emerald-600 rounded-full flex items-center justify-center mx-auto mb-3">
              ${ICONS.checkCircle}
            </div>
            <h4 class="text-sm font-bold text-slate-900">All Assigned Forms Completed!</h4>
            <p class="text-xs text-slate-500 mt-1 max-w-sm mx-auto">
              You are currently up to date with all academic, placement, and institutional requirements.
            </p>
          </div>
        ` : `
          <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
            ${pendingRequestsList.map(req => {
              const deadlineDate = new Date(req.deadline);
              const now = new Date();
              const diffDays = Math.ceil((deadlineDate.getTime() - now.getTime()) / (1000 * 60 * 60 * 24));
              const isPast = diffDays < 0;

              return `
                <div class="bg-slate-50/70 border border-slate-200 rounded-xl p-5 hover:border-indigo-300 transition-all flex flex-col justify-between">
                  <div>
                    <div class="flex items-start justify-between gap-3 mb-2">
                      <span class="text-[11px] font-semibold text-indigo-600 uppercase tracking-wider font-mono">${req.category}</span>
                      <span class="text-[11px] font-mono px-2 py-0.5 rounded font-semibold ${
                        isPast ? 'bg-rose-50 text-rose-700 border border-rose-200' :
                        diffDays <= 3 ? 'bg-amber-50 text-amber-700 border border-amber-200' :
                        'bg-slate-200/80 text-slate-700'
                      }">
                        ${isPast ? 'Expired / Overdue' : `${diffDays} days remaining`}
                      </span>
                    </div>

                    <h4 class="text-sm font-bold text-slate-900 leading-snug line-clamp-2">${req.title}</h4>
                    <p class="text-xs text-slate-500 mt-1.5 line-clamp-2 leading-relaxed">${req.description}</p>
                    
                    <div class="mt-4 pt-3 border-t border-slate-200/70 text-[11px] text-slate-500 flex items-center justify-between">
                      <span class="flex items-center gap-1 font-mono">
                        ${req.fields.length} Questions
                      </span>
                      <span class="font-mono text-slate-400">
                        Deadline: ${deadlineDate.toLocaleDateString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })}
                      </span>
                    </div>
                  </div>

                  <div class="mt-5">
                    <button 
                      class="btn-fill-form w-full py-2 px-3 text-xs font-semibold text-white bg-slate-900 hover:bg-slate-800 rounded-lg transition-colors cursor-pointer shadow-xs flex items-center justify-center gap-1.5"
                      data-req-id="${req.id}"
                    >
                      Fill Out & Submit Response ${ICONS.arrowRight}
                    </button>
                  </div>
                </div>
              `;
            }).join('')}
          </div>
        `}

      </div>

      <!-- Recent Submission History Table Strip -->
      <div class="bg-white rounded-xl border border-slate-200/80 p-6 shadow-xs">
        <div class="flex items-center justify-between pb-3 border-b border-slate-100 mb-4">
          <div>
            <h3 class="text-sm font-bold text-slate-900">Recent Submission History</h3>
            <p class="text-xs text-slate-500 mt-0.5">Your submitted responses and institutional receipt records</p>
          </div>
          <button id="view-full-history-btn" class="text-xs text-indigo-600 hover:text-indigo-800 font-semibold cursor-pointer">
            View All History ${ICONS.arrowRight}
          </button>
        </div>

        ${completedHistory.length === 0 ? `
          <p class="text-xs text-slate-400 py-4 text-center">No completed submissions recorded yet.</p>
        ` : `
          <div class="divide-y divide-slate-100 text-xs">
            ${completedHistory.slice(0, 3).map(sub => {
              const req = store.getRequestById(sub.requestId);
              return `
                <div class="py-3 flex items-center justify-between gap-4">
                  <div>
                    <h5 class="font-semibold text-slate-900">${req?.title || 'Form Request'}</h5>
                    <div class="text-[11px] text-slate-500 mt-0.5 flex items-center gap-2">
                      <span class="font-mono text-slate-400">Receipt: ${sub.receiptId}</span>
                      <span>·</span>
                      <span class="font-mono">${sub.submittedAt ? new Date(sub.submittedAt).toLocaleDateString() : ''}</span>
                    </div>
                  </div>
                  <div class="flex items-center gap-2">
                    <span class="inline-flex items-center px-2 py-0.5 rounded text-[11px] font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200">
                      ✓ Submitted
                    </span>
                    <button 
                      class="inspect-sub-receipt-btn px-2.5 py-1 text-xs font-medium text-slate-700 bg-slate-50 hover:bg-slate-100 rounded-md border border-slate-200 transition-colors cursor-pointer"
                      data-sub-id="${sub.id}"
                    >
                      View Answers
                    </button>
                  </div>
                </div>
              `;
            }).join('')}
          </div>
        `}
      </div>

    </div>
  `;

  // Attach event handlers
  container.querySelectorAll('.btn-fill-form').forEach(btn => {
    btn.addEventListener('click', () => {
      const reqId = (btn as HTMLElement).dataset.reqId;
      if (reqId) navigateTo('dynamic-form', reqId);
    });
  });

  container.querySelector('#view-full-history-btn')?.addEventListener('click', () => {
    navigateTo('submission-history');
  });

  container.querySelectorAll('.inspect-sub-receipt-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      const subId = (btn as HTMLElement).dataset.subId;
      if (subId) {
        import('../ui/modal.ts').then(m => m.showSubmissionDetailsModal(subId));
      }
    });
  });
  }

  // Initial render
  render();

  // Sync latest from Java Servlet backend
  store.syncRequestsFromBackend().then(() => {
    render();
  }).catch(() => {});
}
