# SPEC.md — Đặc tả nghiệp vụ dự án HomeNest Booking

Tài liệu mô tả chi tiết yêu cầu chức năng, hợp đồng API, quy tắc tính toán, trường hợp biên và phạm vi không thực hiện cho dự án `homenest-booking/`.

Ký hiệu chung:
- `TODAY`: Ngày hệ thống đọc từ `HOMENEST_TODAY` (mặc định dữ liệu mẫu: `2026-12-18`).
- Một đơn đặt phòng có kỳ ở `[checkInDate, checkOutDate)`, tức là khách ở các đêm từ `checkInDate` đến `checkOutDate - 1`.
- Số đêm của đơn: `nights = ChronoUnit.DAYS.between(checkInDate, checkOutDate)`.
- Hai kỳ ở `[A_in, A_out)` và `[B_in, B_out)` trùng nhau khi và chỉ khi `A_in < B_out && B_in < A_out`.
- Trạng thái đơn đang giữ phòng (active): `BOOKED`, `CHECKED_IN`.

---

## 1. Mục 4.1 — Lọc đơn đặt phòng & Nhận phòng (Check-in)

### 1.1. Sửa lỗi lọc theo ngày (`GET /api/bookings?date=YYYY-MM-DD`)
- **Lỗi hiện tại**: `BookingService.listBookings` đang lọc `checkInDate < D && checkOutDate > D`, làm sót các đơn có ngày nhận phòng đúng bằng `D` (ví dụ đơn `#1`  có `checkInDate = 2026-12-18` không xuất hiện khi lọc `date=2026-12-18`).
- **Quy tắc đúng**: Một đơn có khách ở đêm `D` khi và chỉ khi:
  $$checkInDate \le D < checkOutDate$$
  (Trong Java: `!b.getCheckInDate().isAfter(D) && b.getCheckOutDate().isAfter(D)`).
- Giữ nguyên khả năng kết hợp cùng tham số `status` và `minNights`.
- Nếu `date` sai định dạng `YYYY-MM-DD` hoặc không phải ngày hợp lệ → `400 Bad Request`.

### 1.2. Thêm bộ lọc số đêm tối thiểu (`GET /api/bookings?minNights=N`)
- Tham số query tuỳ chọn: `minNights`.
- **Kiểm tra hợp lệ**:
  - Nếu không truyền hoặc chuỗi rỗng: bỏ qua bộ lọc.
  - Nếu truyền: phải là **số nguyên ≥ 1** (không chấp nhận số âm, `0`, số thập phân như `1.5`, hoặc chữ như `abc`). Sai → `400 Bad Request` với `{ "error": "minNights must be an integer >= 1" }`.
- **Quy tắc lọc**: Giữ lại các đơn có `nights = ChronoUnit.DAYS.between(checkInDate, checkOutDate) >= minNights`.
- Có thể kết hợp đồng thời `status`, `date`, `minNights`.

### 1.3. API nhận phòng (`POST /api/bookings/{id}/check-in`)
- **Mục đích**: Chuyển đơn đặt phòng từ `BOOKED` sang `CHECKED_IN`.
- **Điều kiện hợp lệ**:
  1. Đơn tồn tại theo `id` (không tồn tại → `404 Not Found`).
  2. Trạng thái hiện tại phải là `BOOKED` (nếu là `CHECKED_IN`, `CHECKED_OUT`, `CANCELLED` → `409 Conflict`).
  3. Ngày hiện tại nằm trong kỳ ở: `checkInDate <= TODAY < checkOutDate`:
     - Nếu `TODAY < checkInDate` (chưa tới ngày nhận phòng, VD đơn `#2` nhận `2026-12-19` khi `TODAY = 2026-12-18`) → `409 Conflict`.
     - Nếu `TODAY >= checkOutDate` (đã đến/quá ngày trả phòng) → `409 Conflict`.
- **Kết quả thành công**: `200 OK`, trả về `{ "booking": { ... } }` với `status = "CHECKED_IN"`.

---

## 2. Mục 4.2 — Đổi ngày nhận phòng & Lịch sử đổi ngày

### 2.1. Bảng MySQL mới: `booking_date_changes`
Lưu lịch sử mỗi lần đổi ngày nhận phòng thành công (được khởi tạo cả qua JPA Entity `@Entity` với `ddl-auto=update` và bổ sung DDL vào `database/init.sql`):
- `id` (`BIGINT AUTO_INCREMENT PRIMARY KEY`)
- `booking_id` (`BIGINT NOT NULL`, FK → `bookings(id)`)
- `old_check_in_date` (`DATE NOT NULL`)
- `old_check_out_date` (`DATE NOT NULL`)
- `new_check_in_date` (`DATE NOT NULL`)
- `new_check_out_date` (`DATE NOT NULL`)
- `change_fee` (`INT NOT NULL`)
- `changed_date` (`DATE NOT NULL`) — lưu giá trị `TODAY` tại thời điểm đổi.
- `notice_days` (`INT NOT NULL`)
### 2.2. API đổi ngày nhận phòng (`POST /api/bookings/{id}/reschedule`)
- **Request Body**:
  ```json
  { "newCheckInDate": "YYYY-MM-DD" }
  ```
- **Điều kiện & Thứ tự kiểm tra**:
  1. Tìm đơn theo `id` (không tồn tại → `404 Not Found`).
  2. Kiểm tra `newCheckInDate` bắt buộc có mặt, đúng định dạng `YYYY-MM-DD` hợp lệ (sai → `400 Bad Request`).
  3. Trạng thái đơn phải là `BOOKED` (khác `BOOKED` → `409 Conflict`).
  4. Kiểm tra giới hạn số lần đổi: `booking.changeCount < 2` (nếu `>= 2`, VD đơn `#9` đã có `changeCount = 2` → `409 Conflict`).
  5. Kiểm tra đã qua ngày nhận phòng cũ chưa: `daysBefore = ChronoUnit.DAYS.between(TODAY, oldCheckInDate)`. Nếu `daysBefore < 0` (tức `TODAY > oldCheckInDate`, VD đơn `#14` nhận `2026-12-17`) → `409 Conflict`.
  6. Kiểm tra `newCheckInDate`:
     - Nếu `newCheckInDate < TODAY` → `400 Bad Request`.
     - Nếu `newCheckInDate == oldCheckInDate` → `400 Bad Request`.
  7. Giữ nguyên số đêm: `nights = ChronoUnit.DAYS.between(oldCheckInDate, oldCheckOutDate)`, `newCheckOutDate = newCheckInDate.plusDays(nights)`.
  8. Chặn trùng phòng: Kiểm tra các đơn khác của **cùng phòng** (`other.id != booking.id`) có trạng thái thuộc `{BOOKED, CHECKED_IN}`. Nếu có bất kỳ đơn nào trùng kỳ ở `[newCheckInDate, newCheckOutDate)` → `409 Conflict` (VD đơn `#7` phòng 203 đổi sang `2026-12-23` → trùng đơn `#8` `12-24..12-26`).
- **Quy tắc tính phí đổi ngày** (dựa trên `daysBefore` của **ngày nhận phòng cũ**, làm tròn `HALF_UP` đến đồng):
  - `daysBefore >= 7`: phí = `0` (`0%` của `roomCharge`).
  - `3 <= daysBefore <= 6`: phí = `10%` của `roomCharge` (`HALF_UP`).
  - `0 <= daysBefore <= 2`: phí = `25%` của `roomCharge` (`HALF_UP`).
- **Cập nhật dữ liệu** (trong 1 `@Transactional`):
  - Cập nhật `booking.checkInDate = newCheckInDate`, `booking.checkOutDate = newCheckOutDate`.
  - `booking.changeCount = booking.changeCount + 1`.
  - `booking.changeFee = booking.changeFee + fee` (cộng dồn phí các lần đổi).
  - Giữ nguyên `nightlyRate` và `roomCharge`.
  - Ghi 1 bản ghi mới vào `booking_date_changes` với `changed_date = TODAY`.
- **Kết quả thành công**: `200 OK`, trả về `{ "booking": { ... }, "fee": ..., "history": [ ... ] }`.

### 2.3. API xem lịch sử đổi ngày (`GET /api/bookings/{id}/changes`)
- Nếu đơn `id` không tồn tại → `404 Not Found`.
- Trả về `200 OK`: `{ "changes": [ ... ] }` sắp xếp theo `id ASC` (thứ tự thời gian đổi). Nếu chưa đổi lần nào → `{ "changes": [] }`.

---

## 3. Mục 4.3 — Huỷ đơn, Đổi phòng cùng hạng & Báo cáo ngày

### 3.1. API huỷ đặt phòng (`POST /api/bookings/{id}/cancel`)
- **Điều kiện kiểm tra**:
  1. Tìm đơn theo `id` (không tồn tại → `404 Not Found`).
  2. Trạng thái đơn phải là `BOOKED` (nếu `CHECKED_IN`, `CHECKED_OUT`, `CANCELLED` → `409 Conflict`).
- **Quy tắc tính phí phạt & hoàn tiền**:
  - `daysBefore = ChronoUnit.DAYS.between(TODAY, checkInDate)`
  - `nights = ChronoUnit.DAYS.between(checkInDate, checkOutDate)`
  - Số đêm phạt gốc:
    - `daysBefore >= 7`: `0` đêm.
    - `3 <= daysBefore <= 6`: `1` đêm.
    - `daysBefore <= 2` (Nếu daysBefore < 0 (checkInDate < TODAY) → trả 409 Conflict, chỉ cho phép huỷ khi daysBefore >= 0): `2` đêm.
  - Số đêm phạt thực tế: `penaltyNights = Math.min(rawPenaltyNights, nights)` (tối đa bằng số đêm của đơn; VD đơn `#13` có 1 đêm và `daysBefore = 1` → phạt tối đa 1 đêm = `850,000` VND).
  - `cancelFee = (int) (penaltyNights * booking.nightlyRate)`
  - `refundAmount = booking.roomCharge - cancelFee`
  - **Không hoàn phí đổi ngày**: `booking.changeFee` giữ nguyên và không cộng vào `refundAmount`.
- **Cập nhật dữ liệu**:
  - `booking.status = CANCELLED`
  - `booking.cancelFee = cancelFee`
  - `booking.refundAmount = refundAmount`
  - `booking.cancelledDate = TODAY`
- **Kết quả thành công**: `200 OK`, trả về `{ "booking": { ... } }`.

### 3.2. Quy tắc tự quyết — Đổi phòng cùng hạng (`POST /api/bookings/{id}/change-room`)

- **Câu hỏi nghiệp vụ**: Khách muốn đổi sang phòng khác cùng hạng (ví dụ phòng hiện tại hỏng điều hoà) thì hệ thống xử lý thế nào?
- **Quyết định thiết kế**:
  1. **Trạng thái được phép**: Cho phép đổi phòng khi đơn đang ở trạng thái `BOOKED` hoặc `CHECKED_IN`. (Nếu là `CHECKED_OUT` hoặc `CANCELLED` → `409 Conflict`).
  2. **Điều kiện phòng mới (`newRoomId`)**:
     - `newRoomId` bắt buộc có mặt (`400 Bad Request` nếu thiếu/null) và phải tồn tại trong DB (`404 Not Found` nếu không có).
     - `newRoomId` phải khác phòng hiện tại (`400 Bad Request` nếu trùng phòng đang ở).
     - Phòng mới phải có **cùng hạng phòng** (`newRoom.roomType == currentRoom.roomType`, tức `STANDARD` ↔ `STANDARD`, `DELUXE` ↔ `DELUXE`). Khác hạng → `409 Conflict`.
  3. **Kiểm tra trống lịch trong kỳ ở còn lại**:
     - Nếu đơn đang `BOOKED`: kỳ kiểm tra là `[checkInDate, checkOutDate)`.
     - Nếu đơn đang `CHECKED_IN`: kỳ kiểm tra là `[TODAY, checkOutDate)` (trường hợp `TODAY < checkInDate` lấy `checkInDate`; nếu `TODAY >= checkOutDate` → `409 Conflict` vì kỳ ở đã kết thúc).
     - Phòng mới không được có bất kỳ đơn nào khác (`other.id != booking.id`) thuộc `{BOOKED, CHECKED_IN}` trùng lịch với kỳ kiểm tra trên. Nếu trùng → `409 Conflict`.
  4. **Chính sách giá & giới hạn**:
     - **Không tính phí đổi phòng** (`changeFee` giữ nguyên).
     - **Không tính vào số lần đổi ngày** (`changeCount` giữ nguyên, không ảnh hưởng hạn mức tối đa 2 lần đổi ngày).
     - **Giữ nguyên `nightlyRate` và `roomCharge` ban đầu** của đơn đặt (kể cả khi giá niêm yết của phòng mới cùng hạng chênh lệch nhẹ), vì khách đã đặt/thanh toán trước theo hạng phòng và việc đổi phòng cùng hạng phát sinh do sự cố vận hành (VD hỏng điều hoà).
- **Lý do**:
  - Đổi phòng cùng hạng do sự cố là tình huống vận hành thực tế tại homestay, hoàn toàn khác với việc khách tự đổi lịch nhận phòng. Việc không thu phí, không trừ lượt `changeCount`, và giữ nguyên giá đã chốt đảm bảo trải nghiệm công bằng cho khách hàng, đồng thời kiểm tra chặt `roomType` và khoảng thời gian ở còn lại giúp tránh trùng lịch và không làm sai lệch doanh thu đã ghi nhận.
- **Ca kiểm chứng cụ thể (từ dữ liệu mẫu với `TODAY = 2026-12-18`)**:
  - **Đơn mẫu**: Booking `#3` (`Le Thu Ha`, đang ở `Room 201` — `id = 5`, `DELUXE`, `nightlyRate = 800,000`, `roomCharge = 2,400,000`, `2026-12-16 → 2026-12-19`, trạng thái `CHECKED_IN`, `changeCount = 0`, `changeFee = 0`).
  - **Tình huống thành công**: Ngày `2026-12-18`, điều hoà phòng 201 hỏng; lễ tân gọi `POST /api/bookings/3/change-room` với `{ "newRoomId": 7 }` (`Room 203`, `DELUXE`, giá niêm yết `900,000`). Kỳ ở còn lại là `[2026-12-18, 2026-12-19)`. Phòng 7 chỉ có đơn `#7` (`12-20..12-22`) và `#8` (`12-24..12-26`), nên trống đêm `2026-12-18`.
  - **Kết quả mong đợi**: `200 OK`, Booking `#3` đổi sang `room.id = 7` (`Room 203`), giữ nguyên `status = CHECKED_IN`, `nightlyRate = 800000`, `roomCharge = 2400000`, `changeCount = 0`, `changeFee = 0`.
  - **Tình huống lỗi đi kèm**:
    - Đổi Booking `#3` sang `newRoomId = 1` (`Room 101`, `STANDARD`) → `409 Conflict` (khác hạng phòng).
    - Đổi Booking `#3` sang `newRoomId = 8` (`Room 204`, `DELUXE`, đang có đơn `#14` `12-17..12-19`) → `409 Conflict` (phòng mới bị trùng lịch).

### 3.3. API báo cáo theo ngày (`GET /api/reports/daily?date=YYYY-MM-DD`)
- **Tham số**: `date` bắt buộc, định dạng `YYYY-MM-DD` hợp lệ. Nếu thiếu, rỗng hoặc sai định dạng → `400 Bad Request`.
- **Công thức tính cho ngày `D`**:
  - `totalRooms`: Tổng số phòng hiện có trong bảng `rooms`.
  - Tập đơn có khách ở đêm `D` (`stayingBookings`): các đơn có `status != CANCELLED` (tức `BOOKED`, `CHECKED_IN`, `CHECKED_OUT`) và `checkInDate <= D < checkOutDate`.
  - `occupiedRooms`: Số phòng duy nhất có đơn thuộc `stayingBookings`.
  - `occupancyRate`: Phần trăm công suất phòng, số nguyên `0..100`, làm tròn `HALF_UP`:
    $$\text{occupancyRate} = \text{round\_half\_up}\left(\frac{\text{occupiedRooms} \times 100}{\text{totalRooms}}\right)$$
    (Ví dụ ngày `2026-12-18` dữ liệu mẫu: `occupiedRooms = 3` gồm `#1, #3, #14`; `totalRooms = 8`; `3 * 100 / 8 = 37.5` → `38`).
  - `roomRevenue`: Tổng `nightlyRate` của tất cả đơn trong `stayingBookings` (VD ngày `2026-12-18`: `400,000 + 800,000 + 1,000,000 = 2,200,000`).
  - `changeFeeRevenue`: Tổng `change_fee` trong bảng `booking_date_changes` có `changed_date == D`.
  - `cancelFeeRevenue`: Tổng `cancelFee` của các đơn có `status == CANCELLED` và `cancelledDate == D`.
  - `totalRevenue`: `roomRevenue + changeFeeRevenue + cancelFeeRevenue`.
  - `checkInCount`: Số đơn có `status != CANCELLED` và `checkInDate == D`.
  - `checkOutCount`: Số đơn có `status != CANCELLED` và `checkOutDate == D`.
  - `cancelledCount`: Số đơn có `status == CANCELLED` và `cancelledDate == D`.
- **Kết quả thành công**: `200 OK`
  ```json
  {
    "date": "2026-12-18",
    "totalRooms": 8,
    "occupiedRooms": 3,
    "occupancyRate": 38,
    "roomRevenue": 2200000,
    "changeFeeRevenue": 0,
    "cancelFeeRevenue": 0,
    "totalRevenue": 2200000,
    "checkInCount": 1,
    "checkOutCount": 1,
    "cancelledCount": 0
  }
  ```

---

## 4. Tổng hợp trường hợp biên (Edge Cases)

| Nhóm | Tình huống biên | HTTP Status |
|---|---|---|
| Lọc `GET /api/bookings` | `date` trùng đúng `checkInDate` (VD `#1` ngày `2026-12-18`) | `200` (có trong kết quả) |
| Lọc `GET /api/bookings` | `date` trùng đúng `checkOutDate` (VD `#4` ngày `2026-12-18`) | `200` (KHÔNG có trong kết quả) |
| Lọc `GET /api/bookings` | `minNights=0`, `minNights=-2`, `minNights=abc`, `minNights=1.5` | `400` |
| Lọc `GET /api/bookings` | `date=2026-02-30` hoặc `status=UNKNOWN` | `400` |
| Nhận phòng | `id` không tồn tại | `404` |
| Nhận phòng | Đơn chưa tới ngày nhận (`TODAY < checkInDate`, VD `#2`) | `409` |
| Nhận phòng | Đơn đã tới/quá ngày trả (`TODAY >= checkOutDate`) | `409` |
| Nhận phòng | Đơn nhận phòng muộn nhưng vẫn trong kỳ (`checkInDate < TODAY < checkOutDate`, VD `#14`) | `200` |
| Nhận phòng | Đơn không ở trạng thái `BOOKED` (`CHECKED_IN`, `CHECKED_OUT`, `CANCELLED`) | `409` |
| Đổi ngày | `id` không tồn tại | `404` |
| Đổi ngày | `newCheckInDate` thiếu, sai định dạng, `< TODAY`, hoặc `== oldCheckInDate` | `400` |
| Đổi ngày | Đơn không phải `BOOKED`, đã đổi 2 lần (`#9`), hoặc đã qua ngày nhận cũ (`#14`) | `409` |
| Đổi ngày | Trùng lịch với đơn `BOOKED`/`CHECKED_IN` khác cùng phòng (`#7` → `12-23` trùng `#8`) | `409` |
| Đổi ngày | Đổi sang kỳ mới nối sát ngày trả/nhận của đơn khác (VD `12-22..12-24` sát `#8` `12-24..12-26`) | `200` (không trùng đêm) |
| Huỷ đơn | `id` không tồn tại | `404` |
| Huỷ đơn | Đơn không ở trạng thái `BOOKED` | `409` |
| Huỷ đơn | Đơn 1 đêm bị phạt mức 2 đêm (`#13`) → phạt tối đa 1 đêm, `refundAmount = 0` | `200` |
| Huỷ đơn | Đơn đã có `changeFee > 0` (`#9`) → `refundAmount = roomCharge - cancelFee`, không hoàn `changeFee` | `200` |
| Đổi phòng cùng hạng | `id` đơn hoặc `newRoomId` không tồn tại | `404` |
| Đổi phòng cùng hạng | Thiếu `newRoomId` hoặc `newRoomId == currentRoom.id` | `400` |
| Đổi phòng cùng hạng | Đơn là `CHECKED_OUT`/`CANCELLED`, khác `RoomType`, hoặc phòng mới trùng lịch kỳ còn lại | `409` |
| Báo cáo ngày | Thiếu `date`, `date` rỗng, hoặc sai định dạng `YYYY-MM-DD` | `400` |
| Báo cáo ngày | Ngày không có đơn nào → `occupiedRooms=0`, `occupancyRate=0`, doanh thu `=0` | `200` |

---

## 5. Phạm vi không làm (Out of Scope)

- Không xây dựng xác thực/phân quyền người dùng (đăng nhập, JWT, vai trò).
- Không xây dựng API trả phòng (`check-out`), thêm/sửa/xoá phòng (`CRUD rooms`), hay đổi phòng **khác hạng** (nâng/hạ hạng kèm phụ thu/hoàn chênh lệch).
- Không xây dựng cổng thanh toán trực tuyến, xuất file PDF/Excel, hoặc gửi email/SMS.
- Không sửa `sample-agent.diff`, không sửa `.env`, không thay đổi cấu trúc/hợp đồng của các API hiện có ngoài phạm vi đặc tả ở trên.
