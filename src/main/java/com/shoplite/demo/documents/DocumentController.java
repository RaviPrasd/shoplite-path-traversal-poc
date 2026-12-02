package com.shoplite.demo.documents;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
public class DocumentController {

    private final DocumentStore store;

    public DocumentController(DocumentStore store) {
        this.store = store;
    }

    // Finding B1 (pre-login)
    @GetMapping("/public/invoice")
    public ResponseEntity<byte[]> sampleInvoice(@RequestParam String file) throws IOException {
        return store.openVulnerable(store.publicDir(), file);
    }

    // Finding B2 (post-login)
    @GetMapping("/account/invoice")
    public ResponseEntity<byte[]> myInvoice(@RequestParam String file) throws IOException {
        return store.openSecure(store.privateDir(), file);
    }
}
