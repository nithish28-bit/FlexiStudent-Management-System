// Frontend API Client connecting localhost:3000 to Java Servlet Backend (localhost:8080/flexistudent/api)
import { InformationRequest, StudentSubmission, UserSession } from '../types/index.ts';

/**
 * API base URL.
 * - Local development: falls back to '/flexistudent/api' (proxied by Vite dev server)
 * - Production (Vercel): set VITE_API_BASE_URL to the Railway backend URL,
 *   e.g. 'https://your-app.railway.app/flexistudent/api'
 */
const RAW_API_BASE: string = import.meta.env.VITE_API_BASE_URL || '/flexistudent/api';
// Strip trailing slash if present to avoid double-slash endpoints (e.g. https://domain.com/flexistudent/api//auth/login)
const API_BASE: string = RAW_API_BASE.endsWith('/') ? RAW_API_BASE.slice(0, -1) : RAW_API_BASE;

class ApiClient {
  private csrfToken: string | null = null;
  private isBackendOnline: boolean | null = null;

  /**
   * Fetches the current CSRF token from the server or session.
   */
  public async getCsrfToken(): Promise<string | null> {
    if (this.csrfToken) return this.csrfToken;
    try {
      const res = await fetch(`${API_BASE}/auth/csrf`, { credentials: 'include' });
      const exposed = res.headers.get('X-CSRF-TOKEN') || res.headers.get('x-csrf-token');
      if (exposed) {
        this.csrfToken = exposed;
        return this.csrfToken;
      }
      if (res.ok) {
        const json = await res.json();
        const token = json.data?.csrfToken || json.csrfToken || json.token;
        if (token) {
          this.csrfToken = token;
          return this.csrfToken;
        }
      }
    } catch (e) {
      // Backend unavailable; client fallback mode
    }
    return null;
  }

  /**
   * Generic fetch wrapper with credentials and CSRF support.
   */
  private async request<T>(endpoint: string, options: RequestInit = {}): Promise<T> {
    const url = `${API_BASE}${endpoint}`;
    const headers = new Headers(options.headers || {});

    if (!headers.has('Content-Type') && options.body && typeof options.body === 'string') {
      headers.set('Content-Type', 'application/json');
    }

    const method = (options.method || 'GET').toUpperCase();
    if (['POST', 'PUT', 'DELETE'].includes(method)) {
      const token = await this.getCsrfToken();
      if (token) {
        headers.set('X-CSRF-TOKEN', token);
      }
    }

    const res = await fetch(url, {
      ...options,
      headers,
      credentials: 'include'
    });

    // Check if new CSRF token header returned
    const exposedToken = res.headers.get('X-CSRF-TOKEN') || res.headers.get('x-csrf-token');
    if (exposedToken) {
      this.csrfToken = exposedToken;
    }

    if (!res.ok) {
      let errMsg = `HTTP ${res.status} ${res.statusText}`;
      try {
        const errJson = await res.json();
        if (errJson.message) errMsg = errJson.message;
      } catch {
        // use default
      }
      throw new Error(errMsg);
    }

    return res.json() as Promise<T>;
  }

  /**
   * Health check verifying backend MySQL connectivity.
   */
  public async checkHealth(): Promise<{ status: string; database?: string } | null> {
    try {
      const json = await this.request<any>('/health');
      const payload = json.data || json;
      this.isBackendOnline = payload.status === 'UP';
      return payload;
    } catch {
      this.isBackendOnline = false;
      return null;
    }
  }

  /**
   * Authenticate with Java backend AuthServlet.
   */
  public async login(usernameOrEmail: string, password: string): Promise<UserSession> {
    const json = await this.request<any>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username: usernameOrEmail, password })
    });

    const payload = json.data || json;
    const user = payload.user || payload;
    const session: UserSession = {
      role: (user.role || '').toLowerCase() === 'admin' ? 'admin' : 'student',
      email: user.email || usernameOrEmail,
      name: user.displayName || user.username || usernameOrEmail,
      studentId: user.studentId ? String(user.studentId) : undefined
    };

    if (payload.csrfToken) {
      this.csrfToken = payload.csrfToken;
    }

    return session;
  }

  /**
   * Logout from Java backend.
   */
  public async logout(): Promise<void> {
    try {
      await this.request('/auth/logout', { method: 'POST' });
    } catch {
      // ignore offline errors
    } finally {
      this.csrfToken = null;
    }
  }

  /**
   * Ensures the browser has an active session on the Java servlet backend.
   * If not logged in, authenticates with standard demo credentials.
   */
  public async ensureAuthenticated(role: 'admin' | 'student' = 'admin'): Promise<void> {
    try {
      await this.request('/auth/me');
      return;
    } catch {
      // Backend session not active; login with demo credentials
      if (role === 'admin') {
        await this.login('admin', 'admin123');
      } else {
        await this.login('21cs001', 'student123');
      }
    }
  }

  /**
   * Fetch all information requests from Java backend.
   */
  public async getRequests(status?: string, department?: string): Promise<InformationRequest[]> {
    let endpoint = '/requests';
    const params = new URLSearchParams();
    if (status && status !== 'All') params.set('status', status);
    if (department && department !== 'All') params.set('department', department);
    const qs = params.toString();
    if (qs) endpoint += `?${qs}`;

    const json = await this.request<any>(endpoint);
    const data = json.data || json;
    if (Array.isArray(data)) {
      return data.map((item: any) => ({
        id: String(item.requestId || item.id),
        title: item.title || '',
        description: item.description || '',
        department: item.department || 'All',
        academicYear: item.academicYear || 'All',
        targetGroup: item.targetGroup || 'All Students',
        category: item.category || 'General',
        deadline: item.deadline || '',
        status: item.status || 'Draft',
        createdAt: item.createdAt || new Date().toISOString(),
        fields: (item.fields || []).map((f: any) => ({
          id: String(f.fieldId || f.id || ''),
          name: f.fieldName || f.name || '',
          label: f.fieldLabel || f.label || '',
          type: (f.fieldType || f.type || 'text').toLowerCase(),
          placeholder: f.placeholder || '',
          required: Boolean(f.required),
          options: f.options || (f.optionsJson ? (typeof f.optionsJson === 'string' ? JSON.parse(f.optionsJson) : f.optionsJson) : []),
          helpText: f.helpText || ''
        }))
      }));
    }
    return [];
  }

  /**
   * Fetch single request by ID with dynamic fields from Java backend.
   */
  public async getRequestById(id: string): Promise<InformationRequest | null> {
    const numericId = parseInt(id, 10);
    const endpoint = isNaN(numericId) ? `/requests?id=${id}` : `/requests?id=${numericId}`;
    const json = await this.request<any>(endpoint);
    const item = json.data || json;
    if (!item || !item.title) return null;
    return {
      id: String(item.requestId || item.id),
      title: item.title || '',
      description: item.description || '',
      department: item.department || 'All',
      academicYear: item.academicYear || 'All',
      targetGroup: item.targetGroup || 'All Students',
      category: item.category || 'General',
      deadline: item.deadline || '',
      status: item.status || 'Draft',
      createdAt: item.createdAt || new Date().toISOString(),
      fields: (item.fields || []).map((f: any) => ({
        id: String(f.fieldId || f.id || ''),
        name: f.fieldName || f.name || '',
        label: f.fieldLabel || f.label || '',
        type: (f.fieldType || f.type || 'text').toLowerCase(),
        placeholder: f.placeholder || '',
        required: Boolean(f.required),
        options: f.options || (f.optionsJson ? (typeof f.optionsJson === 'string' ? JSON.parse(f.optionsJson) : f.optionsJson) : []),
        helpText: f.helpText || ''
      }))
    };
  }

  /**
   * Create information request on backend.
   */
  public async createRequest(req: any): Promise<any> {
    return this.request('/requests', {
      method: 'POST',
      body: JSON.stringify(req)
    });
  }

  /**
   * Publish information request on backend.
   */
  public async publishRequest(requestId: string | number): Promise<any> {
    const numericId = typeof requestId === 'number' ? requestId : parseInt(requestId, 10);
    return this.request(`/requests?action=publish&id=${numericId}`, {
      method: 'POST',
      body: JSON.stringify({ action: 'publish', id: numericId, requestId: numericId })
    });
  }

  /**
   * Close information request on backend.
   */
  public async closeRequest(requestId: string | number): Promise<any> {
    const numericId = typeof requestId === 'number' ? requestId : parseInt(requestId, 10);
    return this.request(`/requests?action=close&id=${numericId}`, {
      method: 'POST',
      body: JSON.stringify({ action: 'close', id: numericId, requestId: numericId })
    });
  }

  /**
   * Delete information request on backend.
   */
  public async deleteRequest(requestId: string | number): Promise<any> {
    return this.request(`/requests?id=${requestId}`, {
      method: 'DELETE'
    });
  }

  /**
   * Submit student response to backend.
   */
  public async submitResponse(requestId: string, studentId: string, answers: Record<string, string>): Promise<any> {
    return this.request('/submissions', {
      method: 'POST',
      body: JSON.stringify({
        requestId: parseInt(requestId, 10) || requestId,
        studentId: parseInt(studentId, 10) || studentId,
        answers
      })
    });
  }

  /**
   * Fetch single request compliance report from backend.
   */
  public async getRequestReport(requestId: string): Promise<any> {
    return this.request(`/reports?requestId=${requestId}`);
  }

  /**
   * Fetch institutional compliance summary from backend.
   */
  public async getInstitutionalReport(): Promise<any> {
    return this.request('/reports');
  }

  /**
   * Trigger CSV download from backend.
   */
  public async downloadCsv(url: string, filename: string): Promise<boolean> {
    const fullUrl = url.startsWith('http://') || url.startsWith('https://')
      ? url
      : `${API_BASE}${url.startsWith('/') ? '' : '/'}${url}`;
    const res = await fetch(fullUrl, { credentials: 'include' });
    if (!res.ok) throw new Error(`Server returned ${res.status}`);
    const blob = await res.blob();
    const link = document.createElement('a');
    link.href = URL.createObjectURL(blob);
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    return true;
  }
}

export const apiClient = new ApiClient();
