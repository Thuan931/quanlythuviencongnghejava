package com.example.quanlythuvien.service;

import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Đọc và render trang sách điện tử PDF (hoặc bản minh họa in-memory khi chưa tải PDF thật).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PdfService {

    private final FileStorageService storageService;
    private final SettingService settingService;
    private final BookRepository bookRepository;

    public int countPages(Path pdfPath) {
        try (PDDocument document = Loader.loadPDF(pdfPath.toFile())) {
            return document.getNumberOfPages();
        } catch (IOException ex) {
            throw new BusinessException("Không đọc được file PDF: " + ex.getMessage());
        }
    }

    public void clearCache(Long bookId) {
        if (bookId == null) {
            return;
        }
        Path cacheDir = storageService.root().resolve("ebooks").resolve("cache").resolve(String.valueOf(bookId));
        if (!Files.exists(cacheDir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(cacheDir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ex) {
            log.debug("Không xóa được cache PDF của sách {}: {}", bookId, ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public byte[] renderPage(Book bookInput, int pageNumber) {
        if (bookInput == null || !bookInput.isCoEbook()) {
            throw new BusinessException("Sách này chưa hỗ trợ bản điện tử.");
        }
        Book book = bookInput.getId() != null
                ? bookRepository.findWithCategoryById(bookInput.getId()).orElse(bookInput)
                : bookInput;
        int page = Math.max(1, pageNumber);
        if (book.getFileEbook() != null && !book.getFileEbook().isBlank()) {
            Path pdfPath = storageService.pathOf(book.getFileEbook());
            if (pdfPath != null && Files.exists(pdfPath)) {
                return renderRealPdfPage(book, pdfPath, page);
            }
        }
        if (settingService.getBoolean(SettingsKeys.DEMO_MODE, true)) {
            int total = book.getSoTrang() != null && book.getSoTrang() > 0
                    ? Math.min(book.getSoTrang(), 12) : 8;
            if (page > total) {
                throw new BusinessException("Trang " + page + " vượt quá số trang minh họa (" + total + ").");
            }
            return renderDemoPagePng(book, page, total);
        }
        throw new BusinessException("File PDF của sách chưa được quản trị viên tải lên.");
    }

    private byte[] renderRealPdfPage(Book book, Path pdfPath, int page) {
        Path cacheDir = storageService.root().resolve("ebooks").resolve("cache").resolve(String.valueOf(book.getId()));
        Path cacheFile = cacheDir.resolve("page-" + page + ".png");
        try {
            Files.createDirectories(cacheDir);
            if (Files.exists(cacheFile)
                    && Files.getLastModifiedTime(cacheFile).compareTo(Files.getLastModifiedTime(pdfPath)) >= 0) {
                return Files.readAllBytes(cacheFile);
            }
        } catch (IOException ignored) {
        }

        synchronized (this) {
            try {
                if (Files.exists(cacheFile)
                        && Files.getLastModifiedTime(cacheFile).compareTo(Files.getLastModifiedTime(pdfPath)) >= 0) {
                    return Files.readAllBytes(cacheFile);
                }
                try (PDDocument document = Loader.loadPDF(pdfPath.toFile())) {
                    if (page > document.getNumberOfPages()) {
                        throw new BusinessException("Trang " + page + " vượt quá số trang của sách.");
                    }
                    PDFRenderer renderer = new PDFRenderer(document);
                    BufferedImage image = renderer.renderImageWithDPI(page - 1, 145, ImageType.RGB);
                    ImageIO.write(image, "png", cacheFile.toFile());
                    return Files.readAllBytes(cacheFile);
                }
            } catch (BusinessException ex) {
                throw ex;
            } catch (IOException ex) {
                throw new BusinessException("Không render được trang PDF: " + ex.getMessage());
            }
        }
    }

    private byte[] renderDemoPagePng(Book book, int page, int totalPages) {
        int width = 794;
        int height = 1123;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g.setColor(new Color(252, 249, 242));
            g.fillRect(0, 0, width, height);

            g.setColor(new Color(15, 118, 110));
            g.fillRect(0, 0, width, 24);

            g.setColor(new Color(226, 232, 240));
            g.drawRect(36, 42, width - 72, height - 84);

            int x = 64;
            int maxW = width - 128;
            int y = 96;

            if (page == 1) {
                g.setColor(new Color(15, 118, 110));
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
                g.drawString("BOOKNEST DIGITAL LIBRARY", x, y);
                y += 42;

                g.setColor(new Color(15, 23, 42));
                Font titleFont = new Font(Font.SERIF, Font.BOLD, 28);
                g.setFont(titleFont);
                for (String line : wrap(g.getFontMetrics(), safe(book.getTenSach()), maxW)) {
                    g.drawString(line, x, y);
                    y += 36;
                }
                y += 14;
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
                g.setColor(new Color(51, 65, 85));
                g.drawString("Tác giả: " + safe(book.getTacGia()), x, y);
                y += 28;
                g.drawString("Nhà xuất bản: " + safe(book.getNhaXuatBan()), x, y);
                y += 28;
                String categoryName = book.getTheLoai() != null ? book.getTheLoai().getTenTheLoai() : "Sách điện tử";
                g.drawString("Thể loại: " + categoryName, x, y);
                y += 42;
                g.setColor(new Color(15, 118, 110));
                g.drawLine(x, y, width - x, y);
                y += 38;
            } else {
                g.setColor(new Color(15, 118, 110));
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
                g.drawString(safe(book.getTenSach()), x, y);
                y += 36;
                g.setColor(new Color(15, 23, 42));
                g.setFont(new Font(Font.SERIF, Font.BOLD, 22));
                g.drawString("Chương " + (page - 1) + ": Nội dung đọc thử & ghi chú", x, y);
                y += 42;
            }

            g.setColor(new Color(30, 41, 59));
            g.setFont(new Font(Font.SERIF, Font.PLAIN, 17));
            FontMetrics fm = g.getFontMetrics();
            String[] paragraphs = {
                    safe(book.getMoTa()),
                    "Đây là trang trình chiếu minh họa trên giao diện lật trang (Flipbook) của BookNest. Quản trị viên có thể tải file PDF thật của cuốn sách lên trong trang Quản lý sách để độc giả đọc toàn bộ nội dung gốc.",
                    "Hệ thống hỗ trợ đọc thử 3 trang đầu tiên miễn phí. Sau khi thanh toán qua Ví BookNest, VietQR hoặc VNPay Sandbox, độc giả được mở khóa toàn bộ các trang và lưu tự động tiến độ đọc theo thời gian thực."
            };
            for (String p : paragraphs) {
                if (p.isBlank()) {
                    continue;
                }
                for (String line : wrap(fm, p, maxW)) {
                    if (y > height - 110) {
                        break;
                    }
                    g.drawString(line, x, y);
                    y += 28;
                }
                y += 18;
            }

            g.setColor(new Color(100, 116, 139));
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            g.drawString("Trang " + page + " / " + totalPages, x, height - 64);
            g.drawString("Bản minh họa — Tải PDF thật trong Quản trị sách", width - 350, height - 64);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new BusinessException("Không tạo được ảnh trang sách: " + ex.getMessage());
        } finally {
            g.dispose();
        }
    }

    private List<String> wrap(FontMetrics fm, String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return lines;
        }
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (fm.stringWidth(candidate) > maxWidth && !line.isEmpty()) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
