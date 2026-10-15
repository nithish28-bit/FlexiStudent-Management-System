// Main Application Controller & Router (Pure Vanilla JavaScript / DOM)
import { store } from './data/store.ts';
import { ICONS } from './ui/icons.ts';
import { showToast } from './ui/toast.ts';
import { renderLoginView } from './views/loginView.ts';
import { renderAdminDashboardView } from './views/adminDashboardView.ts';
import { renderCreateRequestView } from './views/createRequestView.ts';
import { renderManageRequestsView } from './views/manageRequestsView.ts';
import { renderSubmissionTrackingView } from './views/submissionTrackingView.ts';
import { renderStudentDashboardView } from './views/studentDashboardView.ts';
import { renderDynamicFormView } from './views/dynamicFormView.ts';
import { renderSubmissionHistoryProfileView } from './views/submissionHistoryProfileView.ts';
import { renderStudentsDirectoryView } from './views/studentsDirectoryView.ts';
import { renderReportsView } from './views/reportsView.ts';
import { renderSettingsView } from './views/settingsView.ts';
import { showJavaArchitectureModal } from './views/javaArchitectureView.ts';

class FlexiStudentApp {
  private rootEl: HTMLElement;
  private currentPage: string = 'dashboard';
  private currentParam?: string;
  private mobileSidebarOpen: boolean = false;

  constructor() {
    this.rootEl = document.getElementById('app') || document.body;
    this.init();
  }

  private init() {
    // Listen to store updates
    store.subscribe(() => {
      // If on current page, refresh dynamic views if needed
    });

    // Synchronize live MySQL records on initial load
    store.syncRequestsFromBackend().then(() => {
      this.render();
    }).catch(err => {
      console.warn('Initial backend sync skipped:', err);
    });

    this.render();
  }

  public navigateTo(page: string, param?: string) {
    this.currentPage = page;
    this.currentParam = param;
    this.mobileSidebarOpen = false;
    this.render();
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  private render() {
    const session = store.getSession();

    // If not authenticated or on login page
    if (this.currentPage === 'login') {
      this.rootEl.innerHTML = '';
      renderLoginView(this.rootEl, () => {
        const newSession = store.getSession();
        this.navigateTo(newSession.role === 'admin' ? 'dashboard' : 'student-dashboard');
      });
      return;
    }

    // Role safety check
    if (session.role === 'student' && ['create-request', 'manage-requests', 'students', 'reports', 'settings'].includes(this.currentPage)) {
      this.currentPage = 'student-dashboard';
    }

    // Build the Shell layout (Sidebar + Topbar + Content Area)
    this.rootEl.innerHTML = `
      <div class="min-h-screen flex bg-slate-50 text-slate-800">
        
        <!-- Mobile Sidebar Backdrop -->
        <div id="mobile-backdrop" class="fixed inset-0 z-40 bg-slate-900/50 backdrop-blur-xs transition-opacity lg:hidden ${this.mobileSidebarOpen ? 'block' : 'hidden'}"></div>

        <!-- Sidebar Navigation -->
        <aside id="app-sidebar" class="fixed inset-y-0 left-0 z-50 w-64 bg-slate-900 text-white flex flex-col transition-transform duration-200 ease-in-out lg:translate-x-0 ${this.mobileSidebarOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'} border-r border-slate-800">
          
          <!-- Brand Logo Header -->
          <div class="h-16 px-6 flex items-center justify-between border-b border-slate-800/80">
            <div class="flex items-center gap-3">
              <div class="p-1.5 rounded-lg bg-indigo-600 text-white">
                ${ICONS.logo}
              </div>
              <div>
                <span class="font-bold text-base tracking-tight text-white">FlexiStudent</span>
                <span class="block text-[10px] text-slate-400 font-mono">PORTAL SYSTEM</span>
              </div>
            </div>
            <button id="close-mobile-sidebar" class="lg:hidden p-1 text-slate-400 hover:text-white cursor-pointer">
              ${ICONS.x}
            </button>
          </div>

          <!-- Current Role Indicator Banner -->
          <div class="px-6 py-3 bg-slate-950/60 border-b border-slate-800/80 flex items-center justify-between">
            <span class="text-[11px] font-mono text-slate-400 uppercase tracking-wider">Active Role</span>
            <span class="text-xs font-semibold px-2 py-0.5 rounded font-mono ${session.role === 'admin' ? 'bg-indigo-900/60 text-indigo-300 border border-indigo-700/50' : 'bg-emerald-900/60 text-emerald-300 border border-emerald-700/50'}">
              ${session.role === 'admin' ? 'ADMINISTRATOR' : 'STUDENT'}
            </span>
          </div>

          <!-- Nav Items -->
          <nav class="flex-1 px-4 py-4 space-y-1.5 overflow-y-auto">
            ${session.role === 'admin' ? this.renderAdminNavLinks() : this.renderStudentNavLinks()}
          </nav>

          <!-- Sidebar Footer: Java Architecture Modal Shortcut + Logout -->
          <div class="p-4 border-t border-slate-800 space-y-2 bg-slate-950/40">
            
            <button id="sidebar-java-blueprint-btn" class="w-full flex items-center gap-2.5 px-3 py-2 text-xs font-medium text-indigo-300 bg-indigo-950/40 hover:bg-indigo-900/50 rounded-lg transition-colors cursor-pointer border border-indigo-800/40">
              ${ICONS.code}
              <span>Java Servlets / JSP Specs</span>
            </button>

            <button id="sidebar-logout-btn" class="w-full flex items-center gap-2.5 px-3 py-2 text-xs font-medium text-slate-400 hover:text-rose-400 hover:bg-rose-950/20 rounded-lg transition-colors cursor-pointer">
              ${ICONS.logOut}
              <span>Sign Out</span>
            </button>

          </div>

        </aside>

        <!-- Main Viewport Canvas (offset by sidebar width on desktop) -->
        <div class="flex-1 flex flex-col min-w-0 lg:pl-64">
          
          <!-- Top Navigation Header -->
          <header class="h-16 bg-white border-b border-slate-200 px-4 sm:px-6 flex items-center justify-between gap-4 sticky top-0 z-30">
            
            <div class="flex items-center gap-3 min-w-0">
              <button id="mobile-menu-toggle" class="lg:hidden p-2 text-slate-600 hover:text-slate-900 cursor-pointer">
                ${ICONS.menu}
              </button>

              <!-- Breadcrumb Trail -->
              <div class="flex items-center gap-2 text-xs text-slate-500 font-medium truncate">
                <span class="text-slate-400">FlexiStudent</span>
                <span>/</span>
                <span class="text-slate-900 font-semibold capitalize">${this.currentPage.replace('-', ' ')}</span>
              </div>
            </div>

            <!-- Top Header Right Zone: Demo Quick Switcher + Profile -->
            <div class="flex items-center gap-3 shrink-0">
              
              <!-- One-click Demo Role Switcher for seamless testing -->
              <button id="quick-role-switch-btn" class="text-xs font-medium px-3 py-1.5 rounded-lg border border-indigo-200 bg-indigo-50/60 hover:bg-indigo-100/60 text-indigo-800 transition-colors cursor-pointer flex items-center gap-1.5 whitespace-nowrap shadow-2xs">
                ${session.role === 'admin' 
                  ? 'Switch to Student View (Aarav)' 
                  : 'Switch to Admin View (Dean)'}
              </button>

              <!-- User Profile Tag -->
              <div class="flex items-center gap-2.5 pl-2 border-l border-slate-200">
                <div class="w-8 h-8 rounded-full ${session.role === 'admin' ? 'bg-slate-900' : 'bg-indigo-600'} text-white flex items-center justify-center font-bold text-xs">
                  ${session.name ? session.name.split(' ').map(n=>n[0]).join('').substring(0, 2) : 'US'}
                </div>
                <div class="hidden md:block text-left">
                  <div class="text-xs font-semibold text-slate-900 leading-tight">${session.name}</div>
                  <div class="text-[10px] text-slate-400 truncate max-w-[140px]">${session.email}</div>
                </div>
              </div>

            </div>

          </header>

          <!-- Main Viewport Container -->
          <main class="flex-1 p-4 sm:p-6 lg:p-8 max-w-7xl w-full mx-auto">
            <div id="page-content"></div>
          </main>

          <!-- Footer -->
          <footer class="px-6 py-4 border-t border-slate-200 text-center text-xs text-slate-500 bg-white">
            <div class="flex flex-col sm:flex-row items-center justify-between gap-2 max-w-7xl mx-auto">
              <div>
                <strong>FlexiStudent</strong> &mdash; Dynamic Student Information & Response System (Java OOP & DBMS Curriculum)
              </div>
              <div class="flex items-center gap-4 text-slate-400">
                <span>HTML5 · CSS3 · Vanilla JS · JSP Compatible</span>
                <span>·</span>
                <button id="footer-reset-btn" class="hover:text-slate-700 underline cursor-pointer">Reset Demo Data</button>
              </div>
            </div>
          </footer>

        </div>

      </div>
    `;

    this.bindShellEvents();
    this.renderCurrentPageView();
  }

  private renderAdminNavLinks(): string {
    const items = [
      { id: 'dashboard', label: 'Dashboard', icon: ICONS.dashboard },
      { id: 'create-request', label: 'Create Request', icon: ICONS.plusCircle },
      { id: 'manage-requests', label: 'Manage Requests', icon: ICONS.fileText },
      { id: 'students', label: 'Students', icon: ICONS.users },
      { id: 'submission-tracking', label: 'Submission Tracking', icon: ICONS.checkCircle },
      { id: 'reports', label: 'Reports', icon: ICONS.barChart },
      { id: 'settings', label: 'Settings', icon: ICONS.settings },
    ];

    return items.map(item => `
      <button 
        class="nav-link-btn w-full flex items-center gap-3 px-3 py-2 text-xs font-semibold rounded-lg transition-colors cursor-pointer ${
          this.currentPage === item.id 
            ? 'bg-indigo-600 text-white shadow-xs' 
            : 'text-slate-300 hover:text-white hover:bg-slate-800'
        }"
        data-page="${item.id}"
      >
        ${item.icon}
        <span>${item.label}</span>
      </button>
    `).join('');
  }

  private renderStudentNavLinks(): string {
    const items = [
      { id: 'student-dashboard', label: 'Dashboard', icon: ICONS.dashboard },
      { id: 'dynamic-form', label: 'My Requests', icon: ICONS.fileText },
      { id: 'submission-history', label: 'Submission History', icon: ICONS.checkCircle },
      { id: 'student-profile', label: 'My Profile', icon: ICONS.user },
    ];

    return items.map(item => `
      <button 
        class="nav-link-btn w-full flex items-center gap-3 px-3 py-2 text-xs font-semibold rounded-lg transition-colors cursor-pointer ${
          this.currentPage === item.id 
            ? 'bg-indigo-600 text-white shadow-xs' 
            : 'text-slate-300 hover:text-white hover:bg-slate-800'
        }"
        data-page="${item.id}"
      >
        ${item.icon}
        <span>${item.label}</span>
      </button>
    `).join('');
  }

  private bindShellEvents() {
    // Mobile sidebar toggle
    this.rootEl.querySelector('#mobile-menu-toggle')?.addEventListener('click', () => {
      this.mobileSidebarOpen = true;
      const sidebar = this.rootEl.querySelector('#app-sidebar');
      const backdrop = this.rootEl.querySelector('#mobile-backdrop');
      sidebar?.classList.remove('-translate-x-full');
      backdrop?.classList.remove('hidden');
    });

    const closeMobileSidebar = () => {
      this.mobileSidebarOpen = false;
      const sidebar = this.rootEl.querySelector('#app-sidebar');
      const backdrop = this.rootEl.querySelector('#mobile-backdrop');
      sidebar?.classList.add('-translate-x-full');
      backdrop?.classList.add('hidden');
    };

    this.rootEl.querySelector('#close-mobile-sidebar')?.addEventListener('click', closeMobileSidebar);
    this.rootEl.querySelector('#mobile-backdrop')?.addEventListener('click', closeMobileSidebar);

    // Nav buttons
    this.rootEl.querySelectorAll('.nav-link-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        const page = (btn as HTMLElement).dataset.page;
        if (page) this.navigateTo(page);
      });
    });

    // Quick role switcher button
    this.rootEl.querySelector('#quick-role-switch-btn')?.addEventListener('click', () => {
      const session = store.getSession();
      if (session.role === 'admin') {
        const student = store.getStudents()[0];
        store.setSession({
          role: 'student',
          email: student.email,
          name: student.name,
          studentId: student.id
        });
        showToast('Switched to Student Portal view', 'info');
        this.navigateTo('student-dashboard');
      } else {
        store.setSession({
          role: 'admin',
          email: 'admin@college.edu',
          name: 'Dr. Arthur Vance (Dean of Academics)'
        });
        showToast('Switched to Admin Portal view', 'info');
        this.navigateTo('dashboard');
      }
    });

    // Logout
    this.rootEl.querySelector('#sidebar-logout-btn')?.addEventListener('click', () => {
      store.logout();
      showToast('Signed out successfully', 'info');
      this.navigateTo('login');
    });

    // Java Architecture modal shortcut
    this.rootEl.querySelector('#sidebar-java-blueprint-btn')?.addEventListener('click', () => {
      showJavaArchitectureModal();
    });

    // Footer reset
    this.rootEl.querySelector('#footer-reset-btn')?.addEventListener('click', () => {
      store.resetToDefaults();
      showToast('Demo data restored to initial state', 'success');
      this.render();
    });
  }

  private renderCurrentPageView() {
    const pageContainer = this.rootEl.querySelector('#page-content') as HTMLElement;
    if (!pageContainer) return;

    switch (this.currentPage) {
      case 'dashboard':
        renderAdminDashboardView(pageContainer, (page, param) => this.navigateTo(page, param));
        break;

      case 'create-request':
        renderCreateRequestView(pageContainer, (page, param) => this.navigateTo(page, param), this.currentParam);
        break;

      case 'manage-requests':
        renderManageRequestsView(pageContainer, (page, param) => this.navigateTo(page, param));
        break;

      case 'students':
        renderStudentsDirectoryView(pageContainer, (page, param) => this.navigateTo(page, param));
        break;

      case 'submission-tracking':
        renderSubmissionTrackingView(pageContainer, (page, param) => this.navigateTo(page, param), this.currentParam);
        break;

      case 'reports':
        renderReportsView(pageContainer);
        break;

      case 'settings':
        renderSettingsView(pageContainer, () => this.render());
        break;

      case 'student-dashboard':
        renderStudentDashboardView(pageContainer, (page, param) => this.navigateTo(page, param));
        break;

      case 'dynamic-form':
        renderDynamicFormView(pageContainer, (page, param) => this.navigateTo(page, param), this.currentParam);
        break;

      case 'submission-history':
        renderSubmissionHistoryProfileView(pageContainer, (page, param) => this.navigateTo(page, param), 'history');
        break;

      case 'student-profile':
        renderSubmissionHistoryProfileView(pageContainer, (page, param) => this.navigateTo(page, param), 'profile');
        break;

      default:
        renderAdminDashboardView(pageContainer, (page, param) => this.navigateTo(page, param));
        break;
    }
  }
}

export const app = new FlexiStudentApp();
