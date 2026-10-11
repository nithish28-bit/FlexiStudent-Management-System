import { InformationRequest, Student, StudentSubmission } from '../types/index.ts';

export const INITIAL_STUDENTS: Student[] = [
  {
    id: 'stud-1',
    registerNumber: 'CS2023048',
    name: 'Aarav Sharma',
    email: 'aarav.cs23@college.edu',
    department: 'Computer Science & Engineering',
    year: '3rd Year',
    section: 'A',
    phone: '+91 98765 43210',
    cgpa: 8.84,
    avatarColor: 'bg-indigo-600',
    mentor: 'Dr. K. Ramanathan'
  },
  {
    id: 'stud-2',
    registerNumber: 'CS2023012',
    name: 'Priya Sundaram',
    email: 'priya.cs23@college.edu',
    department: 'Computer Science & Engineering',
    year: '3rd Year',
    section: 'A',
    phone: '+91 98765 43211',
    cgpa: 9.21,
    avatarColor: 'bg-emerald-600',
    mentor: 'Dr. K. Ramanathan'
  },
  {
    id: 'stud-3',
    registerNumber: 'IT2023024',
    name: 'Rohan Deshmukh',
    email: 'rohan.it23@college.edu',
    department: 'Information Technology',
    year: '3rd Year',
    section: 'B',
    phone: '+91 98765 43212',
    cgpa: 7.95,
    avatarColor: 'bg-sky-600',
    mentor: 'Prof. S. Meenakshi'
  },
  {
    id: 'stud-4',
    registerNumber: 'EC2022019',
    name: 'Ananya Iyer',
    email: 'ananya.ec22@college.edu',
    department: 'Electronics & Communication',
    year: '4th Year',
    section: 'A',
    phone: '+91 98765 43213',
    cgpa: 8.62,
    avatarColor: 'bg-amber-600',
    mentor: 'Dr. V. Chandran'
  },
  {
    id: 'stud-5',
    registerNumber: 'ME2022031',
    name: 'Karthik Raja',
    email: 'karthik.me22@college.edu',
    department: 'Mechanical Engineering',
    year: '4th Year',
    section: 'B',
    phone: '+91 98765 43214',
    cgpa: 8.10,
    avatarColor: 'bg-rose-600',
    mentor: 'Prof. M. Balaji'
  },
  {
    id: 'stud-6',
    registerNumber: 'CS2024009',
    name: 'Sneha Patel',
    email: 'sneha.cs24@college.edu',
    department: 'Computer Science & Engineering',
    year: '2nd Year',
    section: 'A',
    phone: '+91 98765 43215',
    cgpa: 8.90,
    avatarColor: 'bg-purple-600',
    mentor: 'Dr. G. Lakshmi'
  },
  {
    id: 'stud-7',
    registerNumber: 'IT2024033',
    name: 'Vikramaditya Verma',
    email: 'vikram.it24@college.edu',
    department: 'Information Technology',
    year: '2nd Year',
    section: 'A',
    phone: '+91 98765 43216',
    cgpa: 7.82,
    avatarColor: 'bg-teal-600',
    mentor: 'Prof. S. Meenakshi'
  },
  {
    id: 'stud-8',
    registerNumber: 'EC2023055',
    name: 'Divya Nambiar',
    email: 'divya.ec23@college.edu',
    department: 'Electronics & Communication',
    year: '3rd Year',
    section: 'B',
    phone: '+91 98765 43217',
    cgpa: 9.05,
    avatarColor: 'bg-pink-600',
    mentor: 'Dr. V. Chandran'
  }
];

export const INITIAL_REQUESTS: InformationRequest[] = [
  {
    id: 'req-1',
    title: 'Final Year Campus Placement Track & Domain Preference 2026',
    description: 'Provide your primary job role preferences, target companies tier, and technical portfolio links for placement cell coordination.',
    department: 'Computer Science & Engineering',
    academicYear: '3rd Year',
    targetGroup: 'Placement Eligible',
    category: 'Placement',
    deadline: '2026-10-25T23:59',
    status: 'Published',
    createdAt: '2026-10-01T10:00',
    fields: [
      {
        id: 'fld-1',
        name: 'preferred_domain',
        label: 'Primary Career Track / Domain',
        type: 'select',
        placeholder: 'Select preferred domain',
        required: true,
        options: [
          'Full Stack Web Development',
          'Cloud Architecture & DevOps',
          'Data Science & Machine Learning',
          'Cybersecurity & Network Defense',
          'Embedded Systems & IoT'
        ],
        helpText: 'Select the specialization you wish to sit for in campus drives'
      },
      {
        id: 'fld-2',
        name: 'linkedin_url',
        label: 'LinkedIn Profile URL',
        type: 'url',
        placeholder: 'https://www.linkedin.com/in/yourprofile',
        required: true,
        helpText: 'Must be public and up-to-date'
      },
      {
        id: 'fld-3',
        name: 'github_portfolio',
        label: 'GitHub / Portfolio URL',
        type: 'url',
        placeholder: 'https://github.com/yourhandle',
        required: false,
        helpText: 'Include open source projects or code repositories'
      },
      {
        id: 'fld-4',
        name: 'current_cgpa',
        label: 'Current Cumulative CGPA (up to Sem 5)',
        type: 'number',
        placeholder: 'e.g. 8.84',
        required: true,
        helpText: 'Scale of 10.0'
      },
      {
        id: 'fld-5',
        name: 'willing_to_relocate',
        label: 'Willingness to Relocate Outside State',
        type: 'select',
        placeholder: 'Select option',
        required: true,
        options: ['Yes, anywhere in India & Abroad', 'Yes, Metro Cities only', 'No, Home State only']
      },
      {
        id: 'fld-6',
        name: 'career_statement',
        label: 'Brief Career Summary (Under 100 words)',
        type: 'textarea',
        placeholder: 'Describe your core technical strengths, capstone projects, and career aspirations...',
        required: true
      }
    ]
  },
  {
    id: 'req-2',
    title: 'Summer Industry Internship Verification & Completion Report',
    description: 'Submit your 6-week summer internship company name, mentor contact, stipend details, and verified completion date for academic credit sanction.',
    department: 'All',
    academicYear: 'All',
    targetGroup: 'All Eligible',
    category: 'Academic',
    deadline: '2026-10-18T18:00',
    status: 'Published',
    createdAt: '2026-09-28T09:30',
    fields: [
      {
        id: 'fld-201',
        name: 'company_name',
        label: 'Organization / Company Name',
        type: 'text',
        placeholder: 'e.g. Infosys Labs, Bengaluru',
        required: true
      },
      {
        id: 'fld-202',
        name: 'mentor_email',
        label: 'Industry Mentor Official Email',
        type: 'email',
        placeholder: 'mentor@company.com',
        required: true,
        helpText: 'Official company domain email only'
      },
      {
        id: 'fld-203',
        name: 'start_date',
        label: 'Internship Start Date',
        type: 'date',
        placeholder: '',
        required: true
      },
      {
        id: 'fld-204',
        name: 'end_date',
        label: 'Internship Completion Date',
        type: 'date',
        placeholder: '',
        required: true
      },
      {
        id: 'fld-205',
        name: 'monthly_stipend',
        label: 'Monthly Stipend Amount (INR)',
        type: 'number',
        placeholder: 'e.g. 25000 (enter 0 if unpaid)',
        required: true
      },
      {
        id: 'fld-206',
        name: 'report_link',
        label: 'Internship Project Report Google Drive URL',
        type: 'url',
        placeholder: 'https://drive.google.com/...',
        required: true,
        helpText: 'Ensure link viewing access is granted to college faculty'
      }
    ]
  },
  {
    id: 'req-3',
    title: 'Even Semester Hostel Accommodation & Dietary Choice 2026',
    description: 'Hostel block allocation, room sharing preferences, emergency guardian details, and mess caterer meal plan selection for the upcoming semester.',
    department: 'All',
    academicYear: '3rd Year',
    targetGroup: 'Hostelers',
    category: 'Hostel',
    deadline: '2026-10-14T17:00',
    status: 'Published',
    createdAt: '2026-10-02T14:15',
    fields: [
      {
        id: 'fld-301',
        name: 'room_type',
        label: 'Room Occupancy Preference',
        type: 'select',
        placeholder: 'Choose room type',
        required: true,
        options: ['Double Sharing (AC)', 'Double Sharing (Non-AC)', 'Triple Sharing (Non-AC)', 'Four Bedded Room']
      },
      {
        id: 'fld-302',
        name: 'dietary_choice',
        label: 'Mess Catering Food Preference',
        type: 'select',
        placeholder: 'Choose meal plan',
        required: true,
        options: ['South Indian Vegetarian', 'North Indian Vegetarian', 'Non-Vegetarian (Special)', 'Jain Dietary Prep']
      },
      {
        id: 'fld-303',
        name: 'emergency_contact',
        label: 'Emergency Parent/Guardian Mobile Number',
        type: 'text',
        placeholder: '+91 98XXXXXXXX',
        required: true
      },
      {
        id: 'fld-304',
        name: 'medical_notes',
        label: 'Medical Allergies or Special Health Requirements',
        type: 'textarea',
        placeholder: 'Mention allergies, prescription drugs, or dietary constraints if any...',
        required: false
      }
    ]
  },
  {
    id: 'req-4',
    title: 'Annual Inter-College Technical Symposium Paper Submission',
    description: 'Submit your research paper abstract, co-author names, and domain track for presentation at FlexiTech 2026.',
    department: 'Computer Science & Engineering',
    academicYear: 'All',
    targetGroup: 'All Eligible',
    category: 'Academic',
    deadline: '2026-10-08T23:59',
    status: 'Closed',
    createdAt: '2026-09-15T11:00',
    fields: [
      {
        id: 'fld-401',
        name: 'paper_title',
        label: 'Research Paper Title',
        type: 'text',
        placeholder: 'Enter full title',
        required: true
      },
      {
        id: 'fld-402',
        name: 'abstract',
        label: 'Paper Abstract (Max 300 words)',
        type: 'textarea',
        placeholder: 'Enter abstract summary...',
        required: true
      }
    ]
  },
  {
    id: 'req-5',
    title: 'Merit-Cum-Means Tuition Fee Scholarship Audit 2026',
    description: 'Draft application for government and institutional tuition assistance verification.',
    department: 'All',
    academicYear: 'All',
    targetGroup: 'Selected Students',
    category: 'Scholarship',
    deadline: '2026-11-05T17:00',
    status: 'Draft',
    createdAt: '2026-10-09T16:00',
    fields: [
      {
        id: 'fld-501',
        name: 'annual_income',
        label: 'Family Annual Gross Income (INR)',
        type: 'number',
        placeholder: 'e.g. 350000',
        required: true
      },
      {
        id: 'fld-502',
        name: 'income_certificate_no',
        label: 'Tahsildar Income Certificate Registration Number',
        type: 'text',
        placeholder: 'REV/2026/XXXX',
        required: true
      }
    ]
  }
];

export const INITIAL_SUBMISSIONS: StudentSubmission[] = [
  {
    id: 'sub-1',
    requestId: 'req-1',
    studentId: 'stud-1', // Aarav Sharma
    submittedAt: '2026-10-05T14:32:10',
    status: 'Completed',
    receiptId: 'REC-2026-CS048-001',
    verified: true,
    answers: {
      preferred_domain: 'Full Stack Web Development',
      linkedin_url: 'https://www.linkedin.com/in/aarav-sharma-cs',
      github_portfolio: 'https://github.com/aaravsharma-dev',
      current_cgpa: '8.84',
      willing_to_relocate: 'Yes, anywhere in India & Abroad',
      career_statement: 'Enthusiastic full stack developer with experience in React, Java Spring Boot, and cloud architecture. Built responsive campus portals and microservices.'
    }
  },
  {
    id: 'sub-2',
    requestId: 'req-1',
    studentId: 'stud-2', // Priya Sundaram
    submittedAt: '2026-10-06T11:20:45',
    status: 'Completed',
    receiptId: 'REC-2026-CS012-002',
    verified: true,
    answers: {
      preferred_domain: 'Data Science & Machine Learning',
      linkedin_url: 'https://www.linkedin.com/in/priya-sundaram',
      github_portfolio: 'https://github.com/priyasun-ai',
      current_cgpa: '9.21',
      willing_to_relocate: 'Yes, Metro Cities only',
      career_statement: 'Published research in transformer models and predictive healthcare analytics. Eager to join AI research labs or analytics consulting teams.'
    }
  },
  {
    id: 'sub-3',
    requestId: 'req-2',
    studentId: 'stud-1', // Aarav Sharma
    submittedAt: '2026-10-03T16:15:00',
    status: 'Completed',
    receiptId: 'REC-2026-CS048-003',
    verified: true,
    answers: {
      company_name: 'Zoho Corporation, Chennai',
      mentor_email: 'ramesh.k@zohocorp.com',
      start_date: '2026-06-01',
      end_date: '2026-07-15',
      monthly_stipend: '30000',
      report_link: 'https://drive.google.com/file/d/1A8zB7xY_ZohoReport/view'
    }
  },
  {
    id: 'sub-4',
    requestId: 'req-3',
    studentId: 'stud-1', // Aarav Sharma
    status: 'Pending',
    answers: {}
  },
  {
    id: 'sub-5',
    requestId: 'req-2',
    studentId: 'stud-3', // Rohan Deshmukh
    submittedAt: '2026-10-04T09:40:12',
    status: 'Completed',
    receiptId: 'REC-2026-IT024-004',
    verified: false,
    answers: {
      company_name: 'TCS Innovation Lab, Pune',
      mentor_email: 'sunil.deshpande@tcs.com',
      start_date: '2026-06-10',
      end_date: '2026-07-22',
      monthly_stipend: '22000',
      report_link: 'https://drive.google.com/file/d/2TCS_PuneReport/view'
    }
  },
  {
    id: 'sub-6',
    requestId: 'req-3',
    studentId: 'stud-2', // Priya Sundaram
    status: 'Pending',
    answers: {}
  },
  {
    id: 'sub-7',
    requestId: 'req-2',
    studentId: 'stud-4', // Ananya Iyer
    submittedAt: '2026-10-02T17:50:33',
    status: 'Completed',
    receiptId: 'REC-2026-EC019-005',
    verified: true,
    answers: {
      company_name: 'Texas Instruments India, Bengaluru',
      mentor_email: 'deepak.rao@ti.com',
      start_date: '2026-05-15',
      end_date: '2026-07-05',
      monthly_stipend: '45000',
      report_link: 'https://drive.google.com/file/d/3TI_DSPReport/view'
    }
  },
  {
    id: 'sub-8',
    requestId: 'req-4',
    studentId: 'stud-5', // Karthik Raja
    status: 'Overdue',
    answers: {}
  },
  {
    id: 'sub-9',
    requestId: 'req-4',
    studentId: 'stud-6', // Sneha Patel
    submittedAt: '2026-10-07T12:00:00',
    status: 'Completed',
    receiptId: 'REC-2026-CS009-006',
    verified: true,
    answers: {
      paper_title: 'Hybrid Cryptography for Decentralized IoT Node Networks',
      abstract: 'This paper proposes an energy-efficient elliptic curve encryption scheme integrated with edge hardware nodes.'
    }
  }
];
