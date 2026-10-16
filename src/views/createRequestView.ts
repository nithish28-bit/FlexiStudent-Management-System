// Page 3: Create Dynamic Information Request (Form Builder with Real-time Live Preview)
import { store } from '../data/store.ts';
import { apiClient } from '../data/apiClient.ts';
import { FormField, InformationRequest } from '../types/index.ts';
import { ICONS } from '../ui/icons.ts';
import { showToast } from '../ui/toast.ts';

export function renderCreateRequestView(
  container: HTMLElement, 
  navigateTo: (pageId: string, param?: string) => void,
  editRequestId?: string
) {
  // If editing existing, load it; otherwise initialize template
  const existingReq = editRequestId ? store.getRequestById(editRequestId) : undefined;

  let currentTitle = existingReq ? existingReq.title : '';
  let currentDesc = existingReq ? existingReq.description : '';
  let currentDept = existingReq ? existingReq.department : 'Computer Science & Engineering';
  let currentYear = existingReq ? existingReq.academicYear : '3rd Year';
  let currentGroup = existingReq ? existingReq.targetGroup : 'All Eligible';
  let currentCategory = existingReq ? existingReq.category : 'Academic';
  
  // Default deadline 10 days ahead
  const defaultDeadline = new Date(Date.now() + 10 * 24 * 60 * 60 * 1000).toISOString().slice(0, 16);
  let currentDeadline = existingReq ? existingReq.deadline : defaultDeadline;

  // Initial fields
  let fields: FormField[] = existingReq ? JSON.parse(JSON.stringify(existingReq.fields)) : [
    {
      id: 'fld-' + Date.now() + '-1',
      name: 'full_name',
      label: 'Full Name as per College Records',
      type: 'text',
      placeholder: 'e.g. Aarav Sharma',
      required: true,
      helpText: 'Ensure matching spelling with ID card'
    },
    {
      id: 'fld-' + Date.now() + '-2',
      name: 'technical_domain',
      label: 'Preferred Specialization Area',
      type: 'select',
      placeholder: 'Choose specialization',
      required: true,
      options: ['Web Application Development', 'Machine Learning & AI', 'Cloud & DevOps Engineering', 'Cybersecurity']
    }
  ];

  function render() {
    container.innerHTML = `
      <div class="space-y-6">
        
        <!-- Header -->
        <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pb-2 border-b border-slate-200">
          <div>
            <div class="text-xs font-semibold text-indigo-600 uppercase tracking-wider mb-1">Dynamic Form Generator</div>
            <h1 class="text-2xl font-bold tracking-tight text-slate-900">
              ${existingReq ? 'Edit Information Request' : 'Create Dynamic Information Request'}
            </h1>
            <p class="text-xs text-slate-500 mt-1">
              Configure student metadata parameters, add custom typed fields, and preview live before publishing.
            </p>
          </div>
          <div class="flex items-center gap-2">
            <button id="view-jsp-snippet-btn" class="px-3 py-2 text-xs font-semibold text-slate-700 bg-white border border-slate-300 hover:bg-slate-50 rounded-lg transition-colors cursor-pointer flex items-center gap-1.5 shadow-xs">
              ${ICONS.code} View JSP Taglib Snippet
            </button>
            <button id="btn-save-draft" class="px-3.5 py-2 text-xs font-semibold text-slate-700 bg-white border border-slate-300 hover:bg-slate-50 rounded-lg transition-colors cursor-pointer shadow-xs">
              Save as Draft
            </button>
            <button id="btn-publish-req" class="px-4 py-2 text-xs font-semibold text-white bg-slate-900 hover:bg-slate-800 rounded-lg transition-colors cursor-pointer shadow-xs flex items-center gap-1.5">
              ${ICONS.check} Publish Request
            </button>
          </div>
        </div>

        <!-- 2-Column Split Layout: Form Builder vs Live Dynamic Preview -->
        <div class="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          
          <!-- LEFT 7 COLS: FORM BUILDER CONFIGURATION -->
          <div class="lg:col-span-7 space-y-6">
            
            <!-- Section 1: Request Metadata -->
            <div class="bg-white rounded-xl border border-slate-200/80 p-5 shadow-xs space-y-4">
              <h3 class="text-xs font-bold text-slate-900 uppercase tracking-wider flex items-center gap-2">
                <span class="w-2 h-2 rounded-full bg-indigo-600"></span> 1. Request Information & Target Group
              </h3>

              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Request Title <span class="text-rose-500">*</span></label>
                <input 
                  type="text" 
                  id="req-title-input" 
                  value="${escapeHtml(currentTitle)}"
                  placeholder="e.g. Final Year Placement Preference & Resume Verification 2026"
                  class="w-full px-3 py-2 text-sm bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-600 focus:ring-1 focus:ring-indigo-600 text-slate-900"
                />
              </div>

              <div>
                <label class="block text-xs font-medium text-slate-700 mb-1">Description / Instructions for Students</label>
                <textarea 
                  id="req-desc-input" 
                  rows="2"
                  placeholder="Describe why this information is required, guidelines for links, or faculty contact details..."
                  class="w-full px-3 py-2 text-sm bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-600 focus:ring-1 focus:ring-indigo-600 text-slate-900"
                >${escapeHtml(currentDesc)}</textarea>
              </div>

              <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label class="block text-xs font-medium text-slate-700 mb-1">Target Department</label>
                  <select id="req-dept-select" class="w-full px-3 py-2 text-xs bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-600 text-slate-900">
                    <option value="All" ${currentDept === 'All' ? 'selected' : ''}>All Departments</option>
                    <option value="Computer Science & Engineering" ${currentDept === 'Computer Science & Engineering' ? 'selected' : ''}>Computer Science & Engineering</option>
                    <option value="Information Technology" ${currentDept === 'Information Technology' ? 'selected' : ''}>Information Technology</option>
                    <option value="Electronics & Communication" ${currentDept === 'Electronics & Communication' ? 'selected' : ''}>Electronics & Communication</option>
                    <option value="Mechanical Engineering" ${currentDept === 'Mechanical Engineering' ? 'selected' : ''}>Mechanical Engineering</option>
                  </select>
                </div>

                <div>
                  <label class="block text-xs font-medium text-slate-700 mb-1">Academic Year</label>
                  <select id="req-year-select" class="w-full px-3 py-2 text-xs bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-600 text-slate-900">
                    <option value="All" ${currentYear === 'All' ? 'selected' : ''}>All Years</option>
                    <option value="1st Year" ${currentYear === '1st Year' ? 'selected' : ''}>1st Year (B.Tech)</option>
                    <option value="2nd Year" ${currentYear === '2nd Year' ? 'selected' : ''}>2nd Year (B.Tech)</option>
                    <option value="3rd Year" ${currentYear === '3rd Year' ? 'selected' : ''}>3rd Year (B.Tech)</option>
                    <option value="4th Year" ${currentYear === '4th Year' ? 'selected' : ''}>4th Year (B.Tech)</option>
                  </select>
                </div>

                <div>
                  <label class="block text-xs font-medium text-slate-700 mb-1">Student Group Filter</label>
                  <select id="req-group-select" class="w-full px-3 py-2 text-xs bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-600 text-slate-900">
                    <option value="All Eligible" ${currentGroup === 'All Eligible' ? 'selected' : ''}>All Eligible Students</option>
                    <option value="Placement Eligible" ${currentGroup === 'Placement Eligible' ? 'selected' : ''}>Placement Eligible Only</option>
                    <option value="Hostelers" ${currentGroup === 'Hostelers' ? 'selected' : ''}>Hostel Residents</option>
                    <option value="Day Scholars" ${currentGroup === 'Day Scholars' ? 'selected' : ''}>Day Scholars</option>
                  </select>
                </div>

                <div>
                  <label class="block text-xs font-medium text-slate-700 mb-1">Submission Deadline <span class="text-rose-500">*</span></label>
                  <input 
                    type="datetime-local" 
                    id="req-deadline-input" 
                    value="${currentDeadline}"
                    class="w-full px-3 py-2 text-xs bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-600 text-slate-900 font-mono"
                  />
                </div>
              </div>
            </div>

            <!-- Section 2: Dynamic Fields Builder -->
            <div class="bg-white rounded-xl border border-slate-200/80 p-5 shadow-xs space-y-4">
              <div class="flex items-center justify-between">
                <div>
                  <h3 class="text-xs font-bold text-slate-900 uppercase tracking-wider flex items-center gap-2">
                    <span class="w-2 h-2 rounded-full bg-indigo-600"></span> 2. Form Field Definitions (${fields.length})
                  </h3>
                  <p class="text-[11px] text-slate-500 mt-0.5">Define typed inputs and dropdown options for student entry</p>
                </div>
                <button id="add-field-btn" class="px-3 py-1.5 text-xs font-semibold text-indigo-700 bg-indigo-50 hover:bg-indigo-100 rounded-lg transition-colors cursor-pointer flex items-center gap-1">
                  ${ICONS.plusCircle} Add Field
                </button>
              </div>

              <!-- List of field items -->
              <div id="fields-container" class="space-y-3.5">
                ${fields.map((field, idx) => renderFieldBuilderCard(field, idx, fields.length)).join('')}
              </div>

              ${fields.length === 0 ? `
                <div class="text-center py-8 border-2 border-dashed border-slate-200 rounded-lg">
                  <p class="text-xs text-slate-500">No fields added yet. Click "+ Add Field" above to begin constructing your form.</p>
                </div>
              ` : ''}
            </div>

          </div>

          <!-- RIGHT 5 COLS: REAL-TIME LIVE DYNAMIC PREVIEW -->
          <div class="lg:col-span-5 sticky top-6">
            <div class="bg-white rounded-xl border border-slate-200/80 p-5 shadow-xs">
              
              <div class="flex items-center justify-between pb-3 mb-4 border-b border-slate-100">
                <div class="flex items-center gap-2">
                  <span class="text-xs font-bold text-slate-900 uppercase tracking-wider flex items-center gap-1.5">
                    ${ICONS.eye} Live Student View Preview
                  </span>
                </div>
                <span class="text-[11px] font-mono text-indigo-600 bg-indigo-50 px-2 py-0.5 rounded font-medium">Interactive Demo</span>
              </div>

              <!-- Live Form Simulator Container -->
              <div class="bg-slate-50/70 rounded-xl p-4 sm:p-5 border border-slate-200 space-y-4">
                
                <div class="border-b border-slate-200/80 pb-3">
                  <div class="text-[11px] font-bold text-indigo-600 uppercase tracking-wider">College Information Request</div>
                  <h3 id="preview-title" class="text-base font-bold text-slate-900 mt-0.5 leading-snug">
                    ${escapeHtml(currentTitle) || 'Untitled Information Request'}
                  </h3>
                  <p id="preview-desc" class="text-xs text-slate-600 mt-1 leading-relaxed">
                    ${escapeHtml(currentDesc) || 'No description provided yet.'}
                  </p>
                  <div class="mt-2 flex items-center gap-2 text-[11px] text-slate-500 font-mono">
                    <span>Deadline:</span>
                    <span id="preview-deadline" class="font-semibold text-slate-700">
                      ${currentDeadline ? new Date(currentDeadline).toLocaleString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' }) : 'No deadline'}
                    </span>
                  </div>
                </div>

                <!-- Generated Interactive Fields -->
                <div id="preview-form-fields" class="space-y-3.5">
                  ${fields.map(field => renderInteractivePreviewField(field)).join('')}
                </div>

                <div class="pt-3 border-t border-slate-200 flex items-center justify-between">
                  <span class="text-[11px] text-slate-400 italic">Preview Mode · Disabled submit</span>
                  <button type="button" disabled class="px-4 py-2 text-xs font-semibold text-white bg-slate-400 rounded-lg cursor-not-allowed">
                    Submit Response
                  </button>
                </div>

              </div>

              <!-- JSP Form Mapping Helper Note -->
              <div class="mt-4 p-3 bg-indigo-50/50 rounded-lg border border-indigo-100 text-[11px] text-slate-600 space-y-1">
                <div class="font-bold text-indigo-900 flex items-center gap-1">
                  ${ICONS.code} Java Servlet Compatibility
                </div>
                <p>
                  Each dynamic field binds to a standardized HTML parameter name (e.g. <code class="font-mono text-indigo-700 bg-white px-1 py-0.5 rounded border border-indigo-100">${fields[0]?.name || 'field_name'}</code>) readable in Java via <code class="font-mono text-indigo-700">request.getParameter()</code>.
                </p>
              </div>

            </div>
          </div>

        </div>

      </div>
    `;

    bindEvents();
  }

  function renderFieldBuilderCard(field: FormField, index: number, total: number): string {
    return `
      <div class="field-card p-4 rounded-xl border border-slate-200 bg-slate-50/50 space-y-3" data-id="${field.id}">
        
        <div class="flex items-center justify-between gap-2">
          <div class="flex items-center gap-2">
            <span class="w-6 h-6 rounded-md bg-white border border-slate-200 text-slate-600 flex items-center justify-center font-mono font-bold text-xs">
              ${index + 1}
            </span>
            <span class="text-xs font-bold text-slate-800">${escapeHtml(field.label) || 'Untitled Field'}</span>
          </div>

          <div class="flex items-center gap-1">
            <button 
              type="button" 
              class="move-up-btn p-1 text-slate-400 hover:text-slate-700 disabled:opacity-30 cursor-pointer" 
              ${index === 0 ? 'disabled' : ''}
              data-idx="${index}"
              title="Move Up"
            >
              ▲
            </button>
            <button 
              type="button" 
              class="move-down-btn p-1 text-slate-400 hover:text-slate-700 disabled:opacity-30 cursor-pointer" 
              ${index === total - 1 ? 'disabled' : ''}
              data-idx="${index}"
              title="Move Down"
            >
              ▼
            </button>
            <button 
              type="button" 
              class="delete-field-btn p-1 text-rose-500 hover:text-rose-700 cursor-pointer ml-1" 
              data-id="${field.id}"
              title="Remove Field"
            >
              ${ICONS.trash}
            </button>
          </div>
        </div>

        <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div>
            <label class="block text-[11px] font-medium text-slate-600 mb-1">Field Label <span class="text-rose-500">*</span></label>
            <input 
              type="text" 
              class="field-label-input w-full px-2.5 py-1.5 text-xs bg-white border border-slate-300 rounded-md focus:outline-none focus:border-indigo-600 text-slate-900"
              data-id="${field.id}"
              value="${escapeHtml(field.label)}"
              placeholder="e.g. Current Cumulative CGPA"
            />
          </div>

          <div>
            <label class="block text-[11px] font-medium text-slate-600 mb-1">Field Input Type</label>
            <select 
              class="field-type-select w-full px-2.5 py-1.5 text-xs bg-white border border-slate-300 rounded-md focus:outline-none focus:border-indigo-600 text-slate-900"
              data-id="${field.id}"
            >
              <option value="text" ${field.type === 'text' ? 'selected' : ''}>Short Text</option>
              <option value="textarea" ${field.type === 'textarea' ? 'selected' : ''}>Long Text (Textarea)</option>
              <option value="number" ${field.type === 'number' ? 'selected' : ''}>Number</option>
              <option value="email" ${field.type === 'email' ? 'selected' : ''}>Email Address</option>
              <option value="date" ${field.type === 'date' ? 'selected' : ''}>Date Picker</option>
              <option value="url" ${field.type === 'url' ? 'selected' : ''}>Website / Drive URL</option>
              <option value="select" ${field.type === 'select' ? 'selected' : ''}>Dropdown Select</option>
            </select>
          </div>

          <div>
            <label class="block text-[11px] font-medium text-slate-600 mb-1">Placeholder Prompt</label>
            <input 
              type="text" 
              class="field-placeholder-input w-full px-2.5 py-1.5 text-xs bg-white border border-slate-300 rounded-md focus:outline-none focus:border-indigo-600 text-slate-900"
              data-id="${field.id}"
              value="${escapeHtml(field.placeholder)}"
              placeholder="e.g. Scale of 10.0"
            />
          </div>

          <div class="flex items-center gap-4 pt-4 sm:pt-5">
            <label class="flex items-center gap-2 cursor-pointer text-xs text-slate-700">
              <input 
                type="checkbox" 
                class="field-required-chk w-4 h-4 rounded text-indigo-600 focus:ring-indigo-500 cursor-pointer"
                data-id="${field.id}"
                ${field.required ? 'checked' : ''}
              />
              <span class="font-medium">Required Field</span>
            </label>
          </div>
        </div>

        <!-- If Dropdown Select, render options builder -->
        ${field.type === 'select' ? `
          <div class="mt-2 pt-2 border-t border-slate-200">
            <label class="block text-[11px] font-medium text-slate-600 mb-1">
              Dropdown Options (comma-separated or one per line)
            </label>
            <input 
              type="text" 
              class="field-options-input w-full px-2.5 py-1.5 text-xs bg-white border border-slate-300 rounded-md focus:outline-none focus:border-indigo-600 text-slate-900 font-mono"
              data-id="${field.id}"
              value="${escapeHtml((field.options || []).join(', '))}"
              placeholder="Option 1, Option 2, Option 3"
            />
            <p class="text-[10px] text-slate-400 mt-1">Separate distinct menu choices with commas.</p>
          </div>
        ` : ''}

      </div>
    `;
  }

  function renderInteractivePreviewField(field: FormField): string {
    const reqMark = field.required ? '<span class="text-rose-500">*</span>' : '<span class="text-[10px] text-slate-400 font-normal">(Optional)</span>';

    switch (field.type) {
      case 'textarea':
        return `
          <div>
            <label class="block text-xs font-semibold text-slate-800 mb-1">${escapeHtml(field.label)} ${reqMark}</label>
            <textarea 
              rows="2" 
              placeholder="${escapeHtml(field.placeholder)}"
              class="w-full px-3 py-2 text-xs bg-white border border-slate-300 rounded-lg text-slate-900 focus:outline-none focus:border-indigo-600"
            ></textarea>
            ${field.helpText ? `<p class="text-[10px] text-slate-400 mt-0.5">${escapeHtml(field.helpText)}</p>` : ''}
          </div>
        `;

      case 'select':
        return `
          <div>
            <label class="block text-xs font-semibold text-slate-800 mb-1">${escapeHtml(field.label)} ${reqMark}</label>
            <select class="w-full px-3 py-2 text-xs bg-white border border-slate-300 rounded-lg text-slate-900 focus:outline-none focus:border-indigo-600">
              <option value="">${escapeHtml(field.placeholder) || 'Select an option'}</option>
              ${(field.options || []).map(opt => `<option value="${escapeHtml(opt)}">${escapeHtml(opt)}</option>`).join('')}
            </select>
          </div>
        `;

      default:
        return `
          <div>
            <label class="block text-xs font-semibold text-slate-800 mb-1">${escapeHtml(field.label)} ${reqMark}</label>
            <input 
              type="${field.type}" 
              placeholder="${escapeHtml(field.placeholder)}"
              class="w-full px-3 py-2 text-xs bg-white border border-slate-300 rounded-lg text-slate-900 focus:outline-none focus:border-indigo-600"
            />
            ${field.helpText ? `<p class="text-[10px] text-slate-400 mt-0.5">${escapeHtml(field.helpText)}</p>` : ''}
          </div>
        `;
    }
  }

  function bindEvents() {
    // Title input live update
    const titleInput = container.querySelector('#req-title-input') as HTMLInputElement;
    titleInput?.addEventListener('input', () => {
      currentTitle = titleInput.value;
      const previewTitle = container.querySelector('#preview-title');
      if (previewTitle) previewTitle.textContent = currentTitle || 'Untitled Information Request';
    });

    // Description input live update
    const descInput = container.querySelector('#req-desc-input') as HTMLTextAreaElement;
    descInput?.addEventListener('input', () => {
      currentDesc = descInput.value;
      const previewDesc = container.querySelector('#preview-desc');
      if (previewDesc) previewDesc.textContent = currentDesc || 'No description provided yet.';
    });

    // Department & Year select
    const deptSelect = container.querySelector('#req-dept-select') as HTMLSelectElement;
    deptSelect?.addEventListener('change', () => { currentDept = deptSelect.value; });

    const yearSelect = container.querySelector('#req-year-select') as HTMLSelectElement;
    yearSelect?.addEventListener('change', () => { currentYear = yearSelect.value; });

    const groupSelect = container.querySelector('#req-group-select') as HTMLSelectElement;
    groupSelect?.addEventListener('change', () => { currentGroup = groupSelect.value; });

    // Deadline input live update
    const deadlineInput = container.querySelector('#req-deadline-input') as HTMLInputElement;
    deadlineInput?.addEventListener('input', () => {
      currentDeadline = deadlineInput.value;
      const previewDeadline = container.querySelector('#preview-deadline');
      if (previewDeadline) {
        previewDeadline.textContent = currentDeadline 
          ? new Date(currentDeadline).toLocaleString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })
          : 'No deadline';
      }
    });

    // Add field button
    container.querySelector('#add-field-btn')?.addEventListener('click', () => {
      const newField: FormField = {
        id: 'fld-' + Date.now(),
        name: 'field_' + Math.floor(100 + Math.random() * 900),
        label: 'New Question / Field',
        type: 'text',
        placeholder: 'Enter response...',
        required: true
      };
      fields.push(newField);
      render();
    });

    // Field card listeners
    container.querySelectorAll('.field-label-input').forEach(input => {
      input.addEventListener('input', (e) => {
        const id = (e.target as HTMLElement).dataset.id;
        const targetField = fields.find(f => f.id === id);
        if (targetField) {
          targetField.label = (e.target as HTMLInputElement).value;
          // Sync parameter name
          targetField.name = targetField.label.toLowerCase().replace(/[^a-z0-9_]/g, '_').substring(0, 30) || 'field';
          updatePreviewFields();
        }
      });
    });

    container.querySelectorAll('.field-type-select').forEach(select => {
      select.addEventListener('change', (e) => {
        const id = (e.target as HTMLElement).dataset.id;
        const targetField = fields.find(f => f.id === id);
        if (targetField) {
          targetField.type = (e.target as HTMLSelectElement).value as any;
          if (targetField.type === 'select' && (!targetField.options || targetField.options.length === 0)) {
            targetField.options = ['Option 1', 'Option 2', 'Option 3'];
          }
          render();
        }
      });
    });

    container.querySelectorAll('.field-placeholder-input').forEach(input => {
      input.addEventListener('input', (e) => {
        const id = (e.target as HTMLElement).dataset.id;
        const targetField = fields.find(f => f.id === id);
        if (targetField) {
          targetField.placeholder = (e.target as HTMLInputElement).value;
          updatePreviewFields();
        }
      });
    });

    container.querySelectorAll('.field-required-chk').forEach(chk => {
      chk.addEventListener('change', (e) => {
        const id = (e.target as HTMLElement).dataset.id;
        const targetField = fields.find(f => f.id === id);
        if (targetField) {
          targetField.required = (e.target as HTMLInputElement).checked;
          updatePreviewFields();
        }
      });
    });

    container.querySelectorAll('.field-options-input').forEach(input => {
      input.addEventListener('input', (e) => {
        const id = (e.target as HTMLElement).dataset.id;
        const targetField = fields.find(f => f.id === id);
        if (targetField) {
          const val = (e.target as HTMLInputElement).value;
          targetField.options = val.split(',').map(s => s.trim()).filter(Boolean);
          updatePreviewFields();
        }
      });
    });

    // Delete field
    container.querySelectorAll('.delete-field-btn').forEach(btn => {
      btn.addEventListener('click', (e) => {
        const id = (e.currentTarget as HTMLElement).dataset.id;
        fields = fields.filter(f => f.id !== id);
        render();
      });
    });

    // Move Up / Down
    container.querySelectorAll('.move-up-btn').forEach(btn => {
      btn.addEventListener('click', (e) => {
        const idx = parseInt((e.currentTarget as HTMLElement).dataset.idx || '0', 10);
        if (idx > 0) {
          const temp = fields[idx];
          fields[idx] = fields[idx - 1];
          fields[idx - 1] = temp;
          render();
        }
      });
    });

    container.querySelectorAll('.move-down-btn').forEach(btn => {
      btn.addEventListener('click', (e) => {
        const idx = parseInt((e.currentTarget as HTMLElement).dataset.idx || '0', 10);
        if (idx < fields.length - 1) {
          const temp = fields[idx];
          fields[idx] = fields[idx + 1];
          fields[idx + 1] = temp;
          render();
        }
      });
    });

    // Save as draft
    container.querySelector('#btn-save-draft')?.addEventListener('click', () => {
      saveRequestWithStatus('Draft');
    });

    // Publish
    container.querySelector('#btn-publish-req')?.addEventListener('click', () => {
      saveRequestWithStatus('Published');
    });

    // View JSP Snippet
    container.querySelector('#view-jsp-snippet-btn')?.addEventListener('click', () => {
      import('./javaArchitectureView.ts').then(m => m.showJavaArchitectureModal());
    });
  }

  function updatePreviewFields() {
    const previewContainer = container.querySelector('#preview-form-fields');
    if (previewContainer) {
      previewContainer.innerHTML = fields.map(field => renderInteractivePreviewField(field)).join('');
    }
  }

  async function saveRequestWithStatus(status: 'Draft' | 'Published') {
    if (!currentTitle.trim()) {
      showToast('Please enter a request title', 'error');
      const input = container.querySelector('#req-title-input') as HTMLInputElement;
      input?.focus();
      return;
    }

    if (!currentDeadline) {
      showToast('Please set a submission deadline', 'error');
      return;
    }

    if (fields.length === 0) {
      showToast('Please add at least one form field', 'error');
      return;
    }

    // Validate that field labels are populated
    for (const f of fields) {
      if (!f.label.trim()) {
        showToast('All fields must have a valid label', 'error');
        return;
      }
    }

    // Prepare backend-compatible payload
    const backendFields = fields.map((f, idx) => ({
      fieldName: f.name || f.label.toLowerCase().replace(/[^a-z0-9_]/g, '_'),
      fieldLabel: f.label.trim(),
      fieldType: f.type.toUpperCase(),
      placeholder: f.placeholder || '',
      required: Boolean(f.required),
      optionsJson: f.options && f.options.length > 0 ? JSON.stringify(f.options) : null,
      helpText: f.helpText || '',
      displayOrder: idx + 1
    }));

    const requestPayload = {
      title: currentTitle.trim(),
      description: currentDesc.trim(),
      department: currentDept,
      academicYear: currentYear,
      targetGroup: currentGroup,
      category: currentCategory,
      deadline: currentDeadline.includes('T') ? currentDeadline : currentDeadline.replace(' ', 'T'),
      status: status,
      fields: backendFields
    };

    showToast('Submitting request to MySQL database...', 'info');

    try {
      // 1. Ensure authenticated session on Java backend
      await apiClient.ensureAuthenticated('admin');

      // 2. Persist to MySQL via Tomcat Servlet
      const createdRes = await apiClient.createRequest(requestPayload);
      const created = (createdRes && createdRes.data) ? createdRes.data : createdRes;
      const createdId = String(created.requestId || created.id || '');

      // 3. If published status requested and not already published by servlet, transition to published state
      const createdStatus = (created.status || '').toUpperCase();
      if (status === 'Published' && createdId && createdStatus !== 'PUBLISHED') {
        await apiClient.publishRequest(createdId);
      }

      // 4. Synchronize all live requests from backend to store
      await store.syncRequestsFromBackend();

      showToast(
        status === 'Published'
          ? 'Information request published to MySQL! Assigned to eligible students.'
          : 'Information request saved to MySQL as draft.',
        'success'
      );
      navigateTo('manage-requests');
    } catch (err: any) {
      console.error('[FlexiStudent] Backend persistence error:', err);
      // Fulfill requirement 6: ensure API failures are displayed clearly
      showToast('Database Error: ' + (err.message || 'Failed to save request to MySQL database'), 'error');
    }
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
