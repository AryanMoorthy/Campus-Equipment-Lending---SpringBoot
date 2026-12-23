package edu.sst.campusequipmentlending.dto;

import java.util.List;

public record EquipmentItemPageResponse(
        List<EquipmentItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
