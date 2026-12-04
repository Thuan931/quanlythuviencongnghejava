package com.example.quanlythuvien.service;

import com.example.quanlythuvien.dto.CartTotals;
import com.example.quanlythuvien.dto.CheckoutForm;
import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.entity.CartItem;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.enums.BookStatus;
import com.example.quanlythuvien.enums.ShippingMethod;
import com.example.quanlythuvien.exception.BusinessException;
import com.example.quanlythuvien.repository.BookRepository;
import com.example.quanlythuvien.repository.CartItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final BookRepository bookRepository;
    private final PricingService pricingService;
    private final WalletService walletService;

    public List<CartItem> getItems(User user) {
        return cartItemRepository.findByNguoiDungIdOrderByNgayTaoDesc(user.getId());
    }

    public int getCount(User user) {
        return cartItemRepository.sumSoLuong(user.getId());
    }

    @Transactional
    public void add(User user, Long bookId, int quantity) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy sách."));
        if (book.getTrangThai() != BookStatus.ACTIVE || !book.isChoThue()) {
            throw new BusinessException("Sách này hiện không cho thuê.");
        }
        int qty = Math.max(1, quantity);
        CartItem item = cartItemRepository.findByNguoiDungIdAndSachId(user.getId(), bookId).orElse(null);
        int current = item == null ? 0 : item.getSoLuong();
        int wanted = current + qty;
        if (wanted > book.getSoLuongCon()) {
            throw new BusinessException("Chỉ còn " + book.getSoLuongCon() + " bản sách này trong kho.");
        }
        if (item == null) {
            item = new CartItem();
            item.setNguoiDung(user);
            item.setSach(book);
        }
        item.setSoLuong(wanted);
        cartItemRepository.save(item);
    }

    @Transactional
    public void update(User user, Long itemId, int quantity) {
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy sách trong giỏ."));
        if (!item.getNguoiDung().getId().equals(user.getId())) {
            throw new BusinessException("Bạn không có quyền thay đổi giỏ hàng này.");
        }
        if (quantity <= 0) {
            cartItemRepository.delete(item);
            return;
        }
        if (quantity > item.getSach().getSoLuongCon()) {
            throw new BusinessException("Chỉ còn " + item.getSach().getSoLuongCon() + " bản trong kho.");
        }
        item.setSoLuong(quantity);
        cartItemRepository.save(item);
    }

    @Transactional
    public void remove(User user, Long itemId) {
        CartItem item = cartItemRepository.findById(itemId)
                .orElseThrow(() -> new BusinessException("Không tìm thấy sách trong giỏ."));
        if (!item.getNguoiDung().getId().equals(user.getId())) {
            throw new BusinessException("Bạn không có quyền thay đổi giỏ hàng này.");
        }
        cartItemRepository.delete(item);
    }

    @Transactional
    public void clear(User user) {
        cartItemRepository.deleteByNguoiDungId(user.getId());
    }

    public CartTotals getTotals(User user, int days, ShippingMethod shippingMethod) {
        return getTotals(user, days, shippingMethod, false);
    }

    public CartTotals getTotals(User user, int days, ShippingMethod shippingMethod, boolean cod) {
        List<CartItem> items = getItems(user);
        int safeDays = Math.max(1, Math.min(days, pricingService.getMaxRentalDays()));
        BigDecimal rentalFee = BigDecimal.ZERO;
        BigDecimal deposit = BigDecimal.ZERO;
        for (CartItem item : items) {
            rentalFee = rentalFee.add(pricingService.calcRentalFee(item.getSach(), safeDays, item.getSoLuong()));
            deposit = deposit.add(pricingService.calcDeposit(item.getSach(), item.getSoLuong()));
        }
        BigDecimal shipping = pricingService.calcShipping(shippingMethod);
        BigDecimal shippingPayable = cod ? BigDecimal.ZERO : shipping;
        BigDecimal total = rentalFee.add(deposit).add(shippingPayable);
        BigDecimal available = walletService.getAvailable(user);
        return new CartTotals(items, rentalFee, deposit, shipping, total, available,
                available.compareTo(total) >= 0);
    }

    public CartTotals getPurchaseTotals(User user, ShippingMethod shippingMethod, boolean cod) {
        List<CartItem> items = getItems(user);
        BigDecimal purchasePrice = BigDecimal.ZERO;
        for (CartItem item : items) {
            purchasePrice = purchasePrice.add(item.getSach().getGiaBia().multiply(BigDecimal.valueOf(item.getSoLuong())));
        }
        BigDecimal shipping = pricingService.calcShipping(shippingMethod);
        BigDecimal shippingPayable = cod ? BigDecimal.ZERO : shipping;
        BigDecimal total = purchasePrice.add(shippingPayable);
        BigDecimal available = walletService.getAvailable(user);
        return new CartTotals(items, purchasePrice, BigDecimal.ZERO, shipping, total, available,
                available.compareTo(total) >= 0);
    }

    public CheckoutForm createCheckoutForm(User user, int days, ShippingMethod shippingMethod) {
        CheckoutForm form = new CheckoutForm();
        form.setNguoiNhan(user.getHoTen());
        form.setSoDienThoai(user.getSoDienThoai());
        form.setDiaChiGiao(user.getDiaChi());
        form.setSoNgayThue(days);
        form.setPhuongThucVanChuyen(shippingMethod);
        return form;
    }
}
