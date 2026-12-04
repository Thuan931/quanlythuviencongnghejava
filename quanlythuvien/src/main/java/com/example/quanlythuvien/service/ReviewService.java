package com.example.quanlythuvien.service;

import com.example.quanlythuvien.dto.ReviewForm;
import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.entity.Review;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.BookCreationMethod;
import com.example.quanlythuvien.enums.NotificationType;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.BookRepository;
import com.example.quanlythuvien.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookRepository bookRepository;
    private final OrderService orderService;
    private final NotificationService notificationService;
    private final BookCreationHistoryService bookCreationHistoryService;

    public Page<Review> listForBook(Long bookId, Pageable pageable) {
        return reviewRepository.findBySachIdAndHienThiTrueOrderByNgayTaoDesc(bookId, pageable);
    }

    public List<Review> allForBook(Long bookId) {
        return reviewRepository.findBySachIdAndHienThiTrueOrderByNgayTaoDesc(bookId);
    }

    public Review ofUser(Long userId, Long bookId) {
        return reviewRepository.findByNguoiDungIdAndSachId(userId, bookId).orElse(null);
    }

    public boolean canReview(User user, Book book) {
        return orderService.canReview(user, book);
    }

    @Transactional
    public Review save(User user, Book book, ReviewForm form) {
        if (!orderService.canReview(user, book)) {
            throw new BusinessException("Bạn cần mua Ebook hoặc đã nhận sách thuê này trước khi đánh giá.");
        }
        if (form.getSoSao() < 1 || form.getSoSao() > 5) {
            throw new BusinessException("Số sao phải từ 1 đến 5.");
        }
        Review review = reviewRepository.findByNguoiDungIdAndSachId(user.getId(), book.getId())
                .orElseGet(Review::new);
        boolean isNew = review.getId() == null;
        review.setNguoiDung(user);
        review.setSach(book);
        review.setSoSao(form.getSoSao());
        review.setNoiDung(form.getNoiDung());
        review.setHienThi(true);
        reviewRepository.save(review);
        refreshBookRating(book.getId(), user);
        if (isNew) {
            notificationService.thongBaoAdmin("Đánh giá mới cho \"" + book.getTenSach() + "\"",
                    user.getHoTen() + " đánh giá " + form.getSoSao() + " sao.",
                    NotificationType.SYSTEM, "/admin/danh-gia");
        }
        return review;
    }

    @Transactional
    public void refreshBookRating(Long bookId) {
        refreshBookRating(bookId, null);
    }

    @Transactional
    public void refreshBookRating(Long bookId, User actor) {
        Book book = bookRepository.findById(bookId).orElse(null);
        if (book == null) {
            return;
        }
        BookCreationHistoryService.Snapshot before = bookCreationHistoryService.capture(book);
        Double avg = reviewRepository.avgSao(bookId);
        book.setDiemTrungBinh(avg == null ? 0 : Math.round(avg * 10.0) / 10.0);
        book.setSoDanhGia((int) reviewRepository.countBySachIdAndHienThiTrue(bookId));
        Book saved = bookRepository.save(book);
        bookCreationHistoryService.recordUpdate(before, saved, actor, BookCreationMethod.REVIEW);
    }

    public Page<Review> adminPage(boolean onlyHidden, Pageable pageable) {
        return onlyHidden
                ? reviewRepository.findByHienThiOrderByNgayTaoDesc(false, pageable)
                : reviewRepository.findAllByOrderByNgayTaoDesc(pageable);
    }

    @Transactional
    public void toggleVisible(Long id) {
        toggleVisible(id, null);
    }

    @Transactional
    public void toggleVisible(Long id, User actor) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đánh giá."));
        review.setHienThi(!review.isHienThi());
        reviewRepository.save(review);
        refreshBookRating(review.getSach().getId(), actor);
    }

    @Transactional
    public void reply(Long id, String reply) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đánh giá."));
        review.setPhanHoiAdmin(reply == null ? null : reply.trim());
        reviewRepository.save(review);
        notificationService.tao(review.getNguoiDung(), "BookNest đã phản hồi đánh giá của bạn",
                "Đánh giá cho \"" + review.getSach().getTenSach() + "\" đã được phản hồi.",
                NotificationType.SYSTEM, "/sach/" + review.getSach().getId());
    }

    @Transactional
    public void delete(Long id) {
        delete(id, null);
    }

    @Transactional
    public void delete(Long id, User actor) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Không tìm thấy đánh giá."));
        Long bookId = review.getSach().getId();
        reviewRepository.delete(review);
        refreshBookRating(bookId, actor);
    }

    public long countVisible() {
        return reviewRepository.countByHienThiTrue();
    }
}
