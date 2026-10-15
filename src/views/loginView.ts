// Page 1: Login Page with Role-Based Demo Selectors
import { store } from '../data/store.ts';
import { apiClient } from '../data/apiClient.ts';
import { ICONS } from '../ui/icons.ts';
import { showToast } from '../ui/toast.ts';

export function renderLoginView(container: HTMLElement, onLoginSuccess: () => void) {
  container.innerHTML = `
    <div class="min-h-screen bg-slate-100 flex flex-col justify-center items-center p-4 sm:p-6">
      
      <!-- Logo & Branding -->
      <div class="text-center mb-8">
        <div class="inline-flex items-center justify-center p-3 bg-white rounded-2xl shadow-xs border border-slate-200/80 mb-3">
          ${ICONS.logo}
        </div>
        <h1 class="text-2xl font-bold tracking-tight text-slate-900">FlexiStudent</h1>
        <p class="text-sm text-slate-500 mt-1">Dynamic Student Information & Response Management System</p>
      </div>

      <!-- Login Card -->
      <div class="bg-white rounded-2xl shadow-sm border border-slate-200 w-full max-w-md p-6 sm:p-8">
        
        <div class="mb-6">
          <h2 class="text-lg font-semibold text-slate-900">Sign in to your account</h2>
          <p class="text-xs text-slate-500 mt-1">Select a demo role or enter institutional credentials</p>
        </div>

        <!-- Quick Demo Role Selector Pills -->
        <div class="mb-6 p-3 bg-slate-50 rounded-xl border border-slate-200/60">
          <div class="text-xs font-semibold text-slate-600 mb-2 flex items-center justify-between">
            <span>Instant Demo Sign-in</span>
            <span class="text-[11px] font-normal text-slate-400">One-click test</span>
          </div>
          <div class="grid grid-cols-2 gap-2">
            <button id="demo-admin-btn" type="button" class="flex flex-col items-start p-2.5 rounded-lg border border-indigo-200 bg-white hover:bg-indigo-50/60 hover:border-indigo-300 transition-all text-left cursor-pointer group">
              <span class="text-xs font-bold text-indigo-700 flex items-center gap-1">
                ${ICONS.user} Admin Portal
              </span>
              <span class="text-[11px] text-slate-500 mt-0.5 truncate w-full">admin@college.edu</span>
            </button>
            <button id="demo-student-btn" type="button" class="flex flex-col items-start p-2.5 rounded-lg border border-slate-200 bg-white hover:bg-slate-50 hover:border-slate-300 transition-all text-left cursor-pointer group">
              <span class="text-xs font-bold text-slate-800 flex items-center gap-1">
                ${ICONS.fileText} Student Portal
              </span>
              <span class="text-[11px] text-slate-500 mt-0.5 truncate w-full">aarav.cs23@college.edu</span>
            </button>
          </div>
        </div>

        <div class="relative flex py-2 items-center mb-6">
          <div class="flex-grow border-t border-slate-200"></div>
          <span class="flex-shrink mx-3 text-slate-400 text-xs uppercase tracking-wider font-medium">Or enter credentials</span>
          <div class="flex-grow border-t border-slate-200"></div>
        </div>

        <!-- Standard Form -->
        <form id="login-form" class="space-y-4" novalidate>
          <div>
            <label for="login-email" class="block text-xs font-medium text-slate-700 mb-1.5">Institutional Email</label>
            <input 
              type="email" 
              id="login-email" 
              name="email"
              value="admin@college.edu" 
              required 
              placeholder="e.g. name@college.edu"
              class="w-full px-3.5 py-2 text-sm bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-600 focus:ring-1 focus:ring-indigo-600 text-slate-900 placeholder-slate-400"
            />
            <div id="email-error" class="text-xs text-rose-600 mt-1 hidden">Please enter a valid email address.</div>
          </div>

          <div>
            <div class="flex items-center justify-between mb-1.5">
              <label for="login-password" class="block text-xs font-medium text-slate-700">Password</label>
              <a href="#" class="text-xs text-indigo-600 hover:text-indigo-700 font-medium" onclick="alert('Demo prototype: Use one-click sign in above!'); return false;">Forgot password?</a>
            </div>
            <div class="relative">
              <input 
                type="password" 
                id="login-password" 
                name="password"
                value="admin123" 
                required 
                placeholder="••••••••"
                class="w-full px-3.5 py-2 text-sm bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-indigo-600 focus:ring-1 focus:ring-indigo-600 text-slate-900 placeholder-slate-400 pr-10"
              />
              <button 
                type="button" 
                id="toggle-pwd-btn" 
                class="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600 p-1 text-xs cursor-pointer"
                title="Show/hide password"
              >
                ${ICONS.eye}
              </button>
            </div>
            <div id="password-error" class="text-xs text-rose-600 mt-1 hidden">Password must be at least 6 characters.</div>
          </div>

          <div class="flex items-center justify-between pt-1">
            <label class="flex items-center gap-2 cursor-pointer text-xs text-slate-600">
              <input type="checkbox" id="remember-me" checked class="w-4 h-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500 cursor-pointer" />
              <span>Remember this device</span>
            </label>
          </div>

          <button 
            type="submit" 
            class="w-full mt-2 px-4 py-2.5 text-sm font-semibold text-white bg-slate-900 hover:bg-slate-800 rounded-lg transition-colors cursor-pointer shadow-xs flex items-center justify-center gap-2"
          >
            Sign In to Dashboard
          </button>
        </form>

        <div class="mt-6 pt-4 border-t border-slate-100 text-center">
          <p class="text-[11px] text-slate-400">
            University Evaluation Prototype &middot; Ready for Java Servlets Auth
          </p>
        </div>

      </div>

      <!-- Quick Architecture Info Tag -->
      <div class="mt-6 text-center">
        <button id="login-view-arch-btn" class="text-xs text-indigo-600 hover:text-indigo-800 font-medium inline-flex items-center gap-1.5 cursor-pointer bg-white/80 px-3 py-1.5 rounded-full border border-slate-200">
          ${ICONS.code} View Java Servlets & JSP Integration Specs
        </button>
      </div>

    </div>
  `;

  // Attach event handlers
  const emailInput = container.querySelector('#login-email') as HTMLInputElement;
  const pwdInput = container.querySelector('#login-password') as HTMLInputElement;
  const togglePwdBtn = container.querySelector('#toggle-pwd-btn') as HTMLButtonElement;
  const loginForm = container.querySelector('#login-form') as HTMLFormElement;
  const demoAdminBtn = container.querySelector('#demo-admin-btn') as HTMLButtonElement;
  const demoStudentBtn = container.querySelector('#demo-student-btn') as HTMLButtonElement;
  const emailError = container.querySelector('#email-error') as HTMLElement;
  const passwordError = container.querySelector('#password-error') as HTMLElement;
  const archBtn = container.querySelector('#login-view-arch-btn') as HTMLButtonElement;

  archBtn?.addEventListener('click', () => {
    import('./javaArchitectureView.ts').then(m => m.showJavaArchitectureModal());
  });

  togglePwdBtn?.addEventListener('click', () => {
    if (pwdInput.type === 'password') {
      pwdInput.type = 'text';
    } else {
      pwdInput.type = 'password';
    }
  });

  demoAdminBtn?.addEventListener('click', async () => {
    try {
      const sess = await apiClient.login('admin', 'admin123');
      store.setSession(sess);
      await store.syncRequestsFromBackend();
      showToast('Signed in as Administrator (Academic Dean)', 'success');
      onLoginSuccess();
    } catch (err: any) {
      console.warn('Backend login error:', err);
      store.setSession({
        role: 'admin',
        email: 'admin@college.edu',
        name: 'Dr. Arthur Vance (Dean of Academics)'
      });
      showToast('Signed in locally (Backend offline or unreachable)', 'info');
      onLoginSuccess();
    }
  });

  demoStudentBtn?.addEventListener('click', async () => {
    const student = store.getStudents()[0];
    try {
      const sess = await apiClient.login('21cs001', 'student123');
      store.setSession(sess);
      await store.syncRequestsFromBackend();
      showToast(`Signed in as Student (${student.name})`, 'success');
      onLoginSuccess();
    } catch (err: any) {
      console.warn('Backend student login error:', err);
      store.setSession({
        role: 'student',
        email: student.email,
        name: student.name,
        studentId: student.id
      });
      showToast(`Signed in locally as Student (${student.name})`, 'info');
      onLoginSuccess();
    }
  });

  loginForm?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const emailVal = emailInput.value.trim();
    const pwdVal = pwdInput.value;

    let hasError = false;
    if (!emailVal || !emailVal.includes('@')) {
      emailError.classList.remove('hidden');
      hasError = true;
    } else {
      emailError.classList.add('hidden');
    }

    if (!pwdVal || pwdVal.length < 6) {
      passwordError.classList.remove('hidden');
      hasError = true;
    } else {
      passwordError.classList.add('hidden');
    }

    if (hasError) return;

    try {
      const sess = await apiClient.login(emailVal, pwdVal);
      store.setSession(sess);
      await store.syncRequestsFromBackend();
      showToast(`Signed in successfully as ${sess.role}`, 'success');
      onLoginSuccess();
    } catch (err: any) {
      console.error('Backend login failed:', err);
      showToast(`Authentication failed: ${err.message || 'Invalid credentials'}`, 'error');
    }
  });
}
