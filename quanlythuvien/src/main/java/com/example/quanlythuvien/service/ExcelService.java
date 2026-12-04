package com.example.quanlythuvien.service;

import com.example.quanlythuvien.dto.CategoryRevenue;
import com.example.quanlythuvien.dto.ExcelImportResult;
import com.example.quanlythuvien.dto.ReportData;
import com.example.quanlythuvien.dto.TopBookRow;
import com.example.quanlythuvien.dto.TopCustomerRow;
import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.entity.Category;
import com.example.quanlythuvien.enums.BookStatus;
import com.example.quanlythuvien.enums.BookCreationMethod;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.BookRepository;
import com.example.quanlythuvien.repository.CategoryRepository;
import com.example.quanlythuvien.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Nhập / xuất danh mục sách hàng loạt bằng Excel (.xlsx) và xuất báo cáo thống kê.
 */
@Service
@RequiredArgsConstructor
public class ExcelService {

    private static final String[] BOOK_HEADERS = {
            "Mã sách",
            "Tên sách*",
            "Tác giả",
            "Nhà xuất bản",
            "Năm xuất bản",
            "Thể loại (ID hoặc Tên)*",
            "Số lượng tổng*",
            "Số lượng còn",
            "Giá bìa (VNĐ)*",
            "Giá bán Ebook (VNĐ)",
            "Số trang",
            "Đường dẫn ảnh",
            "Cho thuê (true/false)",
            "Có Ebook (true/false)",
            "Mô tả"
    };

    private final BookRepository bookRepository;
    private final CategoryRepository categoryRepository;
    private final BookCreationHistoryService bookCreationHistoryService;

    public byte[] generateBookTemplate() {
        List<Category> categories = categoryRepository.findAllByOrderByThuTuAscTenTheLoaiAsc();
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = headerStyle(wb);
            Sheet sheet = wb.createSheet("NhapSach");
            writeHeader(sheet, headerStyle, BOOK_HEADERS);

            String firstCat = categories.isEmpty() ? "Công nghệ thông tin" : categories.get(0).getTenTheLoai();
            String secondCat = categories.size() > 1 ? categories.get(1).getTenTheLoai() : firstCat;
            writeSampleRow(sheet, 1, new Object[]{
                    "SACH0065", "Clean Architecture (Mẫu nhập Excel)", "Robert C. Martin",
                    "NXB Khoa học Kỹ thuật", 2022, firstCat, 10, 10, 240000, 96000, 432,
                    "/images/sach/000001.jpg", "true", "true",
                    "Sách mẫu minh họa cấu trúc dòng khi nhập hàng loạt từ Excel."
            });
            writeSampleRow(sheet, 2, new Object[]{
                    "", "Spring Boot Microservices (Tự sinh mã nếu để trống)", "Nhiều tác giả",
                    "NXB Bách khoa Hà Nội", 2024, secondCat, 8, 8, 195000, "", 320,
                    "/images/sach/000009.jpg", "true", "false",
                    "Nếu bỏ trống Mã sách, hệ thống tự động sinh mã SACHxxxx tiếp theo."
            });
            autoSize(sheet, BOOK_HEADERS.length);

            Sheet catSheet = wb.createSheet("DanhSachTheLoai");
            writeHeader(catSheet, headerStyle, new String[]{"ID Thể loại", "Tên thể loại", "Mô tả"});
            int r = 1;
            for (Category c : categories) {
                Row row = catSheet.createRow(r++);
                row.createCell(0).setCellValue(c.getId());
                row.createCell(1).setCellValue(c.getTenTheLoai());
                row.createCell(2).setCellValue(c.getMoTa() == null ? "" : c.getMoTa());
            }
            autoSize(catSheet, 3);

            wb.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new BusinessException("Không tạo được file Excel mẫu: " + ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public byte[] exportBooks() {
        List<Book> books = bookRepository.findAllWithCategory();
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = headerStyle(wb);
            Sheet sheet = wb.createSheet("DanhSachSach");
            writeHeader(sheet, headerStyle, BOOK_HEADERS);
            int rowIdx = 1;
            for (Book b : books) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(safe(b.getMaSach()));
                row.createCell(1).setCellValue(safe(b.getTenSach()));
                row.createCell(2).setCellValue(safe(b.getTacGia()));
                row.createCell(3).setCellValue(safe(b.getNhaXuatBan()));
                if (b.getNamXuatBan() != null) {
                    row.createCell(4).setCellValue(b.getNamXuatBan());
                }
                row.createCell(5).setCellValue(b.getTheLoai() == null ? "" : b.getTheLoai().getTenTheLoai());
                row.createCell(6).setCellValue(b.getSoLuongTong());
                row.createCell(7).setCellValue(b.getSoLuongCon());
                row.createCell(8).setCellValue(b.getGiaBia() == null ? 0 : b.getGiaBia().longValue());
                if (b.getGiaBanEbook() != null) {
                    row.createCell(9).setCellValue(b.getGiaBanEbook().longValue());
                }
                if (b.getSoTrang() != null) {
                    row.createCell(10).setCellValue(b.getSoTrang());
                }
                row.createCell(11).setCellValue(safe(b.getHinhAnh()));
                row.createCell(12).setCellValue(String.valueOf(b.isChoThue()));
                row.createCell(13).setCellValue(String.valueOf(b.isCoEbook()));
                row.createCell(14).setCellValue(safe(b.getMoTa()));
            }
            autoSize(sheet, BOOK_HEADERS.length);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new BusinessException("Không xuất được file Excel sách: " + ex.getMessage());
        }
    }

    @Transactional
    public ExcelImportResult importBooks(MultipartFile file, boolean updateExisting) {
        return importBooks(file, updateExisting, null);
    }

    @Transactional
    public ExcelImportResult importBooks(MultipartFile file, boolean updateExisting, User creator) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Vui lòng chọn file Excel (.xlsx hoặc .xls).");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!name.endsWith(".xlsx") && !name.endsWith(".xls")) {
            throw new BusinessException("Chỉ hỗ trợ file Excel định dạng .xlsx hoặc .xls.");
        }

        List<Category> allCategories = categoryRepository.findAll();
        Map<Long, Category> byId = new HashMap<>();
        Map<String, Category> byName = new HashMap<>();
        for (Category c : allCategories) {
            byId.put(c.getId(), c);
            byName.put(c.getTenTheLoai().trim().toLowerCase(Locale.ROOT), c);
        }

        int totalRows = 0;
        int createdCount = 0;
        int updatedCount = 0;
        int skippedCount = 0;
        List<String> errors = new ArrayList<>();
        List<String> importedCodes = new ArrayList<>();
        int autoSeq = (int) bookRepository.count() + 1;

        DataFormatter formatter = new DataFormatter();
        try (InputStream in = file.getInputStream(); Workbook wb = WorkbookFactory.create(in)) {
            Sheet sheet = wb.getSheetAt(0);
            if (sheet == null) {
                throw new BusinessException("File Excel không có dữ liệu.");
            }
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (isRowEmpty(row, formatter)) {
                    continue;
                }
                totalRows++;
                int excelRowNum = i + 1;
                try {
                    String maSach = cellString(row, 0, formatter).toUpperCase(Locale.ROOT);
                    String tenSach = cellString(row, 1, formatter);
                    if (tenSach.isBlank()) {
                        throw new BusinessException("Thiếu Tên sách");
                    }
                    String tacGia = cellString(row, 2, formatter);
                    String nhaXuatBan = cellString(row, 3, formatter);
                    Integer namXuatBan = cellNullableInt(row, 4, formatter);
                    String catInput = cellString(row, 5, formatter);
                    Category category = resolveCategory(catInput, byId, byName);
                    if (category == null) {
                        throw new BusinessException("Không tìm thấy thể loại '" + catInput + "'");
                    }
                    Integer soLuongTongOpt = cellNullableInt(row, 6, formatter);
                    Integer soLuongConOpt = cellNullableInt(row, 7, formatter);
                    BigDecimal giaBia = cellDecimal(row, 8, formatter);
                    if (giaBia == null || giaBia.compareTo(BigDecimal.ZERO) < 0) {
                        throw new BusinessException("Giá bìa không hợp lệ");
                    }
                    BigDecimal giaEbook = cellDecimal(row, 9, formatter);
                    Integer soTrangOpt = cellNullableInt(row, 10, formatter);
                    String hinhAnh = cellString(row, 11, formatter);
                    Boolean choThueOpt = cellNullableBoolean(row, 12, formatter);
                    Boolean coEbookOpt = cellNullableBoolean(row, 13, formatter);
                    String moTa = cellString(row, 14, formatter);

                    if (maSach.isBlank()) {
                        do {
                            maSach = String.format("SACH%04d", autoSeq++);
                        } while (bookRepository.existsByMaSach(maSach));
                    }

                    Book existing = bookRepository.findByMaSach(maSach).orElse(null);
                    if (existing != null && !updateExisting) {
                        skippedCount++;
                        errors.add("Dòng " + excelRowNum + ": Mã sách '" + maSach + "' đã tồn tại (đã bỏ qua).");
                        continue;
                    }
                    BookCreationHistoryService.Snapshot before = existing == null
                            ? null : bookCreationHistoryService.capture(existing);
                    Book book = existing != null ? existing : new Book();
                    boolean creating = existing == null;
                    book.setMaSach(maSach);
                    book.setTenSach(tenSach);
                    book.setTheLoai(category);
                    book.setGiaBia(MoneyUtils.vnd(giaBia));

                    if (creating) {
                        book.setTacGia(tacGia.isBlank() ? "Đang cập nhật" : tacGia);
                        book.setNhaXuatBan(nhaXuatBan.isBlank() ? "NXB Tổng hợp" : nhaXuatBan);
                        book.setNamXuatBan(namXuatBan);
                        int tong = soLuongTongOpt == null ? 1 : Math.max(0, soLuongTongOpt);
                        int con = soLuongConOpt == null ? tong : Math.max(0, Math.min(soLuongConOpt, tong));
                        book.setSoLuongTong(tong);
                        book.setSoLuongCon(con);
                        book.setSoTrang(soTrangOpt != null && soTrangOpt > 0 ? soTrangOpt : 220);
                        book.setHinhAnh(hinhAnh.isBlank() ? "/images/sach/000001.jpg" : normalizeImagePath(hinhAnh));
                        book.setChoThue(choThueOpt == null || choThueOpt);
                        book.setCoEbook(coEbookOpt != null && coEbookOpt);
                        book.setTrangThai(BookStatus.ACTIVE);
                    } else {
                        if (!tacGia.isBlank()) {
                            book.setTacGia(tacGia);
                        }
                        if (!nhaXuatBan.isBlank()) {
                            book.setNhaXuatBan(nhaXuatBan);
                        }
                        if (namXuatBan != null) {
                            book.setNamXuatBan(namXuatBan);
                        }
                        int tong = soLuongTongOpt == null ? book.getSoLuongTong() : Math.max(0, soLuongTongOpt);
                        int con = soLuongConOpt == null
                                ? Math.min(book.getSoLuongCon(), tong)
                                : Math.max(0, Math.min(soLuongConOpt, tong));
                        book.setSoLuongTong(tong);
                        book.setSoLuongCon(con);
                        if (soTrangOpt != null && soTrangOpt > 0) {
                            book.setSoTrang(soTrangOpt);
                        }
                        if (!hinhAnh.isBlank()) {
                            book.setHinhAnh(normalizeImagePath(hinhAnh));
                        }
                        if (choThueOpt != null) {
                            book.setChoThue(choThueOpt);
                        }
                        if (coEbookOpt != null) {
                            book.setCoEbook(coEbookOpt);
                        }
                    }

                    if (giaEbook != null) {
                        book.setGiaBanEbook(MoneyUtils.vnd(giaEbook));
                    } else if (book.isCoEbook() && book.getGiaBanEbook() == null) {
                        book.setGiaBanEbook(MoneyUtils.vnd(giaBia.multiply(BigDecimal.valueOf(0.4))));
                    }

                    if (!moTa.isBlank()) {
                        book.setMoTa(moTa);
                    } else if (book.getMoTa() == null || book.getMoTa().isBlank()) {
                        String author = book.getTacGia() == null || book.getTacGia().isBlank()
                                ? "Đang cập nhật" : book.getTacGia();
                        book.setMoTa("“" + tenSach + "” — " + author + " (" + category.getTenTheLoai() + ").");
                    }
                    Book saved = bookRepository.save(book);
                    importedCodes.add(maSach);
                    if (creating) {
                        bookCreationHistoryService.recordCreate(saved, creator, BookCreationMethod.EXCEL);
                        createdCount++;
                    } else {
                        bookCreationHistoryService.recordUpdate(before, saved, creator, BookCreationMethod.EXCEL);
                        updatedCount++;
                    }
                } catch (Exception ex) {
                    skippedCount++;
                    errors.add("Dòng " + excelRowNum + ": " + ex.getMessage());
                }
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException("Không đọc được file Excel: " + ex.getMessage());
        }

        return new ExcelImportResult(totalRows, createdCount, updatedCount, skippedCount, errors, importedCodes);
    }

    public byte[] exportReport(ReportData report) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = headerStyle(wb);
            Sheet overview = wb.createSheet("TongQuanDoanhThu");
            writeHeader(overview, headerStyle, new String[]{"Chỉ tiêu", "Giá trị"});
            Object[][] rows = {
                    {"Từ ngày", report.tuNgay().toString()},
                    {"Đến ngày", report.denNgay().toString()},
                    {"Doanh thu thuê sách (VNĐ)", report.doanhThuThue().longValue()},
                    {"Doanh thu sách điện tử (VNĐ)", report.doanhThuEbook().longValue()},
                    {"Doanh thu phí phạt (VNĐ)", report.doanhThuPhat().longValue()},
                    {"Tổng doanh thu (VNĐ)", report.tongDoanhThu().longValue()},
                    {"Số đơn thuê đã thanh toán", report.soDonThue()},
                    {"Số đơn Ebook đã thanh toán", report.soDonEbook()},
                    {"Độc giả mới", report.khachMoi()}
            };
            for (int i = 0; i < rows.length; i++) {
                Row r = overview.createRow(i + 1);
                r.createCell(0).setCellValue(String.valueOf(rows[i][0]));
                Object val = rows[i][1];
                if (val instanceof Number n) {
                    r.createCell(1).setCellValue(n.longValue());
                } else {
                    r.createCell(1).setCellValue(String.valueOf(val));
                }
            }
            autoSize(overview, 2);

            Sheet topBookSheet = wb.createSheet("TopSachThue");
            writeHeader(topBookSheet, headerStyle, new String[]{"Mã sách", "Tên sách", "Tác giả", "Số lượt thuê"});
            int idx = 1;
            for (TopBookRow item : report.sachBanChay()) {
                Row r = topBookSheet.createRow(idx++);
                r.createCell(0).setCellValue(item.sach().getMaSach());
                r.createCell(1).setCellValue(item.sach().getTenSach());
                r.createCell(2).setCellValue(safe(item.sach().getTacGia()));
                r.createCell(3).setCellValue(item.soLuot());
            }
            autoSize(topBookSheet, 4);

            Sheet catSheet = wb.createSheet("DoanhThuTheoTheLoai");
            writeHeader(catSheet, headerStyle, new String[]{"Thể loại", "Doanh thu (VNĐ)", "Số lượng"});
            idx = 1;
            for (CategoryRevenue cat : report.doanhThuTheoTheLoai()) {
                Row r = catSheet.createRow(idx++);
                r.createCell(0).setCellValue(cat.tenTheLoai());
                r.createCell(1).setCellValue(cat.doanhThu().longValue());
                r.createCell(2).setCellValue(cat.soLuong());
            }
            autoSize(catSheet, 3);

            Sheet customerSheet = wb.createSheet("TopDocGia");
            writeHeader(customerSheet, headerStyle, new String[]{"Họ tên", "Email", "Số đơn", "Tổng chi tiêu (VNĐ)"});
            idx = 1;
            for (TopCustomerRow cus : report.khachHangThanhToanNhieu()) {
                Row r = customerSheet.createRow(idx++);
                r.createCell(0).setCellValue(cus.hoTen());
                r.createCell(1).setCellValue(cus.email());
                r.createCell(2).setCellValue(cus.soDon());
                r.createCell(3).setCellValue(cus.tongChi().longValue());
            }
            autoSize(customerSheet, 4);

            wb.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new BusinessException("Không xuất được báo cáo Excel: " + ex.getMessage());
        }
    }

    private Category resolveCategory(String input, Map<Long, Category> byId, Map<String, Category> byName) {
        if (input == null || input.isBlank()) {
            return null;
        }
        String clean = input.trim();
        try {
            long id = Long.parseLong(clean);
            if (byId.containsKey(id)) {
                return byId.get(id);
            }
        } catch (NumberFormatException ignored) {
        }
        return byName.get(clean.toLowerCase(Locale.ROOT));
    }

    private String normalizeImagePath(String raw) {
        String s = raw.trim().replace('\\', '/');
        if (s.startsWith("http://") || s.startsWith("https://") || s.startsWith("/")) {
            return s;
        }
        return "/" + s;
    }

    private CellStyle headerStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.TEAL.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        return style;
    }

    private void writeHeader(Sheet sheet, CellStyle style, String[] headers) {
        Row header = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(style);
        }
    }

    private void writeSampleRow(Sheet sheet, int rowIndex, Object[] values) {
        Row row = sheet.createRow(rowIndex);
        for (int i = 0; i < values.length; i++) {
            Object val = values[i];
            if (val instanceof Number n) {
                row.createCell(i).setCellValue(n.longValue());
            } else {
                row.createCell(i).setCellValue(val == null ? "" : String.valueOf(val));
            }
        }
    }

    private void autoSize(Sheet sheet, int cols) {
        for (int i = 0; i < cols; i++) {
            sheet.autoSizeColumn(i);
            sheet.setColumnWidth(i, Math.min(12000, sheet.getColumnWidth(i) + 512));
        }
    }

    private boolean isRowEmpty(Row row, DataFormatter formatter) {
        if (row == null) {
            return true;
        }
        for (int c = 0; c < BOOK_HEADERS.length; c++) {
            if (!cellString(row, c, formatter).isBlank()) {
                return false;
            }
        }
        return true;
    }

    private String cellString(Row row, int col, DataFormatter formatter) {
        Cell cell = row.getCell(col);
        if (cell == null) {
            return "";
        }
        return formatter.formatCellValue(cell).trim();
    }

    private Integer cellNullableInt(Row row, int col, DataFormatter formatter) {
        BigDecimal value = parseNumber(cellString(row, col, formatter), col, "Giá trị số");
        return value == null ? null : (int) Math.round(value.doubleValue());
    }

    private BigDecimal cellDecimal(Row row, int col, DataFormatter formatter) {
        return parseNumber(cellString(row, col, formatter), col, "Số tiền");
    }

    private Boolean cellNullableBoolean(Row row, int col, DataFormatter formatter) {
        String raw = cellString(row, col, formatter).toLowerCase(Locale.ROOT);
        if (raw.isBlank()) {
            return null;
        }
        return raw.equals("true") || raw.equals("1") || raw.equals("co") || raw.equals("có") || raw.equals("yes");
    }

    /**
     * Đọc số từ Excel, chấp nhận cả định dạng Việt Nam (240.000) và quốc tế (240,000).
     */
    private BigDecimal parseNumber(String raw, int col, String label) {
        if (raw == null) {
            return null;
        }
        String cleaned = raw.trim()
                .replace(" ", "")
                .replace("\u00A0", "")
                .replace("₫", "")
                .replace("đ", "")
                .replace("Đ", "");
        if (cleaned.isBlank()) {
            return null;
        }
        boolean negative = cleaned.startsWith("-");
        String digits = cleaned.replaceAll("[^0-9,.]", "");
        if (digits.isBlank()) {
            throw new BusinessException(label + " không hợp lệ ở cột " + (col + 1) + ": " + raw);
        }
        int lastComma = digits.lastIndexOf(',');
        int lastDot = digits.lastIndexOf('.');
        String normalized;
        if (lastComma >= 0 && lastDot >= 0) {
            if (lastComma > lastDot) {
                normalized = digits.replace(".", "").replace(',', '.');
            } else {
                normalized = digits.replace(",", "");
            }
        } else if (lastComma >= 0) {
            normalized = normalizeSeparator(digits, ',');
        } else if (lastDot >= 0) {
            normalized = normalizeSeparator(digits, '.');
        } else {
            normalized = digits;
        }
        try {
            BigDecimal value = new BigDecimal(normalized);
            return negative ? value.negate() : value;
        } catch (NumberFormatException ex) {
            throw new BusinessException(label + " không hợp lệ ở cột " + (col + 1) + ": " + raw);
        }
    }

    private String normalizeSeparator(String value, char separator) {
        int first = value.indexOf(separator);
        int last = value.lastIndexOf(separator);
        if (first != last) {
            return value.replace(String.valueOf(separator), "");
        }
        int digitsAfter = value.length() - last - 1;
        if (digitsAfter == 0 || digitsAfter == 3) {
            // 240.000 hoặc 240,000 -> 240000 (dấu phân cách hàng nghìn kiểu Việt Nam)
            return value.replace(String.valueOf(separator), "");
        }
        return value.substring(0, last) + "." + value.substring(last + 1);
    }

    private String safe(String val) {
        return val == null ? "" : val;
    }
}
