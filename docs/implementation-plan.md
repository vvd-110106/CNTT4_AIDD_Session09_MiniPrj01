# Kế hoạch Triển khai (Implementation Plan)

## Bước 1 – Khởi tạo nền tảng & tài liệu
- [x] Khởi tạo Git repository với commit gốc chứa nguyên trạng `starter-kit` (kiểm tra không dính `.env`, `build/`, `.gradle/`, `node_modules/`).
- [x] Viết `AGENTS.md`, `docs/requirements-and-edge-cases.md` và `docs/implementation-plan.md`.
- **Tiêu chí kiểm chứng**: `git log --oneline` có commit gốc trước khi sửa mã nguồn; `git status --ignored` xác nhận `.env` đang bị ignore.

## Bước 2 – Vấn đề 1: Quản lý đơn cốt lõi (MySQL + Backend)
- Cập nhật `pawcare-clinic/database/init.sql` bổ sung cột mở rộng cho `stays` và bảng `reschedule_logs`, giữ nguyên 9 đơn mẫu.
- Tạo các lớp Backend: `SystemClock`, `KennelType`, `StayStatus`, `Stay`, `RescheduleLog`, `StayRepository`, `RescheduleLogRepository`, `ApiException`, `GlobalExceptionHandler`, `StayService`, `StayController` (GET list/filter, POST create, POST cancel).
- Cấu hình `spring.jackson.deserialization.accept-float-as-int=false` trong `application.properties`.
- **Tiêu chí kiểm chứng**: Chạy MySQL + `gradle bootRun`; kiểm tra thành công & lỗi biên (lọc `" milo "`, status sai `400`, tạo đơn hợp lệ `201`, ngày `2026-02-31` / quá khứ / `nights=0` -> `400`, đầy 4 `SMALL` ngày `2026-12-26` -> `409`, huỷ đơn `BOOKED` -> `200`, huỷ lại -> `409`).

## Bước 3 – Vấn đề 2: Đổi ngày nhận chuồng & lịch sử
- Bổ sung `POST /api/stays/{id}/reschedule` và `GET /api/stays/{id}/reschedule-history` trong `StayService` và `StayController`.
- Đảm bảo cập nhật `stays` và ghi `reschedule_logs` trong `@Transactional`.
- **Tiêu chí kiểm chứng**: Kiểm tra thực tế 3 mức phí (0%, 15%, 30%), đổi đơn `LARGE` sang `2026-12-26` thành công dù `SMALL` đã đầy 4/4, chặn lần đổi thứ 3 (`409`), chặn ngày đầy cùng loại (`409`), chặn ngày sai/trùng/quá khứ (`400`), chặn đơn không `BOOKED` (`409`), truy vấn lịch sử trả đầy đủ bản ghi từ MySQL.

## Bước 4 – Vấn đề 3: Hoàn tất đơn & Báo cáo ngày
- Bổ sung `POST /api/stays/{id}/complete` trong `StayService` và `StayController` với xử lý `PAW10` (10%, tối thiểu 2 đêm, trần 100.000 VND).
- Tạo `ReportService` và `ReportController` với `GET /api/reports/daily?date=YYYY-MM-DD`.
- **Tiêu chí kiểm chứng**: Hoàn tất đơn #2 với `PAW10` -> `discount=60000`, `finalAmount=630000`; kiểm tra trần `100000`; kiểm tra mã sai / đơn 1 đêm -> `400`; kiểm tra đổi/huỷ sau `COMPLETED` -> `409`; kiểm tra báo cáo `2026-12-29`, `2026-12-26` và ngày sai/thiếu -> `400`.

## Bước 5 – Ghép nối Frontend React & Build kiểm tra
- Hoàn thiện `frontend/src/App.jsx` và `frontend/src/styles.css` kết nối toàn bộ API Vấn đề 1–3:
  - Tạo đơn mới, lọc theo tên & trạng thái, huỷ đơn.
  - Đổi lịch có hiển thị phí vừa tính, xem chi tiết lịch sử đổi lịch của từng đơn.
  - Hoàn tất đơn có ô nhập mã ưu đãi `loyaltyCode`, hiển thị giảm giá & thực thu.
  - Báo cáo công suất (`SMALL` / `LARGE`) và doanh thu theo ngày.
- **Tiêu chí kiểm chứng**: Chạy `npm install && npm run build` không lỗi; kiểm thử thao tác trực tiếp trên trình duyệt (cổng 5173), reload trang xác nhận dữ liệu bền vững trong MySQL và không có lỗi console.

## Bước 6 – Vấn đề 4, Bằng chứng kiểm chứng & Rà soát Git
- Đọc và phân tích 3 lỗi trong `sample-agent.diff` (không chỉnh sửa tệp).
- Nạp lại `database/init.sql`, chạy kịch bản kiểm thử toàn diện trên Backend đang chạy, ghi nguyên văn đầu vào & kết quả thực tế vào `submission.md`.
- Rà soát `git log --oneline`, `git diff --stat`, `git status` đảm bảo không sửa lan ngoài phạm vi và không commit tệp cấm.
