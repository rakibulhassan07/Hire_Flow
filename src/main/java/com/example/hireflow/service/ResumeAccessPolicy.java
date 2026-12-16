package com.example.hireflow.service;

import com.example.hireflow.entity.Resume;
import com.example.hireflow.entity.type.RoleType;

/**
 * Extension point for resume download authorization.
 * Phase 2 permits owner + ADMIN; Phase 5 adds provider access for submitted applications.
 */
public interface ResumeAccessPolicy {

    boolean canDownload(Resume resume, Long requesterUserId, RoleType requesterRole);
}
