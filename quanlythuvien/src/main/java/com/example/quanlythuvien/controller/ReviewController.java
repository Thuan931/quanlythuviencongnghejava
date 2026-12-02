package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.dto.ReviewForm;
import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.service.BookService;
import com.example.quanlythuvien.service.ReviewService;
import com.example.quanlythuvien.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/danh-gia")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;
    private final BookService bookService;
    private final UserService userService;

    @PostMapping("/{bookId}")
    public String save(Authentication authentication,
                       @PathVariable Long bookId,
                       @Valid @ModelAttribute("reviewForm") ReviewForm form,
                       BindingResult result,
                       RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute("error",
                    result.getFieldError() != null ? result.getFieldError().getDefaultMessage() : "Đánh giá không hợp lệ.");
            return "redirect:/sach/" + bookId;
        }
        try {
            Book book = bookService.get(bookId);
            reviewService.save(user, book, form);
            redirectAttributes.addFlashAttribute("success", "Cảm ơn bạn đã gửi đánh giá cho cuốn sách!");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/sach/" + bookId;
    }
}
