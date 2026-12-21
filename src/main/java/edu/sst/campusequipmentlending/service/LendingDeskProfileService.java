package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email already exists: " + normalizedEmail);
        });

        LendingDeskProfile profile = new LendingDeskProfile();
        profile.setDeskName(request.deskName().trim());
        profile.setEmail(normalizedEmail);
        profile.setEquipmentSummary(request.equipmentSummary().trim());
        profile.setSupportedCategories(normalizeCategories(request.supportedCategories()));

        return toResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<LendingDeskProfileResponse> findAll() {
        return profileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public LendingDeskProfileResponse findById(Long id) {
        LendingDeskProfile profile = profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found: " + id));
        return toResponse(profile);
    }

    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        LendingDeskProfile profile = profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found: " + id));

        String normalizedEmail = request.email().trim();
        profileRepository.findByEmailIgnoreCase(normalizedEmail).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email already exists: " + normalizedEmail);
            }
        });

        profile.setDeskName(request.deskName().trim());
        profile.setEmail(normalizedEmail);
        profile.setEquipmentSummary(request.equipmentSummary().trim());
        profile.setSupportedCategories(normalizeCategories(request.supportedCategories()));

        return toResponse(profileRepository.save(profile));
    }

    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile profile = profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found: " + id));

        if (request.deskName() != null) {
            if (request.deskName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "deskName must not be blank");
            }
            profile.setDeskName(request.deskName().trim());
        }

        if (request.email() != null) {
            if (request.email().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email must not be blank");
            }
            String normalizedEmail = request.email().trim();
            profileRepository.findByEmailIgnoreCase(normalizedEmail).ifPresent(existing -> {
                if (!existing.getId().equals(id)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email already exists: " + normalizedEmail);
                }
            });
            profile.setEmail(normalizedEmail);
        }

        if (request.equipmentSummary() != null) {
            if (request.equipmentSummary().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "equipmentSummary must not be blank");
            }
            profile.setEquipmentSummary(request.equipmentSummary().trim());
        }

        if (request.supportedCategories() != null) {
            if (request.supportedCategories().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "supportedCategories must not be empty");
            }
            profile.setSupportedCategories(normalizeCategories(request.supportedCategories()));
        }

        return toResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<LendingDeskProfileResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag query parameter must not be blank");
        }
        return profileRepository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    private List<String> normalizeCategories(List<String> categories) {
        List<String> normalized = categories.stream()
                .map(String::trim)
                .filter(c -> !c.isEmpty())
                .distinct()
                .toList();
        if (normalized.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "supportedCategories must contain at least one non-blank category");
        }
        return normalized;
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
