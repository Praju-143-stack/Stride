package com.virtualrun.platform.community.dto;

import com.virtualrun.platform.community.ActivityCategory;

public record CategoryResponse(
        Long id,
        String code,
        String name,
        String description,
        Integer displayOrder
) {
    public static CategoryResponse from(ActivityCategory cat) {
        return new CategoryResponse(cat.getId(), cat.getCode(), cat.getName(), cat.getDescription(), cat.getDisplayOrder());
    }
}
