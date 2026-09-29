package com.example.hireflow.service;

import com.example.hireflow.dto.applicant.ApplicantProfileCreateRequest;
import com.example.hireflow.dto.applicant.ApplicantProfileResponse;
import com.example.hireflow.dto.applicant.ApplicantProfileUpdateRequest;
import com.example.hireflow.entity.ApplicantProfile;
import com.example.hireflow.entity.User;
import com.example.hireflow.entity.type.RoleType;
import com.example.hireflow.exception.BadRequestException;
import com.example.hireflow.exception.ResourceNotFoundException;
import com.example.hireflow.mapper.ApplicantProfileMapper;
import com.example.hireflow.repository.ApplicantProfileRepository;
import com.example.hireflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ApplicantService {

    private final ApplicantProfileRepository applicantProfileRepository;

    private final UserRepository userRepository;

    private final ApplicantProfileMapper applicantProfileMapper;

    public ApplicantProfileResponse createProfile(
            Long userId,
            ApplicantProfileCreateRequest request
    ) {

        User user = getApplicantUser(userId);

        if (applicantProfileRepository.existsByUserId(userId)) {

            throw new BadRequestException(
                    "Applicant profile already exists"
            );
        }

        ApplicantProfile profile =
                applicantProfileMapper.toEntity(
                        request,
                        user
                );

        ApplicantProfile savedProfile =
                applicantProfileRepository.save(profile);

        return applicantProfileMapper.toResponse(
                savedProfile
        );
    }

    @Transactional(readOnly = true)
    public ApplicantProfileResponse getMyProfile(
            Long userId
    ) {

        ApplicantProfile profile =
                applicantProfileRepository
                        .findByUserId(userId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Applicant profile not found"
                                )
                        );

        return applicantProfileMapper.toResponse(
                profile
        );
    }

    public ApplicantProfileResponse updateProfile(
            Long userId,
            ApplicantProfileUpdateRequest request
    ) {

        ApplicantProfile profile =
                applicantProfileRepository
                        .findByUserId(userId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Applicant profile not found"
                                )
                        );

        applicantProfileMapper.updateEntity(
                profile,
                request
        );

        ApplicantProfile updatedProfile =
                applicantProfileRepository.save(profile);

        return applicantProfileMapper.toResponse(
                updatedProfile
        );
    }

    public void deleteProfile(Long userId) {

        ApplicantProfile profile =
                applicantProfileRepository
                        .findByUserId(userId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Applicant profile not found"
                                )
                        );

        applicantProfileRepository.delete(profile);
    }

    private User getApplicantUser(Long userId) {

        User user =
                userRepository
                        .findById(userId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "User not found"
                                )
                        );

        if (user.getRole() != RoleType.APPLICANT) {

            throw new BadRequestException(
                    "Only applicants can have an applicant profile"
            );
        }

        return user;
    }
}