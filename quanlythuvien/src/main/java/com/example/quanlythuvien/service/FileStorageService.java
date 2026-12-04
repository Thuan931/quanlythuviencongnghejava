package com.example.quanlythuvien.service;

import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.util.TextUtils;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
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

@Service
@Slf4j
public class FileStorageService {

    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    private static final long MAX_PDF_BYTES = 60L * 1024 * 1024;

    @Value("${app.upload-dir:uploads}")
    private String uploadDir;

    private Path root;

    @PostConstruct
    public void init() {
        try {
            root = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(root.resolve("images"));
            Files.createDirectories(root.resolve("ebooks"));
            Files.createDirectories(root.resolve("ebooks/cache"));
            log.info("Thư mục upload: {}", root);
        } catch (IOException ex) {
            throw new IllegalStateException("Không tạo được thư mục upload: " + root, ex);
        }
    }

    public Path root() {
        return root;
    }

    public Path pathOf(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return null;
        }
        return root.resolve(relativePath.replace('\\', '/')).normalize();
    }

    public String saveImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BusinessException("Ảnh bìa tối đa 5MB.");
        }
        String extension = extension(file.getOriginalFilename());
        if (!IMAGE_EXTENSIONS.contains(extension)) {
            throw new BusinessException("Ảnh bìa chỉ hỗ trợ JPG, PNG, WEBP hoặc GIF.");
        }
        try {
            String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Path target = root.resolve("images").resolve(fileName);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/images/" + fileName;
        } catch (IOException ex) {
            throw new BusinessException("Không lưu được ảnh bìa: " + ex.getMessage());
        }
    }

    public String savePdf(MultipartFile file, String prefix) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_PDF_BYTES) {
            throw new BusinessException("File PDF tối đa 60MB.");
        }
        String extension = extension(file.getOriginalFilename());
        if (!"pdf".equals(extension)) {
            throw new BusinessException("Sách điện tử phải là file PDF.");
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.toLowerCase(Locale.ROOT).contains("pdf")
                && !contentType.equals("application/octet-stream")) {
            throw new BusinessException("File tải lên không phải PDF hợp lệ.");
        }
        try {
            String safePrefix = TextUtils.safeFileName(prefix == null ? "ebook" : prefix);
            String fileName = safePrefix + "-" + UUID.randomUUID().toString().replace("-", "") + ".pdf";
            Path target = root.resolve("ebooks").resolve(fileName);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return "ebooks/" + fileName;
        } catch (IOException ex) {
            throw new BusinessException("Không lưu được file PDF: " + ex.getMessage());
        }
    }

    public void deleteQuietly(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return;
        }
        try {
            Path path = pathOf(relativePath);
            if (path != null && path.startsWith(root)) {
                Files.deleteIfExists(path);
            }
        } catch (IOException ex) {
            log.debug("Không xóa được file {}: {}", relativePath, ex.getMessage());
        }
    }

    public boolean exists(String relativePath) {
        Path path = pathOf(relativePath);
        return path != null && Files.exists(path);
    }

    public byte[] readAllBytes(String relativePath) {
        Path path = pathOf(relativePath);
        if (path == null || !Files.exists(path)) {
            throw new BusinessException("Không tìm thấy file.");
        }
        try {
            return Files.readAllBytes(path);
        } catch (IOException ex) {
            throw new BusinessException("Không đọc được file: " + ex.getMessage());
        }
    }

    public long size(String relativePath) {
        Path path = pathOf(relativePath);
        try {
            return path == null ? 0 : Files.size(path);
        } catch (IOException ex) {
            return 0;
        }
    }

    public String getUploadDir() {
        return uploadDir;
    }

    private String extension(String name) {
        if (name == null || !name.contains(".")) {
            return "";
        }
        return name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }
}
