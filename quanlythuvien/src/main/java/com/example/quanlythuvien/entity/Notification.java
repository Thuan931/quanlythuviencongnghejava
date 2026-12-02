package com.example.quanlythuvien.entity;

import com.example.quanlythuvien.enums.NotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "thong_bao", indexes = {
        @Index(name = "idx_thong_bao_nguoi_dung", columnList = "nguoi_dung_id"),
        @Index(name = "idx_thong_bao_da_doc", columnList = "da_doc")
})
@Getter
@Setter
@NoArgsConstructor
public class Notification extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_dung_id", nullable = false)
    private User nguoiDung;

    @Column(nullable = false, length = 200)
    private String tieuDe;

    @Column(nullable = false, length = 1500)
    private String noiDung;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationType loai = NotificationType.SYSTEM;

    @Column(length = 300)
    private String link;

    @Column(nullable = false)
    private boolean daDoc = false;

    private LocalDateTime ngayDoc;
}
