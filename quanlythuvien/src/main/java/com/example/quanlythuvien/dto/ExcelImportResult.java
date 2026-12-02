package com.example.quanlythuvien.dto;

import java.util.List;

public record ExcelImportResult(
        int totalRows,
        int createdCount,
        int updatedCount,
        int skippedCount,
        List<String> errors,
        List<String> importedCodes
) {
    public int successCount() {
        return createdCount + updatedCount;
    }
}
