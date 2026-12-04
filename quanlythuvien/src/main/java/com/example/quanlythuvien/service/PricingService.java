package com.example.quanlythuvien.service;

import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.enums.ShippingMethod;
import com.example.quanlythuvien.util.MoneyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service("pricing")
@RequiredArgsConstructor
public class PricingService {

    private final SettingService settingService;

    public int getRentalPeriodDays() {
        return Math.max(1, settingService.getInt(SettingsKeys.RENTAL_PERIOD_DAYS, 14));
    }

    public int getMaxRentalDays() {
        return Math.max(getRentalPeriodDays(), settingService.getInt(SettingsKeys.MAX_RENTAL_DAYS, 60));
    }

    public BigDecimal getRentalFeePercent() {
        return settingService.getDecimal(SettingsKeys.RENTAL_FEE_PERCENT, "10");
    }

    public BigDecimal getDepositMultiplier() {
        return settingService.getDecimal(SettingsKeys.DEPOSIT_MULTIPLIER, "1.25");
    }

    public BigDecimal getLateFeePerDay() {
        return MoneyUtils.vnd(settingService.getDecimal(SettingsKeys.LATE_FEE_PER_DAY, "5000"));
    }

    public BigDecimal getDamagePercent() {
        return settingService.getDecimal(SettingsKeys.DAMAGE_PERCENT, "50");
    }

    public BigDecimal calcRentalFee(Book book, int days, int quantity) {
        if (book == null || book.getGiaBia() == null || quantity <= 0) {
            return BigDecimal.ZERO;
        }
        int periodDays = getRentalPeriodDays();
        int periods = Math.max(1, (int) Math.ceil(days / (double) periodDays));
        BigDecimal base = book.getGiaBia()
                .multiply(getRentalFeePercent())
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf((long) periods * quantity));
        return MoneyUtils.vnd(base);
    }

    public BigDecimal calcDeposit(Book book, int quantity) {
        if (book == null || book.getGiaBia() == null || quantity <= 0) {
            return BigDecimal.ZERO;
        }
        return MoneyUtils.vnd(book.getGiaBia()
                .multiply(getDepositMultiplier())
                .multiply(BigDecimal.valueOf(quantity)));
    }

    public BigDecimal calcShipping(ShippingMethod method) {
        if (method == null) {
            return BigDecimal.ZERO;
        }
        return switch (method) {
            case EXPRESS -> MoneyUtils.vnd(settingService.getDecimal(SettingsKeys.SHIPPING_EXPRESS, "40000"));
            case STANDARD -> MoneyUtils.vnd(settingService.getDecimal(SettingsKeys.SHIPPING_STANDARD, "20000"));
        };
    }

    public BigDecimal calcLateFee(long daysLate) {
        if (daysLate <= 0) {
            return BigDecimal.ZERO;
        }
        return MoneyUtils.vnd(getLateFeePerDay().multiply(BigDecimal.valueOf(daysLate)));
    }

    public BigDecimal calcDamagePenalty(Book book, int quantity) {
        if (book == null || book.getGiaBia() == null) {
            return BigDecimal.ZERO;
        }
        return MoneyUtils.vnd(book.getGiaBia()
                .multiply(getDamagePercent())
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(quantity)));
    }

    public BigDecimal calcLostPenalty(Book book, int quantity) {
        if (book == null || book.getGiaBia() == null) {
            return BigDecimal.ZERO;
        }
        return MoneyUtils.vnd(book.getGiaBia().multiply(BigDecimal.valueOf(quantity)));
    }

    public BigDecimal getDefaultRentalFee(Book book) {
        return calcRentalFee(book, getRentalPeriodDays(), 1);
    }

    public BigDecimal getDefaultDeposit(Book book) {
        return calcDeposit(book, 1);
    }

    public String getRentalPolicySummary() {
        return "Phí thuê " + getRentalFeePercent().stripTrailingZeros().toPlainString() + "% giá bìa / "
                + getRentalPeriodDays() + " ngày; tiền cọc "
                + getDepositMultiplier().stripTrailingZeros().toPlainString() + " lần giá bìa.";
    }
}
