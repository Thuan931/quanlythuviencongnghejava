package com.example.quanlythuvien.controller;

import com.example.quanlythuvien.dto.ReviewForm;
import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.entity.Category;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.ShippingMethod;
import com.example.quanlythuvien.service.BookService;
import com.example.quanlythuvien.service.CategoryService;
import com.example.quanlythuvien.service.EbookService;
import com.example.quanlythuvien.service.FavoriteService;
import com.example.quanlythuvien.service.OrderService;
import com.example.quanlythuvien.service.PricingService;
import com.example.quanlythuvien.service.ReviewService;
import com.example.quanlythuvien.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final BookService bookService;
    private final CategoryService categoryService;
    private final UserService userService;
    private final ReviewService reviewService;
    private final FavoriteService favoriteService;
    private final EbookService ebookService;
    private final OrderService orderService;
    private final PricingService pricingService;

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("latestBooks", bookService.latest());
        model.addAttribute("bestSellerBooks", bookService.bestSellers());
        model.addAttribute("ebookBooks", bookService.newEbooks());
        model.addAttribute("trendingBooks", bookService.trending(6));
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("totalBooks", bookService.countAll());
        model.addAttribute("totalCustomers", userService.countCustomers());
        model.addAttribute("totalEbooks", bookService.countEbooks());
        model.addAttribute("totalOrders", orderService.countAll());
        model.addAttribute("policySummary", pricingService.getRentalPolicySummary());
        return "home";
    }

    @GetMapping("/sach")
    public String books(@RequestParam(required = false) String kw,
                        @RequestParam(required = false) Long theLoai,
                        @RequestParam(defaultValue = "false") boolean ebook,
                        @RequestParam(defaultValue = "moi-nhat") String sort,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "12") int size,
                        Model model) {
        Page<Book> books = bookService.searchPublic(kw, theLoai, ebook, page, size, sort);
        model.addAttribute("books", books);
        model.addAttribute("kw", kw);
        model.addAttribute("theLoaiId", theLoai);
        model.addAttribute("chiEbook", ebook);
        model.addAttribute("sort", sort);
        model.addAttribute("categories", categoryService.findAll());
        if (theLoai != null) {
            Category category = categoryService.get(theLoai);
            model.addAttribute("currentCategory", category);
        }
        return "books";
    }

    @GetMapping("/sach/{id}")
    public String bookDetail(@PathVariable Long id, Authentication authentication, Model model) {
        Book book = bookService.get(id);
        User user = userService.getCurrentUser(authentication).orElse(null);
        bookService.incrementView(book);
        model.addAttribute("book", book);
        model.addAttribute("relatedBooks", bookService.related(book, 6));
        model.addAttribute("reviews", reviewService.allForBook(id));
        model.addAttribute("reviewForm", new ReviewForm());
        model.addAttribute("canReview", reviewService.canReview(user, book));
        model.addAttribute("reviewed", user == null ? null : reviewService.ofUser(user.getId(), id));
        model.addAttribute("isFavorite", user != null && favoriteService.isFavorite(user, id));
        model.addAttribute("favoriteCount", favoriteService.countForBook(id));
        model.addAttribute("ebookAccess", user == null ? null : ebookService.getAccess(user, book));
        model.addAttribute("ebookPrice", book.getGiaBanEbook());
        model.addAttribute("rentalFee", pricingService.getDefaultRentalFee(book));
        model.addAttribute("deposit", pricingService.getDefaultDeposit(book));
        model.addAttribute("rentalDays", pricingService.getRentalPeriodDays());
        return "book-detail";
    }

    @GetMapping("/the-loai/{id}")
    public String category(@PathVariable Long id) {
        return "redirect:/sach?theLoai=" + id;
    }

    @GetMapping("/tim-kiem")
    public String search(@RequestParam(required = false) String kw, RedirectAttributes redirectAttributes) {
        if (kw != null && !kw.isBlank()) {
            redirectAttributes.addAttribute("kw", kw.trim());
        }
        return "redirect:/sach";
    }

    @GetMapping("/gioi-thieu")
    public String about(Model model) {
        model.addAttribute("totalBooks", bookService.countAll());
        model.addAttribute("totalCustomers", userService.countCustomers());
        model.addAttribute("categories", categoryService.findAll());
        return "about";
    }

    @GetMapping("/lien-he")
    public String contact() {
        return "contact";
    }

    @GetMapping("/chinh-sach")
    public String policy(Model model) {
        model.addAttribute("rentalDays", pricingService.getRentalPeriodDays());
        model.addAttribute("maxDays", pricingService.getMaxRentalDays());
        model.addAttribute("feePercent", pricingService.getRentalFeePercent());
        model.addAttribute("depositMultiplier", pricingService.getDepositMultiplier());
        model.addAttribute("standardShipping", pricingService.calcShipping(ShippingMethod.STANDARD));
        model.addAttribute("expressShipping", pricingService.calcShipping(ShippingMethod.EXPRESS));
        model.addAttribute("lateFee", pricingService.getLateFeePerDay());
        model.addAttribute("damagePercent", pricingService.getDamagePercent());
        return "policy";
    }

    @GetMapping("/loi/403")
    public String forbidden() {
        return "error/403";
    }

    @GetMapping("/loi/500")
    public String serverError() {
        return "error/500";
    }
}
