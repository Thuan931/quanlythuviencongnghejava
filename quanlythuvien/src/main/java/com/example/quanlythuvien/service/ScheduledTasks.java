package com.example.quanlythuvien.service;

import com.example.quanlythuvien.entity.EbookOrder;
import com.example.quanlythuvien.entity.RentalOrder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ScheduledTasks {

    private final OrderService orderService;
    private final EbookService ebookService;
    private final SettingService settingService;
    private final TaskLogService taskLogService;

    @Scheduled(fixedDelayString = "${app.jobs.cancel-delay-ms:300000}", initialDelay = 60000)
    public void cancelExpiredPayments() {
        int minutes = Math.max(5, settingService.getInt(SettingsKeys.PAYMENT_TIMEOUT_MINUTES, 30));
        long start = System.currentTimeMillis();
        int cancelledOrders = 0;
        int cancelledEbooks = 0;
        List<RentalOrder> orders = orderService.findPendingOlderThan(minutes);
        for (RentalOrder order : orders) {
            try {
                orderService.cancel(order.getId(), null, "Tự động hủy do quá " + minutes + " phút chưa thanh toán");
                cancelledOrders++;
            } catch (Exception ex) {
                log.debug("Không hủy được đơn {}: {}", order.getMaDon(), ex.getMessage());
            }
        }
        List<EbookOrder> ebookOrders = ebookService.findPendingOlderThan(minutes);
        for (EbookOrder order : ebookOrders) {
            try {
                ebookService.cancel(order.getId(), null);
                cancelledEbooks++;
            } catch (Exception ex) {
                log.debug("Không hủy được đơn ebook {}: {}", order.getMaDon(), ex.getMessage());
            }
        }
        if (cancelledOrders + cancelledEbooks > 0) {
            taskLogService.log("Tự động hủy đơn quá hạn thanh toán",
                    "Đã hủy " + cancelledOrders + " đơn thuê và " + cancelledEbooks + " đơn ebook sau "
                            + minutes + " phút.",
                    System.currentTimeMillis() - start, true);
        }
    }

    @Scheduled(cron = "0 0 8 * * *")
    public void remindReturnDates() {
        int days = Math.max(1, settingService.getInt(SettingsKeys.REMIND_BEFORE_DAYS, 2));
        long start = System.currentTimeMillis();
        try {
            int count = orderService.remindDueSoon(days);
            taskLogService.log("Nhắc trả sách trước hạn",
                    "Đã gửi " + count + " thông báo nhắc trả sách trước " + days + " ngày.",
                    System.currentTimeMillis() - start, true);
        } catch (Exception ex) {
            taskLogService.log("Nhắc trả sách trước hạn", "Lỗi: " + ex.getMessage(),
                    System.currentTimeMillis() - start, false);
        }
    }
}
