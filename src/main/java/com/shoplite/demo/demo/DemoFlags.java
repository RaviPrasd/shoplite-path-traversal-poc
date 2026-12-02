package com.shoplite.demo.demo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Runtime switch used as a "kill switch" in the demo for Pair A. Models a real-world way a
 * precondition that a triage verdict depends on can change without touching the flagged code.
 */
@Component
public class DemoFlags {

    /** Legacy migration path: registration accepts a client-supplied account number. Off by default. */
    private final AtomicBoolean legacyAccountIdImport = new AtomicBoolean();

    private final boolean defaultLegacyAccountIdImport;

    public DemoFlags(@Value("${demo.flags.legacy-account-id-import:false}") boolean legacyAccountIdImport) {
        this.defaultLegacyAccountIdImport = legacyAccountIdImport;
        resetToDefaults();
    }

    public boolean isLegacyAccountIdImport() {
        return legacyAccountIdImport.get();
    }

    public void setLegacyAccountIdImport(boolean value) {
        legacyAccountIdImport.set(value);
    }

    public final void resetToDefaults() {
        legacyAccountIdImport.set(defaultLegacyAccountIdImport);
    }

    public Map<String, Object> snapshot() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("legacyAccountIdImport", isLegacyAccountIdImport());
        return m;
    }
}
