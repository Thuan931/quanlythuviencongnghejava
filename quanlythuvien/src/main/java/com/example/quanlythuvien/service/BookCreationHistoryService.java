package com.example.quanlythuvien.service;

import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.entity.BookCreationLog;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.BookCreationMethod;
import com.example.quanlythuvien.enums.BookHistoryAction;
import com.example.quanlythuvien.enums.BookStatus;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.BookCreationLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class BookCreationHistoryService {

    private final BookCreationLogRepository repository;

    @Transactional
    public Snapshot capture(Book book) {
        return new Snapshot(book.getMaSach(), book.getTenSach(), book.getTacGia(), book.getNhaXuatBan(),
                book.getTheLoai() == null ? null : book.getTheLoai().getTenTheLoai(),
                book.getNamXuatBan(), book.getSoTrang(), book.getSoLuongTong(), book.getSoLuongCon(),
                book.getLuotThue(), book.getDiemTrungBinh(), book.getSoDanhGia(), book.getGiaBia(),
                book.getGiaBanEbook(), book.getHinhAnh(), book.getFileEbook(), book.isChoThue(),
                book.isCoEbook(), book.isChoMua(), book.getTrangThai(), book.getMoTa());
    }

    @Transactional
    public void recordCreate(Book book, User actor, BookCreationMethod method) {
        BookCreationLog log = newLog(book, actor, method, BookHistoryAction.ADDED);
        fillSnapshot(log, book);
        repository.save(log);
    }

    @Transactional
    public void recordUpdate(Snapshot before, Book after, User actor, BookCreationMethod method) {
        String changes = describeChanges(before, capture(after));
        if (changes.isBlank()) {
            return;
        }
        BookCreationLog log = newLog(after, actor, method, BookHistoryAction.UPDATED);
        fillSnapshot(log, after);
        log.setThayDoi(changes);
        repository.save(log);
    }

    @Transactional
    public void recordDelete(Book book, User actor) {
        BookCreationLog log = newLog(book, actor, BookCreationMethod.DELETE, BookHistoryAction.DELETED);
        fillSnapshot(log, book);
        log.setThayDoi("Đã xóa sách khỏi danh mục.");
        repository.save(log);
    }

    @Transactional(readOnly = true)
    public Page<BookCreationLog> search(String keyword, BookCreationMethod method, Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return repository.search(kw, method, pageable);
    }

    @Transactional(readOnly = true)
    public BookCreationLog get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy lịch sử sách."));
    }

    private BookCreationLog newLog(Book book, User actor, BookCreationMethod method, BookHistoryAction action) {
        BookCreationLog log = new BookCreationLog();
        log.setNguoiTaoId(actor == null ? null : actor.getId());
        log.setNguoiTaoTen(actor == null ? "Hệ thống" : actor.getHoTen());
        log.setNguoiTaoEmail(actor == null ? "—" : actor.getEmail());
        log.setSachId(book.getId());
        log.setCachTao(method);
        log.setHanhDong(action);
        log.setMaSach(book.getMaSach());
        log.setTenSach(book.getTenSach());
        return log;
    }

    private void fillSnapshot(BookCreationLog log, Book book) {
        log.setMaSach(book.getMaSach());
        log.setTenSach(book.getTenSach());
        log.setTacGia(book.getTacGia());
        log.setNhaXuatBan(book.getNhaXuatBan());
        log.setTheLoai(book.getTheLoai() == null ? null : book.getTheLoai().getTenTheLoai());
        log.setNamXuatBan(book.getNamXuatBan());
        log.setSoTrang(book.getSoTrang());
        log.setSoLuongTong(book.getSoLuongTong());
        log.setSoLuongCon(book.getSoLuongCon());
        log.setLuotThue(book.getLuotThue());
        log.setDiemTrungBinh(book.getDiemTrungBinh());
        log.setSoDanhGia(book.getSoDanhGia());
        log.setGiaBia(book.getGiaBia());
        log.setGiaBanEbook(book.getGiaBanEbook());
        log.setHinhAnh(book.getHinhAnh());
        log.setFileEbook(book.getFileEbook());
        log.setChoThue(book.isChoThue());
        log.setCoEbook(book.isCoEbook());
        log.setChoMua(book.isChoMua());
        log.setTrangThaiSach(book.getTrangThai());
        log.setMoTa(book.getMoTa());
    }

    private String describeChanges(Snapshot before, Snapshot after) {
        StringBuilder changes = new StringBuilder();
        addChange(changes, "Mã sách", before.maSach(), after.maSach());
        addChange(changes, "Tên sách", before.tenSach(), after.tenSach());
        addChange(changes, "Tác giả", before.tacGia(), after.tacGia());
        addChange(changes, "Nhà xuất bản", before.nhaXuatBan(), after.nhaXuatBan());
        addChange(changes, "Thể loại", before.theLoai(), after.theLoai());
        addChange(changes, "Năm xuất bản", before.namXuatBan(), after.namXuatBan());
        addChange(changes, "Số trang", before.soTrang(), after.soTrang());
        addChange(changes, "Số lượng tổng", before.soLuongTong(), after.soLuongTong());
        addChange(changes, "Số lượng còn", before.soLuongCon(), after.soLuongCon());
        addChange(changes, "Lượt thuê", before.luotThue(), after.luotThue());
        addChange(changes, "Điểm trung bình", before.diemTrungBinh(), after.diemTrungBinh());
        addChange(changes, "Số đánh giá", before.soDanhGia(), after.soDanhGia());
        addChange(changes, "Giá bìa", money(before.giaBia()), money(after.giaBia()));
        addChange(changes, "Giá Ebook", money(before.giaBanEbook()), money(after.giaBanEbook()));
        addChange(changes, "Ảnh bìa", before.hinhAnh(), after.hinhAnh());
        addChange(changes, "Tệp Ebook", before.fileEbook(), after.fileEbook());
        addChange(changes, "Cho thuê", yesNo(before.choThue()), yesNo(after.choThue()));
        addChange(changes, "Có Ebook", yesNo(before.coEbook()), yesNo(after.coEbook()));
        addChange(changes, "Cho mua", yesNo(before.choMua()), yesNo(after.choMua()));
        addChange(changes, "Trạng thái", label(before.trangThai()), label(after.trangThai()));
        addChange(changes, "Mô tả", before.moTa(), after.moTa());
        return changes.toString();
    }

    private void addChange(StringBuilder changes, String label, Object before, Object after) {
        if (!same(before, after)) {
            changes.append(label).append(": ").append(display(before)).append(" → ")
                    .append(display(after)).append('\n');
        }
    }

    private boolean same(Object left, Object right) {
        if (left instanceof BigDecimal a && right instanceof BigDecimal b) {
            return a.compareTo(b) == 0;
        }
        return Objects.equals(left, right);
    }

    private String money(BigDecimal amount) {
        return amount == null ? null : amount.stripTrailingZeros().toPlainString() + " ₫";
    }

    private String yesNo(boolean value) {
        return value ? "Có" : "Không";
    }

    private String label(BookStatus status) {
        return status == null ? null : status.getLabel();
    }

    private String display(Object value) {
        return value == null || value.toString().isBlank() ? "(trống)" : value.toString();
    }

    public record Snapshot(String maSach, String tenSach, String tacGia, String nhaXuatBan,
                           String theLoai, Integer namXuatBan, Integer soTrang, int soLuongTong,
                           int soLuongCon, long luotThue, double diemTrungBinh, int soDanhGia,
                           BigDecimal giaBia, BigDecimal giaBanEbook, String hinhAnh, String fileEbook,
                           boolean choThue, boolean coEbook, boolean choMua, BookStatus trangThai,
                           String moTa) {
    }
}
