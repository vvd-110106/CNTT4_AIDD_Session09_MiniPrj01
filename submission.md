# PHIẾU NỘP BÀI – HACKATHON 01 (150 PHÚT)

- **Mã đề:** 01
- **Họ và tên:** (Điền họ và tên trước khi nộp)
- **Lớp:** (Điền lớp trước khi nộp)
- **Link repository GitHub:** (Điền link repository sau khi push)
- **Hệ điều hành:** Windows
- **Phiên bản Java, Gradle, Node:** Java 17.0.18 (Microsoft OpenJDK LTS), Gradle 8.14.3, Node v22.18.0, npm 11.15.0

---

## 1. Tóm tắt quy trình AI-Driven & Tài liệu trong repository
Các tài liệu kiểm soát quy ước, phân tích yêu cầu và kế hoạch đã tạo và lưu trực tiếp trong repository:

```text
- AGENTS.md: Quy ước dự án cụ thể và kiểm chứng được (Java 17 + Spring Boot 3, PAWCARE_TODAY=2026-12-20, parse ngày chặt uuuu-MM-dd + ResolverStyle.STRICT, chuẩn lỗi {"error":"..."} cho 400/404/409, quy tắc sức chứa tách riêng SMALL/LARGE tối đa 4/ngày, bậc phí đổi lịch 0%/15%/30%, mã PAW10 trần 100.000, cấm mở/commit .env và cấm sửa sample-agent.diff).
- docs/requirements-and-edge-cases.md: Đặc tả mở rộng lược đồ MySQL (stays + reschedule_logs), bảng thiết kế API, ma trận trường hợp biên cho Vấn đề 1–3 và mục Phạm vi không làm (Out of Scope).
- docs/implementation-plan.md: Kế hoạch chia 6 bước triển khai độc lập kèm tiêu chí kiểm chứng cho từng bước (baseline -> tài liệu -> Vấn đề 1 -> Vấn đề 2 -> Vấn đề 3 -> Frontend & kiểm thử tổng thể).
```

---

## 2. Bằng chứng chạy thật – Vấn đề 1 (Quản lý đơn cốt lõi: Danh sách, Lọc, Tạo đơn, Huỷ đơn)
Ghi chú môi trường kiểm thử: Nạp mới dữ liệu mẫu từ `pawcare-clinic/database/init.sql`, chạy Backend với `PAWCARE_TODAY=2026-12-20`. Do cổng `8080` trên máy đang có tiến trình Java khác chiếm dụng, phiên kiểm thử chạy với `--args="--server.port=8081"` (cấu hình mặc định `server.port=8080` trong `application.properties` được giữ nguyên).

```text
=== Health check ===
GET http://localhost:8081/api/health
HTTP 200
{"today":"2026-12-20","ok":true}

=== P1.1 List all stays (sorted by id ASC) ===
GET http://localhost:8081/api/stays
HTTP 200
[{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-25","nights":2,"totalPrice":400000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"BOOKED"},{"id":2,"petName":"Bong","ownerName":"Tran Quoc Bao","kennelType":"SMALL","checkInDate":"2026-12-22","nights":3,"totalPrice":600000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"BOOKED"},{"id":3,"petName":"Lucky","ownerName":"Le Thu Ha","kennelType":"LARGE","checkInDate":"2026-12-20","nights":2,"totalPrice":500000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"BOOKED"},{"id":4,"petName":"Kiki","ownerName":"Pham Gia Huy","kennelType":"SMALL","checkInDate":"2026-12-28","nights":1,"totalPrice":200000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"CANCELLED"},{"id":5,"petName":"Max","ownerName":"Do Hai Nam","kennelType":"LARGE","checkInDate":"2026-12-15","nights":2,"totalPrice":500000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":500000,"loyaltyCode":null,"status":"COMPLETED"},{"id":6,"petName":"Su","ownerName":"Vo Lan Chi","kennelType":"SMALL","checkInDate":"2026-12-26","nights":1,"totalPrice":200000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"BOOKED"},{"id":7,"petName":"Bi","ownerName":"Hoang Duc Anh","kennelType":"SMALL","checkInDate":"2026-12-26","nights":1,"totalPrice":200000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"BOOKED"},{"id":8,"petName":"Na","ownerName":"Bui Thanh Mai","kennelType":"SMALL","checkInDate":"2026-12-26","nights":1,"totalPrice":200000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"BOOKED"},{"id":9,"petName":"Xoai","ownerName":"Dang Quang Vinh","kennelType":"SMALL","checkInDate":"2026-12-26","nights":1,"totalPrice":200000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"BOOKED"}]

=== P1.2 Filter petName=' milo ' (trim + case-insensitive) ===
GET http://localhost:8081/api/stays?petName=%20milo%20
HTTP 200
[{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-25","nights":2,"totalPrice":400000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"BOOKED"}]

=== P1.3 Filter status=BOOKED ===
GET http://localhost:8081/api/stays?status=BOOKED
HTTP 200
[{"id":1,"petName":"Milo",...},{"id":2,"petName":"Bong",...},{"id":3,"petName":"Lucky",...},{"id":6,"petName":"Su",...},{"id":7,"petName":"Bi",...},{"id":8,"petName":"Na",...},{"id":9,"petName":"Xoai",...}] (7 đơn BOOKED)

=== P1.4 Reject invalid status=INVALID -> 400 ===
GET http://localhost:8081/api/stays?status=INVALID
HTTP 400
{"error":"Invalid status 'INVALID'. Allowed values: BOOKED, CANCELLED, COMPLETED"}

=== P1.5 Create valid LARGE stay (3 nights -> 750000) -> 201 ===
POST http://localhost:8081/api/stays  Body: {"petName":"Bella","ownerName":"Le Minh","kennelType":"LARGE","checkInDate":"2026-12-24","nights":3}
HTTP 201
{"id":10,"petName":"Bella","ownerName":"Le Minh","kennelType":"LARGE","checkInDate":"2026-12-24","nights":3,"totalPrice":750000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"BOOKED"}

=== P1.6 Reject invalid calendar date 2026-02-31 -> 400 ===
POST http://localhost:8081/api/stays  Body: {"petName":"Corgi","ownerName":"An","kennelType":"SMALL","checkInDate":"2026-02-31","nights":2}
HTTP 400
{"error":"checkInDate is not a valid calendar date: 2026-02-31"}

=== P1.7 Reject past checkInDate 2026-12-19 -> 400 ===
POST http://localhost:8081/api/stays  Body: {"petName":"Corgi","ownerName":"An","kennelType":"SMALL","checkInDate":"2026-12-19","nights":2}
HTTP 400
{"error":"checkInDate cannot be earlier than TODAY (2026-12-20)"}

=== P1.8 Reject nights=0 & float nights=2.5 -> 400 ===
POST http://localhost:8081/api/stays  Body: {"petName":"Corgi","ownerName":"An","kennelType":"SMALL","checkInDate":"2026-12-24","nights":0}
HTTP 400
{"error":"nights must be an integer between 1 and 30"}

POST http://localhost:8081/api/stays  Body: {"petName":"Test","ownerName":"Owner","kennelType":"SMALL","checkInDate":"2026-12-24","nights":2.5}
HTTP 400
{"error":"Invalid request body or field type"}

=== P1.9 Reject full SMALL capacity on 2026-12-26 (4/4 booked) -> 409 ===
POST http://localhost:8081/api/stays  Body: {"petName":"Corgi","ownerName":"An","kennelType":"SMALL","checkInDate":"2026-12-26","nights":1}
HTTP 409
{"error":"Kennel capacity full for SMALL on 2026-12-26 (max 4)"}

=== P1.10 Cancel BOOKED stay #10 (soft cancel) -> 200 ===
POST http://localhost:8081/api/stays/10/cancel
HTTP 200
{"id":10,"petName":"Bella","ownerName":"Le Minh","kennelType":"LARGE","checkInDate":"2026-12-24","nights":3,"totalPrice":750000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"CANCELLED"}

=== P1.11 Verify stay #10 still exists in MySQL as CANCELLED ===
GET http://localhost:8081/api/stays?petName=Bella
HTTP 200
[{"id":10,"petName":"Bella","ownerName":"Le Minh","kennelType":"LARGE","checkInDate":"2026-12-24","nights":3,"totalPrice":750000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"CANCELLED"}]

=== P1.12 Reject cancel CANCELLED stay #4 -> 409 ===
POST http://localhost:8081/api/stays/4/cancel
HTTP 409
{"error":"Only BOOKED stays can be cancelled (current status: CANCELLED)"}

=== P1.13 Reject cancel COMPLETED stay #5 -> 409 ===
POST http://localhost:8081/api/stays/5/cancel
HTTP 409
{"error":"Only BOOKED stays can be cancelled (current status: COMPLETED)"}

=== P1.14 Reject cancel non-existent stay #999 -> 404 ===
POST http://localhost:8081/api/stays/999/cancel
HTTP 404
{"error":"Stay not found: 999"}
```

---

## 3. Bằng chứng chạy thật – Vấn đề 2 (Đổi ngày nhận chuồng & Lịch sử đổi lịch)

```text
=== P2.1 Reschedule #1 Milo (2026-12-25 -> 2026-12-27, 5 days notice -> 0% fee) -> 200 ===
POST http://localhost:8081/api/stays/1/reschedule  Body: {"newDate":"2026-12-27"}
HTTP 200
{"stay":{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-27","nights":2,"totalPrice":400000,"rescheduleCount":1,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"BOOKED"},"fee":0,"history":[{"id":1,"stayId":1,"oldDate":"2026-12-25","newDate":"2026-12-27","daysBefore":5,"fee":0,"rescheduledAt":"2026-12-20"}]}

=== P2.2 Reschedule #1 Milo 2nd time (2026-12-27 -> 2026-12-28, 7 days notice -> 0% fee) -> 200 ===
POST http://localhost:8081/api/stays/1/reschedule  Body: {"newDate":"2026-12-28"}
HTTP 200
{"stay":{"id":1,"petName":"Milo","ownerName":"Nguyen Minh Anh","kennelType":"SMALL","checkInDate":"2026-12-28","nights":2,"totalPrice":400000,"rescheduleCount":2,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"BOOKED"},"fee":0,"history":[{"id":1,"stayId":1,"oldDate":"2026-12-25","newDate":"2026-12-27","daysBefore":5,"fee":0,"rescheduledAt":"2026-12-20"},{"id":2,"stayId":1,"oldDate":"2026-12-27","newDate":"2026-12-28","daysBefore":7,"fee":0,"rescheduledAt":"2026-12-20"}]}

=== P2.3 Reject 3rd reschedule on #1 Milo -> 409 ===
POST http://localhost:8081/api/stays/1/reschedule  Body: {"newDate":"2026-12-30"}
HTTP 409
{"error":"Maximum reschedule limit reached (2 times per stay)"}

=== P2.4 Reschedule #2 Bong (2026-12-22 -> 2026-12-29, 2 days notice -> 15% = 90000) -> 200 ===
POST http://localhost:8081/api/stays/2/reschedule  Body: {"newDate":"2026-12-29"}
HTTP 200
{"stay":{"id":2,"petName":"Bong","ownerName":"Tran Quoc Bao","kennelType":"SMALL","checkInDate":"2026-12-29","nights":3,"totalPrice":600000,"rescheduleCount":1,"totalFee":90000,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"BOOKED"},"fee":90000,"history":[{"id":3,"stayId":2,"oldDate":"2026-12-22","newDate":"2026-12-29","daysBefore":2,"fee":90000,"rescheduledAt":"2026-12-20"}]}

=== P2.5 Reschedule #3 Lucky (LARGE, 2026-12-20 -> 2026-12-26, 0 days notice -> 30% = 150000; LARGE separate from full SMALL) -> 200 ===
POST http://localhost:8081/api/stays/3/reschedule  Body: {"newDate":"2026-12-26"}
HTTP 200
{"stay":{"id":3,"petName":"Lucky","ownerName":"Le Thu Ha","kennelType":"LARGE","checkInDate":"2026-12-26","nights":2,"totalPrice":500000,"rescheduleCount":1,"totalFee":150000,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"BOOKED"},"fee":150000,"history":[{"id":4,"stayId":3,"oldDate":"2026-12-20","newDate":"2026-12-26","daysBefore":0,"fee":150000,"rescheduledAt":"2026-12-20"}]}

=== P2.6 Reject reschedule #2 Bong (SMALL) to full SMALL date 2026-12-26 -> 409 ===
POST http://localhost:8081/api/stays/2/reschedule  Body: {"newDate":"2026-12-26"}
HTTP 409
{"error":"Kennel capacity full for SMALL on 2026-12-26 (max 4)"}

=== P2.7 Reject reschedule CANCELLED stay #4 -> 409 ===
POST http://localhost:8081/api/stays/4/reschedule  Body: {"newDate":"2026-12-29"}
HTTP 409
{"error":"Only BOOKED stays can be rescheduled (current status: CANCELLED)"}

=== P2.8 Reject reschedule COMPLETED stay #5 -> 409 ===
POST http://localhost:8081/api/stays/5/reschedule  Body: {"newDate":"2026-12-29"}
HTTP 409
{"error":"Only BOOKED stays can be rescheduled (current status: COMPLETED)"}

=== P2.9 Reject reschedule non-existent stay #999 -> 404 ===
POST http://localhost:8081/api/stays/999/reschedule  Body: {"newDate":"2026-12-29"}
HTTP 404
{"error":"Stay not found: 999"}

=== P2.10 Reject reschedule with invalid date 2026-02-31 -> 400 ===
POST http://localhost:8081/api/stays/2/reschedule  Body: {"newDate":"2026-02-31"}
HTTP 400
{"error":"newDate is not a valid calendar date: 2026-02-31"}

=== P2.11 Reject reschedule with past date 2026-12-19 -> 400 ===
POST http://localhost:8081/api/stays/2/reschedule  Body: {"newDate":"2026-12-19"}
HTTP 400
{"error":"newDate cannot be earlier than TODAY (2026-12-20)"}

=== P2.12 Reject reschedule with same date 2026-12-29 -> 400 ===
POST http://localhost:8081/api/stays/2/reschedule  Body: {"newDate":"2026-12-29"}
HTTP 400
{"error":"newDate must be different from current checkInDate"}

=== P2.13 Reject reschedule for overdue stay (checkInDate=2026-12-18 < TODAY) -> 409 ===
POST http://localhost:8081/api/stays/12/reschedule  Body: {"newDate":"2026-12-29"}
HTTP 409
{"error":"Cannot reschedule a stay whose checkInDate (2026-12-18) is before TODAY (2026-12-20)"}

=== P2.14 Fetch persisted reschedule history from MySQL ===
GET http://localhost:8081/api/stays/1/reschedule-history
HTTP 200
{"stayId":1,"petName":"Milo","rescheduleCount":2,"totalFee":0,"history":[{"id":1,"stayId":1,"oldDate":"2026-12-25","newDate":"2026-12-27","daysBefore":5,"fee":0,"rescheduledAt":"2026-12-20"},{"id":2,"stayId":1,"oldDate":"2026-12-27","newDate":"2026-12-28","daysBefore":7,"fee":0,"rescheduledAt":"2026-12-20"}]}

GET http://localhost:8081/api/stays/2/reschedule-history
HTTP 200
{"stayId":2,"petName":"Bong","rescheduleCount":1,"totalFee":90000,"history":[{"id":3,"stayId":2,"oldDate":"2026-12-22","newDate":"2026-12-29","daysBefore":2,"fee":90000,"rescheduledAt":"2026-12-20"}]}
```

---

## 4. Bằng chứng chạy thật – Vấn đề 3 (Hoàn tất đơn với PAW10 & Báo cáo theo ngày)

```text
=== P3.1 Complete #2 Bong (3 nights, totalPrice=600000, totalFee=90000) with PAW10 -> discount=60000, finalAmount=630000 ===
POST http://localhost:8081/api/stays/2/complete  Body: {"loyaltyCode":"PAW10"}
HTTP 200
{"id":2,"petName":"Bong","ownerName":"Tran Quoc Bao","kennelType":"SMALL","checkInDate":"2026-12-29","nights":3,"totalPrice":600000,"rescheduleCount":1,"totalFee":90000,"discount":60000,"finalAmount":630000,"loyaltyCode":"PAW10","status":"COMPLETED"}

=== P3.2 Reject invalid loyaltyCode VIP50 on #6 Su -> 400 ===
POST http://localhost:8081/api/stays/6/complete  Body: {"loyaltyCode":"VIP50"}
HTTP 400
{"error":"Invalid loyalty code: VIP50"}

=== P3.3 Reject PAW10 on 1-night stay #6 Su -> 400 ===
POST http://localhost:8081/api/stays/6/complete  Body: {"loyaltyCode":"PAW10"}
HTTP 400
{"error":"Loyalty code PAW10 requires a stay of at least 2 nights"}

=== P3.4 Complete without loyaltyCode -> discount=0 ===
POST http://localhost:8081/api/stays/6/complete  Body: {}
HTTP 200
{"id":6,"petName":"Su","ownerName":"Vo Lan Chi","kennelType":"SMALL","checkInDate":"2026-12-26","nights":1,"totalPrice":200000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":200000,"loyaltyCode":null,"status":"COMPLETED"}

=== P3.5 Reject cancel & reschedule on COMPLETED stay #2 Bong -> 409 ===
POST http://localhost:8081/api/stays/2/cancel
HTTP 409
{"error":"Only BOOKED stays can be cancelled (current status: COMPLETED)"}

POST http://localhost:8081/api/stays/2/reschedule  Body: {"newDate":"2026-12-30"}
HTTP 409
{"error":"Only BOOKED stays can be rescheduled (current status: COMPLETED)"}

=== P3.6 Test PAW10 cap 100000 VND (6 nights LARGE = 1500000 -> 10% = 150000, capped at 100000) ===
POST http://localhost:8081/api/stays  Body: {"petName":"Rex","ownerName":"Hoang Nam","kennelType":"LARGE","checkInDate":"2026-12-30","nights":6}
HTTP 201
{"id":11,"petName":"Rex","ownerName":"Hoang Nam","kennelType":"LARGE","checkInDate":"2026-12-30","nights":6,"totalPrice":1500000,"rescheduleCount":0,"totalFee":0,"discount":0,"finalAmount":null,"loyaltyCode":null,"status":"BOOKED"}

POST http://localhost:8081/api/stays/11/complete  Body: {"loyaltyCode":"PAW10"}
HTTP 200
{"id":11,"petName":"Rex","ownerName":"Hoang Nam","kennelType":"LARGE","checkInDate":"2026-12-30","nights":6,"totalPrice":1500000,"rescheduleCount":0,"totalFee":0,"discount":100000,"finalAmount":1400000,"loyaltyCode":"PAW10","status":"COMPLETED"}

=== P3.7 Daily report for 2026-12-29 (Bong COMPLETED) ===
GET http://localhost:8081/api/reports/daily?date=2026-12-29
HTTP 200
{"date":"2026-12-29","capacity":{"SMALL":{"used":0,"available":4,"limit":4},"LARGE":{"used":0,"available":4,"limit":4}},"revenue":{"completedCount":1,"baseRevenue":600000,"totalRescheduleFee":90000,"totalDiscount":60000,"netRevenue":630000}}

=== P3.8 Daily report for 2026-12-26 (SMALL 4/4 full, LARGE 1/4 used) ===
GET http://localhost:8081/api/reports/daily?date=2026-12-26
HTTP 200
{"date":"2026-12-26","capacity":{"SMALL":{"used":4,"available":0,"limit":4},"LARGE":{"used":1,"available":3,"limit":4}},"revenue":{"completedCount":0,"baseRevenue":0,"totalRescheduleFee":0,"totalDiscount":0,"netRevenue":0}}

=== P3.9 Reject daily report with missing or invalid date -> 400 ===
GET http://localhost:8081/api/reports/daily
HTTP 400
{"error":"date is required"}

GET http://localhost:8081/api/reports/daily?date=2026-02-31
HTTP 400
{"error":"date is not a valid calendar date: 2026-02-31"}
```

---

## 5. Phản biện mã agent – Vấn đề 4 (`sample-agent.diff`)

| STT | Vị trí / Đoạn mã lỗi | Hậu quả khi chạy thực tế | Cách sửa đúng |
|---|---|---|---|
| 1 | `StayService.java` – hàm `cancelStay(Long stayId)` (dòng 9–11 trong `sample-agent.diff`): đã xoá điều kiện kiểm tra `if (stay.getStatus() != StayStatus.BOOKED) { throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be cancelled"); }`. | Các đơn đã `CANCELLED` (như đơn #4 Kiki) hoặc đã `COMPLETED` (như đơn #5 Max hay đơn vừa thanh toán) vẫn bị cho phép huỷ và ghi đè trạng thái thành `CANCELLED` (HTTP 200) thay vì chặn `409 Conflict`. Đặc biệt, đơn `COMPLETED` bị chuyển về `CANCELLED` làm thất thoát số liệu khỏi báo cáo doanh thu theo ngày và phá vỡ vòng đời trạng thái. | Giữ lại (khôi phục) khối kiểm tra trước khi cập nhật trạng thái: `if (stay.getStatus() != StayStatus.BOOKED) { throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be cancelled"); }`. |
| 2 | `StayService.java` – hàm `rescheduleStay(Long stayId, String rawNewDate)` (dòng 27 trong `sample-agent.diff`): `long usedCapacity = stayRepository.countByCheckInDateAndStatus(newDate, StayStatus.BOOKED);` không lọc theo `kennelType`. | Đếm gộp chung toàn bộ đơn `BOOKED` của cả chuồng `SMALL` và `LARGE` vào cùng giới hạn 4 chỗ. Khi ngày `2026-12-26` đã có 4 đơn `SMALL` (`Su, Bi, Na, Xoai`), việc đổi lịch đơn `LARGE` (#3 Lucky) sang `2026-12-26` sẽ bị từ chối sai bằng `409 Conflict` dù chuồng `LARGE` đang còn trống 4/4 chỗ (hoặc 2 `SMALL` + 2 `LARGE` cũng bị báo đầy cả hai loại). | Đếm sức chứa tách riêng theo loại chuồng của đơn cần đổi: `long usedCapacity = stayRepository.countByCheckInDateAndKennelTypeAndStatus(newDate, stay.getKennelType(), StayStatus.BOOKED);`. |
| 3 | `StayService.java` – hàm `rescheduleStay(Long stayId, String rawNewDate)` (dòng 32–35 & dòng 41 trong `sample-agent.diff`): tính `long daysBefore = ChronoUnit.DAYS.between(stay.getCheckInDate(), newDate);` (khoảng cách giữa ngày cũ và ngày mới thay vì từ `TODAY` đến ngày cũ), đồng thời thiếu chặn `daysBefore < 0` (`409`), thiếu kiểm tra `newDate < TODAY` / `newDate == checkInDate` (`400`) và dòng 41 trả `List.of()` thay vì lưu lịch sử vào MySQL. | Tính sai hoàn toàn phí đổi lịch: với `TODAY = 2026-12-20`, đổi đơn #3 Lucky (`checkInDate = 2026-12-20`, báo trước 0 ngày, phải chịu phí 30% = 150.000 VND) sang `2026-12-26` lại ra `daysBefore = 6` -> miễn phí 0 VND; ngược lại đổi đơn #1 Milo (`2026-12-25`, báo trước 5 ngày, phải miễn phí) sang `2026-12-27` lại ra `daysBefore = 2` -> thu oan 15% = 60.000 VND. Ngoài ra đơn quá hạn (`< 0` ngày) hoặc `newDate` không hợp lệ không bị chặn đúng mã lỗi, và lịch sử đổi lịch mất hoàn toàn sau khi tải lại trang. | Dùng mốc `LocalDate today = systemClock.today();`, kiểm tra `newDate` không nhỏ hơn `today` và khác `stay.getCheckInDate()` (trả `400`), tính `long daysBefore = ChronoUnit.DAYS.between(today, stay.getCheckInDate());`, nếu `daysBefore < 0` trả `409 Conflict`, áp dụng đúng 3 bậc phí (`>=3`: 0%, `1..2`: 15%, `0`: 30%), lưu bản ghi vào bảng `reschedule_logs` trong cùng transaction và trả danh sách lịch sử truy vấn từ MySQL thay cho `List.of()`. |

---

## 6. Rà soát thay đổi, Build React & Lịch sử Git

```text
--- git log --oneline (trước commit hoàn thiện submission.md) ---
7ce3ef1 feat(frontend): connect React UI to stay, reschedule, completion, and report APIs
8382b7a feat(backend): add stay completion with PAW10 discount and daily report
70954ae feat(backend): add stay rescheduling with tiered fees and history
1ede872 feat(backend): implement core stay listing, creation, and cancellation
b36893e docs: add project conventions, edge-case spec, and implementation plan
6ccec33 chore: initial starter kit commit

--- git diff 6ccec33 --stat ---
 AGENTS.md                                          |  45 ++
 docs/implementation-plan.md                        |  35 ++
 docs/requirements-and-edge-cases.md                |  96 ++++
 .../main/java/com/pawcare/config/SystemClock.java  |  18 +
 .../com/pawcare/controller/ReportController.java   |  23 +
 .../com/pawcare/controller/StayController.java     |  64 +++
 .../java/com/pawcare/dto/CompleteStayRequest.java  |   3 +
 .../java/com/pawcare/dto/CreateStayRequest.java    |   8 +
 .../java/com/pawcare/dto/DailyReportResponse.java  |  18 +
 .../java/com/pawcare/dto/RescheduleHistoryResponse.java |  10 +
 .../java/com/pawcare/dto/RescheduleLogResponse.java |  24 +
 .../java/com/pawcare/dto/RescheduleRequest.java    |   3 +
 .../java/com/pawcare/dto/RescheduleResponse.java   |   8 +
 .../main/java/com/pawcare/dto/StayResponse.java    |  36 ++
 .../main/java/com/pawcare/entity/KennelType.java   |  16 +
 .../main/java/com/pawcare/entity/RescheduleLog.java |  92 ++++
 .../src/main/java/com/pawcare/entity/Stay.java     | 162 +++++++
 .../main/java/com/pawcare/entity/StayStatus.java   |   7 +
 .../main/java/com/pawcare/exception/ApiException.java |  16 +
 .../pawcare/exception/GlobalExceptionHandler.java  |  44 ++
 .../repository/RescheduleLogRepository.java        |   9 +
 .../com/pawcare/repository/StayRepository.java     |  26 ++
 .../main/java/com/pawcare/service/DateParser.java  |  34 ++
 .../main/java/com/pawcare/service/ReportService.java |  77 ++++
 .../main/java/com/pawcare/service/StayService.java | 298 ++++++++++++
 .../src/main/resources/application.properties      |   1 +
 pawcare-clinic/database/init.sql                   |  36 +-
 pawcare-clinic/frontend/src/App.jsx                | 510 ++++++++++++++++++---
 pawcare-clinic/frontend/src/api.js                 |  81 ++++
 pawcare-clinic/frontend/src/styles.css             |  90 +++-
 30 files changed, 1811 insertions(+), 79 deletions(-)

Rà soát phạm vi & an toàn kho mã:
- sample-agent.diff: không thay đổi (git diff 6ccec33 -- sample-agent.diff trống).
- pawcare-clinic/.env, backend/build/, backend/.gradle/, frontend/node_modules/, frontend/dist/: không bị track trong Git.

--- npm run build (tại pawcare-clinic/frontend) ---
> pawcare-frontend@1.0.0 build
> vite build

vite v5.4.21 building for production...
transforming...
✓ 32 modules transformed.
rendering chunks...
computing gzip size...
dist/index.html                   0.42 kB │ gzip:  0.29 kB
dist/assets/index-CpZVr8R-.css    2.26 kB │ gzip:  0.83 kB
dist/assets/index-BfHyAB4m.js   154.07 kB │ gzip: 49.09 kB
✓ built in 730ms

--- git status ---
On branch master
nothing to commit, working tree clean
```
