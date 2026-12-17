# Đặc tả Yêu cầu, Trường hợp Biên & Phạm vi Dự án

## 1. Tổng quan kiến trúc & dữ liệu

### Mở rộng lược đồ MySQL (`pawcare_db`)
Giữ nguyên 9 đơn mẫu trong `pawcare-clinic/database/init.sql`, mở rộng bảng `stays` và thêm bảng `reschedule_logs`:

- Bảng `stays` bổ sung các cột:
  - `reschedule_count INT NOT NULL DEFAULT 0`
  - `total_fee INT NOT NULL DEFAULT 0`
  - `discount INT NOT NULL DEFAULT 0`
  - `final_amount INT NULL` (với đơn mẫu #5 `Max` đã `COMPLETED`, gán `500000`)
  - `loyalty_code VARCHAR(50) NULL`
- Bảng mới `reschedule_logs`:
  - `id BIGINT AUTO_INCREMENT PRIMARY KEY`
  - `stay_id BIGINT NOT NULL` (FK -> `stays(id)`)
  - `old_date DATE NOT NULL`
  - `new_date DATE NOT NULL`
  - `days_before INT NOT NULL`
  - `fee INT NOT NULL`
  - `rescheduled_at DATE NOT NULL`

## 2. Thiết kế API

| Chức năng | Endpoint | HTTP thành công | Mã lỗi biên |
|---|---|---|---|
| Kiểm tra hệ thống | `GET /api/health` | `200` | - |
| Danh sách & lọc đơn | `GET /api/stays?petName=&status=` | `200` | `400` (status sai) |
| Tạo đơn mới | `POST /api/stays` | `201` | `400` (input sai), `409` (đầy 4 chỗ) |
| Huỷ đơn | `POST /api/stays/{id}/cancel` | `200` | `404`, `409` (không phải `BOOKED`) |
| Đổi ngày nhận chuồng | `POST /api/stays/{id}/reschedule` | `200` | `400`, `404`, `409` |
| Xem lịch sử đổi lịch | `GET /api/stays/{id}/reschedule-history` | `200` | `404` |
| Hoàn tất đơn | `POST /api/stays/{id}/complete` | `200` | `400` (mã sai / < 2 đêm), `404`, `409` |
| Báo cáo theo ngày | `GET /api/reports/daily?date=YYYY-MM-DD` | `200` | `400` (thiếu/sai ngày) |

## 3. Phân tích trường hợp biên (Edge Cases)

### Vấn đề 1 – Quản lý đơn cốt lõi
1. **Lọc `petName`**:
   - `" milo "` -> cắt khoảng trắng hai đầu thành `"milo"`, tìm không phân biệt hoa thường -> trả về đơn `#1 Milo`.
   - Chuỗi rỗng hoặc toàn dấu cách `"   "` -> bỏ qua điều kiện tên, trả toàn bộ đơn theo `id ASC`.
2. **Lọc `status`**:
   - Chỉ chấp nhận `BOOKED`, `CANCELLED`, `COMPLETED` (hoặc rỗng/không truyền để lấy tất cả).
   - Truyền `PENDING`, `INVALID`, `booked` (sai chuẩn enum) -> `400 { "error": "..." }`.
3. **Tạo đơn mới**:
   - `petName` hoặc `ownerName` rỗng / chỉ chứa khoảng trắng -> `400`.
   - `kennelType` khác `SMALL` / `LARGE` -> `400`.
   - `nights < 1` hoặc `nights > 30` hoặc không phải số nguyên (vd `2.5`, `"abc"`) -> `400`.
   - `checkInDate` sai định dạng (`2026-12-5`), ngày không tồn tại (`2026-02-31`, `2026-02-29`), hoặc nhỏ hơn `TODAY` (`2026-12-19`) -> `400`.
   - `checkInDate == TODAY` (`2026-12-20`) -> hợp lệ.
   - Đã có 4 đơn `BOOKED` cùng `checkInDate` và cùng `kennelType` (vd `2026-12-26`, `SMALL`) -> `409`. Nếu tạo đơn `LARGE` ngày `2026-12-26` -> vẫn hợp lệ vì `LARGE` còn `0/4`.
4. **Huỷ đơn**:
   - Đơn không tồn tại (`id = 999`) -> `404`.
   - Đơn `#4` (`CANCELLED`) hoặc `#5` (`COMPLETED`) -> `409`.
   - Huỷ thành công đơn `BOOKED`: giữ nguyên dòng trong MySQL, chỉ cập nhật `status = CANCELLED`.

### Vấn đề 2 – Đổi ngày nhận chuồng & lịch sử
1. **Trạng thái & tồn tại**:
   - `id` không tồn tại -> `404`; trạng thái `CANCELLED` hoặc `COMPLETED` -> `409`.
2. **Kiểm tra `newDate`**:
   - Thiếu, sai định dạng, không có thực (`2026-02-31`), nhỏ hơn `TODAY` (`2026-12-19`), hoặc trùng `checkInDate` hiện tại -> `400`.
3. **Giới hạn đổi & quá hạn**:
   - `rescheduleCount >= 2` (lần đổi thứ 3) -> `409`.
   - `daysBefore = DAYS.between(TODAY, oldCheckInDate) < 0` (đơn đã quá ngày nhận chuồng) -> `409`.
4. **Sức chứa ngày mới**:
   - Đếm `BOOKED` theo `(newDate, stay.kennelType)` -> `>= 4` trả `409`.
   - Đơn `LARGE` (#3 Lucky) đổi sang `2026-12-26` (đang đầy 4 `SMALL`, 0 `LARGE`) -> hợp lệ.
5. **Tính phí**:
   - `daysBefore >= 3` (vd #1 Milo: `2026-12-25` -> 5 ngày): `fee = 0`.
   - `daysBefore` = 1 hoặc 2 (vd #2 Bong: `2026-12-22` -> 2 ngày, `totalPrice = 600.000`): `fee = round(600000 * 0.15) = 90.000`.
   - `daysBefore == 0` (vd #3 Lucky: `2026-12-20` -> 0 ngày, `totalPrice = 500.000`): `fee = round(500000 * 0.30) = 150.000`.
   - Cộng dồn `totalFee += fee`, tăng `rescheduleCount += 1`, lưu 1 bản ghi vào `reschedule_logs` trong cùng transaction.

### Vấn đề 3 – Hoàn tất đơn & Báo cáo ngày
1. **Hoàn tất đơn**:
   - `id` không tồn tại -> `404`; trạng thái khác `BOOKED` -> `409`.
   - `loyaltyCode` rỗng / null / không truyền body -> `discount = 0`.
   - `loyaltyCode = "PAW10"`:
     - `nights < 2` (vd đơn 1 đêm) -> `400`.
     - `nights >= 2`: `discount = min(round(totalPrice * 0.10), 100000)`.
       - Ví dụ đơn `totalPrice = 600.000` (3 đêm) -> `discount = 60.000`.
       - Ví dụ đơn `totalPrice = 1.500.000` (6 đêm LARGE) -> 10% là `150.000`, bị chặn trần còn `100.000`.
   - `loyaltyCode` khác `"PAW10"` (vd `"VIP50"`) -> `400`.
   - `finalAmount = totalPrice + totalFee - discount`, lưu `status = COMPLETED`.
   - Sau khi `COMPLETED`, gọi huỷ/đổi lịch/hoàn tất lại -> `409`.
2. **Báo cáo ngày**:
   - Thiếu `date` hoặc `date` sai định dạng / không hợp lệ (`2026-02-31`) -> `400`.
   - Công suất chỉ tính đơn `BOOKED` có `check_in_date = date`, tách riêng `SMALL` và `LARGE` (giới hạn 4/loại).
   - Doanh thu chỉ tính đơn `COMPLETED` có `check_in_date = date`: đếm số đơn và tính tổng `totalPrice`, `totalFee`, `discount`, `finalAmount`.

## 4. Phạm vi không làm (Out of Scope)
- Không xây dựng đăng nhập, phân quyền người dùng hay quản lý tài khoản nhân viên.
- Không xoá cứng bản ghi đơn lưu trú khỏi MySQL.
- Không thay đổi mốc `PAWCARE_TODAY` mặc định (`2026-12-20`) và không sửa tệp `sample-agent.diff`.
- Không tính chồng lấn sức chứa theo toàn bộ khoảng `[checkInDate, checkInDate + nights)` ngoài quy tắc kiểm tra tối đa 4 đơn `BOOKED` theo ngày nhận chuồng của đề bài.
- Không tích hợp cổng thanh toán trực tuyến, thông báo email/SMS hay xuất file PDF/Excel.
