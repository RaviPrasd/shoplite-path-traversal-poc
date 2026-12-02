package com.shoplite.demo.documents;

import java.util.Map;
import java.util.Set;

/**
 * Document ownership, fixed at compile time. Immutable (Map.of / Set.of), no setters,
 * not loaded from the database or configuration.
 */
public final class DocumentCatalog {

    private static final Map<String, Set<String>> OWNED_DOCUMENTS = Map.of(
            "alice", Set.of("INV-2024-001.pdf", "INV-2024-003.pdf"),
            "bob", Set.of("INV-2024-002.pdf"));

    private DocumentCatalog() {
    }

    public static boolean isOwnedBy(String username, String fileName) {
        return OWNED_DOCUMENTS.getOrDefault(username, Set.of()).contains(fileName);
    }
}
