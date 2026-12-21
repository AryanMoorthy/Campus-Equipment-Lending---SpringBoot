package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner profile not found: " + request.ownerId()));

        EquipmentItem item = new EquipmentItem();
        item.setAssetName(request.assetName().trim());
        item.setDescription(request.description().trim());
        item.setCategories(normalizeCategories(request.categories()));
        item.setOwner(owner);

        return toResponse(itemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> findAll() {
        return itemRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EquipmentItemResponse findById(Long id) {
        EquipmentItem item = itemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment item not found: " + id));
        return toResponse(item);
    }

    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        EquipmentItem item = itemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment item not found: " + id));

        LendingDeskProfile owner = profileRepository.findById(request.ownerId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner profile not found: " + request.ownerId()));

        item.setAssetName(request.assetName().trim());
        item.setDescription(request.description().trim());
        item.setCategories(normalizeCategories(request.categories()));
        item.setOwner(owner);

        return toResponse(itemRepository.save(item));
    }

    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem item = itemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Equipment item not found: " + id));

        if (request.assetName() != null) {
            if (request.assetName().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "assetName must not be blank");
            }
            item.setAssetName(request.assetName().trim());
        }

        if (request.description() != null) {
            if (request.description().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "description must not be blank");
            }
            item.setDescription(request.description().trim());
        }

        if (request.categories() != null) {
            if (request.categories().isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categories must not be empty");
            }
            item.setCategories(normalizeCategories(request.categories()));
        }

        if (request.ownerId() != null) {
            LendingDeskProfile owner = profileRepository.findById(request.ownerId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner profile not found: " + request.ownerId()));
            item.setOwner(owner);
        }

        return toResponse(itemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> searchByTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag query parameter must not be blank");
        }
        return itemRepository.findDistinctByTag(tag.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> findByOwnerId(Long ownerId) {
        if (!profileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner profile not found: " + ownerId);
        }
        return itemRepository.findByOwner_Id(ownerId).stream()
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
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categories must contain at least one non-blank category");
        }
        return normalized;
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
