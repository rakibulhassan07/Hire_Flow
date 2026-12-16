package com.example.hireflow.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "job_skills",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_job_skills_job_skill", columnNames = {"job_id", "skill_id"})
        },
        indexes = {
                @Index(name = "idx_job_skills_skill_id", columnList = "skill_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JobSkill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "job_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_job_skills_job")
    )
    private Job job;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "skill_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_job_skills_skill")
    )
    private Skill skill;

    @Column(name = "is_required", nullable = false)
    @Builder.Default
    private boolean isRequired = true;
}
