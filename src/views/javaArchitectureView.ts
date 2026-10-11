// JSP, Servlet & JDBC Architecture Guide for Java OOP & DBMS Demonstration
import { closeModal } from '../ui/modal.ts';
import { ICONS } from '../ui/icons.ts';

export function showJavaArchitectureModal() {
  const container = document.getElementById('modal-container');
  if (!container) return;

  container.innerHTML = `
    <div class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/50 backdrop-blur-xs">
      <div class="bg-white rounded-xl shadow-2xl max-w-4xl w-full border border-slate-200 overflow-hidden flex flex-col max-h-[92vh]">
        
        <!-- Header -->
        <div class="px-6 py-4 border-b border-slate-200 flex items-center justify-between bg-slate-900 text-white">
          <div class="flex items-center gap-3">
            <div class="p-2 rounded-lg bg-indigo-500/20 text-indigo-400">
              ${ICONS.code}
            </div>
            <div>
              <h3 class="text-base font-bold tracking-tight">Java Servlets, JSP & MySQL Integration Blueprint</h3>
              <p class="text-xs text-slate-400">Demonstrating MVC Pattern, JDBC PreparedStatement, and JSTL Taglibs</p>
            </div>
          </div>
          <button id="java-modal-close" class="p-1.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition-colors cursor-pointer">
            ${ICONS.x}
          </button>
        </div>

        <!-- Navigation Tabs -->
        <div class="px-6 border-b border-slate-200 bg-slate-50 flex gap-4 text-xs font-semibold overflow-x-auto">
          <button class="java-tab-btn py-3 border-b-2 border-indigo-600 text-indigo-600 cursor-pointer whitespace-nowrap" data-tab="jsp">
            1. JSP Form Template (<c:forEach>)
          </button>
          <button class="java-tab-btn py-3 border-b-2 border-transparent text-slate-600 hover:text-slate-900 cursor-pointer whitespace-nowrap" data-tab="servlet">
            2. SubmitResponseServlet.java
          </button>
          <button class="java-tab-btn py-3 border-b-2 border-transparent text-slate-600 hover:text-slate-900 cursor-pointer whitespace-nowrap" data-tab="dao">
            3. ResponseDAO.java (JDBC & OOP)
          </button>
          <button class="java-tab-btn py-3 border-b-2 border-transparent text-slate-600 hover:text-slate-900 cursor-pointer whitespace-nowrap" data-tab="sql">
            4. MySQL Relational Schema
          </button>
        </div>

        <!-- Content Area -->
        <div class="p-6 overflow-y-auto space-y-4 font-mono text-xs text-slate-800 bg-slate-50/50 flex-1">
          
          <!-- TAB 1: JSP -->
          <div id="tab-content-jsp" class="space-y-3">
            <div class="text-slate-600 font-sans text-xs mb-2">
              <strong>JSP Form Structure:</strong> The dynamic form fields created in the Admin Form Builder render using JSTL tags. Each dynamic field input tag uses <code class="bg-slate-200 px-1 py-0.5 rounded">name="\${field.fieldName}"</code> so the Servlet easily retrieves it via <code class="bg-slate-200 px-1 py-0.5 rounded">request.getParameter()</code>.
            </div>
            <pre class="bg-slate-900 text-slate-100 p-4 rounded-lg overflow-x-auto leading-relaxed border border-slate-800"><code>&lt;%-- WebContent/views/dynamic-form.jsp --%&gt;
&lt;%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%&gt;
&lt;%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %&gt;

&lt;!DOCTYPE html&gt;
&lt;html&gt;
&lt;head&gt;
    &lt;title&gt;&lt;c:out value="\${requestDetails.title}"/&gt; | FlexiStudent&lt;/title&gt;
    &lt;link rel="stylesheet" href="assets/css/style.css"&gt;
&lt;/head&gt;
&lt;body&gt;
    &lt;div class="form-container"&gt;
        &lt;h2&gt;&lt;c:out value="\${requestDetails.title}"/&gt;&lt;/h2&gt;
        &lt;p&gt;&lt;c:out value="\${requestDetails.description}"/&gt;&lt;/p&gt;

        &lt;form action="SubmitResponseServlet" method="POST"&gt;
            &lt;input type="hidden" name="requestId" value="\${requestDetails.id}" /&gt;
            &lt;input type="hidden" name="studentId" value="\${sessionScope.user.id}" /&gt;

            &lt;c:forEach items="\${requestDetails.fields}" var="field"&gt;
                &lt;div class="form-group"&gt;
                    &lt;label for="\${field.name}"&gt;
                        &lt;c:out value="\${field.label}"/&gt;
                        &lt;c:if test="\${field.required}"&gt;&lt;span class="text-danger"&gt;*&lt;/span&gt;&lt;/c:if&gt;
                    &lt;/label&gt;

                    &lt;c:choose&gt;
                        &lt;c:when test="\${field.type == 'textarea'}"&gt;
                            &lt;textarea name="\${field.name}" id="\${field.name}" 
                                      placeholder="\${field.placeholder}" 
                                      \${field.required ? 'required' : ''}&gt;&lt;/textarea&gt;
                        &lt;/c:when&gt;
                        &lt;c:when test="\${field.type == 'select'}"&gt;
                            &lt;select name="\${field.name}" id="\${field.name}" \${field.required ? 'required' : ''}&gt;
                                &lt;option value=""&gt;Select Option&lt;/option&gt;
                                &lt;c:forEach items="\${field.options}" var="opt"&gt;
                                    &lt;option value="\${opt}"&gt;&lt;c:out value="\${opt}"/&gt;&lt;/option&gt;
                                &lt;/c:forEach&gt;
                            &lt;/select&gt;
                        &lt;/c:when&gt;
                        &lt;c:otherwise&gt;
                            &lt;input type="\${field.type}" name="\${field.name}" id="\${field.name}" 
                                   placeholder="\${field.placeholder}" 
                                   \${field.required ? 'required' : ''} /&gt;
                        &lt;/c:otherwise&gt;
                    &lt;/c:choose&gt;
                &lt;/div&gt;
            &lt;/c:forEach&gt;

            &lt;button type="submit" class="btn btn-primary"&gt;Submit Response&lt;/button&gt;
        &lt;/form&gt;
    &lt;/div&gt;
&lt;/body&gt;
&lt;/html&gt;</code></pre>
          </div>

          <!-- TAB 2: SERVLET -->
          <div id="tab-content-servlet" class="space-y-3 hidden">
            <div class="text-slate-600 font-sans text-xs mb-2">
              <strong>Controller Layer:</strong> <code class="bg-slate-200 px-1 py-0.5 rounded">SubmitResponseServlet.java</code> extends <code class="bg-slate-200 px-1 py-0.5 rounded">HttpServlet</code>. Reads the dynamic parameters from the request, packages into an OOP Bean, and coordinates with the DAO.
            </div>
            <pre class="bg-slate-900 text-slate-100 p-4 rounded-lg overflow-x-auto leading-relaxed border border-slate-800"><code>package com.flexistudent.controller;

import java.io.IOException;
import java.util.*;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import com.flexistudent.dao.ResponseDAO;
import com.flexistudent.model.ResponseBean;

@WebServlet("/SubmitResponseServlet")
public class SubmitResponseServlet extends HttpServlet {
    private ResponseDAO responseDAO;

    @Override
    public void init() {
        this.responseDAO = new ResponseDAO();
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        String requestId = request.getParameter("requestId");
        String studentId = request.getParameter("studentId");

        // Read all dynamic parameter entries
        Map&lt;String, String&gt; formAnswers = new HashMap&lt;&gt;();
        Enumeration&lt;String&gt; parameterNames = request.getParameterNames();

        while (parameterNames.hasMoreElements()) {
            String param = parameterNames.nextElement();
            if (!param.equals("requestId") && !param.equals("studentId")) {
                formAnswers.put(param, request.getParameter(param));
            }
        }

        // Encapsulate in OOP model
        ResponseBean responseBean = new ResponseBean();
        responseBean.setRequestId(requestId);
        responseBean.setStudentId(studentId);
        responseBean.setAnswers(formAnswers);
        responseBean.setReceiptId("REC-" + System.currentTimeMillis());

        boolean isSaved = responseDAO.saveStudentResponse(responseBean);

        if (isSaved) {
            request.getSession().setAttribute("flashMessage", "Response submitted successfully!");
            response.sendRedirect("StudentDashboardServlet?receipt=" + responseBean.getReceiptId());
        } else {
            request.setAttribute("errorMessage", "Database transaction failed. Please retry.");
            request.getRequestDispatcher("/views/error.jsp").forward(request, response);
        }
    }
}</code></pre>
          </div>

          <!-- TAB 3: DAO -->
          <div id="tab-content-dao" class="space-y-3 hidden">
            <div class="text-slate-600 font-sans text-xs mb-2">
              <strong>Data Access Object (DAO):</strong> Implements JDBC PreparedStatements with transaction rollback for ACID safety when writing dynamic responses.
            </div>
            <pre class="bg-slate-900 text-slate-100 p-4 rounded-lg overflow-x-auto leading-relaxed border border-slate-800"><code>package com.flexistudent.dao;

import java.sql.*;
import java.util.Map;
import com.flexistudent.model.ResponseBean;
import com.flexistudent.util.DBConnection;

public class ResponseDAO {

    public boolean saveStudentResponse(ResponseBean responseBean) {
        String insertSubmissionSql = 
            "INSERT INTO submissions (id, request_id, student_id, receipt_id, submitted_at, status) " +
            "VALUES (?, ?, ?, ?, NOW(), 'Completed') " +
            "ON DUPLICATE KEY UPDATE submitted_at = NOW(), status = 'Completed', receipt_id = ?";

        String insertValueSql = 
            "INSERT INTO response_values (submission_id, field_name, field_value) VALUES (?, ?, ?) " +
            "ON DUPLICATE KEY UPDATE field_value = ?";

        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false); // Begin ACID Transaction

            String subId = "sub_" + UUID.randomUUID().toString().substring(0, 8);

            // 1. Insert or update parent submission row
            try (PreparedStatement psSub = conn.prepareStatement(insertSubmissionSql)) {
                psSub.setString(1, subId);
                psSub.setString(2, responseBean.getRequestId());
                psSub.setString(3, responseBean.getStudentId());
                psSub.setString(4, responseBean.getReceiptId());
                psSub.setString(5, responseBean.getReceiptId());
                psSub.executeUpdate();
            }

            // 2. Insert key-value dynamic fields
            try (PreparedStatement psVal = conn.prepareStatement(insertValueSql)) {
                for (Map.Entry&lt;String, String&gt; entry : responseBean.getAnswers().entrySet()) {
                    psVal.setString(1, subId);
                    psVal.setString(2, entry.getKey());
                    psVal.setString(3, entry.getValue());
                    psVal.setString(4, entry.getValue());
                    psVal.addBatch();
                }
                psVal.executeBatch();
            }

            conn.commit(); // Commit Transaction
            return true;
        } catch (SQLException ex) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            ex.printStackTrace();
            return false;
        } finally {
            if (conn != null) {
                try { conn.close(); } catch (SQLException ignored) {}
            }
        }
    }
}</code></pre>
          </div>

          <!-- TAB 4: SQL SCHEMA -->
          <div id="tab-content-sql" class="space-y-3 hidden">
            <div class="text-slate-600 font-sans text-xs mb-2">
              <strong>Normalized MySQL Schema (DBMS):</strong> Relational design featuring foreign key constraints, indexes, and an Entity-Attribute-Value (EAV) style dynamic values table.
            </div>
            <pre class="bg-slate-900 text-slate-100 p-4 rounded-lg overflow-x-auto leading-relaxed border border-slate-800"><code>-- FlexiStudent MySQL Database Schema
CREATE DATABASE IF NOT EXISTS flexistudent_db;
USE flexistudent_db;

-- 1. Students Table
CREATE TABLE students (
    id VARCHAR(36) PRIMARY KEY,
    register_number VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    department VARCHAR(50) NOT NULL,
    academic_year VARCHAR(20) NOT NULL,
    section CHAR(2) NOT NULL,
    cgpa DECIMAL(3, 2),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Information Requests Master Table
CREATE TABLE information_requests (
    id VARCHAR(36) PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    target_department VARCHAR(50) DEFAULT 'All',
    target_academic_year VARCHAR(20) DEFAULT 'All',
    target_group VARCHAR(50) DEFAULT 'All Eligible',
    deadline DATETIME NOT NULL,
    status ENUM('Draft', 'Published', 'Closed') DEFAULT 'Draft',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 3. Dynamic Field Definitions Table (Form Builder schema)
CREATE TABLE form_fields (
    id VARCHAR(36) PRIMARY KEY,
    request_id VARCHAR(36) NOT NULL,
    field_name VARCHAR(60) NOT NULL,
    field_label VARCHAR(150) NOT NULL,
    field_type ENUM('text','textarea','number','email','date','url','select') NOT NULL,
    placeholder VARCHAR(150),
    is_required BOOLEAN DEFAULT FALSE,
    dropdown_options TEXT, -- JSON array or comma-separated options
    field_order INT DEFAULT 0,
    FOREIGN KEY (request_id) REFERENCES information_requests(id) ON DELETE CASCADE
);

-- 4. Submissions Master Table
CREATE TABLE submissions (
    id VARCHAR(36) PRIMARY KEY,
    request_id VARCHAR(36) NOT NULL,
    student_id VARCHAR(36) NOT NULL,
    receipt_id VARCHAR(50) UNIQUE,
    status ENUM('Pending', 'Completed', 'Overdue') DEFAULT 'Pending',
    submitted_at DATETIME,
    verified BOOLEAN DEFAULT FALSE,
    FOREIGN KEY (request_id) REFERENCES information_requests(id) ON DELETE CASCADE,
    FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    UNIQUE KEY unique_req_student (request_id, student_id)
);

-- 5. Submission Values (Dynamic Key-Value Storage)
CREATE TABLE response_values (
    id INT AUTO_INCREMENT PRIMARY KEY,
    submission_id VARCHAR(36) NOT NULL,
    field_name VARCHAR(60) NOT NULL,
    field_value TEXT,
    FOREIGN KEY (submission_id) REFERENCES submissions(id) ON DELETE CASCADE,
    UNIQUE KEY unique_sub_field (submission_id, field_name)
);</code></pre>
          </div>

        </div>

        <!-- Footer -->
        <div class="px-6 py-4 border-t border-slate-200 bg-white flex items-center justify-between">
          <span class="text-xs text-slate-500 font-sans">
            Ready for Apache Tomcat 10+, Java SE 17/21, Servlet API 6.0, MySQL Connector/J.
          </span>
          <button id="java-modal-done" class="px-4 py-2 text-xs font-semibold text-white bg-slate-900 rounded-lg hover:bg-slate-800 transition-colors cursor-pointer">
            Got it
          </button>
        </div>

      </div>
    </div>
  `;

  document.getElementById('java-modal-close')?.addEventListener('click', closeModal);
  document.getElementById('java-modal-done')?.addEventListener('click', closeModal);

  // Tab switching logic
  const tabBtns = container.querySelectorAll('.java-tab-btn');
  const tabContents = {
    jsp: container.querySelector('#tab-content-jsp'),
    servlet: container.querySelector('#tab-content-servlet'),
    dao: container.querySelector('#tab-content-dao'),
    sql: container.querySelector('#tab-content-sql')
  };

  tabBtns.forEach(btn => {
    btn.addEventListener('click', () => {
      const target = (btn as HTMLElement).dataset.tab as keyof typeof tabContents;
      tabBtns.forEach(b => {
        b.classList.remove('border-indigo-600', 'text-indigo-600');
        b.classList.add('border-transparent', 'text-slate-600');
      });
      btn.classList.remove('border-transparent', 'text-slate-600');
      btn.classList.add('border-indigo-600', 'text-indigo-600');

      Object.values(tabContents).forEach(c => c?.classList.add('hidden'));
      tabContents[target]?.classList.remove('hidden');
    });
  });
}
