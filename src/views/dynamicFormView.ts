// Page 7: Complete Dynamic Form (Student Submission Workflow with Dynamic Field Rendering)
import { store } from '../data/store.ts';
import { apiClient } from '../data/apiClient.ts';
import { FormField, InformationRequest } from '../types/index.ts';
import { ICONS } from '../ui/icons.ts';
import { showConfirmDialog, showSubmissionSuccessReceiptModal } from '../ui/modal.ts';
import { showToast } from '../ui/toast.ts';

export function renderDynamicFormView(
  container: HTMLElement, 
  navigateTo: (pageId: string, param?: string) => void,
  requestId?: string
) {
  const session = store.getSession();
  const student = store.getStudentById(session.studentId || '') || store.getStudents()[0];
  
  const requests = store.getRequests();
  const currentRequest: InformationRequest | undefined = 
    (requestId ? store.getRequestById(requestId) : undefined) || requests.find(r => r.status === 'Published');

  if (!currentRequest) {
    container.innerHTML = `
      <div class="bg-white rounded-xl border border-slate-200 p-8 text-center max-w-lg mx-auto">
        <p class="text-sm font-semibold text-slate-800">No active request selected</p>
        <button id="back-to-stud-dash" class="mt-4 px-4 py-2 text-xs font-semibold text-white bg-slate-900 rounded-lg cursor-pointer">
          Back to Dashboard
        </button>
      </div>
    `;
    container.querySelector('#back-to-stud-dash')?.addEventListener('click', () => navigateTo('student-dashboard'));
    return;
  }

  // Check if student already submitted or has a draft
  const existingSubmission = store.getSubmission(currentRequest.id, student.id);
  const isAlreadySubmitted = existingSubmission && existingSubmission.status === 'Completed';
  const savedAnswers = existingSubmission?.answers || {};

  const deadlineDate = new Date(currentRequest.deadline);
  const isPastDeadline = deadlineDate < new Date();
  const isRequestClosed = currentRequest.status === 'Closed';
  const isFormLocked = Boolean(isAlreadySubmitted || isPastDeadline || isRequestClosed);

  container.innerHTML = `
    <div class="max-w-3xl mx-auto space-y-6">
      
      <!-- Back Navigation Bar -->
      <div class="flex items-center justify-between">
        <button id="back-nav-btn" class="text-xs font-semibold text-slate-600 hover:text-slate-900 flex items-center gap-1.5 cursor-pointer">
          ← Back to Student Dashboard
        </button>
        <button id="view-form-jsp-btn" class="text-xs text-indigo-600 hover:text-indigo-800 font-medium flex items-center gap-1 cursor-pointer">
          ${ICONS.code} View JSP / Servlet Mapping
        </button>
      </div>

      <!-- Header Card with Instructions & Deadlines -->
      <div class="bg-white rounded-xl border border-slate-200/80 p-6 shadow-xs space-y-4">
        
        <div class="flex flex-wrap items-center justify-between gap-3">
          <span class="text-xs font-semibold text-indigo-600 uppercase tracking-wider font-mono">
            ${currentRequest.category} &middot; ${currentRequest.department}
          </span>
          <span class="inline-flex items-center px-2.5 py-1 rounded-md text-xs font-mono font-semibold ${
            isPastDeadline ? 'bg-rose-50 text-rose-700 border border-rose-200' : 'bg-slate-100 text-slate-700'
          }">
            ${isPastDeadline ? '⚠️ Deadline Passed' : `Due: ${deadlineDate.toLocaleString([], { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })}`}
          </span>
        </div>

        <div>
          <h1 class="text-2xl font-bold tracking-tight text-slate-900">${currentRequest.title}</h1>
          <p class="text-sm text-slate-600 mt-2 leading-relaxed">${currentRequest.description}</p>
        </div>

        <!-- Student Context Banner -->
        <div class="p-3.5 bg-slate-50 rounded-lg border border-slate-200 flex flex-wrap items-center justify-between gap-2 text-xs text-slate-600">
          <div class="flex items-center gap-2">
            <span class="font-semibold text-slate-800">Submitting As:</span>
            <span>${student.name}</span>
            <span class="font-mono text-slate-400">(${student.registerNumber})</span>
          </div>
          <div>
            <span>Branch: <strong>${student.department}</strong></span>
          </div>
        </div>

        ${isAlreadySubmitted ? `
          <div class="p-4 bg-emerald-50 border border-emerald-200 rounded-lg flex items-center justify-between">
            <div class="flex items-center gap-2.5 text-xs text-emerald-800">
              <span class="w-5 h-5 bg-emerald-600 text-white rounded-full flex items-center justify-center font-bold">✓</span>
              <span>You have already completed and submitted this form on <strong>${new Date(existingSubmission.submittedAt!).toLocaleString()}</strong>.</span>
            </div>
            <span class="font-mono text-xs font-bold text-emerald-700">${existingSubmission.receiptId}</span>
          </div>
        ` : isPastDeadline ? `
          <div class="p-4 bg-rose-50 border border-rose-200 rounded-lg flex items-center gap-2.5 text-xs text-rose-800">
            <span class="w-5 h-5 bg-rose-600 text-white rounded-full flex items-center justify-center font-bold">!</span>
            <span>⚠️ <strong>Submission Deadline Passed:</strong> The deadline expired on ${deadlineDate.toLocaleString()}. Submissions are no longer accepted.</span>
          </div>
        ` : isRequestClosed ? `
          <div class="p-4 bg-slate-100 border border-slate-300 rounded-lg flex items-center gap-2.5 text-xs text-slate-700">
            <span class="w-5 h-5 bg-slate-600 text-white rounded-full flex items-center justify-center font-bold">🔒</span>
            <span><strong>Request Closed:</strong> This information request has been closed by the academic administration. Further submissions are locked.</span>
          </div>
        ` : ''}

      </div>

      <!-- The Dynamic Form (Standard JSP-compatible HTML5 structure) -->
      <div class="bg-white rounded-xl border border-slate-200/80 p-6 sm:p-8 shadow-xs">
        
        <form id="dynamic-submission-form" method="POST" action="SubmitResponseServlet" class="space-y-6" novalidate>
          <input type="hidden" name="requestId" value="${currentRequest.id}" />
          <input type="hidden" name="studentId" value="${student.id}" />

            ${(currentRequest.fields && currentRequest.fields.length > 0)
              ? currentRequest.fields.map((field, idx) => renderFieldInput(field, idx, savedAnswers[field.name], isFormLocked)).join('')
              : `<div class="py-6 text-center text-xs text-slate-400">No form questions found for this request.</div>`}

          <!-- Form Actions Footer -->
          <div class="pt-6 border-t border-slate-200 flex flex-col sm:flex-row items-center justify-between gap-4">
            
            <div class="flex items-center gap-2">
              <button 
                type="button" 
                id="btn-save-student-draft" 
                class="px-4 py-2.5 text-xs font-semibold text-slate-700 bg-white border border-slate-300 hover:bg-slate-50 rounded-lg transition-colors cursor-pointer shadow-xs ${isFormLocked ? 'opacity-50 cursor-not-allowed' : ''}"
                ${isFormLocked ? 'disabled' : ''}
              >
                Save as Draft
              </button>
              <button 
                type="reset" 
                id="btn-clear-form" 
                class="px-3 py-2.5 text-xs font-medium text-slate-500 hover:text-slate-800 transition-colors cursor-pointer ${isFormLocked ? 'opacity-50 cursor-not-allowed' : ''}"
                ${isFormLocked ? 'disabled' : ''}
              >
                Reset Fields
              </button>
            </div>

            <button 
              type="submit" 
              id="btn-submit-response" 
              class="w-full sm:w-auto px-6 py-2.5 text-xs font-semibold text-white bg-slate-900 hover:bg-slate-800 rounded-lg transition-colors cursor-pointer shadow-xs flex items-center justify-center gap-2 ${isFormLocked ? 'opacity-60 cursor-not-allowed bg-slate-500 hover:bg-slate-500' : ''}"
              ${isFormLocked ? 'disabled' : ''}
            >
              ${isAlreadySubmitted
                ? 'Response Already Locked'
                : isPastDeadline
                  ? 'Deadline Passed · Submissions Locked'
                  : isRequestClosed
                    ? 'Request Closed · Submissions Locked'
                    : `${ICONS.check} Submit Final Response`}
            </button>

          </div>

        </form>

      </div>

      <!-- Audit Notice -->
      <div class="p-4 bg-slate-100/60 rounded-xl border border-slate-200 text-xs text-slate-500 text-center">
        All submissions are digitally recorded with your student register number (${student.registerNumber}) for institutional accreditation and mentor review.
      </div>

    </div>
  `;

  function renderFieldInput(field: FormField, index: number, savedVal: string = '', isLocked: boolean = false): string {
    const val = savedVal || '';
    const reqBadge = field.required ? '<span class="text-rose-500 font-bold">*</span>' : '<span class="text-[11px] text-slate-400 font-normal">(Optional)</span>';

    let inputControlHtml = '';
    const lockClass = isLocked ? 'bg-slate-100 text-slate-500 cursor-not-allowed border-slate-200' : 'bg-white text-slate-900 border-slate-300';
    const lockAttr = isLocked ? 'disabled' : '';

    switch (field.type) {
      case 'textarea':
        inputControlHtml = `
          <textarea 
            name="${field.name}" 
            id="${field.name}" 
            rows="3" 
            placeholder="${field.placeholder}" 
            ${field.required ? 'required' : ''}
            ${lockAttr}
            class="dynamic-input w-full px-3.5 py-2 text-sm border rounded-lg focus:outline-none focus:border-indigo-600 focus:ring-1 focus:ring-indigo-600 placeholder-slate-400 ${lockClass}"
          >${val}</textarea>
        `;
        break;

      case 'select':
        inputControlHtml = `
          <select 
            name="${field.name}" 
            id="${field.name}" 
            ${field.required ? 'required' : ''}
            ${lockAttr}
            class="dynamic-input w-full px-3.5 py-2 text-sm border rounded-lg focus:outline-none focus:border-indigo-600 focus:ring-1 focus:ring-indigo-600 ${lockClass}"
          >
            <option value="">${field.placeholder || 'Select an option'}</option>
            ${(field.options || []).map(opt => `
              <option value="${opt}" ${val === opt ? 'selected' : ''}>${opt}</option>
            `).join('')}
          </select>
        `;
        break;

      case 'url':
        inputControlHtml = `
          <div class="relative">
            <input 
              type="url" 
              name="${field.name}" 
              id="${field.name}" 
              value="${val}" 
              placeholder="${field.placeholder || 'https://'}" 
              ${field.required ? 'required' : ''}
              ${lockAttr}
              class="dynamic-input w-full px-3.5 py-2 text-sm border rounded-lg focus:outline-none focus:border-indigo-600 focus:ring-1 focus:ring-indigo-600 placeholder-slate-400 ${lockClass}"
            />
          </div>
        `;
        break;

      default:
        inputControlHtml = `
          <input 
            type="${field.type}" 
            name="${field.name}" 
            id="${field.name}" 
            value="${val}" 
            placeholder="${field.placeholder || ''}"
            ${field.required ? 'required' : ''}
            ${lockAttr}
            class="dynamic-input w-full px-3.5 py-2 text-sm border rounded-lg focus:outline-none focus:border-indigo-600 focus:ring-1 focus:ring-indigo-600 placeholder-slate-400 ${lockClass}"
          />
        `;
        break;
    }

    return `
      <div class="field-entry-group ${index > 0 ? 'pt-5' : ''}" data-field-name="${field.name}">
        <label for="${field.name}" class="block text-xs font-semibold text-slate-800 mb-1.5">
          ${field.label} ${reqBadge}
        </label>
        
        ${inputControlHtml}

        ${field.helpText ? `<p class="text-[11px] text-slate-500 mt-1">${field.helpText}</p>` : ''}
        <div class="field-error-msg text-xs text-rose-600 mt-1 hidden font-medium">This field is required.</div>
      </div>
    `;
  }

  // Bind Events
  container.querySelector('#back-nav-btn')?.addEventListener('click', () => {
    navigateTo('student-dashboard');
  });

  container.querySelector('#view-form-jsp-btn')?.addEventListener('click', () => {
    import('./javaArchitectureView.ts').then(m => m.showJavaArchitectureModal());
  });

  // Draft Save Handler
  container.querySelector('#btn-save-student-draft')?.addEventListener('click', () => {
    if (isFormLocked) return;
    const form = container.querySelector('#dynamic-submission-form') as HTMLFormElement;
    const formData = new FormData(form);
    const answers: Record<string, string> = {};

    formData.forEach((val, key) => {
      if (key !== 'requestId' && key !== 'studentId') {
        answers[key] = String(val);
      }
    });

    store.saveDraftResponse(currentRequest.id, student.id, answers);
    showToast('Form draft saved locally', 'info');
  });

  // Submit Handler
  const formElement = container.querySelector('#dynamic-submission-form') as HTMLFormElement;
  formElement?.addEventListener('submit', (e) => {
    e.preventDefault();
    if (isFormLocked) return;

    // Validate all required inputs
    let hasValidationError = false;
    currentRequest.fields.forEach(field => {
      const groupEl = container.querySelector(`[data-field-name="${field.name}"]`);
      const inputEl = formElement.elements.namedItem(field.name) as HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement;
      const errorEl = groupEl?.querySelector('.field-error-msg');

      if (field.required) {
        const val = inputEl?.value?.trim();
        if (!val) {
          hasValidationError = true;
          errorEl?.classList.remove('hidden');
          inputEl?.classList.add('border-rose-400');
        } else {
          errorEl?.classList.add('hidden');
          inputEl?.classList.remove('border-rose-400');
        }
      }
    });

    if (hasValidationError) {
      showToast('Please complete all required fields', 'error');
      return;
    }

    // Confirmation Dialog before finalizing submission
    showConfirmDialog({
      title: 'Submit Dynamic Form Response?',
      message: 'Once submitted, your responses will be locked and audited by the academic department. Are you ready to submit?',
      confirmText: 'Confirm & Submit',
      onConfirm: () => {
        const formData = new FormData(formElement);
        const answers: Record<string, string> = {};

        formData.forEach((val, key) => {
          if (key !== 'requestId' && key !== 'studentId') {
            answers[key] = String(val);
          }
        });

        const submission = store.submitResponse(currentRequest.id, student.id, answers);
        // Dispatch to backend API client if running
        apiClient.submitResponse(currentRequest.id, student.id, answers).catch(err => {
          console.warn('[FlexiStudent] Backend sync deferred:', err);
        });

        showToast('Response recorded and locked successfully!', 'success');

        // Show official confirmation receipt modal
        showSubmissionSuccessReceiptModal(
          submission.receiptId || 'REC-VERIFIED',
          currentRequest.title,
          submission.submittedAt || new Date().toISOString()
        );

        // Re-render form view to show submitted state
        renderDynamicFormView(container, navigateTo, currentRequest.id);
      }
    });
  });
}
