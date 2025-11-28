package com.project.lms.modules.enrollment.application;

import com.project.lms.modules.communication.application.ConversationService;
import com.project.lms.modules.communication.application.SocketIOService;
import com.project.lms.modules.communication.api.dto.NotificationDto;
import com.project.lms.modules.communication.application.NotificationPublisher;
import com.project.lms.modules.course.domain.Course;
import com.project.lms.modules.course.domain.CourseRepository;
import com.project.lms.modules.course.domain.CourseStatus;
import com.project.lms.modules.enrollment.api.dto.EnrollmentPreviewResponse;
import com.project.lms.modules.enrollment.api.dto.EnrollmentRequest;
import com.project.lms.modules.enrollment.api.dto.EnrollmentResponse;
import com.project.lms.modules.enrollment.api.dto.UpdateEnrollmentStatusRequest;
import com.project.lms.modules.enrollment.domain.Enrollment;
import com.project.lms.modules.enrollment.domain.EnrollmentRepository;
import com.project.lms.modules.enrollment.mapper.EnrollmentMapper;
import com.project.lms.modules.progress.application.LearningProgressService;
import com.project.lms.modules.user.domain.User;
import com.project.lms.modules.user.domain.UserRepository;
import com.project.lms.modules.user.domain.UserRole;
import com.project.lms.shared.constants.ErrorCode;
import com.project.lms.shared.exceptions.AppException;
import com.project.lms.shared.utils.AuthenticationFacade;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.log4j.Log4j2;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@RequiredArgsConstructor
@Log4j2
public class EnrollmentService {

    EnrollmentRepository enrollmentRepository;
    CourseRepository courseRepository;
    UserRepository userRepository;
    EnrollmentMapper enrollmentMapper;
    AuthenticationFacade authenticationFacade;
    LearningProgressService learningProgressService;
    SocketIOService socketIOService;
    NotificationPublisher notificationPublisher;
    ConversationService conversationService;

    @Transactional
    public String requestEnrollment(EnrollmentRequest request) {
        log.info("Enrolling student {} in course {}", request.getStudentId(), request.getCourseId());

        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new AppException(ErrorCode.COURSE_NOT_FOUND));
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new AppException(ErrorCode.COURSE_NOT_PUBLISHED);
        }

        User student = userRepository.findById(request.getStudentId())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        User currentUser = authenticationFacade.getAuthenticatedUser();
        if (!currentUser.getId().equals(student.getId())) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        Optional<Enrollment> existingEnrollmentOpt = enrollmentRepository.findByCourseIdAndStudentId(request.getCourseId(), request.getStudentId());
        Enrollment enrollment;
        if (existingEnrollmentOpt.isPresent()) {
            enrollment = existingEnrollmentOpt.get();

            if (enrollment.getStatus() == Enrollment.Status.APPROVED) {
                throw new AppException(ErrorCode.ALREADY_ENROLLED);
            } else if (enrollment.getStatus() == Enrollment.Status.PENDING) {
                throw new AppException(ErrorCode.ENROLLMENT_ALREADY_PENDING);
            } else if (enrollment.getStatus() == Enrollment.Status.REJECTED) {
                enrollment.setStatus(Enrollment.Status.PENDING);
            }
        } else {
            enrollment = Enrollment.builder()
                    .course(course)
                    .student(student)
                    .status(Enrollment.Status.PENDING)
                    .build();
        }

        Enrollment savedEnrollment = enrollmentRepository.save(enrollment);
        log.info("Student {} enrolled in course {} with status PENDING", student.getId(), course.getId());

        // Send request notification to teacher
        NotificationDto notification = NotificationDto.builder()
                .receiverId(course.getTeacherId())
                .title("New Enrollment Request")
                .message("Student " + student.getFullName() + " has requested to enroll in your course: " + course.getTitle())
                .build();

        notificationPublisher.publish(notification);
        // Send real-time notification to teacher
        try {
            EnrollmentResponse enrollmentResponse = enrollmentMapper.toEnrollmentResponse(savedEnrollment);
            socketIOService.notifyEnrollmentRequest(course.getTeacherId(), enrollmentResponse);
            log.debug("✅ Sent enrollment notification to teacher ID: {}", course.getTeacherId());
        } catch (Exception e) {
            log.error("❌ Failed to send enrollment notification to teacher: {}", e.getMessage());
            // Don't fail the enrollment request if notification fails
        }

        return "Enrollment successful to course: " + course.getTitle();
    }

    @Transactional(readOnly = true)
    public Page<EnrollmentPreviewResponse> getMyEnrollments(Enrollment.Status status, int pageNumber, int pageSize) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        log.info("Getting enrollments for student {}", currentUser.getId());

        int page = pageNumber > 0 ? pageNumber - 1 : 0;
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by("createdAt").ascending());
        Page<Enrollment> enrollments = enrollmentRepository.findByStudentIdAndStatus(status, currentUser.getId(), pageable);
        return enrollments.map(enrollmentMapper::toEnrollmentPreviewResponse);
    }

    @Transactional
    public void cancelEnrollment(Long courseId) {
        log.info("Cancelling enrollment with courseId: {}", courseId);
        Long userId = authenticationFacade.getAuthenticatedUser().getId();
        Enrollment enrollment = enrollmentRepository.findByCourseIdAndStudentId(courseId, userId)
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));

        if (enrollment.getStatus() != Enrollment.Status.PENDING) {
            throw new AppException(ErrorCode.CONFLICT);
        }

        enrollmentRepository.delete(enrollment);
        log.info("Enrollment cancelled: {}", enrollment.getId());
    }

    private void verifyAdminOrCourseTeacher(Enrollment enrollment) {
        User currentUser = authenticationFacade.getAuthenticatedUser();
        boolean isAdmin = currentUser.getRole().getName().equals(UserRole.ADMIN.name());
        if (!isAdmin && !currentUser.getId().equals(enrollment.getCourse().getTeacherId())) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }

    @Transactional
    public String updateEnrollmentStatus(Long enrollmentId, UpdateEnrollmentStatusRequest request) {
        log.info("Updating enrollment {} status to {}", enrollmentId, request.getStatus());

        Enrollment enrollment = enrollmentRepository.findByIdWithCourseAndWithStudent(enrollmentId)
                .orElseThrow(() -> new AppException(ErrorCode.ENROLLMENT_NOT_FOUND));

        this.verifyAdminOrCourseTeacher(enrollment);

        if (enrollment.getStatus() != Enrollment.Status.PENDING) {
            log.warn("Enrollment {} is already processed with status: {}", enrollmentId, enrollment.getStatus());
            throw new AppException(ErrorCode.CONFLICT);
        }

        if (request.getStatus() == Enrollment.Status.PENDING) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        enrollment.setStatus(request.getStatus());
        Enrollment savedEnrollment = enrollmentRepository.save(enrollment);

//        Initialize progress tracking when enrollment is approved
        if (request.getStatus() == Enrollment.Status.APPROVED) {
//            log.info("Initializing progress tracking for approved enrollment: {}", enrollmentId);
//            learningProgressService.initializeProgressForEnrollment(enrollmentId);

            conversationService.createConversationWhenEnrolled(savedEnrollment.getStudent().getId());
        }

        String action = request.getStatus() == Enrollment.Status.APPROVED ? "approved" : "rejected";
        log.info("Enrollment processed successfully. [enrollmentId={}, studentId={}, newStatus={}]",
                savedEnrollment.getId(),
                savedEnrollment.getStudent().getId(),
                savedEnrollment.getStatus());

        // Send real-time notification to student
        try {
            EnrollmentResponse enrollmentResponse = enrollmentMapper.toEnrollmentResponse(savedEnrollment);
            socketIOService.notifyEnrollmentStatusUpdate(savedEnrollment.getStudent().getId(), enrollmentResponse);
            log.debug("✅ Sent enrollment status update to student ID: {}", savedEnrollment.getStudent().getId());
        } catch (Exception e) {
            log.error("❌ Failed to send enrollment status update to student: {}", e.getMessage());
            // Don't fail the status update if notification fails
        }

        return String.format("Enrollment %s has been successful for %s", action, savedEnrollment.getStudent().getEmail());
    }

    @Transactional(readOnly = true)
    public Page<EnrollmentResponse> searchCourseEnrollments(Long courseId, Enrollment.Status status, String studentName, int page, int size) {
        log.info("Searching enrollments for course: {} - status: {}, studentName: {}", courseId, status, studentName);

        User user = authenticationFacade.getAuthenticatedUser();
        Long filterTeacherId = null;

        if (UserRole.TEACHER.name().equals(user.getRole().getName())) {
            filterTeacherId = user.getId();

            if (courseId != null) {
                boolean isOwner = courseRepository.existsByIdAndTeacherId(courseId, filterTeacherId);
                if (!isOwner) {
                    log.warn("Teacher {} tried to access course {} which they do not own", user.getId(), courseId);
                    throw new AppException(ErrorCode.UNAUTHORIZED);
                }
            }
        } else if (!UserRole.ADMIN.name().equals(user.getRole().getName())) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        String searchName = (studentName == null || studentName.trim().isEmpty()) ? "" : studentName.trim();
        int pageNumber = Math.max(0, page - 1);
        Pageable pageable = PageRequest.of(pageNumber, size, Sort.by("createdAt").descending());

        Page<Enrollment> enrollmentPage = enrollmentRepository.searchEnrollments(status, courseId, searchName, filterTeacherId, pageable);

        log.info("Found {} enrollment(s) matching the criteria", enrollmentPage.getTotalElements());
        return enrollmentPage.map(enrollmentMapper::toEnrollmentResponse);
    }
}