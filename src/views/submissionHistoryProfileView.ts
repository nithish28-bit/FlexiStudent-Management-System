// Page 8: Submission History and Profile
import { store } from '../data/store.ts';
import { ICONS } from '../ui/icons.ts';
import { closeModal, showSubmissionDetailsModal } from '../ui/modal.ts';
import { showToast } from '../ui/toast.ts';

export function renderSubmissionHistoryProfileView(
  container: HTMLElement, 
  navigateTo: (pageId: string, param?: string) => void,
  initialTab: 'history' | 'profile' = 'history'
) {
  const session = store.getSession();
  const currentStudent = store.getStudentById(session.studentId || '') || store.getStudents()[0];
  let activeTab: 'history' | 'profile' = initialTab;

  function render() {
    const studentSubs = store.getSubmissionsForStudent(currentStudent.id);
    const completedSubs = studentSubs
      .filter(s => s.status === 'Completed')
      .sort((a, b) => new Date(b.submittedAt || '').getTime() - new Date(a.submittedAt || '').getTime());

    container.innerHTML = `
      <div class="space-y-6">
        
        <!-- Header -->
        <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-2 border-b border-slate-200">
          <div>
            <div class="text-xs font-semibold text-indigo-600 uppercase tracking-wider mb-1">Student Records & Archives</div>
            <h1 class="text-2xl font-bold tracking-tight text-slate-900">Submission History & Profile</h1>
            <p class="text-xs text-slate-500 mt-1">
              Review your locked submissions, download verification receipts, and update contact credentials.
            </p>
          </div>

          <!-- Tab Switcher -->
          <div class="flex items-center gap-1 p-1 bg-slate-100 rounded-lg shrink-0">
            <button id="tab-history-btn" class="px-3.5 py-1.5 text-xs font-medium rounded-md transition-colors cursor-pointer ${activeTab === 'history' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'}">
              Submission History (${completedSubs.length})
            </button>
            <button id="tab-profile-btn" class="px-3.5 py-1.5 text-xs font-medium rounded-md transition-colors cursor-pointer ${activeTab === 'profile' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'}">
              Student Profile
            </button>
          </div>
        </div>

        <!-- TAB 1: SUBMISSION HISTORY -->
        <div id="content-history" class="${activeTab === 'history' ? 'block' : 'hidden'} space-y-4">
          
          <div class="bg-white rounded-xl border border-slate-200/80 shadow-xs overflow-hidden">
            <div class="p-4 border-b border-slate-100 flex items-center justify-between">
              <div>
                <h3 class="text-sm font-bold text-slate-900">Submitted Responses & Digital Receipts</h3>
                <p class="text-xs text-slate-500 mt-0.5">Permanent academic records submitted to college faculty</p>
              </div>
            </div>

            <div class="overflow-x-auto">
              <table class="w-full text-left border-collapse text-xs">
                <thead>
                  <tr class="bg-slate-50/80 text-slate-500 font-semibold uppercase tracking-wider border-b border-slate-200">
                    <th class="py-3 px-4 font-semibold">Form Title & Scope</th>
                    <th class="py-3 px-4 font-semibold">Receipt Number</th>
                    <th class="py-3 px-4 font-semibold">Submission Timestamp</th>
                    <th class="py-3 px-4 font-semibold">Audit Status</th>
                    <th class="py-3 px-4 font-semibold text-right">Actions</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  ${completedSubs.length === 0 ? `
                    <tr>
                      <td colspan="5" class="py-10 text-center text-slate-400">
                        <p class="text-xs font-medium text-slate-500">No completed submissions recorded yet</p>
                      </td>
                    </tr>
                  ` : completedSubs.map(sub => {
                    const req = store.getRequestById(sub.requestId);
                    return `
                      <tr class="hover:bg-slate-50/70 transition-colors">
                        <td class="py-3.5 px-4 max-w-sm">
                          <div class="font-bold text-slate-900">${req?.title || 'Form Request'}</div>
                          <div class="text-[11px] text-slate-500 line-clamp-1 mt-0.5">${req?.description}</div>
                        </td>
                        <td class="py-3.5 px-4 font-mono font-bold text-indigo-700 whitespace-nowrap">
                          ${sub.receiptId || 'REC-TEMP'}
                        </td>
                        <td class="py-3.5 px-4 font-mono text-slate-600 whitespace-nowrap">
                          ${sub.submittedAt ? new Date(sub.submittedAt).toLocaleString() : '—'}
                        </td>
                        <td class="py-3.5 px-4 whitespace-nowrap">
                          <span class="inline-flex items-center px-2 py-0.5 rounded text-[11px] font-semibold ${sub.verified ? 'bg-emerald-50 text-emerald-700 border border-emerald-200' : 'bg-slate-100 text-slate-700'}">
                            ${sub.verified ? '✓ Faculty Verified' : 'Submitted (Recorded)'}
                          </span>
                        </td>
                        <td class="py-3.5 px-4 text-right whitespace-nowrap">
                          <button 
                            class="view-sub-answers-btn px-2.5 py-1 text-xs font-medium text-slate-700 bg-white hover:bg-slate-50 border border-slate-200 rounded-md transition-colors cursor-pointer"
                            data-sub-id="${sub.id}"
                          >
                            View Answers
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

        <!-- TAB 2: STUDENT PROFILE -->
        <div id="content-profile" class="${activeTab === 'profile' ? 'block' : 'hidden'} space-y-6">
          
          <div class="bg-white rounded-xl border border-slate-200/80 p-6 sm:p-8 shadow-xs space-y-6">
            
            <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-6 border-b border-slate-100">
              <div class="flex items-center gap-4">
                <div class="w-16 h-16 rounded-2xl ${currentStudent.avatarColor} text-white flex items-center justify-center font-bold text-2xl shadow-xs">
                  ${currentStudent.name.split(' ').map(n=>n[0]).join('')}
                </div>
                <div>
                  <h3 class="text-xl font-bold text-slate-900">${currentStudent.name}</h3>
                  <p class="text-xs text-slate-500 font-mono mt-0.5">Register ID: ${currentStudent.registerNumber}</p>
                  <p class="text-xs text-slate-500 mt-1">${currentStudent.department} &middot; B.Tech Regular</p>
                </div>
              </div>
              <button id="edit-profile-btn" class="px-3.5 py-2 text-xs font-semibold text-slate-700 bg-white border border-slate-300 hover:bg-slate-50 rounded-lg transition-colors cursor-pointer shadow-xs flex items-center gap-1.5 self-start sm:self-auto">
                ${ICONS.edit} Edit Contact Info
              </button>
            </div>

            <!-- Profile Details Grid -->
            <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6 text-xs">
              
              <div class="p-3.5 rounded-lg bg-slate-50 border border-slate-200/70">
                <span class="text-slate-400 block text-[11px] uppercase tracking-wider font-semibold">Institutional Email</span>
                <span class="font-mono text-slate-900 font-medium text-sm mt-1 block">${currentStudent.email}</span>
              </div>

              <div class="p-3.5 rounded-lg bg-slate-50 border border-slate-200/70">
                <span class="text-slate-400 block text-[11px] uppercase tracking-wider font-semibold">Contact Phone</span>
                <span class="font-mono text-slate-900 font-medium text-sm mt-1 block">${currentStudent.phone}</span>
              </div>

              <div class="p-3.5 rounded-lg bg-slate-50 border border-slate-200/70">
                <span class="text-slate-400 block text-[11px] uppercase tracking-wider font-semibold">Cumulative CGPA</span>
                <span class="font-mono text-slate-900 font-bold text-sm mt-1 block text-indigo-700">${currentStudent.cgpa} / 10.0</span>
              </div>

              <div class="p-3.5 rounded-lg bg-slate-50 border border-slate-200/70">
                <span class="text-slate-400 block text-[11px] uppercase tracking-wider font-semibold">Current Semester / Year</span>
                <span class="text-slate-900 font-medium text-sm mt-1 block">${currentStudent.year} (Sem 6)</span>
              </div>

              <div class="p-3.5 rounded-lg bg-slate-50 border border-slate-200/70">
                <span class="text-slate-400 block text-[11px] uppercase tracking-wider font-semibold">Class Section</span>
                <span class="text-slate-900 font-medium text-sm mt-1 block">Section ${currentStudent.section}</span>
              </div>

              <div class="p-3.5 rounded-lg bg-slate-50 border border-slate-200/70">
                <span class="text-slate-400 block text-[11px] uppercase tracking-wider font-semibold">Faculty Mentor / Advisor</span>
                <span class="text-slate-900 font-medium text-sm mt-1 block">${currentStudent.mentor}</span>
              </div>

            </div>

            <!-- College Guidelines Notice -->
            <div class="p-4 bg-slate-50 rounded-xl border border-slate-200 text-xs text-slate-600 space-y-1">
              <span class="font-bold text-slate-900">Academic Integrity & Data Accuracy:</span>
              <p>
                Student details are synced with the Central College Academic Management System (ERP). Any corrections to Name, Department, or CGPA require deanery approval.
              </p>
            </div>

          </div>

        </div>

      </div>
    `;

    bindEvents();
  }

  function bindEvents() {
    // Tab switching
    container.querySelector('#tab-history-btn')?.addEventListener('click', () => {
      activeTab = 'history';
      render();
    });

    container.querySelector('#tab-profile-btn')?.addEventListener('click', () => {
      activeTab = 'profile';
      render();
    });

    // View Answers
    container.querySelectorAll('.view-sub-answers-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        const subId = (btn as HTMLElement).dataset.subId;
        if (subId) showSubmissionDetailsModal(subId);
      });
    });

    // Edit Profile Modal
    container.querySelector('#edit-profile-btn')?.addEventListener('click', showEditProfileModal);
  }

  function showEditProfileModal() {
    const modalContainer = document.getElementById('modal-container');
    if (!modalContainer) return;

    modalContainer.innerHTML = `
      <div class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs">
        <div class="bg-white rounded-xl shadow-xl max-w-md w-full border border-slate-200 overflow-hidden p-6 space-y-4">
          <div class="flex items-center justify-between pb-3 border-b border-slate-100">
            <h3 class="text-sm font-bold text-slate-900">Update Contact Information</h3>
            <button id="edit-profile-close" class="text-slate-400 hover:text-slate-600 cursor-pointer">✕</button>
          </div>

          <form id="edit-profile-form" class="space-y-4 text-xs">
            <div>
              <label class="block font-medium text-slate-700 mb-1">Mobile Phone Number</label>
              <input type="text" id="prof-phone" value="${currentStudent.phone}" class="w-full px-3 py-2 border rounded-lg text-slate-900 border-slate-300" required />
            </div>

            <div>
              <label class="block font-medium text-slate-700 mb-1">Class Section</label>
              <input type="text" id="prof-sec" value="${currentStudent.section}" class="w-full px-3 py-2 border rounded-lg text-slate-900 border-slate-300" required />
            </div>

            <div class="pt-3 border-t border-slate-100 flex justify-end gap-2">
              <button type="button" id="edit-profile-cancel" class="px-3.5 py-2 rounded-lg border border-slate-300 text-slate-700 hover:bg-slate-50 cursor-pointer">Cancel</button>
              <button type="submit" class="px-4 py-2 rounded-lg bg-indigo-600 text-white font-semibold hover:bg-indigo-700 cursor-pointer">Save Changes</button>
            </div>
          </form>
        </div>
      </div>
    `;

    document.getElementById('edit-profile-close')?.addEventListener('click', closeModal);
    document.getElementById('edit-profile-cancel')?.addEventListener('click', closeModal);

    document.getElementById('edit-profile-form')?.addEventListener('submit', (e) => {
      e.preventDefault();
      const phone = (document.getElementById('prof-phone') as HTMLInputElement).value;
      const section = (document.getElementById('prof-sec') as HTMLInputElement).value;

      store.updateStudentProfile(currentStudent.id, { phone, section });
      showToast('Profile contact details updated', 'success');
      closeModal();
      render();
    });
  }

  render();
}
