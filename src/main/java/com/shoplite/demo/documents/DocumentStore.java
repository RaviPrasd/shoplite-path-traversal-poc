package com.shoplite.demo.documents;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;

@Component
public class DocumentStore {

    private final String root;

    public DocumentStore(@Value("${demo.storage.root:data}") String root) {
        this.root = root;
    }

    public String publicDir() {
        return root + "/invoices/public/";
    }

    public String privateDir() {
        return root + "/invoices/private/";
    }

    /**
     * Intentionally vulnerable teaching example. The canonical path is used for the actual
     * read, and is constrained to the overall demo data root. However, it is NOT constrained
     * to publicDir(), so ../private/<fixture> can cross from public to private fixtures.
     * This keeps the exercise contained to seeded demo data rather than arbitrary host files.
     */
    public ResponseEntity<byte[]> openVulnerable(String baseDir, String fileName) throws IOException {
        File base = new File(baseDir).getCanonicalFile();
        File file = new File(base, fileName).getCanonicalFile();
        File sandbox = new File(root).getCanonicalFile();

        if (!file.toPath().startsWith(sandbox.toPath())) {
            return forbidden(file);
        }
        return read(file, fileName);
    }

    /**
     * Secure counterpart. It follows the same canonicalize -> boundary-check -> read sequence,
     * but enforces the requested base directory as the boundary. The account interceptor also
     * requires an exact per-user filename before this method is reached.
     */
    public ResponseEntity<byte[]> openSecure(String baseDir, String fileName) throws IOException {
        File base = new File(baseDir).getCanonicalFile();
        File file = new File(base, fileName).getCanonicalFile();

        if (!file.toPath().startsWith(base.toPath())) {
            return forbidden(file);
        }
        return read(file, fileName);
    }

    private ResponseEntity<byte[]> forbidden(File file) throws IOException {
        String resolved = displayPath(file);
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .header("X-Demo-Resolved-Path", resolved)
                .contentType(MediaType.TEXT_PLAIN)
                .body("file outside permitted directory".getBytes(StandardCharsets.UTF_8));
    }

    private ResponseEntity<byte[]> read(File file, String fileName) throws IOException {
        String resolved = displayPath(file);
        if (!file.isFile()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .header("X-Demo-Resolved-Path", resolved)
                    .contentType(MediaType.TEXT_PLAIN)
                    .body("not found".getBytes(StandardCharsets.UTF_8));
        }

        // Read the canonicalized target, not the original user-controlled path.
        byte[] body = Files.readAllBytes(file.toPath());
        MediaType type = fileName.toLowerCase(Locale.ROOT).endsWith(".pdf")
                ? MediaType.APPLICATION_PDF
                : MediaType.TEXT_PLAIN;
        return ResponseEntity.ok()
                .header("X-Demo-Resolved-Path", resolved)
                .contentType(type)
                .body(body);
    }

    private String displayPath(File file) throws IOException {
        return file.getCanonicalPath().replaceAll("[^\\x20-\\x7E]", "?");
    }
}
