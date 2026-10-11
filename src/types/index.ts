export type FieldType = 'text' | 'textarea' | 'number' | 'email' | 'date' | 'url' | 'select';

export interface FormField {
  id: string;
  name: string; // Servlet parameter name, e.g. "cgpa_score"
  label: string;
  type: FieldType;
  placeholder: string;
  required: boolean;
  options?: string[]; // For 'select' dropdown
  helpText?: string;
}

export type RequestStatus = 'Draft' | 'Published' | 'Closed';

export interface InformationRequest {
  id: string;
  title: string;
  description: string;
  department: string;
  academicYear: string;
  targetGroup: string;
  category: 'Academic' | 'Placement' | 'Hostel' | 'Scholarship' | 'General';
  deadline: string; // YYYY-MM-DDTHH:MM
  status: RequestStatus;
  createdAt: string;
  fields: FormField[];
}

export interface Student {
  id: string;
  registerNumber: string;
  name: string;
  email: string;
  department: string;
  year: string;
  section: string;
  phone: string;
  cgpa: number;
  avatarColor: string;
  mentor: string;
}

export type SubmissionStatus = 'Completed' | 'Pending' | 'Overdue';

export interface StudentSubmission {
  id: string;
  requestId: string;
  studentId: string;
  submittedAt?: string;
  status: SubmissionStatus;
  answers: Record<string, string>;
  receiptId?: string;
  verified?: boolean;
}

export type UserRole = 'admin' | 'student';

export interface UserSession {
  role: UserRole;
  email: string;
  name: string;
  studentId?: string;
}
