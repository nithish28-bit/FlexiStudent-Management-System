import { InformationRequest, Student, StudentSubmission, UserSession } from '../types/index.ts';
import { INITIAL_REQUESTS, INITIAL_STUDENTS, INITIAL_SUBMISSIONS } from './mockData.ts';
import { apiClient } from './apiClient.ts';

const STORAGE_KEYS = {
  REQUESTS: 'flexistudent_requests',
  STUDENTS: 'flexistudent_students',
  SUBMISSIONS: 'flexistudent_submissions',
  SESSION: 'flexistudent_session'
};

type StoreListener = () => void;

class AppStore {
  private listeners: StoreListener[] = [];

  constructor() {
    this.init();
  }

  private init() {
    if (!localStorage.getItem(STORAGE_KEYS.REQUESTS)) {
      localStorage.setItem(STORAGE_KEYS.REQUESTS, JSON.stringify(INITIAL_REQUESTS));
    }
    if (!localStorage.getItem(STORAGE_KEYS.STUDENTS)) {
      localStorage.setItem(STORAGE_KEYS.STUDENTS, JSON.stringify(INITIAL_STUDENTS));
    }
    if (!localStorage.getItem(STORAGE_KEYS.SUBMISSIONS)) {
      localStorage.setItem(STORAGE_KEYS.SUBMISSIONS, JSON.stringify(INITIAL_SUBMISSIONS));
    }
    if (!localStorage.getItem(STORAGE_KEYS.SESSION)) {
      const defaultSession: UserSession = {
        role: 'admin',
        email: 'admin@college.edu',
        name: 'Dr. Arthur Vance (Dean)',
      };
      localStorage.setItem(STORAGE_KEYS.SESSION, JSON.stringify(defaultSession));
    }
  }

  public subscribe(listener: StoreListener): () => void {
    this.listeners.push(listener);
    return () => {
      this.listeners = this.listeners.filter(l => l !== listener);
    };
  }

  private notify() {
    this.listeners.forEach(fn => fn());
  }

  // --- Session Management ---
  public getSession(): UserSession {
    const raw = localStorage.getItem(STORAGE_KEYS.SESSION);
    if (!raw) {
      return {
        role: 'admin',
        email: 'admin@college.edu',
        name: 'Dr. Arthur Vance (Dean)'
      };
    }
    try {
      return JSON.parse(raw);
    } catch {
      return {
        role: 'admin',
        email: 'admin@college.edu',
        name: 'Dr. Arthur Vance (Dean)'
      };
    }
  }

  public setSession(session: UserSession) {
    localStorage.setItem(STORAGE_KEYS.SESSION, JSON.stringify(session));
    this.notify();
  }

  public logout() {
    localStorage.removeItem(STORAGE_KEYS.SESSION);
    this.notify();
  }

  // --- Requests CRUD ---
  public getRequests(): InformationRequest[] {
    const raw = localStorage.getItem(STORAGE_KEYS.REQUESTS);
    if (!raw) return [];
    try {
      return JSON.parse(raw);
    } catch {
      return [];
    }
  }

  public getRequestById(id: string): InformationRequest | undefined {
    return this.getRequests().find(r => r.id === id);
  }

  public setRequests(requests: InformationRequest[]) {
    localStorage.setItem(STORAGE_KEYS.REQUESTS, JSON.stringify(requests));
    this.notify();
  }

  /**
   * Synchronizes requests from the Java Servlet backend (Tomcat + MySQL).
   */
  public async syncRequestsFromBackend(): Promise<InformationRequest[]> {
    try {
      const session = this.getSession();
      await apiClient.ensureAuthenticated(session.role === 'admin' ? 'admin' : 'student');
      const liveRequests = await apiClient.getRequests();
      if (Array.isArray(liveRequests) && liveRequests.length > 0) {
        this.setRequests(liveRequests);
        return liveRequests;
      }
    } catch (err) {
      console.warn('Could not sync requests from backend:', err);
    }
    return this.getRequests();
  }

  public saveRequest(request: InformationRequest) {
    const list = this.getRequests();
    const index = list.findIndex(r => r.id === request.id);
    if (index >= 0) {
      list[index] = request;
    } else {
      list.unshift(request);
      // Auto-assign to eligible students
      this.autoAssignRequestToStudents(request);
    }
    localStorage.setItem(STORAGE_KEYS.REQUESTS, JSON.stringify(list));
    this.notify();
  }

  public deleteRequest(id: string) {
    const list = this.getRequests().filter(r => r.id !== id);
    localStorage.setItem(STORAGE_KEYS.REQUESTS, JSON.stringify(list));
    // Also remove orphaned submissions
    const subs = this.getSubmissions().filter(s => s.requestId !== id);
    localStorage.setItem(STORAGE_KEYS.SUBMISSIONS, JSON.stringify(subs));
    this.notify();
  }

  public updateRequestStatus(id: string, status: 'Draft' | 'Published' | 'Closed') {
    const list = this.getRequests();
    const req = list.find(r => r.id === id);
    if (req) {
      req.status = status;
      localStorage.setItem(STORAGE_KEYS.REQUESTS, JSON.stringify(list));
      this.notify();
    }
  }

  private autoAssignRequestToStudents(request: InformationRequest) {
    if (request.status !== 'Published') return;
    const students = this.getStudents();
    const submissions = this.getSubmissions();

    students.forEach(student => {
      // Check department matching
      const deptMatches = request.department === 'All' || request.department === student.department;
      const yearMatches = request.academicYear === 'All' || request.academicYear === student.year;

      if (deptMatches && yearMatches) {
        const existing = submissions.find(s => s.requestId === request.id && s.studentId === student.id);
        if (!existing) {
          submissions.push({
            id: 'sub-' + Date.now() + '-' + Math.random().toString(36).substring(2, 6),
            requestId: request.id,
            studentId: student.id,
            status: 'Pending',
            answers: {}
          });
        }
      }
    });
    localStorage.setItem(STORAGE_KEYS.SUBMISSIONS, JSON.stringify(submissions));
  }

  // --- Students ---
  public getStudents(): Student[] {
    const raw = localStorage.getItem(STORAGE_KEYS.STUDENTS);
    if (!raw) return [];
    try {
      return JSON.parse(raw);
    } catch {
      return [];
    }
  }

  public getStudentById(id: string): Student | undefined {
    if (!id) return undefined;
    return this.getStudents().find(s =>
      s.id === id ||
      s.id === `stud-${id}` ||
      id === `stud-${s.id}` ||
      String((s as any).studentId || '') === id ||
      s.registerNumber?.toLowerCase() === id.toLowerCase()
    );
  }

  public updateStudentProfile(id: string, updates: Partial<Student>) {
    const list = this.getStudents();
    const idx = list.findIndex(s => s.id === id);
    if (idx >= 0) {
      list[idx] = { ...list[idx], ...updates };
      localStorage.setItem(STORAGE_KEYS.STUDENTS, JSON.stringify(list));
      this.notify();
    }
  }

  // --- Submissions ---
  public getSubmissions(): StudentSubmission[] {
    const raw = localStorage.getItem(STORAGE_KEYS.SUBMISSIONS);
    if (!raw) return [];
    try {
      return JSON.parse(raw);
    } catch {
      return [];
    }
  }

  public getSubmissionsForStudent(studentId: string): StudentSubmission[] {
    return this.getSubmissions().filter(s => s.studentId === studentId);
  }

  public getSubmissionsForRequest(requestId: string): StudentSubmission[] {
    return this.getSubmissions().filter(s => s.requestId === requestId);
  }

  public getSubmission(requestId: string, studentId: string): StudentSubmission | undefined {
    return this.getSubmissions().find(s => s.requestId === requestId && s.studentId === studentId);
  }

  public submitResponse(requestId: string, studentId: string, answers: Record<string, string>): StudentSubmission {
    const list = this.getSubmissions();
    const student = this.getStudentById(studentId);
    const regNo = student ? student.registerNumber : 'STU';
    const timestamp = new Date().toISOString();
    const receiptId = `REC-${new Date().getFullYear()}-${regNo}-${Math.floor(100 + Math.random() * 900)}`;

    const existingIdx = list.findIndex(s => s.requestId === requestId && s.studentId === studentId);
    let submission: StudentSubmission;

    if (existingIdx >= 0) {
      if (list[existingIdx].status === 'Completed') {
        console.warn('Form already completed; preserving existing submission and receipt:', list[existingIdx].receiptId);
        return list[existingIdx];
      }
      submission = {
        ...list[existingIdx],
        submittedAt: timestamp,
        status: 'Completed',
        answers,
        receiptId: list[existingIdx].receiptId || receiptId,
        verified: false
      };
      list[existingIdx] = submission;
    } else {
      submission = {
        id: 'sub-' + Date.now(),
        requestId,
        studentId,
        submittedAt: timestamp,
        status: 'Completed',
        answers,
        receiptId,
        verified: false
      };
      list.push(submission);
    }

    localStorage.setItem(STORAGE_KEYS.SUBMISSIONS, JSON.stringify(list));
    this.notify();
    return submission;
  }

  public saveDraftResponse(requestId: string, studentId: string, answers: Record<string, string>) {
    const list = this.getSubmissions();
    const existingIdx = list.findIndex(s => s.requestId === requestId && s.studentId === studentId);

    if (existingIdx >= 0) {
      list[existingIdx].answers = answers;
    } else {
      list.push({
        id: 'sub-draft-' + Date.now(),
        requestId,
        studentId,
        status: 'Pending',
        answers
      });
    }

    localStorage.setItem(STORAGE_KEYS.SUBMISSIONS, JSON.stringify(list));
    this.notify();
  }

  public setSubmissionVerified(id: string, verified: boolean) {
    const list = this.getSubmissions();
    const sub = list.find(s => s.id === id);
    if (sub) {
      sub.verified = verified;
      localStorage.setItem(STORAGE_KEYS.SUBMISSIONS, JSON.stringify(list));
      this.notify();
    }
  }

  // --- Reset to initial demo ---
  public resetToDefaults() {
    localStorage.setItem(STORAGE_KEYS.REQUESTS, JSON.stringify(INITIAL_REQUESTS));
    localStorage.setItem(STORAGE_KEYS.STUDENTS, JSON.stringify(INITIAL_STUDENTS));
    localStorage.setItem(STORAGE_KEYS.SUBMISSIONS, JSON.stringify(INITIAL_SUBMISSIONS));
    this.notify();
  }
}

export const store = new AppStore();
