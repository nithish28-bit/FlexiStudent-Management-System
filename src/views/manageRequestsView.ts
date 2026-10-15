// Page 4: Manage Requests (Listing, Status Management, Actions)
import { store } from '../data/store.ts';
import { apiClient } from '../data/apiClient.ts';
import { InformationRequest } from '../types/index.ts';
import { ICONS } from '../ui/icons.ts';
import { showConfirmDialog } from '../ui/modal.ts';
import { showToast } from '../ui/toast.ts';

export function renderManageRequestsView(
  container: HTMLElement, 
  navigateTo: (pageId: string, param?: string) => void
) {
  let activeTab: 'All' | 'Published' | 'Draft' | 'Closed' = 'All';
  let searchQuery = '';
  let selectedDept = 'All';

  // Synchronize with Java Servlet backend (Tomcat + MySQL)
  apiClient.ensureAuthenticated('admin')
    .then(() => store.syncRequestsFromBackend())
    .then(() => render())
    .catch(err => {
      console.warn('Could not sync requests from backend:', err);
      render();
    });

  function render() {
    const allRequests = store.getRequests();
    const submissions = store.getSubmissions();

    // Filter requests
    const filtered = allRequests.filter(req => {
      const matchesTab = activeTab === 'All' || req.status === activeTab;
      const matchesSearch = !searchQuery || 
        req.title.toLowerCase().includes(searchQuery.toLowerCase()) ||
        req.description.toLowerCase().includes(searchQuery.toLowerCase());
      const matchesDept = selectedDept === 'All' || req.department === selectedDept || req.department === 'All';
      return matchesTab && matchesSearch && matchesDept;
    });

    container.innerHTML = `
      <div class="space-y-6">
        
        <!-- Header -->
        <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-2 border-b border-slate-200">
          <div>
            <div class="text-xs font-semibold text-indigo-600 uppercase tracking-wider mb-1">Administrative Registry</div>
            <h1 class="text-2xl font-bold tracking-tight text-slate-900">Manage Information Requests</h1>
            <p class="text-xs text-slate-500 mt-1">
              Audit active workflows, review response rates, close expired requests, or modify field structures.
            </p>
          </div>
          <div>
            <button id="btn-create-new" class="px-4 py-2.5 text-xs font-semibold text-white bg-slate-900 hover:bg-slate-800 rounded-lg transition-colors cursor-pointer shadow-xs flex items-center gap-2 whitespace-nowrap">
              ${ICONS.plusCircle} New Request
            </button>
          </div>
        </div>

        <!-- Filters & Search Toolbar -->
        <div class="bg-white rounded-xl border border-slate-200/80 p-4 shadow-xs flex flex-col md:flex-row items-stretch md:items-center justify-between gap-4">
          
          <!-- Segmented Tab Controls (Interactive Filter Buttons) -->
          <div class="flex items-center gap-1 p-1 bg-slate-100 rounded-lg shrink-0">
            <button class="status-tab-btn px-3 py-1.5 text-xs font-medium rounded-md transition-colors cursor-pointer ${activeTab === 'All' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'}" data-status="All">
              All Requests (${allRequests.length})
            </button>
            <button class="status-tab-btn px-3 py-1.5 text-xs font-medium rounded-md transition-colors cursor-pointer ${activeTab === 'Published' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'}" data-status="Published">
              Published (${allRequests.filter(r => r.status === 'Published').length})
            </button>
            <button class="status-tab-btn px-3 py-1.5 text-xs font-medium rounded-md transition-colors cursor-pointer ${activeTab === 'Draft' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'}" data-status="Draft">
              Drafts (${allRequests.filter(r => r.status === 'Draft').length})
            </button>
            <button class="status-tab-btn px-3 py-1.5 text-xs font-medium rounded-md transition-colors cursor-pointer ${activeTab === 'Closed' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'}" data-status="Closed">
              Closed (${allRequests.filter(r => r.status === 'Closed').length})
            </button>
          </div>

          <!-- Search & Department Filter -->
          <div class="flex items-center gap-2.5 flex-1 max-w-lg">
            <div class="relative flex-1">
              <span class="absolute inset-y-0 left-0 flex items-center pl-3 text-slate-400">
                ${ICONS.search}
              </span>
              <input 
                type="text" 
                id="search-requests-input" 
                value="${searchQuery}" 
                placeholder="Search requests by title or keywords..."
                class="w-full pl-9 pr-3 py-1.5 text-xs bg-slate-50 border border-slate-300 rounded-lg focus:bg-white focus:outline-none focus:border-indigo-600 text-slate-900"
              />
            </div>

            <select id="filter-dept-select" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-300 rounded-lg focus:bg-white focus:outline-none focus:border-indigo-600 text-slate-700">
              <option value="All">All Depts</option>
              <option value="Computer Science & Engineering" ${selectedDept === 'Computer Science & Engineering' ? 'selected' : ''}>CSE</option>
              <option value="Information Technology" ${selectedDept === 'Information Technology' ? 'selected' : ''}>IT</option>
              <option value="Electronics & Communication" ${selectedDept === 'Electronics & Communication' ? 'selected' : ''}>ECE</option>
              <option value="Mechanical Engineering" ${selectedDept === 'Mechanical Engineering' ? 'selected' : ''}>MECH</option>
            </select>
          </div>

        </div>

        <!-- Requests Table / List Card -->
        <div class="bg-white rounded-xl border border-slate-200/80 shadow-xs overflow-hidden">
          
          <div class="overflow-x-auto">
            <table class="w-full text-left border-collapse text-xs">
              <thead>
                <tr class="bg-slate-50/80 text-slate-500 font-semibold uppercase tracking-wider border-b border-slate-200">
                  <th class="py-3.5 px-4 font-semibold">Request Title & Scope</th>
                  <th class="py-3.5 px-4 font-semibold">Target Audience</th>
                  <th class="py-3.5 px-4 font-semibold">Deadline</th>
                  <th class="py-3.5 px-4 font-semibold">Status</th>
                  <th class="py-3.5 px-4 font-semibold">Responses</th>
                  <th class="py-3.5 px-4 font-semibold text-right">Actions</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                ${filtered.length === 0 ? `
                  <tr>
                    <td colspan="6" class="py-12 text-center text-slate-400">
                      <div class="max-w-xs mx-auto">
                        <p class="text-sm font-medium text-slate-600">No matching information requests</p>
                        <p class="text-xs text-slate-400 mt-1">Try modifying your filter search or create a new request.</p>
                      </div>
                    </td>
                  </tr>
                ` : filtered.map(req => renderRequestRow(req, submissions)).join('')}
              </tbody>
            </table>
          </div>

          <!-- Table Footer -->
          <div class="px-4 py-3 bg-slate-50 border-t border-slate-200 flex items-center justify-between text-xs text-slate-500">
            <span>Showing <strong class="text-slate-800">${filtered.length}</strong> of ${allRequests.length} requests</span>
            <div class="flex items-center gap-2">
              <span class="text-slate-400">Total defined fields across requests: ${allRequests.reduce((acc, r) => acc + r.fields.length, 0)}</span>
            </div>
          </div>

        </div>

      </div>
    `;

    bindEvents();
  }

  function renderRequestRow(req: InformationRequest, submissions: any[]): string {
    const reqSubs = submissions.filter(s => s.requestId === req.id);
    const completedCount = reqSubs.filter(s => s.status === 'Completed').length;
    const totalCount = reqSubs.length;
    const percent = totalCount > 0 ? Math.round((completedCount / totalCount) * 100) : 0;

    const deadlineDate = new Date(req.deadline);
    const now = new Date();
    const isPastDeadline = deadlineDate < now;

    // Status styling
    const statusBadge = 
      req.status === 'Published' ? '<span class="inline-flex items-center px-2 py-0.5 rounded text-[11px] font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200">Published</span>' :
      req.status === 'Draft' ? '<span class="inline-flex items-center px-2 py-0.5 rounded text-[11px] font-semibold bg-slate-100 text-slate-700 border border-slate-200">Draft</span>' :
      '<span class="inline-flex items-center px-2 py-0.5 rounded text-[11px] font-semibold bg-rose-50 text-rose-700 border border-rose-200">Closed</span>';

    return `
      <tr class="hover:bg-slate-50/70 transition-colors">
        
        <!-- Title & Metadata -->
        <td class="py-3.5 px-4 max-w-xs">
          <div class="font-bold text-slate-900 leading-snug">${escapeHtml(req.title)}</div>
          <div class="text-[11px] text-slate-500 line-clamp-1 mt-0.5">${escapeHtml(req.description)}</div>
          <div class="text-[11px] text-slate-400 mt-1 flex items-center gap-2">
            <span>${req.fields.length} Dynamic Fields</span>
            <span>·</span>
            <span>Created ${new Date(req.createdAt).toLocaleDateString()}</span>
          </div>
        </td>

        <!-- Target Audience -->
        <td class="py-3.5 px-4 whitespace-nowrap text-slate-700">
          <div class="font-medium">${req.department === 'All' ? 'All Departments' : req.department}</div>
          <div class="text-[11px] text-slate-500 mt-0.5">${req.academicYear} · ${req.targetGroup}</div>
        </td>

        <!-- Deadline -->
        <td class="py-3.5 px-4 whitespace-nowrap">
          <div class="font-mono text-slate-900">${deadlineDate.toLocaleDateString([], { month: 'short', day: 'numeric', year: 'numeric' })}</div>
          <div class="text-[11px] font-mono ${isPastDeadline ? 'text-rose-600 font-semibold' : 'text-slate-400'}">
            ${isPastDeadline ? 'Past Deadline' : deadlineDate.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
          </div>
        </td>

        <!-- Status -->
        <td class="py-3.5 px-4 whitespace-nowrap">
          ${statusBadge}
        </td>

        <!-- Progress -->
        <td class="py-3.5 px-4 whitespace-nowrap min-w-[130px]">
          <div class="flex items-center justify-between text-[11px] mb-1 font-mono">
            <span class="font-medium text-slate-700">${completedCount} / ${totalCount}</span>
            <span class="text-slate-400">${percent}%</span>
          </div>
          <div class="w-24 bg-slate-100 rounded-full h-1.5 overflow-hidden">
            <div class="bg-indigo-600 h-1.5 rounded-full" style="width: ${percent}%"></div>
          </div>
        </td>

        <!-- Actions -->
        <td class="py-3.5 px-4 text-right whitespace-nowrap">
          <div class="inline-flex items-center gap-1">
            <button 
              class="action-track-btn p-1.5 text-slate-600 hover:text-indigo-600 hover:bg-indigo-50 rounded-md transition-colors cursor-pointer"
              data-id="${req.id}"
              title="View Submissions"
            >
              ${ICONS.eye}
            </button>

            <button 
              class="action-edit-btn p-1.5 text-slate-600 hover:text-indigo-600 hover:bg-indigo-50 rounded-md transition-colors cursor-pointer"
              data-id="${req.id}"
              title="Edit Form"
            >
              ${ICONS.edit}
            </button>

            ${req.status === 'Published' ? `
              <button 
                class="action-close-btn p-1.5 text-slate-600 hover:text-amber-600 hover:bg-amber-50 rounded-md transition-colors cursor-pointer"
                data-id="${req.id}"
                title="Close Request"
              >
                ${ICONS.clock}
              </button>
            ` : req.status === 'Closed' ? `
              <button 
                class="action-reopen-btn p-1.5 text-slate-600 hover:text-emerald-600 hover:bg-emerald-50 rounded-md transition-colors cursor-pointer"
                data-id="${req.id}"
                title="Reopen Request"
              >
                ${ICONS.checkCircle}
              </button>
            ` : `
              <button 
                class="action-publish-draft-btn p-1.5 text-slate-600 hover:text-emerald-600 hover:bg-emerald-50 rounded-md transition-colors cursor-pointer"
                data-id="${req.id}"
                title="Publish Draft"
              >
                ${ICONS.check}
              </button>
            `}

            <button 
              class="action-delete-btn p-1.5 text-slate-400 hover:text-rose-600 hover:bg-rose-50 rounded-md transition-colors cursor-pointer"
              data-id="${req.id}"
              title="Delete Request"
            >
              ${ICONS.trash}
            </button>
          </div>
        </td>

      </tr>
    `;
  }

  function bindEvents() {
    // New request button
    container.querySelector('#btn-create-new')?.addEventListener('click', () => {
      navigateTo('create-request');
    });

    // Status filter tabs
    container.querySelectorAll('.status-tab-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        activeTab = (btn as HTMLElement).dataset.status as any;
        render();
      });
    });

    // Search input
    const searchInput = container.querySelector('#search-requests-input') as HTMLInputElement;
    searchInput?.addEventListener('input', () => {
      searchQuery = searchInput.value;
      render();
    });

    // Department select
    const deptSelect = container.querySelector('#filter-dept-select') as HTMLSelectElement;
    deptSelect?.addEventListener('change', () => {
      selectedDept = deptSelect.value;
      render();
    });

    // Track button
    container.querySelectorAll('.action-track-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        const id = (btn as HTMLElement).dataset.id;
        navigateTo('submission-tracking', id);
      });
    });

    // Edit button
    container.querySelectorAll('.action-edit-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        const id = (btn as HTMLElement).dataset.id;
        navigateTo('create-request', id);
      });
    });

    // Close button
    container.querySelectorAll('.action-close-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        const id = (btn as HTMLElement).dataset.id;
        if (id) {
          showConfirmDialog({
            title: 'Close Information Request?',
            message: 'Students will no longer be able to submit responses once closed.',
            confirmText: 'Close Request',
            onConfirm: async () => {
              try {
                await apiClient.ensureAuthenticated('admin');
                const numericId = parseInt(id, 10);
                if (!isNaN(numericId)) {
                  await apiClient.closeRequest(numericId);
                }
                store.updateRequestStatus(id, 'Closed');
                await store.syncRequestsFromBackend();
                showToast('Request closed successfully', 'info');
                render();
              } catch (err: any) {
                console.error('Failed to close request on backend:', err);
                showToast(`Failed to close request: ${err.message || err}`, 'error');
              }
            }
          });
        }
      });
    });

    // Reopen button
    container.querySelectorAll('.action-reopen-btn').forEach(btn => {
      btn.addEventListener('click', async () => {
        const id = (btn as HTMLElement).dataset.id;
        if (id) {
          try {
            await apiClient.ensureAuthenticated('admin');
            const numericId = parseInt(id, 10);
            if (!isNaN(numericId)) {
              await apiClient.publishRequest(numericId);
            }
            store.updateRequestStatus(id, 'Published');
            await store.syncRequestsFromBackend();
            showToast('Request reopened for student submissions', 'success');
            render();
          } catch (err: any) {
            console.error('Failed to reopen request on backend:', err);
            showToast(`Failed to reopen request: ${err.message || err}`, 'error');
          }
        }
      });
    });

    // Publish draft button
    container.querySelectorAll('.action-publish-draft-btn').forEach(btn => {
      btn.addEventListener('click', async () => {
        const id = (btn as HTMLElement).dataset.id;
        if (id) {
          try {
            await apiClient.ensureAuthenticated('admin');
            const numericId = parseInt(id, 10);
            if (!isNaN(numericId)) {
              await apiClient.publishRequest(numericId);
            }
            store.updateRequestStatus(id, 'Published');
            await store.syncRequestsFromBackend();
            showToast('Draft published! Assigned to matching students.', 'success');
            render();
          } catch (err: any) {
            console.error('Failed to publish draft on backend:', err);
            showToast(`Failed to publish draft: ${err.message || err}`, 'error');
          }
        }
      });
    });

    // Delete button
    container.querySelectorAll('.action-delete-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        const id = (btn as HTMLElement).dataset.id;
        if (id) {
          showConfirmDialog({
            title: 'Delete Information Request?',
            message: 'This will permanently remove this request and all associated student submission records.',
            confirmText: 'Delete Permanently',
            isDanger: true,
            onConfirm: async () => {
              try {
                await apiClient.ensureAuthenticated('admin');
                const numericId = parseInt(id, 10);
                if (!isNaN(numericId)) {
                  await apiClient.deleteRequest(numericId);
                }
                store.deleteRequest(id);
                await store.syncRequestsFromBackend();
                showToast('Request deleted', 'info');
                render();
              } catch (err: any) {
                console.error('Failed to delete request on backend:', err);
                showToast(`Failed to delete request: ${err.message || err}`, 'error');
              }
            }
          });
        }
      });
    });
  }

  function escapeHtml(str: string): string {
    return (str || '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#039;');
  }

  render();
}
