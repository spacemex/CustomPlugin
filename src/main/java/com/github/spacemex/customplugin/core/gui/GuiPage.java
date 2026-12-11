package com.github.spacemex.customplugin.core.gui;

import java.util.List;

public record GuiPage<T>(int index, int totalPages, List<T> entries) {

    public GuiPage {
        entries = List.copyOf(entries);
    }

    public static <T> GuiPage<T> of(List<T> entries, int requestedPage, int pageSize) {
        if (pageSize <= 0) {
            throw new IllegalArgumentException("Page size must be positive");
        }

        int totalPages = entries.isEmpty() ? 1 : 1 + (entries.size() - 1) / pageSize;
        int page = Math.max(0, Math.min(requestedPage, totalPages - 1));
        int start = page * pageSize;
        int end = start + Math.min(pageSize, entries.size() - start);

        return new GuiPage<>(page, totalPages, entries.subList(start, end));
    }

    public boolean hasPrevious() {
        return index > 0;
    }

    public boolean hasNext() {
        return index < totalPages - 1;
    }

    public int displayPage() {
        return index + 1;
    }
}