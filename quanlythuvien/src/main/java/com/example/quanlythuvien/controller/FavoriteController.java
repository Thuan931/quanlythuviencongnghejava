package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.service.FavoriteService;
import com.example.quanlythuvien.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

@Controller
@RequestMapping("/yeu-thich")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;
    private final UserService userService;

    @GetMapping
    public String list(Authentication authentication, Model model) {
        User user = userService.requireUser(authentication);
        model.addAttribute("favorites", favoriteService.list(user));
        return "account/favorites";
    }

    @PostMapping("/toggle/{bookId}")
    public Object toggle(Authentication authentication,
                         @PathVariable Long bookId,
                         HttpServletRequest request,
                         RedirectAttributes redirectAttributes) {
        User user = userService.requireUser(authentication);
        boolean added = favoriteService.toggle(user, bookId);
        if (isAjax(request)) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("success", true);
            body.put("favorite", added);
            body.put("count", favoriteService.countForBook(bookId));
            return ResponseEntity.ok(body);
        }
        redirectAttributes.addFlashAttribute("success",
                added ? "Đã thêm sách vào danh sách yêu thích." : "Đã bỏ sách khỏi danh sách yêu thích.");
        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null && !referer.isBlank() ? referer : "/sach/" + bookId);
    }

    private boolean isAjax(HttpServletRequest request) {
        String accept = request.getHeader("Accept");
        return "XMLHttpRequest".equalsIgnoreCase(request.getHeader("X-Requested-With"))
                || (accept != null && accept.contains("application/json"));
    }
}
