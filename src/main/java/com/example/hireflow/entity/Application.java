package com.example.hireflow.entity;

import com.example.hireflow.entity.type.ApplicationStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(
        name = "applications",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_applications_job_applicant", columnNames = {"job_id", "applicant_user_id"})
        },
        indexes = {
                @Index(name = "idx_applications_job_status", columnList = "job_id, status, applied_at DESC"),
                @Index(name = "idx_applications_applicant_applied", columnList = "applicant_user_id, applied_at DESC")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "job_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_applications_job")
    )
    private Job job;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "applicant_user_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_applications_applicant")
    )
    private User applicantUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "resume_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_applications_resume")
    )
    private Resume resume;

    @Column(name = "resume_filename_snapshot", nullable = false, length = 255)
    private String resumeFilenameSnapshot;

    @Column(name = "cover_letter", columnDefinition = "TEXT")
    private String coverLetter;

    @Column(name = "screening_answers_json", columnDefinition = "TEXT")
    private String screeningAnswersJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private ApplicationStatus status = ApplicationStatus.SUBMITTED;

    @Column(name = "provider_internal_notes", columnDefinition = "TEXT")
    private String providerInternalNotes;

    @Version
    @Column(nullable = false)
    @Builder.Default
    private Long version = 0L;

    @Column(name = "applied_at", nullable = false, updatable = false)
    private Instant appliedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "withdrawn_at")
    private Instant withdrawnAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        if (status == null) {
            status = ApplicationStatus.SUBMITTED;
        }
        if (appliedAt == null) {
            appliedAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
