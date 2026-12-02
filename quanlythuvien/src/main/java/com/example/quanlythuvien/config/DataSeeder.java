package com.example.quanlythuvien.config;

import com.example.quanlythuvien.entity.AppSetting;
import com.example.quanlythuvien.entity.Book;
import com.example.quanlythuvien.entity.CartItem;
import com.example.quanlythuvien.entity.Category;
import com.example.quanlythuvien.entity.EbookAccess;
import com.example.quanlythuvien.entity.EbookOrder;
import com.example.quanlythuvien.entity.Favorite;
import com.example.quanlythuvien.entity.NetworkLog;
import com.example.quanlythuvien.entity.Notification;
import com.example.quanlythuvien.entity.OrderStatusHistory;
import com.example.quanlythuvien.entity.RentalOrder;
import com.example.quanlythuvien.entity.RentalOrderItem;
import com.example.quanlythuvien.entity.Review;
import com.example.quanlythuvien.entity.TaskLog;
import com.example.quanlythuvien.entity.TopUp;
import com.example.quanlythuvien.entity.User;
import com.example.quanlythuvien.entity.Wallet;
import com.example.quanlythuvien.entity.WalletTransaction;
import com.example.quanlythuvien.entity.WithdrawRequest;
import com.example.quanlythuvien.enums.BookStatus;
import com.example.quanlythuvien.enums.EbookOrderStatus;
import com.example.quanlythuvien.enums.NotificationType;
import com.example.quanlythuvien.enums.OrderStatus;
import com.example.quanlythuvien.enums.PaymentMethod;
import com.example.quanlythuvien.enums.PaymentStatus;
import com.example.quanlythuvien.enums.Role;
import com.example.quanlythuvien.enums.ShippingMethod;
import com.example.quanlythuvien.enums.TopUpStatus;
import com.example.quanlythuvien.enums.WalletTxType;
import com.example.quanlythuvien.enums.WithdrawStatus;
import com.example.quanlythuvien.repository.AppSettingRepository;
import com.example.quanlythuvien.repository.BookRepository;
import com.example.quanlythuvien.repository.CartItemRepository;
import com.example.quanlythuvien.repository.CategoryRepository;
import com.example.quanlythuvien.repository.EbookAccessRepository;
import com.example.quanlythuvien.repository.EbookOrderRepository;
import com.example.quanlythuvien.repository.FavoriteRepository;
import com.example.quanlythuvien.repository.NetworkLogRepository;
import com.example.quanlythuvien.repository.NotificationRepository;
import com.example.quanlythuvien.repository.RentalOrderRepository;
import com.example.quanlythuvien.repository.ReviewRepository;
import com.example.quanlythuvien.repository.TaskLogRepository;
import com.example.quanlythuvien.repository.TopUpRepository;
import com.example.quanlythuvien.repository.UserRepository;
import com.example.quanlythuvien.repository.WalletRepository;
import com.example.quanlythuvien.repository.WalletTransactionRepository;
import com.example.quanlythuvien.repository.WithdrawRequestRepository;
import com.example.quanlythuvien.service.ReviewService;
import com.example.quanlythuvien.service.SettingService;
import com.example.quanlythuvien.service.SettingsKeys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private static final String[][] CATEGORY_DATA = {
            {"Công nghệ thông tin", "Sách về máy tính, phần mềm và kỹ năng số.", "bi-pc-display"},
            {"Lập trình", "Ngôn ngữ lập trình và phát triển ứng dụng.", "bi-code-slash"},
            {"Cơ sở dữ liệu", "Thiết kế, quản trị và truy vấn cơ sở dữ liệu.", "bi-database"},
            {"Thiết kế đồ họa", "Đồ họa, xử lý ảnh và thiết kế.", "bi-palette"},
            {"Kiến trúc - Xây dựng", "Kiến trúc, quy hoạch và xây dựng.", "bi-buildings"},
            {"Tin học văn phòng", "Word, Excel, PowerPoint và kỹ năng văn phòng.", "bi-file-earmark-spreadsheet"},
            {"Hệ điều hành - Mạng máy tính", "Hệ điều hành, mạng và hạ tầng công nghệ.", "bi-hdd-network"},
            {"Kinh tế", "Kinh tế học, tài chính và thị trường.", "bi-graph-up-arrow"},
            {"Quản trị - Lãnh đạo", "Quản trị doanh nghiệp và phát triển tổ chức.", "bi-briefcase"},
            {"Marketing - Bán hàng", "Tiếp thị, bán hàng và hành vi khách hàng.", "bi-megaphone"},
            {"Kỹ năng sống", "Phát triển bản thân và kỹ năng mềm.", "bi-person-heart"},
            {"Tâm lý học", "Tâm lý, giao tiếp và ứng xử.", "bi-lightbulb"},
            {"Văn học", "Tác phẩm văn học trong và ngoài nước.", "bi-journal-richtext"},
            {"Tiểu thuyết", "Tiểu thuyết và truyện dài.", "bi-book-half"},
            {"Thiếu nhi", "Sách dành cho thiếu nhi và gia đình.", "bi-emoji-smile"},
            {"Ngoại ngữ", "Học tiếng Anh, tiếng Hàn và ngoại ngữ khác.", "bi-translate"},
            {"Phật giáo", "Giáo lý, thiền định và đời sống tâm linh.", "bi-flower1"},
            {"Triết học", "Triết học, khoa học và tư duy.", "bi-compass"},
            {"Sức khỏe", "Chăm sóc sức khỏe thể chất và tinh thần.", "bi-heart-pulse"},
            {"Khởi nghiệp", "Khởi nghiệp, đổi mới và phát triển doanh nghiệp.", "bi-rocket-takeoff"}
    };

    // Định dạng mỗi dòng: {tenSach, tacGia, nhaXuatBan, namXuatBan, categoryIndex(0-19), giaBia, soLuong, soTrang, coEbook, moTa}
    private static final Object[][] BOOK_DATA = {
            {"SketchUp & Vray trong thiết kế kiến trúc", "Quang Hiển, Tường Thụy", "NXB Giao thông Vận tải", 2009, 4, 165000, 12, 320, true, "SketchUp & Vray trong thiết kế kiến trúc - Tài liệu tham khảo về kiến trúc, quy hoạch và kỹ thuật xây dựng."},
            {"3ds Max 2009: Thủ thuật Render phối cảnh kiến trúc ban ngày và ban đêm", "Nguyễn Ngọc Bình", "NXB Giao thông Vận tải", 2009, 3, 185000, 10, 340, false, "3ds Max 2009: Thủ thuật Render phối cảnh kiến trúc ban ngày và ban đêm - Sách hướng dẫn thực hành đồ họa với nhiều ví dụ và mẹo thiết kế."},
            {"Tự học Adobe InDesign CS3", "Nguyễn Thành Phước", "NXB Lao động", 2008, 3, 145000, 11, 280, true, "Tự học Adobe InDesign CS3 - Sách hướng dẫn thực hành đồ họa với nhiều ví dụ và mẹo thiết kế."},
            {"Đắc nhân tâm", "Dale Carnegie", "NXB Trẻ", 2016, 11, 95000, 25, 320, true, "Đắc nhân tâm - Tài liệu tâm lý học về giao tiếp, hành vi và ứng xử trong đời sống."},
            {"Tự học Adobe Photoshop CS5: Quà hình ảnh minh họa", "Phạm Quang Huy", "NXB Giao thông Vận tải", 2010, 3, 155000, 12, 310, false, "Tự học Adobe Photoshop CS5: Quà hình ảnh minh họa - Sách hướng dẫn thực hành đồ họa với nhiều ví dụ và mẹo thiết kế."},
            {"180 thủ thuật và mẹo hay trong Flash CS4", "Duy Anh", "NXB Lao động", 2009, 3, 130000, 9, 260, true, "180 thủ thuật và mẹo hay trong Flash CS4 - Sách hướng dẫn thực hành đồ họa với nhiều ví dụ và mẹo thiết kế."},
            {"Microsoft Office 2010 dành cho người tự học", "Lê Thành Phương", "NXB Lao động", 2010, 5, 120000, 16, 290, true, "Microsoft Office 2010 dành cho người tự học - Sách tin học văn phòng, phù hợp cho học sinh, sinh viên và nhân viên."},
            {"Tự học Microsoft Excel 2010", "Nguyễn Văn Trung", "NXB Lao động", 2010, 5, 115000, 18, 276, false, "Tự học Microsoft Excel 2010 - Sách tin học văn phòng, phù hợp cho học sinh, sinh viên và nhân viên."},
            {"C# dành cho người tự học - Tập 1", "Phạm Hồng Phúc", "NXB Bách khoa Hà Nội", 2011, 1, 175000, 14, 360, false, "C# dành cho người tự học - Tập 1 - Sách hướng dẫn lập trình từ cơ bản đến thực hành, có ví dụ và bài tập minh họa."},
            {"C# dành cho người tự học - Tập 2", "Phạm Hồng Phúc", "NXB Bách khoa Hà Nội", 2011, 1, 185000, 12, 384, true, "C# dành cho người tự học - Tập 2 - Sách hướng dẫn lập trình từ cơ bản đến thực hành, có ví dụ và bài tập minh họa."},
            {"Nghệ thuật sống an lạc", "Thích Nhất Hạnh", "NXB Văn hóa Sài Gòn", 2010, 16, 98000, 20, 224, true, "Nghệ thuật sống an lạc - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."},
            {"Phương pháp quản lý nhân sự trong công ty", "Edward Peppitt", "NXB Hải Phòng", 2008, 8, 140000, 10, 256, false, "Phương pháp quản lý nhân sự trong công ty - Tài liệu quản trị, lãnh đạo và xây dựng đội ngũ trong doanh nghiệp."},
            {"Ngọc sáng trong hoa sen", "John Blofeld", "NXB Thời Đại", 2011, 16, 110000, 9, 240, false, "Ngọc sáng trong hoa sen - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."},
            {"Hành trình về Phương Đông", "Blair T. Spalding", "NXB Văn hóa Thông tin", 2009, 12, 125000, 18, 268, false, "Hành trình về Phương Đông - Tác phẩm văn học có giá trị tham khảo về con người và cuộc sống."},
            {"Lập bản đồ tư duy", "Tony Buzan", "NXB Tổng hợp TP.HCM", 2012, 10, 135000, 15, 248, true, "Lập bản đồ tư duy - Sách kỹ năng sống giúp phát triển bản thân, giao tiếp và làm việc hiệu quả."},
            {"Đơn giản và thuần khiết", "Upasika Kee Nanayon", "NXB Hồng Đức", 2013, 16, 89000, 11, 210, false, "Đơn giản và thuần khiết - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."},
            {"Cười sống", "Hiroshi Kazuo", "NXB Trẻ", 2014, 10, 88000, 14, 196, false, "Cười sống - Sách kỹ năng sống giúp phát triển bản thân, giao tiếp và làm việc hiệu quả."},
            {"Những luật mới trong bán lẻ", "Robin Lewis và Michael Dart", "NXB Kinh tế TP.HCM", 2013, 9, 168000, 10, 312, true, "Những luật mới trong bán lẻ - Sách marketing và bán hàng với các chiến lược tiếp cận khách hàng."},
            {"Lời trái tim", "Barbara Cartland", "NXB Văn học", 2007, 13, 92000, 13, 250, false, "Lời trái tim - Tiểu thuyết hấp dẫn dành cho bạn đọc yêu thích văn học."},
            {"Hành vi tổ chức", "Stephen P. Robbins và Timothy A. Judge", "NXB Lao động Xã hội", 2012, 8, 260000, 8, 480, false, "Hành vi tổ chức - Tài liệu quản trị, lãnh đạo và xây dựng đội ngũ trong doanh nghiệp."},
            {"17 nguyên tắc vàng trong làm việc nhóm", "John C. Maxwell", "NXB Tổng hợp TP.HCM", 2014, 10, 128000, 16, 264, false, "17 nguyên tắc vàng trong làm việc nhóm - Sách kỹ năng sống giúp phát triển bản thân, giao tiếp và làm việc hiệu quả."},
            {"Essential Words for the IELTS", "Lin Lougheed", "NXB Giáo dục", 2015, 15, 178000, 19, 352, true, "Essential Words for the IELTS - Sách học ngoại ngữ với từ vựng, mẫu câu và bài luyện tập."},
            {"Tiếng Hàn trong giao tiếp hằng ngày", "Đỗ Thị Hoa", "NXB Giáo dục", 2016, 15, 105000, 15, 232, false, "Tiếng Hàn trong giao tiếp hằng ngày - Sách học ngoại ngữ với từ vựng, mẫu câu và bài luyện tập."},
            {"80 chiêu thức kinh doanh thành công", "Dương Quốc Anh", "NXB Kinh tế TP.HCM", 2012, 7, 145000, 12, 280, false, "80 chiêu thức kinh doanh thành công - Sách kinh tế giúp bạn đọc hiểu thị trường, tài chính và hoạt động kinh doanh."},
            {"Phân tích kỹ thuật thị trường tài chính", "James Chen", "NXB Kinh tế TP.HCM", 2015, 7, 235000, 9, 390, false, "Phân tích kỹ thuật thị trường tài chính - Sách kinh tế giúp bạn đọc hiểu thị trường, tài chính và hoạt động kinh doanh."},
            {"Nàng Lọ Lem và đàn chuột mặt tinh", "Vân Anh", "NXB Kim Đồng", 2013, 14, 65000, 22, 128, true, "Nàng Lọ Lem và đàn chuột mặt tinh - Sách thiếu nhi với câu chuyện nhẹ nhàng, phù hợp cho gia đình."},
            {"Công chúa Aurora và chú rồng nhỏ", "Minh Thư", "NXB Kim Đồng", 2014, 14, 68000, 20, 136, false, "Công chúa Aurora và chú rồng nhỏ - Sách thiếu nhi với câu chuyện nhẹ nhàng, phù hợp cho gia đình."},
            {"3ds Max 2009 - Tập 1", "Nguyễn Ngọc Bình", "NXB Giao thông Vận tải", 2009, 3, 170000, 10, 328, false, "3ds Max 2009 - Tập 1 - Sách hướng dẫn thực hành đồ họa với nhiều ví dụ và mẹo thiết kế."},
            {"Công nghệ mạng máy tính", "Phạm Thế Quế", "NXB Bách khoa Hà Nội", 2010, 6, 160000, 12, 344, false, "Công nghệ mạng máy tính - Tài liệu về hệ điều hành, mạng máy tính và hạ tầng công nghệ thông tin."},
            {"Thanh toán thực tế hệ thống SAP 14", "Phạm Quang Huy", "NXB Kinh tế TP.HCM", 2014, 7, 220000, 7, 360, true, "Thanh toán thực tế hệ thống SAP 14 - Sách kinh tế giúp bạn đọc hiểu thị trường, tài chính và hoạt động kinh doanh."},
            {"Revit Architecture 2011 từ A đến Z", "Lê Thanh Phong", "NXB Giao thông Vận tải", 2011, 4, 210000, 9, 412, false, "Revit Architecture 2011 từ A đến Z - Tài liệu tham khảo về kiến trúc, quy hoạch và kỹ thuật xây dựng."},
            {"CorelDRAW X5 dành cho người tự học", "Phạm Quang Huy", "NXB Giao thông Vận tải", 2010, 3, 148000, 11, 300, false, "CorelDRAW X5 dành cho người tự học - Sách hướng dẫn thực hành đồ họa với nhiều ví dụ và mẹo thiết kế."},
            {"Chế bản điện tử với Illustrator CS5", "Nguyễn Thị Hồng", "NXB Lao động", 2010, 3, 152000, 10, 292, true, "Chế bản điện tử với Illustrator CS5 - Sách hướng dẫn thực hành đồ họa với nhiều ví dụ và mẹo thiết kế."},
            {"Cẩm nang tin học văn phòng", "Nguyễn Văn Hùng", "NXB Bách khoa Hà Nội", 2012, 0, 125000, 17, 272, false, "Cẩm nang tin học văn phòng - Tài liệu tin học giúp bạn đọc làm quen và ứng dụng công nghệ vào học tập, làm việc."},
            {"Photoshop CS5: Chỉ dẫn từ A đến Z", "Tạ Vũ", "NXB Lao động", 2010, 3, 165000, 12, 336, false, "Photoshop CS5: Chỉ dẫn từ A đến Z - Sách hướng dẫn thực hành đồ họa với nhiều ví dụ và mẹo thiết kế."},
            {"71 kỹ thuật thủ thuật Windows Vista", "Nguyễn Xuân Hùng", "NXB Lao động", 2008, 6, 110000, 10, 240, true, "71 kỹ thuật thủ thuật Windows Vista - Tài liệu về hệ điều hành, mạng máy tính và hạ tầng công nghệ thông tin."},
            {"Hướng dẫn học từng bước Excel 2010", "Phạm Quang Huy", "NXB Lao động", 2011, 5, 118000, 15, 268, false, "Hướng dẫn học từng bước Excel 2010 - Sách tin học văn phòng, phù hợp cho học sinh, sinh viên và nhân viên."},
            {"SQL Server 2005: Xây dựng ứng dụng quản lý toàn tập C# 2005", "Đoàn Văn Ban", "NXB Bách khoa Hà Nội", 2008, 2, 245000, 9, 460, false, "SQL Server 2005: Xây dựng ứng dụng quản lý toàn tập C# 2005 - Tài liệu về thiết kế, quản trị và khai thác cơ sở dữ liệu trong dự án thực tế."},
            {"Lập trình Web bằng ASP.Net", "Nguyễn Minh Đức", "NXB Bách khoa Hà Nội", 2009, 1, 195000, 11, 380, true, "Lập trình Web bằng ASP.Net - Sách hướng dẫn lập trình từ cơ bản đến thực hành, có ví dụ và bài tập minh họa."},
            {"Tạo Website hướng Database bằng PHP và MySQL", "Nguyễn Trường Sinh", "NXB Bách khoa Hà Nội", 2011, 2, 205000, 13, 408, true, "Tạo Website hướng Database bằng PHP và MySQL - Tài liệu về thiết kế, quản trị và khai thác cơ sở dữ liệu trong dự án thực tế."},
            {"Tạo bản thuyết trình Microsoft PowerPoint 2007", "Nguyễn Thị Thu", "NXB Lao động", 2008, 5, 105000, 14, 228, false, "Tạo bản thuyết trình Microsoft PowerPoint 2007 - Sách tin học văn phòng, phù hợp cho học sinh, sinh viên và nhân viên."},
            {"Shambhala: Con đường thiêng liêng", "Larry D. Brown", "NXB Hồng Đức", 2012, 16, 112000, 10, 244, false, "Shambhala: Con đường thiêng liêng - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."},
            {"Sức mạnh của Đạo Phật", "Đạt Lai Lạt Ma", "NXB Văn hóa Sài Gòn", 2010, 16, 120000, 12, 252, false, "Sức mạnh của Đạo Phật - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."},
            {"Điều trị bệnh tận gốc bằng năng lực của tâm trí", "Lama Zopa Rinpoche", "NXB Y học", 2014, 18, 138000, 11, 286, false, "Điều trị bệnh tận gốc bằng năng lực của tâm trí - Sách chăm sóc sức khỏe thể chất và tinh thần."},
            {"Windows Vista", "Microsoft Press", "NXB Lao động", 2008, 6, 132000, 9, 296, false, "Windows Vista - Tài liệu về hệ điều hành, mạng máy tính và hạ tầng công nghệ thông tin."},
            {"Hành trình đến đỉnh cao", "Cao Thị Hồng", "NXB Tổng hợp TP.HCM", 2013, 10, 115000, 14, 238, false, "Hành trình đến đỉnh cao - Sách kỹ năng sống giúp phát triển bản thân, giao tiếp và làm việc hiệu quả."},
            {"Nghị lực", "Nguyễn Hiến Lê", "NXB Trẻ", 2015, 10, 96000, 18, 216, false, "Nghị lực - Sách kỹ năng sống giúp phát triển bản thân, giao tiếp và làm việc hiệu quả."},
            {"Tỉnh thức", "Prashant", "NXB Tri thức", 2016, 17, 134000, 10, 260, false, "Tỉnh thức - Tài liệu triết học và khoa học giúp mở rộng góc nhìn về thế giới."},
            {"Think and Grow Rich", "Napoleon Hill", "NXB Lao động", 2017, 19, 142000, 20, 368, false, "Think and Grow Rich - Sách khởi nghiệp truyền cảm hứng và hướng dẫn xây dựng doanh nghiệp."},
            {"Đạo kỷ nguyên mới", "Đạt Lai Lạt Ma", "NXB Hồng Đức", 2011, 16, 108000, 11, 230, false, "Đạo kỷ nguyên mới - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."},
            {"Sức mạnh của lòng từ", "Đạt Lai Lạt Ma", "NXB Hồng Đức", 2012, 16, 116000, 12, 240, false, "Sức mạnh của lòng từ - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."},
            {"Con đường mây trắng", "Anagarika Govinda", "NXB Hồng Đức", 2010, 16, 148000, 9, 320, true, "Con đường mây trắng - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."},
            {"Đạt Lai Lạt Ma tại Harvard", "Tendzin Gyatso", "NXB Tri thức", 2013, 16, 126000, 10, 258, false, "Đạt Lai Lạt Ma tại Harvard - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."},
            {"Những con đường của ánh sáng - Tập 1", "Trịnh Xuân Thuận", "NXB Tri thức", 2012, 17, 188000, 8, 364, false, "Những con đường của ánh sáng - Tập 1 - Tài liệu triết học và khoa học giúp mở rộng góc nhìn về thế giới."},
            {"Những con đường của ánh sáng - Tập 2", "Trịnh Xuân Thuận", "NXB Tri thức", 2012, 17, 192000, 8, 376, false, "Những con đường của ánh sáng - Tập 2 - Tài liệu triết học và khoa học giúp mở rộng góc nhìn về thế giới."},
            {"Cái vô hạn trong lòng bàn tay", "Matthieu Ricard và Trịnh Xuân Thuận", "NXB Tri thức", 2014, 17, 176000, 11, 348, false, "Cái vô hạn trong lòng bàn tay - Tài liệu triết học và khoa học giúp mở rộng góc nhìn về thế giới."},
            {"Nghệ thuật thiền định", "Matthieu Ricard", "NXB Hồng Đức", 2013, 16, 124000, 13, 254, false, "Nghệ thuật thiền định - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."},
            {"Bàn về hạnh phúc", "Matthieu Ricard", "NXB Tổng hợp TP.HCM", 2015, 10, 144000, 14, 304, false, "Bàn về hạnh phúc - Sách kỹ năng sống giúp phát triển bản thân, giao tiếp và làm việc hiệu quả."},
            {"Lượng tử và hoa sen", "Matthieu Ricard và Trịnh Xuân Thuận", "NXB Tri thức", 2016, 17, 184000, 9, 356, false, "Lượng tử và hoa sen - Tài liệu triết học và khoa học giúp mở rộng góc nhìn về thế giới."},
            {"Đức Phật và khoa học", "François Revel và Matthieu Ricard", "NXB Tri thức", 2014, 16, 158000, 10, 312, false, "Đức Phật và khoa học - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."},
            {"Phật giáo truyền thống Đại thừa", "Thích Trí Quảng", "NXB Hồng Đức", 2011, 16, 118000, 12, 268, false, "Phật giáo truyền thống Đại thừa - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."},
            {"Tình yêu phổ quát", "Lama Thubten Yeshe", "NXB Hồng Đức", 2013, 16, 102000, 11, 220, false, "Tình yêu phổ quát - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."},
            {"Rộng mở tâm hồn", "Đức Đạt Lai Lạt Ma XIV", "NXB Hồng Đức", 2015, 16, 128000, 13, 274, false, "Rộng mở tâm hồn - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."},
            {"Cuộc đời là vô thường", "Thích Thanh Từ", "NXB Hồng Đức", 2014, 16, 99000, 15, 224, true, "Cuộc đời là vô thường - Sách Phật giáo chia sẻ giáo lý, thiền định và cách sống an lạc."}
    };

    private static final String[] CUSTOMER_NAMES = {
            "Nguyễn Minh An", "Trần Thu Hà", "Lê Quốc Bảo", "Phạm Ngọc Lan", "Hoàng Gia Huy",
            "Vũ Thanh Mai", "Đặng Đức Long", "Bùi Khánh Linh", "Ngô Tuấn Kiệt", "Đỗ Hải Yến",
            "Phan Nhật Nam", "Trịnh Thu Trang", "Lý Minh Khang", "Mai Phương Thảo", "Tạ Hoàng Anh",
            "Võ Thành Đạt", "Đinh Thu Huyền", "Cao Minh Quân", "Lâm Ngọc Hân", "Hồ Văn Tài",
            "Dương Bảo Ngọc", "Tống Minh Triết", "Chu Thị Hồng", "Lưu Quang Vinh", "Nguyễn Thanh Tùng"
    };

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final WalletTransactionRepository walletTransactionRepository;
    private final CategoryRepository categoryRepository;
    private final BookRepository bookRepository;
    private final AppSettingRepository appSettingRepository;
    private final RentalOrderRepository rentalOrderRepository;
    private final ReviewRepository reviewRepository;
    private final FavoriteRepository favoriteRepository;
    private final TopUpRepository topUpRepository;
    private final WithdrawRequestRepository withdrawRequestRepository;
    private final EbookOrderRepository ebookOrderRepository;
    private final EbookAccessRepository ebookAccessRepository;
    private final NotificationRepository notificationRepository;
    private final TaskLogRepository taskLogRepository;
    private final NetworkLogRepository networkLogRepository;
    private final CartItemRepository cartItemRepository;
    private final PasswordEncoder passwordEncoder;
    private final ReviewService reviewService;
    private final SettingService settingService;

    private final Random random = new Random(2026);
    private final List<User> customers = new ArrayList<>();
    private final List<Book> books = new ArrayList<>();
    private User admin;
    private User staff;

    @Override
    @Transactional
    public void run(String... args) {
        ensureExtendedSettings();
        if (userRepository.count() > 0) {
            log.info("Dữ liệu đã tồn tại, bỏ qua bước tạo dữ liệu mẫu.");
            settingService.reload();
            return;
        }
        log.info("Bắt đầu tạo dữ liệu mẫu BookNest...");
        seedSettings();
        settingService.reload();
        seedCategories();
        seedUsers();
        seedBooks();
        seedOrders();
        seedReviews();
        seedFavorites();
        seedTopUps();
        seedWithdrawals();
        seedEbookOrders();
        seedWalletTransactions();
        seedNotifications();
        seedTaskLogs();
        seedNetworkLogs();
        seedCart();
        settingService.reload();
        log.info("Đã tạo xong dữ liệu mẫu: {} người dùng, {} sách, {} đơn thuê.",
                userRepository.count(), bookRepository.count(), rentalOrderRepository.count());
    }

    private void ensureExtendedSettings() {
        ensureSetting(SettingsKeys.GOOGLE_CLIENT_ID, "", "Google OAuth 2.0 Client ID (từ Google Cloud Console)", "Xác thực Google & Email", "text", 60);
        ensureSetting(SettingsKeys.GOOGLE_CLIENT_SECRET, "", "Google OAuth 2.0 Client Secret", "Xác thực Google & Email", "password", 61);
        ensureSetting(SettingsKeys.SMTP_HOST, "smtp.gmail.com", "Máy chủ SMTP gửi email OTP", "Xác thực Google & Email", "text", 62);
        ensureSetting(SettingsKeys.SMTP_PORT, "587", "Cổng SMTP (587 cho STARTTLS)", "Xác thực Google & Email", "number", 63);
        ensureSetting(SettingsKeys.SMTP_USERNAME, "", "Gmail gửi OTP (vd: nonameqwert60@gmail.com)", "Xác thực Google & Email", "text", 64);
        ensureSetting(SettingsKeys.SMTP_PASSWORD, "", "Mật khẩu ứng dụng Gmail (App Password 16 ký tự)", "Xác thực Google & Email", "password", 65);
        ensureSetting(SettingsKeys.REQUIRE_EMAIL_OTP, "false", "Bắt buộc xác thực OTP Gmail khi đăng ký tài khoản mới", "Xác thực Google & Email", "boolean", 66);
        ensureSetting(SettingsKeys.VNPAY_TMN_CODE, "", "Mã Website VNPay Sandbox (vnp_TmnCode)", "Thanh toán", "text", 35);
        ensureSetting(SettingsKeys.VNPAY_HASH_SECRET, "", "Chuỗi bí mật VNPay Sandbox (vnp_HashSecret)", "Thanh toán", "password", 36);
        ensureSetting(SettingsKeys.VNPAY_URL, "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html", "URL cổng thanh toán VNPay Sandbox", "Thanh toán", "text", 37);
    }

    private void ensureSetting(String key, String value, String desc, String group, String type, int order) {
        if (appSettingRepository.findByKhoa(key).isEmpty()) {
            setting(key, value, desc, group, type, order);
        }
    }

    private void seedSettings() {
        setting("ten_thuong_hieu", "BookNest", "Tên thương hiệu hiển thị trên website", "Thương hiệu", "text", 1);
        setting("khau_hieu", "Thư viện trực tuyến - Giao sách tận nhà - Trả sách tận nơi",
                "Khẩu hiệu hiển thị ở trang chủ", "Thương hiệu", "text", 2);
        setting("hotline", "1900 6363", "Số điện thoại hỗ trợ khách hàng", "Liên hệ", "text", 3);
        setting("email_lien_he", "hotro@booknest.vn", "Email tiếp nhận yêu cầu hỗ trợ", "Liên hệ", "text", 4);
        setting("dia_chi_cua_hang", "123 Nguyễn Trãi, Thanh Xuân, Hà Nội", "Địa chỉ kho và văn phòng", "Liên hệ", "text", 5);
        setting("gio_lam_viec", "08:00 - 21:00, thứ 2 đến chủ nhật", "Giờ phục vụ", "Liên hệ", "text", 6);
        setting("zalo", "0909 636 363", "Số Zalo hỗ trợ", "Liên hệ", "text", 7);
        setting("phi_thue_phan_tram", "10", "Phí thuê tính theo % giá bìa cho mỗi kỳ hạn", "Chính sách thuê", "number", 10);
        setting("ky_han_thue_ngay", "14", "Số ngày của một kỳ hạn thuê", "Chính sách thuê", "number", 11);
        setting("he_so_coc", "1.25", "Tiền cọc bằng bao nhiêu lần giá bìa", "Chính sách thuê", "number", 12);
        setting("so_ngay_thue_toi_da", "60", "Số ngày thuê tối đa cho một đơn", "Chính sách thuê", "number", 13);
        setting("phi_ship_tieu_chuan", "20000", "Phí giao sách tiêu chuẩn", "Vận chuyển", "number", 20);
        setting("phi_ship_nhanh", "40000", "Phí giao sách nhanh", "Vận chuyển", "number", 21);
        setting("phi_tre_han_moi_ngay", "5000", "Phí phạt cho mỗi ngày trả trễ", "Vận chuyển", "number", 22);
        setting("ty_le_phi_hu_hong", "50", "Tỷ lệ phí đền bù khi sách hư hỏng", "Vận chuyển", "number", 23);
        setting("ngan_hang_bin", "970436", "Mã BIN ngân hàng nhận thanh toán VietQR", "Thanh toán", "text", 30);
        setting("ma_ngan_hang", "Vietcombank", "Tên ngân hàng nhận thanh toán", "Thanh toán", "text", 31);
        setting("so_tai_khoan", "0123456789", "Số tài khoản nhận thanh toán", "Thanh toán", "text", 32);
        setting("ten_chu_tai_khoan", "THU VIEN BOOKNEST", "Tên chủ tài khoản nhận thanh toán", "Thanh toán", "text", 33);
        setting("chi_nhanh_ngan_hang", "Hà Nội", "Chi nhánh ngân hàng", "Thanh toán", "text", 34);
        setting("che_do_demo", "true", "Bật chế độ mô phỏng thanh toán và OTP", "Hệ thống", "boolean", 40);
        setting("google_demo", "true", "Bật đăng nhập Google mô phỏng khi chưa cấu hình OAuth2 thật", "Hệ thống", "boolean", 41);
        setting("thoi_gian_cho_thanh_toan_phut", "30", "Số phút chờ thanh toán trước khi tự hủy đơn", "Hệ thống", "number", 42);
        setting("so_ngay_nhac_tra_truoc", "2", "Nhắc trả sách trước bao nhiêu ngày", "Hệ thống", "number", 43);
        setting("nap_tien_toi_thieu", "10000", "Số tiền nạp tối thiểu", "Ví", "number", 50);
        setting("nap_tien_toi_da", "100000000", "Số tiền nạp tối đa", "Ví", "number", 51);
        setting("rut_tien_toi_thieu", "50000", "Số tiền rút tối thiểu", "Ví", "number", 52);
        ensureExtendedSettings();
        appSettingRepository.flush();
    }

    private void setting(String key, String value, String desc, String group, String type, int order) {
        AppSetting setting = new AppSetting();
        setting.setKhoa(key);
        setting.setGiaTri(value);
        setting.setMoTa(desc);
        setting.setNhom(group);
        setting.setKieu(type);
        setting.setThuTu(order);
        appSettingRepository.save(setting);
    }

    private void seedCategories() {
        for (int i = 0; i < CATEGORY_DATA.length; i++) {
            Category category = new Category();
            category.setTenTheLoai(CATEGORY_DATA[i][0]);
            category.setMoTa(CATEGORY_DATA[i][1]);
            category.setIcon(CATEGORY_DATA[i][2]);
            category.setThuTu(i + 1);
            categoryRepository.save(category);
        }
    }

    private void seedUsers() {
        admin = createUser("Quản trị viên BookNest", "admin@booknest.vn", "Admin@123", Role.ADMIN,
                "0901234567", "1 Tràng Tiền, Hoàn Kiếm, Hà Nội", BigDecimal.ZERO, 150);
        staff = createUser("Nhân viên kho BookNest", "staff@booknest.vn", "Staff@123", Role.STAFF,
                "0912345678", "45 Nguyễn Trãi, Thanh Xuân, Hà Nội", BigDecimal.ZERO, 140);

        for (int i = 0; i < CUSTOMER_NAMES.length; i++) {
            String name = CUSTOMER_NAMES[i];
            String email = i == 0 ? "docgia@booknest.vn"
                    : "docgia" + String.format("%02d", i + 1) + "@booknest.vn";
            String phone = "09" + String.format("%08d", 30000000 + i * 137);
            String address = (i + 1) + " ngõ " + (10 + i) + ", phường " + (i % 12 + 1)
                    + ", quận " + (i % 6 + 1) + ", Hà Nội";
            BigDecimal balance = i == 0 ? BigDecimal.valueOf(2_500_000)
                    : BigDecimal.valueOf(200_000 + random.nextInt(2_800_000));
            User user = createUser(name, email, "Docgia@123", Role.CUSTOMER, phone, address, balance, 120 - i * 3);
            if (i % 3 == 0) {
                user.setTenNganHang(i % 2 == 0 ? "Vietcombank" : "Techcombank");
                user.setSoTaiKhoan("10" + String.format("%09d", 123456789 + i * 357));
                user.setChuTaiKhoan(name.toUpperCase());
                userRepository.save(user);
            }
            customers.add(user);
        }
    }

    private User createUser(String name, String email, String rawPassword, Role role, String phone,
                            String address, BigDecimal balance, int daysAgo) {
        User user = new User();
        user.setHoTen(name);
        user.setEmail(email);
        user.setMatKhau(passwordEncoder.encode(rawPassword));
        user.setVaiTro(role);
        user.setSoDienThoai(phone);
        user.setDiaChi(address);
        user.setDaXacThucEmail(true);
        user.setDaXacThucGoogle(role == Role.CUSTOMER && random.nextBoolean());
        LocalDateTime created = LocalDateTime.now().minusDays(daysAgo);
        user.setNgayTao(created);
        user.setNgayCapNhat(created);
        user.setNgayDangNhapCuoi(created.plusHours(2));
        userRepository.save(user);

        Wallet wallet = new Wallet();
        wallet.setNguoiDung(user);
        wallet.setSoDu(balance);
        wallet.setTongNap(balance.add(BigDecimal.valueOf(500_000)));
        wallet.setTongRut(BigDecimal.valueOf(random.nextInt(3) * 100_000L));
        wallet.setNgayTao(created);
        wallet.setNgayCapNhat(created);
        walletRepository.save(wallet);
        user.setVi(wallet);
        return user;
    }

    private void seedBooks() {
        List<Category> categories = categoryRepository.findAllByOrderByThuTuAscTenTheLoaiAsc();
        for (int i = 0; i < BOOK_DATA.length; i++) {
            Object[] row = BOOK_DATA[i];
            Book book = new Book();
            book.setMaSach("SACH" + String.format("%04d", i + 1));
            book.setTenSach((String) row[0]);
            book.setTacGia((String) row[1]);
            book.setNhaXuatBan((String) row[2]);
            book.setNamXuatBan((Integer) row[3]);
            Category category = categories.get((Integer) row[4]);
            book.setTheLoai(category);
            book.setGiaBia(BigDecimal.valueOf(((Number) row[5]).longValue()));
            book.setSoLuongTong((Integer) row[6]);
            book.setSoLuongCon((Integer) row[6]);
            book.setSoTrang((Integer) row[7]);
            boolean hasEbook = Boolean.TRUE.equals(row[8]);
            book.setCoEbook(hasEbook);
            if (hasEbook) {
                book.setGiaBanEbook(book.getGiaBia().multiply(BigDecimal.valueOf(0.4))
                        .setScale(0, RoundingMode.HALF_UP));
            }
            book.setHinhAnh("/images/sach/" + String.format("%06d", i + 1) + ".jpg");
            book.setMoTa((String) row[9]);
            book.setChoThue(true);
            book.setTrangThai(BookStatus.ACTIVE);
            book.setLuotXem(120 + random.nextInt(2500));
            book.setLuotThue(5 + random.nextInt(90));
            LocalDateTime created = LocalDateTime.now().minusDays(150 - i);
            book.setNgayTao(created);
            book.setNgayCapNhat(created);
            bookRepository.save(book);
            books.add(book);
        }
    }

    private void seedOrders() {
        List<OrderStatus> statuses = new ArrayList<>();
        for (int i = 0; i < 3; i++) statuses.add(OrderStatus.PENDING_PAYMENT);
        for (int i = 0; i < 4; i++) statuses.add(OrderStatus.PAID);
        for (int i = 0; i < 3; i++) statuses.add(OrderStatus.CONFIRMED);
        for (int i = 0; i < 2; i++) statuses.add(OrderStatus.PACKING);
        for (int i = 0; i < 3; i++) statuses.add(OrderStatus.SHIPPING);
        for (int i = 0; i < 6; i++) statuses.add(OrderStatus.DELIVERED);
        for (int i = 0; i < 2; i++) statuses.add(OrderStatus.RETURN_REQUESTED);
        for (int i = 0; i < 2; i++) statuses.add(OrderStatus.RETURNING);
        for (int i = 0; i < 3; i++) statuses.add(OrderStatus.RETURNED);
        for (int i = 0; i < 2; i++) statuses.add(OrderStatus.CANCELLED);

        for (int i = 0; i < statuses.size(); i++) {
            OrderStatus status = statuses.get(i);
            User customer = customers.get(i % customers.size());
            boolean wallet = i % 3 != 0;
            boolean cod = i % 7 == 0;
            boolean express = i % 4 == 0;
            int daysAgo = status == OrderStatus.PENDING_PAYMENT ? 0 : 70 - i * 2;
            LocalDateTime created = status == OrderStatus.PENDING_PAYMENT
                    ? LocalDateTime.now().minusMinutes(5 + i)
                    : LocalDateTime.now().minusDays(Math.max(1, daysAgo)).withHour(9 + (i % 9)).withMinute((i * 7) % 60);
            createOrder(i + 1, customer, status, wallet, cod, express, created, i);
        }
    }

    private void createOrder(int index, User customer, OrderStatus status, boolean wallet, boolean cod,
                             boolean express, LocalDateTime created, int seed) {
        RentalOrder order = new RentalOrder();
        order.setMaDon("TH" + String.format("%05d", index));
        order.setNguoiDung(customer);
        order.setNguoiNhan(customer.getHoTen());
        order.setSoDienThoai(customer.getSoDienThoai());
        order.setDiaChiGiao(customer.getDiaChi());
        order.setGhiChu(seed % 4 == 0 ? "Giao ngoài giờ hành chính, gọi trước 15 phút." : null);
        order.setPhuongThucThanhToan(wallet ? PaymentMethod.WALLET : PaymentMethod.BANK_TRANSFER);
        order.setPhuongThucVanChuyen(express ? ShippingMethod.EXPRESS : ShippingMethod.STANDARD);
        order.setPhiVanChuyen(BigDecimal.valueOf(express ? 40000 : 20000));
        order.setThanhToanVanChuyenKhiNhanHang(cod);
        order.setSoNgayThue(14);
        order.setTrangThai(status);
        order.setNgayTao(created);
        order.setNgayCapNhat(created);

        boolean holdsStock = status != OrderStatus.RETURNED && status != OrderStatus.CANCELLED;
        List<Book> shuffled = new ArrayList<>(books);
        java.util.Collections.shuffle(shuffled, random);
        BigDecimal rental = BigDecimal.ZERO;
        BigDecimal deposit = BigDecimal.ZERO;
        int itemCount = 1 + random.nextInt(3);
        int added = 0;
        for (Book book : shuffled) {
            if (added >= itemCount) {
                break;
            }
            int quantity = 1 + (random.nextInt(10) == 0 ? 1 : 0);
            if (holdsStock && book.getSoLuongCon() < quantity) {
                continue;
            }
            if (holdsStock) {
                book.setSoLuongCon(book.getSoLuongCon() - quantity);
                bookRepository.save(book);
            }
            BigDecimal phiThue = book.getGiaBia().multiply(BigDecimal.valueOf(0.10))
                    .multiply(BigDecimal.valueOf(quantity)).setScale(0, RoundingMode.HALF_UP);
            BigDecimal tienCoc = book.getGiaBia().multiply(BigDecimal.valueOf(1.25))
                    .multiply(BigDecimal.valueOf(quantity)).setScale(0, RoundingMode.HALF_UP);
            RentalOrderItem item = new RentalOrderItem();
            item.setDonThue(order);
            item.setSach(book);
            item.setSoLuong(quantity);
            item.setGiaBia(book.getGiaBia());
            item.setPhiThue(phiThue);
            item.setTienCoc(tienCoc);
            item.setNgayTao(created);
            item.setNgayCapNhat(created);
            order.getChiTiet().add(item);
            rental = rental.add(phiThue);
            deposit = deposit.add(tienCoc);
            added++;
        }
        if (added == 0) {
            Book fallback = books.get(seed % books.size());
            RentalOrderItem item = new RentalOrderItem();
            item.setDonThue(order);
            item.setSach(fallback);
            item.setSoLuong(1);
            item.setGiaBia(fallback.getGiaBia());
            item.setPhiThue(fallback.getGiaBia().multiply(BigDecimal.valueOf(0.10))
                    .setScale(0, RoundingMode.HALF_UP));
            item.setTienCoc(fallback.getGiaBia().multiply(BigDecimal.valueOf(1.25))
                    .setScale(0, RoundingMode.HALF_UP));
            item.setNgayTao(created);
            item.setNgayCapNhat(created);
            order.getChiTiet().add(item);
            rental = item.getPhiThue();
            deposit = item.getTienCoc();
        }

        BigDecimal shipping = order.getPhiVanChuyen();
        order.setTongTienThue(rental);
        order.setTongTienCoc(deposit);
        order.setTongThanhToan(rental.add(deposit).add(cod ? BigDecimal.ZERO : shipping));

        boolean paid = status != OrderStatus.PENDING_PAYMENT && status != OrderStatus.CANCELLED;
        order.setCocDaThu(paid);
        order.setCocTrongVi(wallet && paid);
        order.setTrangThaiThanhToan(paid ? PaymentStatus.PAID : PaymentStatus.UNPAID);
        if (status == OrderStatus.CANCELLED) {
            order.setTrangThaiThanhToan(wallet ? PaymentStatus.REFUNDED : PaymentStatus.UNPAID);
            order.setLyDoHuy(seed % 2 == 0 ? "Khách đổi ý, không thuê nữa." : "Tự động hủy do quá hạn thanh toán.");
        }
        if (paid) {
            order.setNgayThanhToan(created.plusMinutes(18));
        }

        LocalDateTime deliveredAt = created.plusDays(2);
        LocalDateTime dueAt = deliveredAt.plusDays(14);
        if (status == OrderStatus.DELIVERED && seed % 3 == 0) {
            dueAt = LocalDateTime.now().minusDays(3);
            deliveredAt = dueAt.minusDays(14);
        } else if (status == OrderStatus.DELIVERED && seed % 3 == 1) {
            dueAt = LocalDateTime.now().plusDays(1);
            deliveredAt = dueAt.minusDays(14);
        }

        switch (status) {
            case CONFIRMED, PACKING, SHIPPING, DELIVERED, RETURN_REQUESTED, RETURNING, RETURNED -> {
                order.setNgayXacNhan(created.plusHours(2));
                order.setNhanVienXuLy(staff);
            }
            default -> {
            }
        }
        if (status == OrderStatus.PACKING || status == OrderStatus.SHIPPING || status == OrderStatus.DELIVERED
                || status == OrderStatus.RETURN_REQUESTED || status == OrderStatus.RETURNING
                || status == OrderStatus.RETURNED) {
            order.setNgayDongGoi(created.plusHours(5));
        }
        if (status == OrderStatus.SHIPPING || status == OrderStatus.DELIVERED
                || status == OrderStatus.RETURN_REQUESTED || status == OrderStatus.RETURNING
                || status == OrderStatus.RETURNED) {
            order.setMaVanDon("BN" + String.format("%08d", 10000000 + seed * 731));
        }
        if (status == OrderStatus.DELIVERED || status == OrderStatus.RETURN_REQUESTED
                || status == OrderStatus.RETURNING || status == OrderStatus.RETURNED) {
            order.setNgayGiao(deliveredAt);
            order.setNgayHenTra(dueAt);
            order.setDaThuPhiVanChuyenCod(cod);
        }
        if (status == OrderStatus.RETURN_REQUESTED || status == OrderStatus.RETURNING) {
            order.setNgayYeuCauTra(LocalDateTime.now().minusDays(1));
            order.setDiaChiTra(customer.getDiaChi());
            order.setGhiChuNoiBo("Khách hẹn thu hồi sách vào buổi chiều.");
        }
        if (status == OrderStatus.RETURNING) {
            order.setMaVanDonTra("RT" + String.format("%08d", 20000000 + seed * 357));
        }
        if (status == OrderStatus.RETURNED) {
            order.setNgayTraThucTe(dueAt.minusDays(1));
            order.setNgayHoanTat(dueAt.minusDays(1));
            BigDecimal penalty = seed % 5 == 0 ? BigDecimal.valueOf(20000) : BigDecimal.ZERO;
            order.setPhiPhat(penalty);
            order.setTienHoanCoc(deposit.subtract(penalty).max(BigDecimal.ZERO));
        }

        addHistory(order, OrderStatus.PENDING_PAYMENT, "Tạo đơn thuê sách", customer.getHoTen(), created);
        if (paid) {
            addHistory(order, OrderStatus.PAID, wallet ? "Thanh toán bằng ví BookNest" : "Đã nhận chuyển khoản VietQR",
                    customer.getHoTen(), created.plusMinutes(18));
        }
        if (status == OrderStatus.CONFIRMED || status == OrderStatus.PACKING || status == OrderStatus.SHIPPING
                || status == OrderStatus.DELIVERED || status == OrderStatus.RETURN_REQUESTED
                || status == OrderStatus.RETURNING || status == OrderStatus.RETURNED) {
            addHistory(order, OrderStatus.CONFIRMED, "Nhân viên xác nhận đơn", staff.getHoTen(), created.plusHours(2));
        }
        if (status == OrderStatus.PACKING || status == OrderStatus.SHIPPING || status == OrderStatus.DELIVERED
                || status == OrderStatus.RETURN_REQUESTED || status == OrderStatus.RETURNING
                || status == OrderStatus.RETURNED) {
            addHistory(order, OrderStatus.PACKING, "Đang đóng gói sách", staff.getHoTen(), created.plusHours(5));
        }
        if (status == OrderStatus.SHIPPING || status == OrderStatus.DELIVERED
                || status == OrderStatus.RETURN_REQUESTED || status == OrderStatus.RETURNING
                || status == OrderStatus.RETURNED) {
            addHistory(order, OrderStatus.SHIPPING, "Giao cho đơn vị vận chuyển", staff.getHoTen(),
                    created.plusHours(8));
        }
        if (status == OrderStatus.DELIVERED || status == OrderStatus.RETURN_REQUESTED
                || status == OrderStatus.RETURNING || status == OrderStatus.RETURNED) {
            addHistory(order, OrderStatus.DELIVERED, "Đã giao sách tới khách", staff.getHoTen(), deliveredAt);
        }
        if (status == OrderStatus.RETURN_REQUESTED || status == OrderStatus.RETURNING) {
            addHistory(order, OrderStatus.RETURN_REQUESTED, "Khách yêu cầu thu hồi sách tại nhà",
                    customer.getHoTen(), order.getNgayYeuCauTra());
        }
        if (status == OrderStatus.RETURNING) {
            addHistory(order, OrderStatus.RETURNING, "Bắt đầu thu hồi sách", staff.getHoTen(),
                    order.getNgayYeuCauTra().plusHours(6));
        }
        if (status == OrderStatus.RETURNED) {
            addHistory(order, OrderStatus.RETURNED, "Đã nhận lại sách và hoàn tất đơn", staff.getHoTen(),
                    order.getNgayHoanTat());
        }
        if (status == OrderStatus.CANCELLED) {
            addHistory(order, OrderStatus.CANCELLED, order.getLyDoHuy(), customer.getHoTen(), created.plusHours(1));
        }
        rentalOrderRepository.save(order);
    }

    private void addHistory(RentalOrder order, OrderStatus status, String note, String actor, LocalDateTime at) {
        OrderStatusHistory history = new OrderStatusHistory();
        history.setDonThue(order);
        history.setTrangThai(status);
        history.setGhiChu(note);
        history.setNguoiThucHien(actor);
        history.setNgayTao(at);
        history.setNgayCapNhat(at);
        order.getLichSu().add(history);
    }

    private void seedReviews() {
        String[] contents = {
                "Sách rất hay, giao nhanh và đóng gói cẩn thận. Mình sẽ thuê thêm.",
                "Nội dung cuốn hút, giấy đẹp. Trải nghiệm thuê sách tận nhà rất tiện.",
                "Mình đọc trong hai ngày là xong. Rất đáng để đọc thử.",
                "Sách đúng mô tả, nhân viên hỗ trợ nhiệt tình.",
                "Một cuốn sách nên có trong tủ sách cá nhân.",
                "Giao sách đúng hẹn, mình hài lòng với dịch vụ.",
                "Nội dung hơi khó với người mới nhưng rất đáng suy ngẫm.",
                "Bản in rõ ràng, không bị lỗi. Sẽ ủng hộ BookNest tiếp."
        };
        int count = 0;
        List<RentalOrder> orders = rentalOrderRepository.findAll();
        for (RentalOrder order : orders) {
            if (count >= 42) {
                break;
            }
            if (order.getTrangThai() != OrderStatus.RETURNED && order.getTrangThai() != OrderStatus.DELIVERED) {
                continue;
            }
            for (RentalOrderItem item : order.getChiTiet()) {
                if (count >= 42 || random.nextInt(100) < 35) {
                    continue;
                }
                if (reviewRepository.findByNguoiDungIdAndSachId(
                        order.getNguoiDung().getId(), item.getSach().getId()).isPresent()) {
                    continue;
                }
                Review review = new Review();
                review.setNguoiDung(order.getNguoiDung());
                review.setSach(item.getSach());
                review.setSoSao(3 + random.nextInt(3));
                review.setNoiDung(contents[count % contents.length]);
                review.setHienThi(count % 11 != 0);
                if (count % 6 == 0) {
                    review.setPhanHoiAdmin("Cảm ơn bạn đã chia sẻ! BookNest rất vui được đồng hành cùng bạn.");
                }
                LocalDateTime at = order.getNgayHoanTat() == null
                        ? LocalDateTime.now().minusDays(random.nextInt(20) + 1)
                        : order.getNgayHoanTat().plusDays(1 + random.nextInt(4));
                review.setNgayTao(at);
                review.setNgayCapNhat(at);
                reviewRepository.save(review);
                count++;
            }
        }
        for (int i = 0; i < 120 && count < 28; i++) {
            User customer = customers.get(i % customers.size());
            Book book = books.get((i * 7 + 3) % books.size());
            if (reviewRepository.findByNguoiDungIdAndSachId(customer.getId(), book.getId()).isPresent()) {
                continue;
            }
            Review review = new Review();
            review.setNguoiDung(customer);
            review.setSach(book);
            review.setSoSao(4 + (i % 2));
            review.setNoiDung(contents[count % contents.length]);
            review.setHienThi(count % 11 != 0);
            if (count % 5 == 0) {
                review.setPhanHoiAdmin("Cảm ơn bạn đã tin tưởng dịch vụ giao sách tận nhà của BookNest!");
            }
            LocalDateTime at = LocalDateTime.now().minusDays(1L + (i % 30));
            review.setNgayTao(at);
            review.setNgayCapNhat(at);
            reviewRepository.save(review);
            count++;
        }
        for (Book book : books) {
            reviewService.refreshBookRating(book.getId());
        }
        log.info("Đã tạo {} đánh giá.", count);
    }

    private void seedFavorites() {
        Set<String> keys = new HashSet<>();
        int count = 0;
        for (int i = 0; i < 80 && count < 36; i++) {
            User user = customers.get(random.nextInt(customers.size()));
            Book book = books.get(random.nextInt(books.size()));
            String key = user.getId() + "-" + book.getId();
            if (!keys.add(key)) {
                continue;
            }
            Favorite favorite = new Favorite();
            favorite.setNguoiDung(user);
            favorite.setSach(book);
            LocalDateTime at = LocalDateTime.now().minusDays(random.nextInt(60));
            favorite.setNgayTao(at);
            favorite.setNgayCapNhat(at);
            favoriteRepository.save(favorite);
            count++;
        }
    }

    private void seedTopUps() {
        for (int i = 0; i < 25; i++) {
            User user = customers.get(i % customers.size());
            TopUp topUp = new TopUp();
            topUp.setMaGiaoDich("NT" + String.format("%06d", i + 1));
            topUp.setNguoiDung(user);
            long amount = (100_000 + random.nextInt(1_900_000)) / 10_000 * 10_000L;
            topUp.setSoTien(BigDecimal.valueOf(amount));
            TopUpStatus status;
            if (i < 11) {
                status = TopUpStatus.CONFIRMED;
            } else if (i < 16) {
                status = TopUpStatus.CUSTOMER_REPORTED;
            } else if (i < 21) {
                status = TopUpStatus.PENDING;
            } else {
                status = TopUpStatus.CANCELLED;
            }
            topUp.setTrangThai(status);
            topUp.setNoiDung("NAP VI " + topUp.getMaGiaoDich());
            LocalDateTime at = status == TopUpStatus.PENDING || status == TopUpStatus.CUSTOMER_REPORTED
                    ? LocalDateTime.now().minusMinutes(10L + i * 3)
                    : LocalDateTime.now().minusDays(50 - i);
            topUp.setNgayTao(at);
            topUp.setNgayCapNhat(at);
            if (status == TopUpStatus.CONFIRMED) {
                topUp.setNgayXacNhan(at.plusMinutes(12));
                topUp.setNguoiXacNhan(admin);
            }
            topUpRepository.save(topUp);
        }
    }

    private void seedWithdrawals() {
        for (int i = 0; i < 20; i++) {
            User user = customers.get((i + 3) % customers.size());
            WithdrawRequest request = new WithdrawRequest();
            request.setMaGiaoDich("RT" + String.format("%06d", i + 1));
            request.setNguoiDung(user);
            request.setSoTien(BigDecimal.valueOf((100_000 + random.nextInt(900_000)) / 50_000 * 50_000L));
            request.setTenNganHang(user.getTenNganHang() == null ? "Vietcombank" : user.getTenNganHang());
            request.setSoTaiKhoan(user.getSoTaiKhoan() == null
                    ? "10" + String.format("%09d", 900000000 + i) : user.getSoTaiKhoan());
            request.setChuTaiKhoan(user.getChuTaiKhoan() == null
                    ? user.getHoTen().toUpperCase() : user.getChuTaiKhoan());
            WithdrawStatus status = i < 8 ? WithdrawStatus.PENDING
                    : i < 16 ? WithdrawStatus.APPROVED : WithdrawStatus.REJECTED;
            request.setTrangThai(status);
            request.setGhiChu(status == WithdrawStatus.REJECTED ? "Thông tin tài khoản chưa khớp." : null);
            LocalDateTime at = status == WithdrawStatus.PENDING
                    ? LocalDateTime.now().minusMinutes(20L + i * 5)
                    : LocalDateTime.now().minusDays(45 - i);
            request.setNgayTao(at);
            request.setNgayCapNhat(at);
            if (status != WithdrawStatus.PENDING) {
                request.setNgayDuyet(at.plusHours(4));
                request.setNguoiDuyet(admin);
            }
            withdrawRequestRepository.save(request);
        }
    }

    private void seedEbookOrders() {
        List<Book> ebooks = books.stream().filter(Book::isCoEbook).toList();
        Set<String> keys = new HashSet<>();
        int created = 0;
        for (int i = 0; i < 80 && created < 22; i++) {
            User user = customers.get(random.nextInt(customers.size()));
            Book book = ebooks.get(random.nextInt(ebooks.size()));
            if (!keys.add(user.getId() + "-" + book.getId())) {
                continue;
            }
            EbookOrder order = new EbookOrder();
            order.setMaDon("EB" + String.format("%06d", created + 1));
            order.setNguoiDung(user);
            order.setSach(book);
            order.setGia(book.getGiaBanEbook() == null
                    ? book.getGiaBia().multiply(BigDecimal.valueOf(0.4)).setScale(0, RoundingMode.HALF_UP)
                    : book.getGiaBanEbook());
            order.setPhuongThucThanhToan(created % 2 == 0 ? PaymentMethod.WALLET : PaymentMethod.BANK_TRANSFER);
            boolean paid = created < 18;
            order.setTrangThai(paid ? EbookOrderStatus.PAID : EbookOrderStatus.PENDING_PAYMENT);
            LocalDateTime at = paid ? LocalDateTime.now().minusDays(55 - created * 2)
                    : LocalDateTime.now().minusMinutes(10L + created);
            order.setNgayTao(at);
            order.setNgayCapNhat(at);
            if (paid) {
                order.setNgayThanhToan(at.plusMinutes(6));
            }
            ebookOrderRepository.save(order);

            if (paid) {
                EbookAccess access = new EbookAccess();
                access.setNguoiDung(user);
                access.setSach(book);
                access.setDonEbook(order);
                int total = book.getSoTrang() == null ? 10 : Math.min(book.getSoTrang(), 12);
                int page = 1 + random.nextInt(total);
                access.setTongTrang(total);
                access.setTrangDangDoc(page);
                access.setDaDocXong(page >= total);
                access.setLanDocCuoi(at.plusDays(1));
                access.setNgayTao(at.plusMinutes(6));
                access.setNgayCapNhat(at.plusDays(1));
                ebookAccessRepository.save(access);
            }
            created++;
        }
    }

    private void seedWalletTransactions() {
        WalletTxType[] types = {WalletTxType.TOP_UP, WalletTxType.RENTAL_FEE, WalletTxType.EBOOK_PURCHASE,
                WalletTxType.REFUND, WalletTxType.WITHDRAW, WalletTxType.SHIPPING_FEE};
        String[] descriptions = {"Nạp tiền vào ví qua VietQR", "Thanh toán phí thuê sách",
                "Mua sách điện tử", "Hoàn tiền đơn thuê", "Rút tiền về ngân hàng", "Thanh toán phí vận chuyển"};
        for (int i = 0; i < 48; i++) {
            User user = customers.get(i % customers.size());
            Wallet wallet = user.getVi();
            WalletTransaction transaction = new WalletTransaction();
            transaction.setVi(wallet);
            WalletTxType type = types[i % types.length];
            transaction.setLoai(type);
            BigDecimal amount = BigDecimal.valueOf((50_000 + random.nextInt(950_000)) / 10_000 * 10_000L);
            boolean credit = type == WalletTxType.TOP_UP || type == WalletTxType.REFUND;
            transaction.setSoTien(credit ? amount : amount.negate());
            transaction.setSoDuSau(wallet.getSoDu());
            transaction.setMaThamChieu((credit ? "NT" : "TH") + String.format("%06d", i + 1));
            transaction.setMoTa(descriptions[i % descriptions.length]);
            LocalDateTime at = LocalDateTime.now().minusDays(60 - i);
            transaction.setNgayTao(at);
            transaction.setNgayCapNhat(at);
            walletTransactionRepository.save(transaction);
        }
    }

    private void seedNotifications() {
        String[] titles = {"Đơn thuê mới", "Thanh toán thành công", "Sách sắp đến hạn trả",
                "Sách điện tử mới", "Ưu đãi dành cho bạn", "Yêu cầu trả sách đã được tiếp nhận",
                "Cập nhật chính sách thuê", "Chào mừng đến BookNest"};
        String[] contents = {
                "BookNest đã ghi nhận đơn thuê của bạn và đang chuẩn bị sách.",
                "Giao dịch thanh toán của bạn đã được xác nhận thành công.",
                "Bạn còn 2 ngày để trả sách. Hãy yêu cầu thu hồi tận nhà khi cần.",
                "Tủ sách điện tử vừa có thêm nhiều đầu sách mới, mời bạn khám phá.",
                "Nhập mã BOOKNEST10 để nhận ưu đãi cho lần thuê tiếp theo.",
                "Nhân viên BookNest sẽ liên hệ hẹn thời gian thu hồi sách tại nhà.",
                "Chính sách thuê và tiền cọc được cập nhật trong trang chính sách.",
                "Cảm ơn bạn đã tin tưởng và đồng hành cùng thư viện BookNest."
        };
        NotificationType[] types = {NotificationType.ORDER, NotificationType.PAYMENT, NotificationType.ORDER,
                NotificationType.EBOOK, NotificationType.PROMOTION, NotificationType.ORDER,
                NotificationType.SYSTEM, NotificationType.SYSTEM};
        for (int i = 0; i < 44; i++) {
            User user = customers.get(i % customers.size());
            Notification notification = new Notification();
            notification.setNguoiDung(user);
            notification.setTieuDe(titles[i % titles.length]);
            notification.setNoiDung(contents[i % contents.length]);
            notification.setLoai(types[i % types.length]);
            notification.setLink(i % 4 == 0 ? "/don-thue" : i % 4 == 1 ? "/vi" : "/ebook");
            boolean read = i % 3 == 0;
            notification.setDaDoc(read);
            LocalDateTime at = LocalDateTime.now().minusHours(i * 9L + 1);
            notification.setNgayTao(at);
            notification.setNgayCapNhat(at);
            if (read) {
                notification.setNgayDoc(at.plusHours(2));
            }
            notificationRepository.save(notification);
        }
    }

    private void seedTaskLogs() {
        String[] names = {"Đẩy thông báo WebSocket", "Tính phí thuê sách", "Đồng bộ tồn kho",
                "Tự động hủy đơn quá hạn", "Nhắc trả sách trước hạn", "Kết xuất báo cáo doanh thu",
                "Gửi email xác nhận", "Cập nhật đánh giá sách"};
        for (int i = 0; i < 36; i++) {
            TaskLog log = new TaskLog();
            log.setTenTacVu(names[i % names.length]);
            log.setTenLuong("booknest-async-" + (i % 8 + 1));
            log.setTrangThai(i % 9 == 0 ? "THAT_BAI" : "THANH_CONG");
            log.setThongDiep(i % 9 == 0
                    ? "Không kết nối được dịch vụ ngoài, sẽ thử lại sau."
                    : "Xử lý thành công " + (5 + i) + " bản ghi.");
            log.setThoiGianXuLy(12 + i * 17L);
            LocalDateTime at = LocalDateTime.now().minusHours(i * 4L + 2);
            log.setNgayTao(at);
            log.setNgayCapNhat(at);
            taskLogRepository.save(log);
        }
    }

    private void seedNetworkLogs() {
        String[] commands = {"PING", "LIST_BOOKS", "STOCK|SACH0001", "AUTH|staff@booknest.vn|***",
                "LIST_ORDERS|DELIVERED", "UPDATE_ORDER|1|CONFIRMED", "SET_STOCK|SACH0003|20"};
        for (int i = 0; i < 32; i++) {
            NetworkLog log = new NetworkLog();
            log.setDiaChiIp("192.168.1." + (i % 20 + 2));
            log.setCongCu(i % 2 == 0 ? "Desktop Swing Client" : "Web - kiểm thử 3 client");
            log.setLenh(commands[i % commands.length]);
            log.setKetQua(i % 8 == 0 ? "ERR|Không có quyền hoặc phiên hết hạn" : "OK|Xử lý thành công");
            log.setThanhCong(i % 8 != 0);
            log.setThoiGianXuLy(5 + i * 3L);
            log.setNguoiDung(i % 3 == 0 ? "Khách" : staff.getHoTen());
            LocalDateTime at = LocalDateTime.now().minusMinutes(i * 37L + 5);
            log.setNgayTao(at);
            log.setNgayCapNhat(at);
            networkLogRepository.save(log);
        }
    }

    private void seedCart() {
        User demo = customers.get(0);
        for (int i = 0; i < 3; i++) {
            Book book = books.get(i * 7 + 2);
            if (book.getSoLuongCon() <= 0) {
                continue;
            }
            CartItem item = new CartItem();
            item.setNguoiDung(demo);
            item.setSach(book);
            item.setSoLuong(1);
            item.setNgayTao(LocalDateTime.now().minusMinutes(30L - i));
            item.setNgayCapNhat(LocalDateTime.now().minusMinutes(30L - i));
            cartItemRepository.save(item);
        }
    }
}
