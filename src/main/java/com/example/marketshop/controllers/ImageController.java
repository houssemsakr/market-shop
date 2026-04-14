package com.example.marketshop.controllers;

import com.example.marketshop.services.StorageService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/images")
@CrossOrigin(origins = "http://localhost:4200")
public class ImageController {

    @Autowired
    private StorageService storageService;

    @GetMapping("/{filename:.+}")
    public ResponseEntity<Resource> getImage(@PathVariable String filename,
                                             HttpServletRequest request) {
        try {
            // Charger le fichier
            Resource resource = storageService.loadFile(filename);

            // Déterminer le type de contenu
            String contentType = determineContentType(filename, request);

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + resource.getFilename() + "\"")
                    .body(resource);

        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    private String determineContentType(String filename, HttpServletRequest request) {
        String contentType = null;

        // Essayer de déterminer par extension
        if (filename.endsWith(".jpg") || filename.endsWith(".jpeg")) {
            contentType = "image/jpeg";
        } else if (filename.endsWith(".png")) {
            contentType = "image/png";
        } else if (filename.endsWith(".gif")) {
            contentType = "image/gif";
        } else if (filename.endsWith(".pdf")) {
            contentType = "application/pdf";
        }

        // Fallback
        if (contentType == null) {
            contentType = request.getServletContext().getMimeType(filename);
            if (contentType == null) {
                contentType = "application/octet-stream";
            }
        }

        return contentType;
    }
}