package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPageResponse;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.EquipmentItemNotFoundException;
import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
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
public class EquipmentItemService {

    private final EquipmentItemRepository itemRepository;
    private final LendingDeskProfileRepository profileRepository;

    public EquipmentItemService(EquipmentItemRepository itemRepository,
                                LendingDeskProfileRepository profileRepository) {
        this.itemRepository = itemRepository;
        this.profileRepository = profileRepository;
    }

    public EquipmentItemResponse create(EquipmentItemCreateRequest request) {
        LendingDeskProfile owner = profileRepository.findById(request.ownerId())
                .orElseThrow(() -> new LendingDeskProfileNotFoundException("Owner profile not found: " + request.ownerId()));

        EquipmentItem item = new EquipmentItem();
        item.setAssetName(validateLength(request.assetName(), "assetName", 2, 100));
        item.setDescription(validateLength(request.description(), "description", 5, 1000));
        item.setCategories(normalizeCategories(request.categories()));
        item.setOwner(owner);

        return toResponse(itemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse findAll(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        return toPageResponse(itemRepository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public EquipmentItemResponse findById(Long id) {
        EquipmentItem item = itemRepository.findById(id)
                .orElseThrow(() -> new EquipmentItemNotFoundException("Equipment item not found: " + id));
        return toResponse(item);
    }

    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        EquipmentItem item = itemRepository.findById(id)
                .orElseThrow(() -> new EquipmentItemNotFoundException("Equipment item not found: " + id));

        LendingDeskProfile owner = profileRepository.findById(request.ownerId())
                .orElseThrow(() -> new LendingDeskProfileNotFoundException("Owner profile not found: " + request.ownerId()));

        item.setAssetName(validateLength(request.assetName(), "assetName", 2, 100));
        item.setDescription(validateLength(request.description(), "description", 5, 1000));
        item.setCategories(normalizeCategories(request.categories()));
        item.setOwner(owner);

        return toResponse(itemRepository.save(item));
    }

    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem item = itemRepository.findById(id)
                .orElseThrow(() -> new EquipmentItemNotFoundException("Equipment item not found: " + id));

        if (request.assetName() != null) {
            item.setAssetName(validateLength(request.assetName(), "assetName", 2, 100));
        }

        if (request.description() != null) {
            item.setDescription(validateLength(request.description(), "description", 5, 1000));
        }

        if (request.categories() != null) {
            item.setCategories(normalizeCategories(request.categories()));
        }

        if (request.ownerId() != null) {
            LendingDeskProfile owner = profileRepository.findById(request.ownerId())
                    .orElseThrow(() -> new LendingDeskProfileNotFoundException("Owner profile not found: " + request.ownerId()));
            item.setOwner(owner);
        }

        return toResponse(itemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse searchByTag(String tag, int page, int size) {
        String normalizedTag = validateLength(tag, "tag", 1, 40);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        return toPageResponse(itemRepository.findDistinctByTag(normalizedTag, pageable));
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse findByOwnerId(Long ownerId, int page, int size) {
        if (!profileRepository.existsById(ownerId)) {
            throw new LendingDeskProfileNotFoundException("Owner profile not found: " + ownerId);
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        return toPageResponse(itemRepository.findByOwner_Id(ownerId, pageable));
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
            throw new InvalidRequestException("categories must contain at most 10 tags");
        }
        return categories.stream()
                .map(c -> validateLength(c, "category", 1, 40))
                .distinct()
                .toList();
    }

    private EquipmentItemPageResponse toPageResponse(Page<EquipmentItem> pageResult) {
        List<EquipmentItemResponse> content = pageResult.getContent().stream()
                .map(this::toResponse)
                .toList();
        return new EquipmentItemPageResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                pageResult.isFirst(),
                pageResult.isLast()
        );
    }

    private EquipmentItemResponse toResponse(EquipmentItem item) {
        return new EquipmentItemResponse(
                item.getId(),
                item.getAssetName(),
                item.getDescription(),
                List.copyOf(item.getCategories()),
                item.getOwner().getId()
        );
    }
}
