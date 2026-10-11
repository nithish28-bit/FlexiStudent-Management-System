// Admin Settings View: System Info & Demo Reset
import { store } from '../data/store.ts';
import { ICONS } from '../ui/icons.ts';
import { showConfirmDialog } from '../ui/modal.ts';
import { showToast } from '../ui/toast.ts';

export function renderSettingsView(container: HTMLElement, onReset: () => void) {
  container.innerHTML = `
    <div class="max-w-3xl space-y-6">
      
      <!-- Header -->
      <div class="pb-2 border-b border-slate-200">
        <div class="text-xs font-semibold text-indigo-600 uppercase tracking-wider mb-1">System Configuration</div>
        <h1 class="text-2xl font-bold tracking-tight text-slate-900">Portal Settings & Integration</h1>
        <p class="text-xs text-slate-500 mt-1">
          Manage system preferences, view Tomcat servlet endpoints, and reset prototype demo data.
        </p>
      </div>

      <!-- Java Servlet & Database Connection Panel -->
      <div class="bg-white rounded-xl border border-slate-200/80 p-6 shadow-xs space-y-4">
        <h3 class="text-sm font-bold text-slate-900 flex items-center gap-2">
          ${ICONS.code} Java Servlets & MySQL Backend Configuration
        </h3>
        <p class="text-xs text-slate-600 leading-relaxed">
          FlexiStudent is designed to connect to an Apache Tomcat servlet container via standard REST endpoints and HTML form submissions:
        </p>

        <div class="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs font-mono">
          <div class="p-3 bg-slate-50 rounded-lg border border-slate-200">
            <span class="text-slate-400 block text-[10px] uppercase">Form Controller Endpoint</span>
            <span class="font-bold text-slate-800">/SubmitResponseServlet</span>
          </div>
          <div class="p-3 bg-slate-50 rounded-lg border border-slate-200">
            <span class="text-slate-400 block text-[10px] uppercase">Request Manager Servlet</span>
            <span class="font-bold text-slate-800">/CreateRequestServlet</span>
          </div>
          <div class="p-3 bg-slate-50 rounded-lg border border-slate-200">
            <span class="text-slate-400 block text-[10px] uppercase">JDBC Driver</span>
            <span class="font-bold text-slate-800">com.mysql.cj.jdbc.Driver</span>
          </div>
          <div class="p-3 bg-slate-50 rounded-lg border border-slate-200">
            <span class="text-slate-400 block text-[10px] uppercase">Database Target</span>
            <span class="font-bold text-slate-800">jdbc:mysql://localhost:3306/flexistudent_db</span>
          </div>
        </div>

        <button id="btn-open-arch-guide" class="text-xs text-indigo-600 hover:text-indigo-800 font-semibold inline-flex items-center gap-1.5 cursor-pointer">
          ${ICONS.code} Open Complete Java OOP, JSP & DAO Blueprint Modal ${ICONS.arrowRight}
        </button>
      </div>

      <!-- Prototype Data Reset Card -->
      <div class="bg-white rounded-xl border border-slate-200/80 p-6 shadow-xs space-y-3">
        <h3 class="text-sm font-bold text-slate-900 flex items-center gap-2">
          ${ICONS.alertTriangle} Reset Prototype Data
        </h3>
        <p class="text-xs text-slate-600">
          Restore initial mock data (requests, students, and responses) to test the application afresh.
        </p>
        <button id="btn-reset-demo" class="px-4 py-2 text-xs font-semibold text-rose-600 bg-rose-50 hover:bg-rose-100 border border-rose-200 rounded-lg transition-colors cursor-pointer">
          Reset Demo Data to Initial State
        </button>
      </div>

    </div>
  `;

  container.querySelector('#btn-open-arch-guide')?.addEventListener('click', () => {
    import('./javaArchitectureView.ts').then(m => m.showJavaArchitectureModal());
  });

  container.querySelector('#btn-reset-demo')?.addEventListener('click', () => {
    showConfirmDialog({
      title: 'Reset Demo Data to Initial State?',
      message: 'This will reset all created requests, responses, and student edits back to default demo data.',
      confirmText: 'Reset Data',
      isDanger: true,
      onConfirm: () => {
        store.resetToDefaults();
        showToast('Demo data restored to initial state', 'success');
        onReset();
      }
    });
  });
}
