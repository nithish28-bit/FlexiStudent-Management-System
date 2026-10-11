// Admin View: Students Directory & Record Management
import { store } from '../data/store.ts';
import { ICONS } from '../ui/icons.ts';
import { showToast } from '../ui/toast.ts';

export function renderStudentsDirectoryView(
  container: HTMLElement, 
  navigateTo: (pageId: string, param?: string) => void
) {
  let selectedDept = 'All';
  let searchQuery = '';

  function render() {
    const students = store.getStudents();
    const submissions = store.getSubmissions();

    const filtered = students.filter(s => {
      const matchesDept = selectedDept === 'All' || s.department === selectedDept;
      const matchesSearch = !searchQuery || 
        s.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
        s.registerNumber.toLowerCase().includes(searchQuery.toLowerCase()) ||
        s.email.toLowerCase().includes(searchQuery.toLowerCase());
      return matchesDept && matchesSearch;
    });

    container.innerHTML = `
      <div class="space-y-6">
        
        <!-- Header -->
        <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-2 border-b border-slate-200">
          <div>
            <div class="text-xs font-semibold text-indigo-600 uppercase tracking-wider mb-1">Student Information System (SIS)</div>
            <h1 class="text-2xl font-bold tracking-tight text-slate-900">Registered Student Records</h1>
            <p class="text-xs text-slate-500 mt-1">
              Active student cohort database synced for information request targeting.
            </p>
          </div>
          <div class="flex items-center gap-2">
            <button id="add-student-btn" class="px-4 py-2 text-xs font-semibold text-white bg-slate-900 hover:bg-slate-800 rounded-lg transition-colors cursor-pointer shadow-xs flex items-center gap-1.5">
              ${ICONS.plusCircle} Add Student Record
            </button>
          </div>
        </div>

        <!-- Filter Toolbar -->
        <div class="bg-white rounded-xl border border-slate-200/80 p-4 shadow-xs flex flex-col sm:flex-row items-center justify-between gap-4">
          <div class="relative flex-1 max-w-md w-full">
            <span class="absolute inset-y-0 left-0 flex items-center pl-3 text-slate-400">
              ${ICONS.search}
            </span>
            <input 
              type="text" 
              id="search-students-dir" 
              value="${searchQuery}" 
              placeholder="Search by student name, roll number, or email..."
              class="w-full pl-9 pr-3 py-1.5 text-xs bg-slate-50 border border-slate-300 rounded-lg focus:bg-white focus:outline-none focus:border-indigo-600 text-slate-900"
            />
          </div>

          <div class="flex items-center gap-3 w-full sm:w-auto">
            <select id="dir-dept-select" class="px-3 py-1.5 text-xs bg-slate-50 border border-slate-300 rounded-lg focus:bg-white text-slate-800">
              <option value="All">All Departments</option>
              <option value="Computer Science & Engineering" ${selectedDept === 'Computer Science & Engineering' ? 'selected' : ''}>Computer Science</option>
              <option value="Information Technology" ${selectedDept === 'Information Technology' ? 'selected' : ''}>Information Technology</option>
              <option value="Electronics & Communication" ${selectedDept === 'Electronics & Communication' ? 'selected' : ''}>Electronics & Comm</option>
              <option value="Mechanical Engineering" ${selectedDept === 'Mechanical Engineering' ? 'selected' : ''}>Mechanical</option>
            </select>
          </div>
        </div>

        <!-- Students Table -->
        <div class="bg-white rounded-xl border border-slate-200/80 shadow-xs overflow-hidden">
          <div class="overflow-x-auto">
            <table class="w-full text-left border-collapse text-xs">
              <thead>
                <tr class="bg-slate-50/80 text-slate-500 font-semibold uppercase tracking-wider border-b border-slate-200">
                  <th class="py-3.5 px-4 font-semibold">Student Profile</th>
                  <th class="py-3.5 px-4 font-semibold">Department & Year</th>
                  <th class="py-3.5 px-4 font-semibold">Contact Email & Phone</th>
                  <th class="py-3.5 px-4 font-semibold">CGPA</th>
                  <th class="py-3.5 px-4 font-semibold">Completed Forms</th>
                  <th class="py-3.5 px-4 font-semibold text-right">Actions</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                ${filtered.map(student => {
                  const studentSubs = submissions.filter(s => s.studentId === student.id && s.status === 'Completed');
                  return `
                    <tr class="hover:bg-slate-50/70 transition-colors">
                      <td class="py-3.5 px-4">
                        <div class="flex items-center gap-3">
                          <div class="w-8 h-8 rounded-full ${student.avatarColor} text-white flex items-center justify-center font-bold text-xs shrink-0">
                            ${student.name.split(' ').map(n=>n[0]).join('')}
                          </div>
                          <div>
                            <div class="font-bold text-slate-900">${student.name}</div>
                            <div class="font-mono text-[11px] text-slate-500 font-semibold">${student.registerNumber}</div>
                          </div>
                        </div>
                      </td>

                      <td class="py-3.5 px-4 whitespace-nowrap text-slate-700">
                        <div class="font-medium">${student.department}</div>
                        <div class="text-[11px] text-slate-400 font-mono">${student.year} · Sec ${student.section}</div>
                      </td>

                      <td class="py-3.5 px-4 font-mono text-slate-600 whitespace-nowrap text-[11px]">
                        <div>${student.email}</div>
                        <div class="text-slate-400">${student.phone}</div>
                      </td>

                      <td class="py-3.5 px-4 font-mono font-bold text-indigo-700 whitespace-nowrap">
                        ${student.cgpa}
                      </td>

                      <td class="py-3.5 px-4 whitespace-nowrap font-mono text-slate-700">
                        <span class="px-2 py-0.5 rounded text-[11px] font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200">
                          ${studentSubs.length} Submissions
                        </span>
                      </td>

                      <td class="py-3.5 px-4 text-right whitespace-nowrap">
                        <button 
                          class="view-stud-submissions-btn px-2.5 py-1 text-xs font-medium text-slate-700 bg-white hover:bg-slate-50 border border-slate-200 rounded-md transition-colors cursor-pointer"
                          data-id="${student.id}"
                        >
                          View Submissions
                        </button>
                      </td>
                    </tr>
                  `;
                }).join('')}
              </tbody>
            </table>
          </div>

          <div class="px-4 py-3 bg-slate-50 border-t border-slate-200 text-xs text-slate-500">
            Total Enrolled: <strong class="text-slate-800">${filtered.length}</strong> students
          </div>
        </div>

      </div>
    `;

    bindEvents();
  }

  function bindEvents() {
    const searchInput = container.querySelector('#search-students-dir') as HTMLInputElement;
    searchInput?.addEventListener('input', () => {
      searchQuery = searchInput.value;
      render();
    });

    const deptSelect = container.querySelector('#dir-dept-select') as HTMLSelectElement;
    deptSelect?.addEventListener('change', () => {
      selectedDept = deptSelect.value;
      render();
    });

    container.querySelector('#add-student-btn')?.addEventListener('click', () => {
      showToast('New student record form is ready for JDBC batch insert', 'info');
    });

    container.querySelectorAll('.view-stud-submissions-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        navigateTo('submission-tracking');
      });
    });
  }

  render();
}
