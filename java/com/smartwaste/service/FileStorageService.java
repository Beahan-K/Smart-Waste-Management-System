package com.smartwaste.service;

import com.smartwaste.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Saves uploaded complaint photos safely: only JPG/PNG, max 5 MB, the file's real bytes must match its type,
 * and the stored name is a random UUID (the original file name is never used).
 */
@Service
public class FileStorageService {
    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    private final Path root;

    public FileStorageService(@Value("${app.upload-dir}") String uploadDir) {
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create the upload folder: " + root, e);
        }
    }

    /** Returns the public URL (for example /uploads/abc.jpg), or null when no file was uploaded. */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_BYTES) {
            throw imageError("The image is too large. The maximum size is 5 MB.");
        }
        String extension = extensionOf(file.getOriginalFilename());
        boolean isPng = extension.equals("png");
        boolean isJpg = extension.equals("jpg") || extension.equals("jpeg");
        if (!isPng && !isJpg) {
            throw imageError("Only JPG, JPEG or PNG images are allowed.");
        }
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!contentType.equals("image/jpeg") && !contentType.equals("image/png")) {
            throw imageError("Only JPG, JPEG or PNG images are allowed.");
        }

        byte[] head;
        try (InputStream in = file.getInputStream()) {
            head = in.readNBytes(8);
        } catch (IOException e) {
            throw imageError("The image could not be read. Please try another file.");
        }
        boolean looksPng = head.length >= 8 && (head[0] & 0xFF) == 0x89 && head[1] == 0x50 && head[2] == 0x4E
                && head[3] == 0x47 && head[4] == 0x0D && head[5] == 0x0A && head[6] == 0x1A && head[7] == 0x0A;
        boolean looksJpg = head.length >= 3 && (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8
                && (head[2] & 0xFF) == 0xFF;
        if ((isPng && !looksPng) || (isJpg && !looksJpg)) {
            throw imageError("This file is not a valid image.");
        }

        String storedName = UUID.randomUUID() + (isPng ? ".png" : ".jpg");
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, root.resolve(storedName));
        } catch (IOException e) {
            log.error("Could not save uploaded image", e);
            throw new ApiException(500, "The image could not be saved. Please try again.");
        }
        return "/uploads/" + storedName;
    }

    public void delete(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) return;
        try {
            String name = Paths.get(imageUrl).getFileName().toString();
            Path target = root.resolve(name).normalize();
            if (target.startsWith(root)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException | RuntimeException e) {
            log.warn("Could not delete image file: {}", e.getMessage());
        }
    }

    private static String extensionOf(String name) {
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static ApiException imageError(String message) {
        return new ApiException(400, message, Map.of("image", message));
    }
}
