package com.ronveen.pipeline.category;

public class CategoryInUseException extends RuntimeException {

    public CategoryInUseException(Long categoryId) {
        super("Category %d cannot be deleted because it is still assigned to one or more articles."
                .formatted(categoryId));
    }
}
