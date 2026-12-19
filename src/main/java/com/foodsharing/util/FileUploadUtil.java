package com.foodsharing.util;

import com.foodsharing.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Safe image upload handler validating MIME types, extensions, magic bytes, and path traversal.
 */
@Component
public class FileUploadUtil {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final long MAX_BYTES = 5L * 1024L * 1024L; // 5 MB

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public String saveFoodImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException("Image file size exceeds the 5 MB limit.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new BusinessException("Only JPG, JPEG, PNG, and WEBP food images are allowed.");
        }

        String originalName = file.getOriginalFilename();
        String extension = extractExtension(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException("Invalid image file extension. Allowed: jpg, jpeg, png, webp.");
        }

        if (!hasValidImageSignature(file)) {
            throw new BusinessException("The uploaded file does not appear to be a valid image.");
        }

        try {
            Path dirPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(dirPath);

            String filename = "food_" + UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Path targetPath = dirPath.resolve(filename).normalize();
            if (!targetPath.startsWith(dirPath)) {
                throw new BusinessException("Invalid file destination.");
            }

            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/" + filename;
        } catch (IOException e) {
            throw new BusinessException("Failed to save uploaded image. Please try again.");
        }
    }

    private String extractExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        String sanitized = Paths.get(filename).getFileName().toString();
        int idx = sanitized.lastIndexOf('.');
        if (idx < 0 || idx == sanitized.length() - 1) {
            return "";
        }
        return sanitized.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    private boolean hasValidImageSignature(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = new byte[12];
            int read = is.read(header);
            if (read < 4) {
                return false;
            }
            // JPEG: FF D8 FF
            boolean isJpeg = (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
            // PNG: 89 50 4E 47
            boolean isPng = (header[0] & 0xFF) == 0x89 && header[1] == 0x50 && header[2] == 0x4E && header[3] == 0x47;
            // WEBP: RIFF....WEBP
            boolean isWebp = read >= 12
                    && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                    && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P';
            return isJpeg || isPng || isWebp;
        } catch (IOException e) {
            return false;
        }
    }
}
