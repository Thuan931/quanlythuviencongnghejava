package com.example.quanlythuvien.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "quyen_doc_ebook", uniqueConstraints = {
        @UniqueConstraint(name = "uk_quyen_doc_nguoi_dung_sach", columnNames = {"nguoi_dung_id", "sach_id"})
})
@Getter
@Setter
@NoArgsConstructor
public class EbookAccess extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_dung_id", nullable = false)
    private User nguoiDung;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sach_id", nullable = false)
    private Book sach;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "don_ebook_id")
    private EbookOrder donEbook;

    @Column(nullable = false)
    private int trangDangDoc = 1;

    @Column(nullable = false)
    private int tongTrang = 0;

    @Column(nullable = false)
    private boolean daDocXong = false;

    private LocalDateTime lanDocCuoi;

    public int getPhanTramDaDoc() {
        if (tongTrang <= 0) {
            return 0;
        }
        return Math.min(100, (int) Math.round(trangDangDoc * 100.0 / tongTrang));
    }
}
