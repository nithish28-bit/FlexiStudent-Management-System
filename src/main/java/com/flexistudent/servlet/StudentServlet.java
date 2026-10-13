package com.flexistudent.servlet;

import com.flexistudent.dto.UserDto;
import com.flexistudent.model.Student;
import com.flexistudent.model.User;
import com.flexistudent.service.StudentService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Servlet managing student profile lookups, self updates, and admin student directory.
 */
@WebServlet(name = "StudentServlet", urlPatterns = {"/api/students/*"})
public class StudentServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;
    private final StudentService studentService;

    public StudentServlet() {
        this.studentService = new StudentService();
    }

    public StudentServlet(StudentService studentService) {
        this.studentService = studentService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = getAuthenticatedUser(req);
        String path = req.getPathInfo();
        if (path == null) {
            path = "";
        }

        try {
            if ("/profile".equals(path)) {
                handleGetProfile(req, resp, currentUser);
            } else if ("".equals(path) || "/".equals(path) || "/directory".equals(path)) {
                handleGetDirectory(req, resp, currentUser);
            } else {
                sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Resource not found");
            }
        } catch (Exception e) {
            handleException(resp, e);
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User currentUser = getAuthenticatedUser(req);
        String path = req.getPathInfo();
        if (path == null) {
            path = "";
        }

        try {
            if ("/profile".equals(path)) {
                handleUpdateProfile(req, resp, currentUser);
            } else {
                sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Resource not found");
            }
        } catch (Exception e) {
            handleException(resp, e);
        }
    }

    private void handleGetProfile(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        Integer requestedStudentId = parseIdParameter(req, "studentId");
        Student student;

        if (requestedStudentId != null) {
            student = studentService.getStudentProfile(requestedStudentId, currentUser);
        } else {
            student = studentService.getStudentByUserId(currentUser.getUserId(), currentUser);
        }

        sendSuccess(resp, UserDto.fromUser(student));
    }

    private void handleGetDirectory(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        String department = req.getParameter("department");
        List<Student> list = studentService.getStudentsByDepartment(department, currentUser);
        List<UserDto> dtos = list.stream().map(UserDto::fromUser).toList();
        sendSuccess(resp, dtos);
    }

    private void handleUpdateProfile(HttpServletRequest req, HttpServletResponse resp, User currentUser) throws IOException {
        Student currentProfile = studentService.getStudentByUserId(currentUser.getUserId(), currentUser);
        Map<String, Object> body = parseJsonMap(req);

        if (body.containsKey("phoneNumber")) {
            currentProfile.setPhoneNumber((String) body.get("phoneNumber"));
        }
        if (body.containsKey("avatarColor")) {
            currentProfile.setAvatarColor((String) body.get("avatarColor"));
        }
        if (body.containsKey("section") && currentUser.isAdmin()) {
            currentProfile.setSection((String) body.get("section"));
        }

        boolean updated = studentService.updateStudentProfile(currentProfile, currentUser);
        if (updated) {
            sendSuccess(resp, "Profile updated successfully", UserDto.fromUser(currentProfile));
        } else {
            sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Failed to update profile");
        }
    }
}
