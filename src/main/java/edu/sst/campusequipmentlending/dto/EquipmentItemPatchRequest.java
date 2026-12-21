package edu.sst.campusequipmentlending.dto;

import java.util.List;

public record EquipmentItemPatchRequest(
        String assetName,
        String description,
        List<String> categories,
        Long ownerId
) {
}
