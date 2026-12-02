package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.dto.DemoAccount;
import com.example.quanlythuvien.dto.GoogleEmailForm;
import com.example.quanlythuvien.dto.GoogleOtpForm;
import com.example.quanlythuvien.dto.RegisterForm;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.service.EmailService;
import com.example.quanlythuvien.service.GoogleOAuthService;
import com.example.quanlythuvien.service.SettingService;
import com.example.quanlythuvien.service.SettingsKeys;
import com.example.quanlythuvien.service.UserService;
import com.example.quanlythuvien.util.CodeGenerator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private static final String SESSION_EMAIL = "googleEmail";
    private static final String SESSION_NAME = "googleHoTen";
    private static final String SESSION_OTP = "googleOtp";
    private static final String SESSION_EXPIRES = "googleOtpExpires";
    private static final String SESSION_SENT_REAL = "googleOtpSentReal";
    private static final String SESSION_OAUTH_STATE = "googleOAuthState";
    private static final String SESSION_OAUTH_REDIRECT = "googleOAuthRedirect";

    private static final String SESSION_REG_FORM = "pendingRegisterForm";
    private static final String SESSION_REG_OTP = "pendingRegisterOtp";
    private static final String SESSION_REG_EXPIRES = "pendingRegisterExpires";
    private static final String SESSION_REG_SENT_REAL = "pendingRegisterSentReal";

    private final UserService userService;
    private final UserDetailsService userDetailsService;
    private final GoogleOAuthService googleOAuthService;
    private final EmailService emailService;
    private final SettingService settingService;

    @GetMapping("/dang-nhap")
    public String login(Authentication authentication,
                        @RequestParam(required = false) String error,
                        @RequestParam(required = false) String logout,
                        Model model) {
        if (isLoggedIn(authentication)) {
            return userService.getCurrentUser(authentication)
                    .map(user -> userService.isStaff(user) ? "redirect:/admin" : "redirect:/")
                    .orElse("redirect:/");
        }
        List<DemoAccount> accounts = new ArrayList<>();
        userService.findByEmail("admin@booknest.vn").ifPresent(user -> accounts.add(new DemoAccount(user, "Admin@123")));
        userService.findByEmail("staff@booknest.vn").ifPresent(user -> accounts.add(new DemoAccount(user, "Staff@123")));
        userService.findByEmail("docgia@booknest.vn").ifPresent(user -> accounts.add(new DemoAccount(user, "Docgia@123")));
        model.addAttribute("demoAccounts", accounts);
        model.addAttribute("hasError", error != null);
        model.addAttribute("hasLogout", logout != null);
        model.addAttribute("realGoogleOAuthEnabled", googleOAuthService.isConfigured());
        return "auth/login";
    }

    @GetMapping("/dang-ky")
    public String registerPage(Authentication authentication, Model model) {
        if (isLoggedIn(authentication)) {
            return "redirect:/";
        }
        model.addAttribute("form", new RegisterForm());
        model.addAttribute("requireEmailOtp", settingService.getBoolean(SettingsKeys.REQUIRE_EMAIL_OTP, false));
        model.addAttribute("realGoogleOAuthEnabled", googleOAuthService.isConfigured());
        return "auth/register";
    }

    @PostMapping("/dang-ky")
    public String register(@Valid @ModelAttribute("form") RegisterForm form,
                           BindingResult result,
                           HttpSession session,
                           HttpServletRequest request,
                           HttpServletResponse response,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("requireEmailOtp", settingService.getBoolean(SettingsKeys.REQUIRE_EMAIL_OTP, false));
            return "auth/register";
        }
        if (userService.findByEmail(form.getEmail()).isPresent()) {
            model.addAttribute("error", "Email này đã được sử dụng. Vui lòng đăng nhập hoặc dùng email khác.");
            return "auth/register";
        }
        if (!form.getMatKhau().equals(form.getXacNhanMatKhau())) {
            model.addAttribute("error", "Mật khẩu xác nhận không khớp.");
            return "auth/register";
        }
        if (!form.isDongYDieuKhoan()) {
            model.addAttribute("error", "Vui lòng đồng ý với điều khoản sử dụng.");
            return "auth/register";
        }

        boolean requireOtp = settingService.getBoolean(SettingsKeys.REQUIRE_EMAIL_OTP, false);
        if (requireOtp) {
            String otp = CodeGenerator.otpCode();
            boolean sentReal = trySendOtpEmail(form.getEmail().trim().toLowerCase(), form.getHoTen(), otp);
            if (!sentReal && !settingService.getBoolean(SettingsKeys.DEMO_MODE, true)) {
                model.addAttribute("error", "Chưa cấu hình SMTP gửi OTP qua Gmail và chế độ demo đang tắt.");
                return "auth/register";
            }
            session.setAttribute(SESSION_REG_FORM, form);
            session.setAttribute(SESSION_REG_OTP, otp);
            session.setAttribute(SESSION_REG_EXPIRES, LocalDateTime.now().plusMinutes(5));
            session.setAttribute(SESSION_REG_SENT_REAL, sentReal);
            redirectAttributes.addFlashAttribute("success", sentReal
                    ? "Mã xác thực 6 chữ số đã được gửi tới Gmail " + form.getEmail() + "."
                    : "Mã OTP mô phỏng đã được tạo cho " + form.getEmail() + ".");
            return "redirect:/dang-ky/xac-thuc";
        }

        try {
            User user = userService.register(form);
            autoLogin(user.getEmail(), request, response);
            redirectAttributes.addFlashAttribute("success", "Tạo tài khoản thành công. Chào mừng bạn đến BookNest!");
            return "redirect:/";
        } catch (BusinessException ex) {
            model.addAttribute("error", ex.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/dang-ky/xac-thuc")
    public String registerOtpPage(HttpSession session, Model model) {
        RegisterForm pending = (RegisterForm) session.getAttribute(SESSION_REG_FORM);
        String otp = (String) session.getAttribute(SESSION_REG_OTP);
        if (pending == null || otp == null) {
            return "redirect:/dang-ky";
        }
        boolean sentReal = Boolean.TRUE.equals(session.getAttribute(SESSION_REG_SENT_REAL));
        model.addAttribute("maskedEmail", maskEmail(pending.getEmail()));
        model.addAttribute("sentViaEmail", sentReal);
        model.addAttribute("demoOtp", !sentReal && settingService.getBoolean(SettingsKeys.DEMO_MODE, true) ? otp : null);
        model.addAttribute("form", new GoogleOtpForm());
        return "auth/register-otp";
    }

    @PostMapping("/dang-ky/xac-thuc")
    public String registerOtpSubmit(@Valid @ModelAttribute("form") GoogleOtpForm otpForm,
                                    BindingResult result,
                                    HttpSession session,
                                    HttpServletRequest request,
                                    HttpServletResponse response,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        RegisterForm pending = (RegisterForm) session.getAttribute(SESSION_REG_FORM);
        String otp = (String) session.getAttribute(SESSION_REG_OTP);
        LocalDateTime expires = (LocalDateTime) session.getAttribute(SESSION_REG_EXPIRES);
        if (pending == null || otp == null || expires == null) {
            return "redirect:/dang-ky";
        }
        boolean sentReal = Boolean.TRUE.equals(session.getAttribute(SESSION_REG_SENT_REAL));
        if (result.hasErrors()) {
            populateRegOtpModel(model, pending.getEmail(), otp, sentReal);
            return "auth/register-otp";
        }
        if (LocalDateTime.now().isAfter(expires)) {
            populateRegOtpModel(model, pending.getEmail(), otp, sentReal);
            model.addAttribute("error", "Mã xác thực đã hết hạn. Vui lòng đăng ký lại.");
            return "auth/register-otp";
        }
        if (!otp.equals(otpForm.getMaXacThuc().trim())) {
            populateRegOtpModel(model, pending.getEmail(), otp, sentReal);
            model.addAttribute("error", "Mã xác thực không đúng.");
            return "auth/register-otp";
        }
        try {
            User user = userService.register(pending);
            session.removeAttribute(SESSION_REG_FORM);
            session.removeAttribute(SESSION_REG_OTP);
            session.removeAttribute(SESSION_REG_EXPIRES);
            session.removeAttribute(SESSION_REG_SENT_REAL);
            autoLogin(user.getEmail(), request, response);
            redirectAttributes.addFlashAttribute("success", "Xác thực Gmail thành công. Chào mừng bạn đến BookNest!");
            return "redirect:/";
        } catch (BusinessException ex) {
            populateRegOtpModel(model, pending.getEmail(), otp, sentReal);
            model.addAttribute("error", ex.getMessage());
            return "auth/register-otp";
        }
    }

    @GetMapping("/google")
    public String googleChoose(@RequestParam(required = false) String demo,
                               HttpServletRequest request,
                               HttpSession session,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        boolean googleDemo = settingService.getBoolean(SettingsKeys.GOOGLE_DEMO, true);
        if (!googleOAuthService.isConfigured() && !googleDemo) {
            redirectAttributes.addFlashAttribute("error",
                    "Đăng nhập Google chưa được cấu hình và chế độ mô phỏng đang tắt.");
            return "redirect:/dang-nhap";
        }
        if (googleOAuthService.isConfigured() && !googleDemo && !"1".equals(demo)) {
            return redirectToGoogleOAuth(request, session);
        }
        List<User> accounts = new ArrayList<>();
        userService.findByEmail("admin@booknest.vn").ifPresent(accounts::add);
        userService.findByEmail("staff@booknest.vn").ifPresent(accounts::add);
        userService.findCustomers().stream().limit(3).forEach(accounts::add);
        model.addAttribute("googleAccounts", accounts);
        model.addAttribute("form", new GoogleEmailForm());
        model.addAttribute("realGoogleOAuthEnabled", googleOAuthService.isConfigured());
        model.addAttribute("smtpConfigured", emailService.isConfigured());
        return "auth/google-choose";
    }

    @GetMapping("/google/oauth2")
    public String googleOAuthStart(HttpServletRequest request, HttpSession session,
                                   RedirectAttributes redirectAttributes) {
        if (!googleOAuthService.isConfigured()) {
            if (!settingService.getBoolean(SettingsKeys.GOOGLE_DEMO, true)) {
                redirectAttributes.addFlashAttribute("error",
                        "Chưa cấu hình Google OAuth2 Client ID / Secret và đăng nhập Google mô phỏng đang tắt.");
                return "redirect:/dang-nhap";
            }
            redirectAttributes.addFlashAttribute("error",
                    "Chưa cấu hình Google OAuth2 Client ID / Secret trong Cài đặt hệ thống. Đang dùng chế độ chọn tài khoản / xác thực Gmail OTP.");
            return "redirect:/google?demo=1";
        }
        return redirectToGoogleOAuth(request, session);
    }

    @GetMapping("/google/callback")
    public String googleOAuthCallback(@RequestParam(required = false) String code,
                                      @RequestParam(required = false) String state,
                                      @RequestParam(required = false) String error,
                                      HttpSession session,
                                      HttpServletRequest request,
                                      HttpServletResponse response,
                                      RedirectAttributes redirectAttributes) {
        if (error != null && !error.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Bạn đã hủy đăng nhập Google (" + error + ").");
            return "redirect:/dang-nhap";
        }
        String expectedState = (String) session.getAttribute(SESSION_OAUTH_STATE);
        String redirectUri = (String) session.getAttribute(SESSION_OAUTH_REDIRECT);
        session.removeAttribute(SESSION_OAUTH_STATE);
        session.removeAttribute(SESSION_OAUTH_REDIRECT);
        if (expectedState == null || !expectedState.equals(state) || code == null || code.isBlank()) {
            redirectAttributes.addFlashAttribute("error", "Phiên xác thực Google OAuth2 không hợp lệ hoặc đã hết hạn.");
            return "redirect:/dang-nhap";
        }
        try {
            String callbackUrl = redirectUri != null ? redirectUri : googleOAuthService.buildCallbackUrl(request);
            GoogleOAuthService.GoogleUserInfo info = googleOAuthService.exchangeCodeAndGetUserInfo(code, callbackUrl);
            User user = userService.createOrLinkGoogle(info.email(), info.name(), info.picture());
            autoLogin(user.getEmail(), request, response);
            redirectAttributes.addFlashAttribute("success",
                    "Google đã xác thực tài khoản " + user.getEmail() + ". Chào mừng bạn đến BookNest!");
            return userService.isStaff(user) ? "redirect:/admin" : "redirect:/";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/dang-nhap";
        }
    }

    @GetMapping("/google/email")
    public String googleEmail(@RequestParam(required = false) String email, Model model) {
        GoogleEmailForm form = new GoogleEmailForm();
        form.setEmail(email);
        model.addAttribute("form", form);
        model.addAttribute("smtpConfigured", emailService.isConfigured());
        return "auth/google-email";
    }

    @PostMapping("/google/email")
    public String googleEmailSubmit(@Valid @ModelAttribute("form") GoogleEmailForm form,
                                    BindingResult result,
                                    HttpSession session,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("smtpConfigured", emailService.isConfigured());
            return "auth/google-email";
        }
        String email = form.getEmail().trim().toLowerCase();
        String hoTen = form.getHoTen().trim();
        String otp = CodeGenerator.otpCode();
        boolean sentReal = trySendOtpEmail(email, hoTen, otp);
        if (!sentReal && !settingService.getBoolean(SettingsKeys.DEMO_MODE, true)) {
            model.addAttribute("error", "Không gửi được mã OTP tới Gmail và chế độ demo đang tắt.");
            model.addAttribute("smtpConfigured", emailService.isConfigured());
            return "auth/google-email";
        }
        session.setAttribute(SESSION_EMAIL, email);
        session.setAttribute(SESSION_NAME, hoTen);
        session.setAttribute(SESSION_OTP, otp);
        session.setAttribute(SESSION_EXPIRES, LocalDateTime.now().plusMinutes(5));
        session.setAttribute(SESSION_SENT_REAL, sentReal);
        redirectAttributes.addFlashAttribute("success", sentReal
                ? "Mã xác thực đã được gửi thật tới hộp thư Gmail " + email
                : "Mã xác thực (chế độ mô phỏng) đã được tạo cho " + email);
        return "redirect:/google/otp";
    }

    @GetMapping("/google/otp")
    public String googleOtp(HttpSession session, Model model) {
        String email = (String) session.getAttribute(SESSION_EMAIL);
        String otp = (String) session.getAttribute(SESSION_OTP);
        if (email == null || otp == null) {
            return "redirect:/google/email";
        }
        boolean sentReal = Boolean.TRUE.equals(session.getAttribute(SESSION_SENT_REAL));
        model.addAttribute("maskedEmail", maskEmail(email));
        model.addAttribute("sentViaEmail", sentReal);
        model.addAttribute("demoOtp", !sentReal && settingService.getBoolean(SettingsKeys.DEMO_MODE, true) ? otp : null);
        model.addAttribute("form", new GoogleOtpForm());
        return "auth/google-otp";
    }

    @PostMapping("/google/otp")
    public String googleOtpSubmit(@Valid @ModelAttribute("form") GoogleOtpForm form,
                                  BindingResult result,
                                  HttpSession session,
                                  HttpServletRequest request,
                                  HttpServletResponse response,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        String email = (String) session.getAttribute(SESSION_EMAIL);
        String name = (String) session.getAttribute(SESSION_NAME);
        String otp = (String) session.getAttribute(SESSION_OTP);
        LocalDateTime expires = (LocalDateTime) session.getAttribute(SESSION_EXPIRES);
        if (email == null || otp == null || expires == null) {
            return "redirect:/google/email";
        }
        boolean sentReal = Boolean.TRUE.equals(session.getAttribute(SESSION_SENT_REAL));
        if (result.hasErrors()) {
            populateGoogleOtpModel(model, email, otp, sentReal);
            return "auth/google-otp";
        }
        if (LocalDateTime.now().isAfter(expires)) {
            populateGoogleOtpModel(model, email, otp, sentReal);
            model.addAttribute("error", "Mã xác thực đã hết hạn. Vui lòng gửi lại mã mới.");
            return "auth/google-otp";
        }
        if (!otp.equals(form.getMaXacThuc().trim())) {
            populateGoogleOtpModel(model, email, otp, sentReal);
            model.addAttribute("error", "Mã xác thực không đúng. Vui lòng kiểm tra và thử lại.");
            return "auth/google-otp";
        }
        try {
            User user = userService.createOrLinkGoogle(email, name);
            session.removeAttribute(SESSION_EMAIL);
            session.removeAttribute(SESSION_NAME);
            session.removeAttribute(SESSION_OTP);
            session.removeAttribute(SESSION_EXPIRES);
            session.removeAttribute(SESSION_SENT_REAL);
            autoLogin(user.getEmail(), request, response);
            redirectAttributes.addFlashAttribute("success", "Xác thực Google thành công. Chào mừng bạn đến BookNest!");
            return userService.isStaff(user) ? "redirect:/admin" : "redirect:/";
        } catch (BusinessException ex) {
            populateGoogleOtpModel(model, email, otp, sentReal);
            model.addAttribute("error", ex.getMessage());
            return "auth/google-otp";
        }
    }

    @GetMapping("/google/huy")
    public String cancelGoogle(HttpSession session) {
        session.removeAttribute(SESSION_EMAIL);
        session.removeAttribute(SESSION_NAME);
        session.removeAttribute(SESSION_OTP);
        session.removeAttribute(SESSION_EXPIRES);
        session.removeAttribute(SESSION_SENT_REAL);
        return "redirect:/dang-nhap";
    }

    private String redirectToGoogleOAuth(HttpServletRequest request, HttpSession session) {
        String state = UUID.randomUUID().toString();
        String callback = googleOAuthService.buildCallbackUrl(request);
        session.setAttribute(SESSION_OAUTH_STATE, state);
        session.setAttribute(SESSION_OAUTH_REDIRECT, callback);
        return "redirect:" + googleOAuthService.buildAuthorizationUrl(request, state);
    }

    private boolean trySendOtpEmail(String email, String hoTen, String otp) {
        if (!emailService.isConfigured()) {
            return false;
        }
        try {
            emailService.sendOtp(email, hoTen, otp);
            return true;
        } catch (Exception ex) {
            log.warn("Gửi email OTP thất bại, chuyển sang fallback nếu demo mode bật: {}", ex.getMessage());
            return false;
        }
    }

    private void populateGoogleOtpModel(Model model, String email, String otp, boolean sentReal) {
        model.addAttribute("maskedEmail", maskEmail(email));
        model.addAttribute("sentViaEmail", sentReal);
        model.addAttribute("demoOtp", !sentReal && settingService.getBoolean(SettingsKeys.DEMO_MODE, true) ? otp : null);
    }

    private void populateRegOtpModel(Model model, String email, String otp, boolean sentReal) {
        model.addAttribute("maskedEmail", maskEmail(email));
        model.addAttribute("sentViaEmail", sentReal);
        model.addAttribute("demoOtp", !sentReal && settingService.getBoolean(SettingsKeys.DEMO_MODE, true) ? otp : null);
    }

    private void autoLogin(String email, HttpServletRequest request, HttpServletResponse response) {
        UserDetails details = userDetailsService.loadUserByUsername(email);
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                details, details.getPassword(), details.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context, request, response);
        userService.findByEmail(email).ifPresent(userService::markLogin);
    }

    private boolean isLoggedIn(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    private String maskEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 1) {
            return email;
        }
        return email.charAt(0) + "***" + email.substring(at);
    }
}
