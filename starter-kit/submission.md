# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 10
- **Họ và tên:**Ngô Thị Hoài Phương
- **Lớp:**CNTT4
- **Link repository GitHub:**https://github.com/phuongngo17/HN-KS24-CNTT4_AIDD_Hackathon01
- **Hệ điều hành:** (Windows / macOS)
- **Phiên bản Java, Node.js:**version "21.0.1", v22.18.0

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp khách đổi sang phòng khác cùng hạng (mục 4.3):

```text
(Ghi tại đây)
```
- Quy ước dự án: AGENTS.md (nêu rõ kiến trúc Java 17/Spring Boot 3 + MySQL 8 + React/Vite, cách đọc HOMENEST_TODAY=2026-12-18 từ .env, chống hardcode, chuẩn lỗi { "error": "..." } với mã 400/404/409, quy ước đặt tên tiếng Anh, quy tắc làm tròn tiền/công suất và ràng buộc an toàn).
- Đặc tả nghiệp vụ: SPEC.md (chi tiết mục 4.1, 4.2, 4.3, bảng tổng hợp trường hợp biên và mục "Phạm vi không làm").
- Kế hoạch triển khai: PLAN.md (chia 4 bước nhỏ, mỗi bước nêu rõ tệp cần sửa và lệnh kiểm chứng bằng curl.exe + thao tác giao diện).
- Quyết định tự quyết về trường hợp khách đổi sang phòng khác cùng hạng (mục 4.3): ghi tại tệp SPEC.md — Mục 3.2 ("Quy tắc tự quyết — Đổi phòng cùng hạng (POST /api/bookings/{id}/change-room)"). Tóm tắt: cho phép đổi sang phòng khác cùng hạng (cùng RoomType) khi đơn ở trạng thái BOOKED hoặc CHECKED_IN và phòng mới trống trong kỳ ở còn lại; không tính phí đổi, không tính vào changeCount, giữ nguyên nightlyRate và roomCharge ban đầu.

---

## 2. Bằng chứng chạy thật – mục 4.1 (Lọc theo ngày, theo số đêm, nhận phòng)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: lọc ngày `2026-12-18`, lọc số đêm tối thiểu, số đêm sai, nhận phòng đơn chưa tới ngày, nhận phòng đơn không tồn tại).

```shell
(Lệnh hoặc thao tác đã chạy)
```
# 1. Lọc ngày 2026-12-18 (có đơn #1, #3, #14; không có đơn #4 trả phòng ngày 2026-12-18)
curl.exe -i -s "http://localhost:8080/api/bookings?date=2026-12-18"
# 2. Lọc số đêm tối thiểu >= 3 kết hợp status=BOOKED (ra #6, #12, #20)
curl.exe -i -s "http://localhost:8080/api/bookings?minNights=3&status=BOOKED"
# 3. Số đêm sai (minNights=0) -> 400
curl.exe -i -s "http://localhost:8080/api/bookings?minNights=0"
# 4. Nhận phòng đơn #1 (2026-12-18, BOOKED) -> 200 CHECKED_IN
curl.exe -i -s -X POST "http://localhost:8080/api/bookings/1/check-in"
# 5. Nhận phòng đơn #2 (chưa tới ngày nhận 2026-12-19) -> 409
curl.exe -i -s -X POST "http://localhost:8080/api/bookings/2/check-in"
# 6. Nhận phòng đơn không tồn tại (id=999) -> 404
curl.exe -i -s -X POST "http://localhost:8080/api/bookings/999/check-in"


```text
(Kết quả)
```
# 1. GET /api/bookings?date=2026-12-18
HTTP/1.1 200
{"bookings":[{"id":1,"room":{"id":1,"name":"Room 101","roomType":"STANDARD","nightlyRate":400000},"guestName":"Nguyen Minh Anh","checkInDate":"2026-12-18","checkOutDate":"2026-12-20","nightlyRate":400000,"roomCharge":800000,"status":"BOOKED","changeCount":0,"changeFee":0,"cancelFee":0,"refundAmount":0,"cancelledDate":null},{"id":3,"room":{"id":5,"name":"Room 201","roomType":"DELUXE","nightlyRate":800000},"guestName":"Le Thu Ha","checkInDate":"2026-12-16","checkOutDate":"2026-12-19","nightlyRate":800000,"roomCharge":2400000,"status":"CHECKED_IN","changeCount":0,"changeFee":0,"cancelFee":0,"refundAmount":0,"cancelledDate":null},{"id":14,"room":{"id":8,"name":"Room 204","roomType":"DELUXE","nightlyRate":1000000},"guestName":"Cao Minh Tri","checkInDate":"2026-12-17","checkOutDate":"2026-12-19","nightlyRate":1000000,"roomCharge":2000000,"status":"BOOKED","changeCount":0,"changeFee":0,"cancelFee":0,"refundAmount":0,"cancelledDate":null}]}

# 2. GET /api/bookings?minNights=3&status=BOOKED
HTTP/1.1 200
{"bookings":[{"id":6,"room":{"id":4,"name":"Room 104","roomType":"STANDARD","nightlyRate":550000},"guestName":"Vo Lan Chi","checkInDate":"2026-12-22","checkOutDate":"2026-12-25","nightlyRate":550000,"roomCharge":1650000,"status":"BOOKED","changeCount":0,"changeFee":0,"cancelFee":0,"refundAmount":0,"cancelledDate":null},{"id":12,"room":{"id":3,"name":"Room 103","roomType":"STANDARD","nightlyRate":500000},"guestName":"Trinh Van Long","checkInDate":"2026-12-20","checkOutDate":"2026-12-23","nightlyRate":500000,"roomCharge":1500000,"status":"BOOKED","changeCount":0,"changeFee":0,"cancelFee":0,"refundAmount":0,"cancelledDate":null},{"id":20,"room":{"id":5,"name":"Room 201","roomType":"DELUXE","nightlyRate":800000},"guestName":"To Gia Bao","checkInDate":"2026-12-27","checkOutDate":"2026-12-30","nightlyRate":800000,"roomCharge":2400000,"status":"BOOKED","changeCount":0,"changeFee":0,"cancelFee":0,"refundAmount":0,"cancelledDate":null}]}

# 3. GET /api/bookings?minNights=0
HTTP/1.1 400
{"error":"minNights must be an integer >= 1"}

# 4. POST /api/bookings/1/check-in
HTTP/1.1 200
{"booking":{"id":1,"room":{"id":1,"name":"Room 101","roomType":"STANDARD","nightlyRate":400000},"guestName":"Nguyen Minh Anh","checkInDate":"2026-12-18","checkOutDate":"2026-12-20","nightlyRate":400000,"roomCharge":800000,"status":"CHECKED_IN","changeCount":0,"changeFee":0,"cancelFee":0,"refundAmount":0,"cancelledDate":null}}

# 5. POST /api/bookings/2/check-in
HTTP/1.1 409
{"error":"Cannot check in before check-in date"}

# 6. POST /api/bookings/999/check-in
HTTP/1.1 404
{"error":"Booking not found"}

---

## 3. Bằng chứng chạy thật – mục 4.2 (Đổi ngày nhận phòng và lịch sử)

Ghi các ca: báo trước từ 7 ngày, báo trước 3–6 ngày, báo trước 0–2 ngày, trùng đơn khác của cùng phòng, đổi lần 3, ngày mới sai, đã qua ngày nhận phòng, xem lịch sử.

```shell
(Lệnh hoặc thao tác đã chạy)
```
# 1. Báo trước >= 7 ngày (đơn #5: 12-27 -> 12-28, phí 0)
'{"newCheckInDate":"2026-12-28"}' | curl.exe -i -s -X POST "http://localhost:8080/api/bookings/5/change-date" -H "Content-Type: application/json" --data-binary '@-'

# 2. Báo trước 3-6 ngày (đơn #6: 12-22 -> 12-26, phí 10% = 165000)
'{"newCheckInDate":"2026-12-26"}' | curl.exe -i -s -X POST "http://localhost:8080/api/bookings/6/change-date" -H "Content-Type: application/json" --data-binary '@-'

# 3. Báo trước 0-2 ngày (đơn #7: 12-20 -> 12-21, phí 25% = 450000)
'{"newCheckInDate":"2026-12-21"}' | curl.exe -i -s -X POST "http://localhost:8080/api/bookings/7/change-date" -H "Content-Type: application/json" --data-binary '@-'

# 4. Trùng đơn khác cùng phòng (đơn #7 -> 12-23 trùng #8 12-24..12-26) -> 409
'{"newCheckInDate":"2026-12-23"}' | curl.exe -i -s -X POST "http://localhost:8080/api/bookings/7/change-date" -H "Content-Type: application/json" --data-binary '@-'

# 5. Đổi lần 3 (đơn #9 đã changeCount=2) -> 409
'{"newCheckInDate":"2026-12-26"}' | curl.exe -i -s -X POST "http://localhost:8080/api/bookings/9/change-date" -H "Content-Type: application/json" --data-binary '@-'

# 6. Ngày mới trước TODAY (đơn #5 -> 2026-12-10) -> 400
'{"newCheckInDate":"2026-12-10"}' | curl.exe -i -s -X POST "http://localhost:8080/api/bookings/5/change-date" -H "Content-Type: application/json" --data-binary '@-'

# 7. Đã qua ngày nhận phòng cũ (đơn #14 nhận 12-17) -> 409
'{"newCheckInDate":"2026-12-20"}' | curl.exe -i -s -X POST "http://localhost:8080/api/bookings/14/change-date" -H "Content-Type: application/json" --data-binary '@-'

# 8. Xem lịch sử đổi ngày đơn #6 -> 200
curl.exe -i -s "http://localhost:8080/api/bookings/6/history"

```text
(Kết quả)
```
# 1. POST /api/bookings/5/change-date (báo trước 9 ngày, phí 0)
HTTP/1.1 200
{"booking":{"id":5,"room":{"id":3,"name":"Room 103","roomType":"STANDARD","nightlyRate":500000},"guestName":"Do Hai Nam","checkInDate":"2026-12-28","checkOutDate":"2026-12-30","nightlyRate":500000,"roomCharge":1000000,"status":"BOOKED","changeCount":1,"changeFee":0,"cancelFee":0,"refundAmount":0,"cancelledDate":null},"fee":0,"history":[{"id":1,"oldCheckInDate":"2026-12-27","newCheckInDate":"2026-12-28","noticeDays":9,"fee":0,"changedDate":"2026-12-18","createdAt":"2026-12-18T14:13:02.8991812","bookingId":5}]}

# 2. POST /api/bookings/6/change-date (báo trước 4 ngày, phí 10% = 165000)
HTTP/1.1 200
{"booking":{"id":6,"room":{"id":4,"name":"Room 104","roomType":"STANDARD","nightlyRate":550000},"guestName":"Vo Lan Chi","checkInDate":"2026-12-26","checkOutDate":"2026-12-29","nightlyRate":550000,"roomCharge":1650000,"status":"BOOKED","changeCount":1,"changeFee":165000,"cancelFee":0,"refundAmount":0,"cancelledDate":null},"fee":165000,"history":[{"id":2,"oldCheckInDate":"2026-12-22","newCheckInDate":"2026-12-26","noticeDays":4,"fee":165000,"changedDate":"2026-12-18","createdAt":"2026-12-18T14:13:03.0985711","bookingId":6}]}

# 3. POST /api/bookings/7/change-date (báo trước 2 ngày, phí 25% = 450000)
HTTP/1.1 200
{"booking":{"id":7,"room":{"id":7,"name":"Room 203","roomType":"DELUXE","nightlyRate":900000},"guestName":"Hoang Duc Anh","checkInDate":"2026-12-21","checkOutDate":"2026-12-23","nightlyRate":900000,"roomCharge":1800000,"status":"BOOKED","changeCount":1,"changeFee":450000,"cancelFee":0,"refundAmount":0,"cancelledDate":null},"fee":450000,"history":[{"id":3,"oldCheckInDate":"2026-12-20","newCheckInDate":"2026-12-21","noticeDays":2,"fee":450000,"changedDate":"2026-12-18","createdAt":"2026-12-18T14:13:03.2228059","bookingId":7}]}

# 4. POST /api/bookings/7/change-date (trùng đơn #8)
HTTP/1.1 409
{"error":"Room is already booked for the new dates"}

# 5. POST /api/bookings/9/change-date (đã đổi 2 lần)
HTTP/1.1 409
{"error":"Booking has reached the maximum of 2 date changes"}

# 6. POST /api/bookings/5/change-date (ngày mới trước TODAY)
HTTP/1.1 400
{"error":"newCheckInDate cannot be before today"}

# 7. POST /api/bookings/14/change-date (đã qua ngày nhận phòng cũ)
HTTP/1.1 409
{"error":"Cannot change date after the check-in date has passed"}

# 8. GET /api/bookings/6/history
HTTP/1.1 200
{"history":[{"id":2,"oldCheckInDate":"2026-12-22","newCheckInDate":"2026-12-26","noticeDays":4,"fee":165000,"changedDate":"2026-12-18","createdAt":"2026-12-18T14:13:03","bookingId":6}]}

---

## 4. Bằng chứng chạy thật – mục 4.3 (Huỷ đặt phòng và báo cáo)

Ghi các ca: huỷ báo trước từ 7 ngày, huỷ báo trước 3–6 ngày, huỷ báo trước 0–2 ngày, đơn 1 đêm bị phạt tối đa 1 đêm, huỷ đơn không ở trạng thái `BOOKED`, gọi API đổi phòng cùng hạng (theo quyết định của bạn), báo cáo một ngày, báo cáo sai tham số.

```shell
(Lệnh hoặc thao tác đã chạy)
```
# 1. Huỷ đơn #5 (báo trước >= 7 ngày, phạt 0, hoàn 1000000)
curl.exe -i -s -X POST "http://localhost:8080/api/bookings/5/cancel"

# 2. Huỷ đơn #6 (sau khi đã đổi ngày sang 2026-12-26 ở mục 4.2, báo trước 8 ngày -> phạt 0, hoàn 1650000, không hoàn changeFee 165000)
curl.exe -i -s -X POST "http://localhost:8080/api/bookings/6/cancel"

# 3. Huỷ đơn #13 (1 đêm, báo trước 1 ngày -> phạt tối đa 1 đêm = 850000, hoàn 0)
curl.exe -i -s -X POST "http://localhost:8080/api/bookings/13/cancel"

# 4. Huỷ đơn #3 không ở trạng thái BOOKED (CHECKED_IN) -> 409
curl.exe -i -s -X POST "http://localhost:8080/api/bookings/3/cancel"

# 5. Đổi phòng cùng hạng (theo quyết định tự quyết: đơn #3 DELUXE Room 201 -> Room 203 id=7) -> 200
'{"newRoomId":7}' | curl.exe -i -s -X POST "http://localhost:8080/api/bookings/3/change-room" -H "Content-Type: application/json" --data-binary '@-'

# 6. Báo cáo theo ngày 2026-12-18 -> 200
curl.exe -i -s "http://localhost:8080/api/reports/daily?date=2026-12-18"

# 7. Báo cáo sai tham số ngày -> 400
curl.exe -i -s "http://localhost:8080/api/reports/daily?date=invalid"

```text
(Kết quả)
```
# 1. POST /api/bookings/5/cancel
HTTP/1.1 200
{"booking":{"id":5,"room":{"id":3,"name":"Room 103","roomType":"STANDARD","nightlyRate":500000},"guestName":"Do Hai Nam","checkInDate":"2026-12-28","checkOutDate":"2026-12-30","nightlyRate":500000,"roomCharge":1000000,"status":"CANCELLED","changeCount":1,"changeFee":0,"cancelFee":0,"refundAmount":1000000,"cancelledDate":"2026-12-18"}}

# 2. POST /api/bookings/6/cancel
HTTP/1.1 200
{"booking":{"id":6,"room":{"id":4,"name":"Room 104","roomType":"STANDARD","nightlyRate":550000},"guestName":"Vo Lan Chi","checkInDate":"2026-12-26","checkOutDate":"2026-12-29","nightlyRate":550000,"roomCharge":1650000,"status":"CANCELLED","changeCount":1,"changeFee":165000,"cancelFee":0,"refundAmount":1650000,"cancelledDate":"2026-12-18"}}

# 3. POST /api/bookings/13/cancel
HTTP/1.1 200
{"booking":{"id":13,"room":{"id":6,"name":"Room 202","roomType":"DELUXE","nightlyRate":850000},"guestName":"Mai Phuong Thao","checkInDate":"2026-12-19","checkOutDate":"2026-12-20","nightlyRate":850000,"roomCharge":850000,"status":"CANCELLED","changeCount":0,"changeFee":0,"cancelFee":850000,"refundAmount":0,"cancelledDate":"2026-12-18"}}

# 4. POST /api/bookings/3/cancel
HTTP/1.1 409
{"error":"Only BOOKED bookings can be cancelled"}

# 5. POST /api/bookings/3/change-room
HTTP/1.1 200
{"booking":{"id":3,"room":{"id":7,"name":"Room 203","roomType":"DELUXE","nightlyRate":900000},"guestName":"Le Thu Ha","checkInDate":"2026-12-16","checkOutDate":"2026-12-19","nightlyRate":800000,"roomCharge":2400000,"status":"CHECKED_IN","changeCount":0,"changeFee":0,"cancelFee":0,"refundAmount":0,"cancelledDate":null}}

# 6. GET /api/reports/daily?date=2026-12-18
HTTP/1.1 200
{"date":"2026-12-18","totalRooms":8,"occupiedRooms":3,"occupancyRate":38,"roomRevenue":2200000,"changeFeeRevenue":615000,"cancelFeeRevenue":850000,"totalRevenue":3665000,"checkInCount":1,"checkOutCount":1,"cancelledCount":3}

# 7. GET /api/reports/daily?date=invalid
HTTP/1.1 400
{"error":"date must be a valid YYYY-MM-DD date"}

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
| --- | --- | --- | --- |
| 1 | `backend/src/main/java/com/homenest/service/BookingService.java` — hàm `changeCheckInDate` (dòng 320–322 trong diff): gọi `bookingRepository.findByRoomId(booking.getRoom().getId())` để kiểm tra trùng phòng thay vì chỉ lọc các trạng thái đang giữ phòng (`BOOKED`, `CHECKED_IN`). | Các đơn đã huỷ (`CANCELLED`) hoặc đã trả phòng (`CHECKED_OUT`) vẫn bị coi là đang giữ phòng, làm từ chối oan (`409 Conflict`) các yêu cầu đổi ngày hợp lệ.<br>Ví dụ (`init.sql`): Phòng `1` (`Room 101`) có đơn `#11` (`2026-12-22 → 2026-12-24`) ở trạng thái `CANCELLED`. Khi đổi đơn `#1` (`Nguyen Minh Anh`, Phòng `1`, `2026-12-18 → 2026-12-20`, `BOOKED`) sang `newCheckInDate = 2026-12-22`, hệ thống trả `409 Conflict` vì trùng đơn `#11` dù đơn `#11` đã huỷ. | Dùng lại hàm `hasConflict(booking.getRoom().getId(), booking.getId(), newCheckInDate, newCheckOutDate)` (truy vấn `findByRoomIdAndStatusIn(roomId, ACTIVE_STATUSES)` với `ACTIVE_STATUSES = List.of(BOOKED, CHECKED_IN)`) và loại trừ chính đơn hiện tại (`!other.getId().equals(booking.getId())`). |
| 2 | `backend/src/main/java/com/homenest/service/BookingService.java` — hàm `changeCheckInDate` (dòng 327 trong diff): `long noticeDays = ChronoUnit.DAYS.between(oldCheckInDate, today);` (đảo ngược thứ tự tham số). | Với mọi đơn có `oldCheckInDate > today`, `noticeDays` bị tính ra số âm (`< 0`). Khi truyền vào `calculateChangeFee`, cả đơn báo trước `>= 7` ngày (đáng lẽ 0%) lẫn 3–6 ngày (đáng lẽ 10%) đều rơi vào nhánh phạt cao nhất 25%, đồng thời lưu `notice_days` âm vào bảng `date_change_logs`.<br>Ví dụ (`init.sql`, `HOMENEST_TODAY = 2026-12-18`): Đơn `#5` (`Do Hai Nam`, `checkInDate = 2026-12-27`, `roomCharge = 1.000.000 VND`) báo trước 9 ngày (`>= 7` ngày, đáng lẽ phí = `0 VND`), nhưng bị tính `noticeDays = -9` và phạt 25% = `250.000 VND` (tương tự đơn `#6` báo trước 4 ngày, đáng lẽ phạt 10% = `165.000 VND`, lại bị phạt 25% = `412.500 VND`). | Đổi đúng thứ tự tham số: `long noticeDays = ChronoUnit.DAYS.between(today, oldCheckInDate);` để số ngày báo trước dương khi ngày nhận phòng cũ nằm sau `today`. |
| 3 | `backend/src/main/java/com/homenest/service/BookingService.java` — hàm `calculateChangeFee` (dòng 201) và hàm `changeCheckInDate` (dòng 332 trong diff): cả hai nơi đều gọi `booking.setChangeFee(booking.getChangeFee() + fee);`. | Phí đổi ngày bị cộng gấp đôi (`2 × fee`) vào cột `change_fee` của đơn đặt phòng trong cơ sở dữ liệu, làm sai lệch tổng phí đổi của đơn và không khớp với trường `fee` trả về hay bảng lịch sử `date_change_logs`.<br>Ví dụ (`init.sql`, `HOMENEST_TODAY = 2026-12-18`): Đơn `#7` (`Hoang Duc Anh`, `2026-12-20 → 2026-12-22`, `roomCharge = 1.800.000 VND`, `changeFee = 0`, báo trước 2 ngày → phí 25% = `450.000 VND`). Khi đổi sang `2026-12-21`, `fee` ghi lịch sử là `450.000 VND` nhưng `booking.changeFee` bị cộng 2 lần thành `900.000 VND`. | Xoá dòng `booking.setChangeFee(booking.getChangeFee() + fee);` trong `calculateChangeFee` (để hàm chỉ thuần tuý tính và trả về `fee`), chỉ cập nhật `booking.setChangeFee(booking.getChangeFee() + fee)` đúng một lần duy nhất trong `changeCheckInDate`. |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
(Dán kết quả tại đây)
```
## 6. Git, phạm vi sửa và build (mục 4.5)

```text
# git log --oneline
6a2ca81 (HEAD -> main) feat(4.2): add change-date with fee calculation and MySQL history
beb630f feat(4.1): fix date filter, add minNights filter and check-in
683dae0 docs: add AGENTS conventions, SPEC with room-change rule, and PLAN
b60ff4a (origin/main) hackathon

# git diff --stat b60ff4a HEAD
 starter-kit/AGENTS.md                              |  91 +++++++++
 starter-kit/PLAN.md                                | 158 +++++++++++++++
 starter-kit/SPEC.md                                | 212 +++++++++++++++++++++
 .../com/homenest/controller/BookingController.java |  25 ++-
 .../java/com/homenest/dto/ChangeDateRequest.java   |  13 ++
 .../java/com/homenest/dto/ChangeDateResponse.java  |  23 +++
 .../homenest/exception/GlobalExceptionHandler.java |   7 +
 .../java/com/homenest/model/BookingDateChange.java |  83 ++++++++
 .../repository/BookingDateChangeRepository.java    |  12 ++
 .../java/com/homenest/service/BookingService.java  | 132 ++++++++++++-
 starter-kit/homenest-booking/database/init.sql     |  12 ++
 starter-kit/homenest-booking/frontend/src/App.jsx  | 178 ++++++++++++++++-
 .../frontend/src/api/bookingsApi.js                |  27 ++-
 .../homenest-booking/frontend/src/styles.css       |  27 +++
 14 files changed, 987 insertions(+), 13 deletions(-)

# git status
On branch main
Your branch is ahead of 'origin/main' by 3 commits.
  (use "git push" to publish your local commits)

Changes not staged for commit:
        modified:   starter-kit/homenest-booking/backend/src/main/java/com/homenest/controller/BookingController.java
        modified:   starter-kit/homenest-booking/backend/src/main/java/com/homenest/service/BookingService.java
        modified:   starter-kit/homenest-booking/frontend/src/App.jsx
        modified:   starter-kit/homenest-booking/frontend/src/api/bookingsApi.js
        modified:   starter-kit/homenest-booking/frontend/src/styles.css
        modified:   starter-kit/submission.md

Untracked files:
        starter-kit/.idea/misc.xml
        starter-kit/.idea/vcs.xml
        starter-kit/homenest-booking/backend/src/main/java/com/homenest/controller/ReportController.java
        starter-kit/homenest-booking/backend/src/main/java/com/homenest/dto/ChangeRoomRequest.java
        starter-kit/homenest-booking/backend/src/main/java/com/homenest/dto/DailyReportResponse.java

# npm run build (trong frontend/)
> homenest-frontend@1.0.0 build
> vite build

vite v5.4.21 building for production...
✓ 32 modules transformed.
dist/index.html                   0.42 kB │ gzip:  0.29 kB
dist/assets/index-BqkBCI6Y.css    1.87 kB │ gzip:  0.75 kB
dist/assets/index-BHXbIAB-.js   154.35 kB │ gzip: 49.06 kB
✓ built in 563ms

