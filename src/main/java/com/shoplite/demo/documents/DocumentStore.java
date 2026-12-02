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

    public ResponseEntity<byte[]> openVulnerable(String baseDir, String fileName) throws IOException {
        File base = new File(baseDir).getCanonicalFile();
        File file = new File(base, fileName).getCanonicalFile();
        File sandbox = new File(root).getCanonicalFile();

        if (!file.toPath().startsWith(sandbox.toPath())) {
            return forbidden(file);
        }

        return read(file, fileName);
    }

    public ResponseEntity<byte[]> openSecure(String baseDir, String fileName) throws IOException {
        File base = new File(baseDir).getCanonicalFile();
        File file = new File(base, fileName).getCanonicalFile();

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
