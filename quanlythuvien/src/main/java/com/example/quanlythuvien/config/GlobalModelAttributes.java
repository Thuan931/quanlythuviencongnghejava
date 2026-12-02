package com.example.quanlythuvien.config;

import com.example.quanlythuvien.entity.Category;
import com.example.quanlythuvien.entity.Notification;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.service.CartService;
import com.example.quanlythuvien.service.CategoryService;
import com.example.quanlythuvien.service.GoogleOAuthService;
import com.example.quanlythuvien.service.NotificationService;
import com.example.quanlythuvien.service.PricingService;
import com.example.quanlythuvien.service.SettingService;
import com.example.quanlythuvien.service.SettingsKeys;
import com.example.quanlythuvien.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.time.LocalDate;
import java.util.List;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAttributes {

    private static final String REQ_USER_ATTR = "__booknest_current_user";
    private static final String REQ_USER_RESOLVED_ATTR = "__booknest_current_user_resolved";

    private final UserService userService;
    private final CartService cartService;
    private final NotificationService notificationService;
    private final CategoryService categoryService;
    private final SettingService settingService;
    private final PricingService pricingService;
    private final GoogleOAuthService googleOAuthService;

    private User resolveUser(Authentication authentication, HttpServletRequest request) {
        if (request != null && Boolean.TRUE.equals(request.getAttribute(REQ_USER_RESOLVED_ATTR))) {
            return (User) request.getAttribute(REQ_USER_ATTR);
        }
        User user = userService.getCurrentUser(authentication).orElse(null);
        if (request != null) {
            request.setAttribute(REQ_USER_ATTR, user);
            request.setAttribute(REQ_USER_RESOLVED_ATTR, Boolean.TRUE);
        }
        return user;
    }

    @ModelAttribute("currentUser")
    public User currentUser(Authentication authentication, HttpServletRequest request) {
        return resolveUser(authentication, request);
    }

    @ModelAttribute("isLoggedIn")
    public boolean isLoggedIn(Authentication authentication, HttpServletRequest request) {
        return resolveUser(authentication, request) != null;
    }

    @ModelAttribute("isAdmin")
    public boolean isAdmin(Authentication authentication, HttpServletRequest request) {
        return userService.isAdmin(resolveUser(authentication, request));
    }

    @ModelAttribute("isStaff")
    public boolean isStaff(Authentication authentication, HttpServletRequest request) {
        return userService.isStaff(resolveUser(authentication, request));
    }

    @ModelAttribute("cartCount")
    public int cartCount(Authentication authentication, HttpServletRequest request) {
        User user = resolveUser(authentication, request);
        return user == null ? 0 : cartService.getCount(user);
    }

    @ModelAttribute("unreadCount")
    public long unreadCount(Authentication authentication, HttpServletRequest request) {
        User user = resolveUser(authentication, request);
        return user == null ? 0L : notificationService.countUnread(user.getId());
    }

    @ModelAttribute("recentNotifications")
    public List<Notification> recentNotifications(Authentication authentication, HttpServletRequest request) {
        User user = resolveUser(authentication, request);
        return user == null ? List.of() : notificationService.recent(user.getId());
    }

    @ModelAttribute("menuCategories")
    public List<Category> menuCategories() {
        return categoryService.findAll();
    }

    @ModelAttribute("siteName")
    public String siteName() {
        return settingService.get(SettingsKeys.SITE_NAME, "BookNest");
    }

    @ModelAttribute("siteSlogan")
    public String siteSlogan() {
        return settingService.get(SettingsKeys.SITE_SLOGAN,
                "Thư viện trực tuyến - Giao sách tận nhà - Trả sách tận nơi");
    }

    @ModelAttribute("hotline")
    public String hotline() {
        return settingService.get(SettingsKeys.HOTLINE, "1900 6363");
    }

    @ModelAttribute("contactEmail")
    public String contactEmail() {
        return settingService.get(SettingsKeys.CONTACT_EMAIL, "hotro@booknest.vn");
    }

    @ModelAttribute("storeAddress")
    public String storeAddress() {
        return settingService.get(SettingsKeys.STORE_ADDRESS, "123 Nguyễn Trãi, Hà Nội");
    }

    @ModelAttribute("policySummary")
    public String policySummary() {
        return pricingService.getRentalPolicySummary();
    }

    @ModelAttribute("demoMode")
    public boolean demoMode() {
        return settingService.getBoolean(SettingsKeys.DEMO_MODE, true);
    }

    @ModelAttribute("realGoogleOAuthEnabled")
    public boolean realGoogleOAuthEnabled() {
        return googleOAuthService.isConfigured();
    }

    @ModelAttribute("currentYear")
    public int currentYear() {
        return LocalDate.now().getYear();
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI();
    }
}
