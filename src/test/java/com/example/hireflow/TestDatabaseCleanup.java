package com.example.hireflow;

import com.example.hireflow.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class TestDatabaseCleanup {

    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private ReportRepository reportRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private InterviewRepository interviewRepository;
    @Autowired private SavedJobRepository savedJobRepository;
    @Autowired private ApplicationStatusHistoryRepository applicationStatusHistoryRepository;
    @Autowired private ApplicationRepository applicationRepository;
    @Autowired private JobRepository jobRepository;
    @Autowired private SkillRepository skillRepository;
    @Autowired private JobCategoryRepository jobCategoryRepository;
    @Autowired private CompanyVerificationRepository companyVerificationRepository;
    @Autowired private CompanyRepository companyRepository;
    @Autowired private ApplicantCertificationRepository certificationRepository;
    @Autowired private ApplicantSkillRepository skillProfileRepository;
    @Autowired private ApplicantExperienceRepository experienceRepository;
    @Autowired private ApplicantEducationRepository educationRepository;
    @Autowired private ResumeRepository resumeRepository;
    @Autowired private ApplicantProfileRepository profileRepository;
    @Autowired private PasswordResetTokenRepository passwordResetTokenRepository;
    @Autowired private EmailVerificationTokenRepository emailVerificationTokenRepository;
    @Autowired private UserAuthAccountRepository userAuthAccountRepository;
    @Autowired private UserRepository userRepository;

    public void resetAll() {
        auditLogRepository.deleteAll();
        reportRepository.deleteAll();
        notificationRepository.deleteAll();
        interviewRepository.deleteAll();
        savedJobRepository.deleteAll();
        applicationStatusHistoryRepository.deleteAll();
        applicationRepository.deleteAll();
        jobRepository.deleteAll();
        skillRepository.deleteAll();
        jobCategoryRepository.deleteAll();
        companyVerificationRepository.deleteAll();
        companyRepository.deleteAll();
        certificationRepository.deleteAll();
        skillProfileRepository.deleteAll();
        experienceRepository.deleteAll();
        educationRepository.deleteAll();
        resumeRepository.deleteAll();
        profileRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        emailVerificationTokenRepository.deleteAll();
        userAuthAccountRepository.deleteAll();
        userRepository.deleteAll();
    }
}
