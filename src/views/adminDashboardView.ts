// Page 2: Admin Dashboard
import { store } from '../data/store.ts';
import { ICONS } from '../ui/icons.ts';

export function renderAdminDashboardView(
  container: HTMLElement, 
  navigateTo: (pageId: string, param?: string) => void
) {
  function render() {
    const requests = store.getRequests();
    const students = store.getStudents();
    const submissions = store.getSubmissions();

    const totalStudentsCount = students.length;
    const activeRequestsCount = requests.filter(r => r.status === 'Published').length;
    const completedSubmissionsCount = submissions.filter(s => s.status === 'Completed').length;
  const pendingSubmissionsCount = submissions.filter(s => s.status === 'Pending').length;

  // Department-wise completion breakdown calculation
  const departments = ['Computer Science & Engineering', 'Information Technology', 'Electronics & Communication', 'Mechanical Engineering'];
  const deptStats = departments.map(dept => {
    const deptStudents = students.filter(s => s.department === dept);
    const deptStudentIds = new Set(deptStudents.map(s => s.id));
    
    // Submissions assigned to these students
    const deptSubs = submissions.filter(s => deptStudentIds.has(s.studentId));
    const completed = deptSubs.filter(s => s.status === 'Completed').length;
    const total = deptSubs.length || 1;
    const percentage = Math.round((completed / total) * 100);

    const shortName = dept === 'Computer Science & Engineering' ? 'CSE' :
                     dept === 'Information Technology' ? 'IT' :
                     dept === 'Electronics & Communication' ? 'ECE' : 'MECH';

    return {
      fullName: dept,
      shortName,
      studentCount: deptStudents.length,
      completed,
      total: deptSubs.length,
      percentage
    };
  });

  // Recent activity list
  const recentSubmissions = submissions
    .filter(s => s.status === 'Completed' && s.submittedAt)
    .sort((a, b) => new Date(b.submittedAt!).getTime() - new Date(a.submittedAt!).getTime())
    .slice(0, 5);

  // Upcoming deadlines
  const upcomingDeadlines = requests
    .filter(r => r.status === 'Published')
    .sort((a, b) => new Date(a.deadline).getTime() - new Date(b.deadline).getTime())
    .slice(0, 4);

  container.innerHTML = `
    <div class="space-y-6">
      
      <!-- Welcome Header & Quick Action -->
      <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-2">
        <div>
          <div class="text-xs font-semibold text-indigo-600 uppercase tracking-wider mb-1">Dean & Faculty Administration</div>
          <h1 class="text-2xl font-bold tracking-tight text-slate-900">Academic Operations Dashboard</h1>
          <p class="text-xs text-slate-500 mt-1">
            Monitor real-time student response rates, manage active forms, and enforce departmental deadlines.
          </p>
        </div>
        <div class="flex items-center gap-2.5">
          <button id="admin-create-req-btn" class="px-4 py-2.5 text-xs font-semibold text-white bg-slate-900 hover:bg-slate-800 rounded-lg transition-colors cursor-pointer shadow-xs flex items-center gap-2 whitespace-nowrap">
            ${ICONS.plusCircle} Create Information Request
          </button>
        </div>
      </div>

      <!-- 4 Summary Metric Cards -->
      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        
        <div class="bg-white rounded-xl p-5 border border-slate-200/80 shadow-xs">
          <div class="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>Enrolled Students</span>
            <span class="p-2 bg-slate-100 rounded-lg text-slate-600">${ICONS.users}</span>
          </div>
          <div class="mt-3 flex items-baseline gap-2">
            <span class="text-2xl font-bold text-slate-900 font-mono tracking-tight tabular-nums">${totalStudentsCount}</span>
            <span class="text-[11px] text-slate-400 font-medium">across 4 depts</span>
          </div>
          <div class="mt-3 pt-3 border-t border-slate-100 text-[11px] text-slate-500 flex items-center justify-between">
            <span>Active database pool</span>
            <span class="text-emerald-600 font-medium">100% Synced</span>
          </div>
        </div>

        <div class="bg-white rounded-xl p-5 border border-slate-200/80 shadow-xs">
          <div class="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>Active Form Requests</span>
            <span class="p-2 bg-indigo-50 rounded-lg text-indigo-600">${ICONS.fileText}</span>
          </div>
          <div class="mt-3 flex items-baseline gap-2">
            <span class="text-2xl font-bold text-slate-900 font-mono tracking-tight tabular-nums">${activeRequestsCount}</span>
            <span class="text-[11px] text-slate-400 font-medium">open for entry</span>
          </div>
          <div class="mt-3 pt-3 border-t border-slate-100 text-[11px] text-slate-500 flex items-center justify-between">
            <span>Total created: ${requests.length}</span>
            <span class="text-indigo-600 font-medium">${requests.filter(r=>r.status==='Draft').length} drafts</span>
          </div>
        </div>

        <div class="bg-white rounded-xl p-5 border border-slate-200/80 shadow-xs">
          <div class="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>Completed Submissions</span>
            <span class="p-2 bg-emerald-50 rounded-lg text-emerald-600">${ICONS.checkCircle}</span>
          </div>
          <div class="mt-3 flex items-baseline gap-2">
            <span class="text-2xl font-bold text-slate-900 font-mono tracking-tight tabular-nums">${completedSubmissionsCount}</span>
            <span class="text-[11px] text-slate-400 font-medium">validated records</span>
          </div>
          <div class="mt-3 pt-3 border-t border-slate-100 text-[11px] text-slate-500 flex items-center justify-between">
            <span>Verified responses</span>
            <span class="text-emerald-600 font-medium font-mono">${submissions.filter(s=>s.verified).length} verified</span>
          </div>
        </div>

        <div class="bg-white rounded-xl p-5 border border-slate-200/80 shadow-xs">
          <div class="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>Pending Submissions</span>
            <span class="p-2 bg-amber-50 rounded-lg text-amber-600">${ICONS.clock}</span>
          </div>
          <div class="mt-3 flex items-baseline gap-2">
            <span class="text-2xl font-bold text-slate-900 font-mono tracking-tight tabular-nums">${pendingSubmissionsCount}</span>
            <span class="text-[11px] text-slate-400 font-medium">awaiting responses</span>
          </div>
          <div class="mt-3 pt-3 border-t border-slate-100 text-[11px] text-slate-500 flex items-center justify-between">
            <span>Overdue submissions</span>
            <span class="text-rose-600 font-medium font-mono">${submissions.filter(s=>s.status==='Overdue').length} overdue</span>
          </div>
        </div>

      </div>

      <!-- Main Visual Grid: Completion Chart + Upcoming Deadlines -->
      <div class="grid grid-cols-1 lg:grid-cols-3 gap-6">
        
        <!-- Left 2 Cols: Department Completion Chart (CSS/SVG Based) -->
        <div class="lg:col-span-2 bg-white rounded-xl border border-slate-200/80 p-6 shadow-xs flex flex-col justify-between">
          <div>
            <div class="flex items-center justify-between mb-4">
              <div>
                <h3 class="text-sm font-bold text-slate-900">Submission Completion Rate by Department</h3>
                <p class="text-xs text-slate-500 mt-0.5">Response fulfillment across engineering branches</p>
              </div>
              <button id="view-tracking-btn" class="text-xs text-indigo-600 hover:text-indigo-800 font-semibold flex items-center gap-1 cursor-pointer">
                View Full Tracking Table ${ICONS.arrowRight}
              </button>
            </div>

            <!-- CSS Bar Breakdown -->
            <div class="space-y-4 mt-6">
              ${deptStats.map(stat => `
                <div>
                  <div class="flex justify-between items-center text-xs mb-1.5">
                    <span class="font-medium text-slate-800 flex items-center gap-2">
                      <span class="w-8 font-mono font-bold text-slate-600">${stat.shortName}</span>
                      <span class="text-slate-500 hidden sm:inline">(${stat.fullName})</span>
                    </span>
                    <span class="font-mono text-slate-600">
                      <strong class="text-slate-900">${stat.completed}</strong> / ${stat.total} (${stat.percentage}%)
                    </span>
                  </div>
                  <div class="w-full bg-slate-100 rounded-full h-2.5 overflow-hidden">
                    <div 
                      class="h-2.5 rounded-full transition-all duration-500 ${
                        stat.percentage >= 75 ? 'bg-emerald-500' :
                        stat.percentage >= 40 ? 'bg-indigo-600' : 'bg-amber-500'
                      }" 
                      style="width: ${Math.max(stat.percentage, 4)}%"
                    ></div>
                  </div>
                </div>
              `).join('')}
            </div>
          </div>

          <!-- Quick Summary Footer Strip -->
          <div class="mt-8 pt-4 border-t border-slate-100 grid grid-cols-3 gap-4 text-center">
            <div>
              <div class="text-[11px] text-slate-400 uppercase tracking-wider font-semibold">Average Turnaround</div>
              <div class="text-sm font-bold text-slate-900 font-mono mt-0.5">2.4 Days</div>
            </div>
            <div>
              <div class="text-[11px] text-slate-400 uppercase tracking-wider font-semibold">Overall Compliance</div>
              <div class="text-sm font-bold text-indigo-600 font-mono mt-0.5">
                ${Math.round((completedSubmissionsCount / (submissions.length || 1)) * 100)}%
              </div>
            </div>
            <div>
              <div class="text-[11px] text-slate-400 uppercase tracking-wider font-semibold">Active Forms</div>
              <div class="text-sm font-bold text-slate-900 font-mono mt-0.5">${activeRequestsCount} Open</div>
            </div>
          </div>
        </div>

        <!-- Right Col: Upcoming Deadlines Card -->
        <div class="bg-white rounded-xl border border-slate-200/80 p-6 shadow-xs flex flex-col justify-between">
          <div>
            <div class="flex items-center justify-between mb-4">
              <h3 class="text-sm font-bold text-slate-900">Upcoming Deadlines</h3>
              <span class="text-xs text-slate-400 font-mono">${upcomingDeadlines.length} scheduled</span>
            </div>

            <div class="space-y-3.5">
              ${upcomingDeadlines.map(req => {
                const deadlineDate = new Date(req.deadline);
                const now = new Date();
                const diffDays = Math.ceil((deadlineDate.getTime() - now.getTime()) / (1000 * 60 * 60 * 24));
                const isUrgent = diffDays <= 3;

                return `
                  <div class="p-3 rounded-lg border border-slate-100 hover:border-slate-200 bg-slate-50/50 transition-colors">
                    <div class="flex items-start justify-between gap-2">
                      <h4 class="text-xs font-semibold text-slate-900 leading-snug line-clamp-2">${req.title}</h4>
                      <span class="text-[11px] font-mono shrink-0 px-2 py-0.5 rounded font-semibold ${
                        isUrgent ? 'bg-rose-50 text-rose-700 border border-rose-200' : 'bg-slate-100 text-slate-700'
                      }">
                        ${diffDays <= 0 ? 'Due Today' : `${diffDays}d left`}
                      </span>
                    </div>
                    <div class="mt-2 flex items-center justify-between text-[11px] text-slate-500">
                      <span>${req.department}</span>
                      <span class="font-mono text-slate-400">${deadlineDate.toLocaleDateString(undefined, { month: 'short', day: 'numeric' })}</span>
                    </div>
                  </div>
                `;
              }).join('')}
            </div>
          </div>

          <button id="view-all-reqs-btn" class="mt-4 w-full py-2 text-xs font-semibold text-slate-700 bg-slate-50 hover:bg-slate-100 border border-slate-200 rounded-lg transition-colors cursor-pointer text-center">
            Manage All Information Requests
          </button>
        </div>

      </div>

      <!-- Recent Student Activities Feed & Quick Shortcuts -->
      <div class="bg-white rounded-xl border border-slate-200/80 p-6 shadow-xs">
        <div class="flex items-center justify-between mb-4 pb-2 border-b border-slate-100">
          <div>
            <h3 class="text-sm font-bold text-slate-900">Recent Student Submissions</h3>
            <p class="text-xs text-slate-500 mt-0.5">Live stream of incoming responses from registered students</p>
          </div>
          <button id="refresh-activity-btn" class="text-xs text-slate-500 hover:text-slate-800 font-medium flex items-center gap-1 cursor-pointer">
            ${ICONS.clock} View Real-time Feed
          </button>
        </div>

        <div class="divide-y divide-slate-100">
          ${recentSubmissions.map(sub => {
            const student = store.getStudentById(sub.studentId);
            const req = store.getRequestById(sub.requestId);
            const timeAgo = sub.submittedAt ? new Date(sub.submittedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '';
            const dateStr = sub.submittedAt ? new Date(sub.submittedAt).toLocaleDateString([], { month: 'short', day: 'numeric' }) : '';

            return `
              <div class="py-3.5 flex items-center justify-between gap-4 first:pt-0 last:pb-0">
                <div class="flex items-center gap-3 min-w-0">
                  <div class="w-8 h-8 rounded-full ${student?.avatarColor || 'bg-indigo-600'} text-white flex items-center justify-center font-bold text-xs shrink-0">
                    ${student ? student.name.split(' ').map(n=>n[0]).join('') : 'ST'}
                  </div>
                  <div class="min-w-0">
                    <div class="text-xs font-semibold text-slate-900 truncate">
                      ${student?.name || 'Student'} 
                      <span class="text-slate-400 font-mono font-normal">(${student?.registerNumber})</span>
                    </div>
                    <div class="text-[11px] text-slate-500 truncate mt-0.5">
                      Submitted response for <strong class="text-slate-700">${req?.title || 'Form Request'}</strong>
                    </div>
                  </div>
                </div>
                
                <div class="flex items-center gap-3 shrink-0">
                  <div class="text-right text-[11px] font-mono text-slate-400">
                    <div>${dateStr}</div>
                    <div>${timeAgo}</div>
                  </div>
                  <button 
                    class="view-sub-inspect-btn px-2.5 py-1 text-xs font-medium text-indigo-700 bg-indigo-50 hover:bg-indigo-100 rounded-md transition-colors cursor-pointer"
                    data-sub-id="${sub.id}"
                  >
                    Inspect
                  </button>
                </div>
              </div>
            `;
          }).join('')}
        </div>
      </div>

    </div>
  `;

  // Event bindings
  container.querySelector('#admin-create-req-btn')?.addEventListener('click', () => {
    navigateTo('create-request');
  });

  container.querySelector('#view-tracking-btn')?.addEventListener('click', () => {
    navigateTo('submission-tracking');
  });

  container.querySelector('#view-all-reqs-btn')?.addEventListener('click', () => {
    navigateTo('manage-requests');
  });

  container.querySelectorAll('.view-sub-inspect-btn').forEach(btn => {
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
