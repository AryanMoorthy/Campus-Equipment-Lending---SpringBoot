package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePageResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.DuplicateLendingDeskProfileEmailException;
import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class LendingDeskProfileService {

    private final LendingDeskProfileRepository profileRepository;

    public LendingDeskProfileService(LendingDeskProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        String normalizedEmail = request.email().trim();
        profileRepository.findByEmailIgnoreCase(normalizedEmail).ifPresent(existing -> {
            throw new DuplicateLendingDeskProfileEmailException("Contact email already exists: " + normalizedEmail);
        });

        LendingDeskProfile profile = new LendingDeskProfile();
        profile.setDeskName(validateLength(request.deskName(), "deskName", 2, 100));
        profile.setEmail(validateLength(normalizedEmail, "email", 1, 254));
        profile.setEquipmentSummary(validateLength(request.equipmentSummary(), "equipmentSummary", 5, 1000));
        profile.setSupportedCategories(normalizeCategories(request.supportedCategories()));

        return toResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public LendingDeskProfilePageResponse findAll(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        return toPageResponse(profileRepository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public LendingDeskProfileResponse findById(Long id) {
        LendingDeskProfile profile = profileRepository.findById(id)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException("Profile not found: " + id));
        return toResponse(profile);
    }

    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        LendingDeskProfile profile = profileRepository.findById(id)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException("Profile not found: " + id));

        String normalizedEmail = request.email().trim();
        profileRepository.findByEmailIgnoreCase(normalizedEmail).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateLendingDeskProfileEmailException("Contact email already exists: " + normalizedEmail);
            }
        });

        profile.setDeskName(validateLength(request.deskName(), "deskName", 2, 100));
        profile.setEmail(validateLength(normalizedEmail, "email", 1, 254));
        profile.setEquipmentSummary(validateLength(request.equipmentSummary(), "equipmentSummary", 5, 1000));
        profile.setSupportedCategories(normalizeCategories(request.supportedCategories()));

        return toResponse(profileRepository.save(profile));
    }

    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile profile = profileRepository.findById(id)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException("Profile not found: " + id));

        if (request.deskName() != null) {
            profile.setDeskName(validateLength(request.deskName(), "deskName", 2, 100));
        }

        if (request.email() != null) {
            String normalizedEmail = validateLength(request.email(), "email", 1, 254);
            profileRepository.findByEmailIgnoreCase(normalizedEmail).ifPresent(existing -> {
                if (!existing.getId().equals(id)) {
                    throw new DuplicateLendingDeskProfileEmailException("Contact email already exists: " + normalizedEmail);
                }
            });
            profile.setEmail(normalizedEmail);
        }

        if (request.equipmentSummary() != null) {
            profile.setEquipmentSummary(validateLength(request.equipmentSummary(), "equipmentSummary", 5, 1000));
        }

        if (request.supportedCategories() != null) {
            profile.setSupportedCategories(normalizeCategories(request.supportedCategories()));
        }

        return toResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public LendingDeskProfilePageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = validateLength(tag, "tag", 1, 40);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        return toPageResponse(profileRepository.findDistinctByTag(normalizedTag, pageable));
    }

    private String validateLength(String value, String fieldName, int min, int max) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException(fieldName + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new InvalidRequestException(fieldName + " must be between " + min + " and " + max + " characters");
        }
        return trimmed;
    }

    private List<String> normalizeCategories(List<String> categories) {
        if (categories.size() > 10) {
            throw new InvalidRequestException("supportedCategories must contain at most 10 tags");
        }
        return categories.stream()
                .map(c -> validateLength(c, "category", 1, 40))
                .distinct()
                .toList();
    }

    private LendingDeskProfilePageResponse toPageResponse(Page<LendingDeskProfile> pageResult) {
        List<LendingDeskProfileResponse> content = pageResult.getContent().stream()
                .map(this::toResponse)
                .toList();
        return new LendingDeskProfilePageResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                pageResult.isFirst(),
                pageResult.isLast()
        );
    }

    private LendingDeskProfileResponse toResponse(LendingDeskProfile profile) {
        return new LendingDeskProfileResponse(
                profile.getId(),
                profile.getDeskName(),
                profile.getEmail(),
                profile.getEquipmentSummary(),
                List.copyOf(profile.getSupportedCategories())
        );
    }
}
