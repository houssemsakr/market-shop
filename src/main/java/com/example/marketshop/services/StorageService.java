package com.example.marketshop.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class StorageService {

    private static final Logger log = LoggerFactory.getLogger(StorageService.class);

    // Chemin relatif au projet
    private final Path rootLocation = Paths.get("upload-dir").toAbsolutePath().normalize();

    // Initialisation automatique
    public StorageService() {
        init();
    }

    public void init() {
        try {
            if (!Files.exists(rootLocation)) {
                Files.createDirectories(rootLocation);
                log.info("Dossier upload créé: {}", rootLocation);
            }
        } catch (IOException e) {
            throw new RuntimeException("Impossible d'initialiser le stockage!", e);
        }
    }

    public String store(MultipartFile file) {
        try {
            if (file.isEmpty()) {
                throw new RuntimeException("Le fichier est vide!");
            }


            String originalFileName = StringUtils.cleanPath(file.getOriginalFilename());


            if (originalFileName.contains("..")) {
                throw new RuntimeException("Nom de fichier invalide: " + originalFileName);
            }


            String fileExtension = "";
            if (originalFileName.contains(".")) {
                fileExtension = originalFileName.substring(originalFileName.lastIndexOf("."));
            }


            String uniqueFileName = UUID.randomUUID().toString() + fileExtension;


            Path destinationFile = this.rootLocation.resolve(uniqueFileName);
            Files.copy(file.getInputStream(), destinationFile, StandardCopyOption.REPLACE_EXISTING);

            log.info("Fichier stocké: {}", uniqueFileName);
            return uniqueFileName;

        } catch (IOException e) {
            throw new RuntimeException("Échec du stockage du fichier: " + e.getMessage(), e);
        }
    }

    public Resource loadFile(String filename) {
        try {
            Path file = rootLocation.resolve(filename).normalize();
            Resource resource = new UrlResource(file.toUri());

            if (resource.exists() && resource.isReadable()) {
                return resource;
            } else {
                log.error("Fichier non trouvé ou illisible: {}", filename);
                throw new RuntimeException("Fichier non trouvé: " + filename);
            }
        } catch (MalformedURLException e) {
            throw new RuntimeException("URL invalide pour le fichier: " + filename, e);
        }
    }

    public boolean delete(String filename) {
        try {
            if (filename == null || filename.isEmpty()) {
                return false;
            }

            Path file = rootLocation.resolve(filename).normalize();
            boolean deleted = Files.deleteIfExists(file);

            if (deleted) {
                log.info("Fichier supprimé: {}", filename);
            }

            return deleted;
        } catch (IOException e) {
            log.error("Échec de suppression du fichier: {}", filename, e);
            return false;
        }
    }

    public Path getRootLocation() {
        return rootLocation;
    }
}