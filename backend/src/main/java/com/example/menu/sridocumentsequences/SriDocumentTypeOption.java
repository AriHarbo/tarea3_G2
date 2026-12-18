package com.example.menu.sridocumentsequences;

/**
 * Read-only catalog item from public.sri_document_types.
 */
public record SriDocumentTypeOption(
        Long id,
        String code,
        String name
) {}