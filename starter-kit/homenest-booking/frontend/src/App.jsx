import { useEffect, useState } from "react";
import {
  changeBookingDate,
  checkInBooking,
  createBooking,
  fetchBookingHistory,
  fetchBookings,
  fetchHealth,
  fetchRooms,
} from "./api/bookingsApi";

const INITIAL_FORM = {
  roomId: "1",
  guestName: "",
  checkInDate: "2026-12-26",
  checkOutDate: "2026-12-27",
};

const STATUS_LABELS = {
  BOOKED: "Đã đặt",
  CHECKED_IN: "Đang ở",
  CHECKED_OUT: "Đã trả phòng",
  CANCELLED: "Đã huỷ",
};

const ROOM_TYPE_LABELS = {
  STANDARD: "Tiêu chuẩn",
  DELUXE: "Cao cấp",
};

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

export default function App() {
  const [today, setToday] = useState("...");
  const [rooms, setRooms] = useState([]);
  const [bookings, setBookings] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", date: "", minNights: "" });
  const [banner, setBanner] = useState(null);
  const [changeDateTarget, setChangeDateTarget] = useState(null);
  const [newCheckInDate, setNewCheckInDate] = useState("");
  const [historyView, setHistoryView] = useState(null);

  async function refreshList(nextFilters = filters, clearBanner = false) {
    try {
      const [healthData, bookingsData] = await Promise.all([fetchHealth(), fetchBookings(nextFilters)]);
      setToday(healthData.today);
      setBookings(bookingsData.bookings);
      if (clearBanner) {
        setBanner(null);
      }
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  useEffect(() => {
    refreshList();
    fetchRooms()
      .then((data) => setRooms(data.rooms))
      .catch((err) => setBanner({ type: "err", text: err.message }));
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createBooking({ ...form, roomId: Number(form.roomId) });
      setBanner({ type: "ok", text: `Đã tạo đơn #${data.booking.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleCheckIn(bookingId) {
    try {
      const data = await checkInBooking(bookingId);
      setBanner({ type: "ok", text: `Đã nhận phòng cho đơn #${data.booking.id}` });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function openChangeDateModal(booking) {
    setChangeDateTarget(booking);
    setNewCheckInDate(booking.checkInDate);
  }

  async function handleChangeDateSubmit(event) {
    event.preventDefault();
    if (!changeDateTarget) return;
    try {
      const data = await changeBookingDate(changeDateTarget.id, newCheckInDate);
      setBanner({
        type: "ok",
        text: `Đã đổi ngày đơn #${data.booking.id} (${data.booking.checkInDate} → ${data.booking.checkOutDate}). Phí đổi lần này: ${money(data.fee)}`,
      });
      setChangeDateTarget(null);
      setHistoryView({ booking: data.booking, history: data.history });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleViewHistory(booking) {
    try {
      const data = await fetchBookingHistory(booking.id);
      setHistoryView({ booking, history: data.history });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value };
    setFilters(next);
    refreshList(next, true);
  }

  return (
    <div>
      <h1>HomeNest</h1>
      <div className="meta">Quản lý đặt phòng homestay · Ngày hệ thống: {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Tạo đơn đặt phòng</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <select value={form.roomId} onChange={(e) => setForm({ ...form, roomId: e.target.value })}>
            {rooms.map((room) => (
              <option key={room.id} value={room.id}>
                {room.name} - {ROOM_TYPE_LABELS[room.roomType]} ({money(room.nightlyRate)}/đêm)
              </option>
            ))}
          </select>
          <input
            placeholder="Tên khách"
            value={form.guestName}
            onChange={(e) => setForm({ ...form, guestName: e.target.value })}
          />
          <span />
          <label>
            Nhận phòng <input type="date" value={form.checkInDate} onChange={(e) => setForm({ ...form, checkInDate: e.target.value })} />
          </label>
          <label>
            Trả phòng <input type="date" value={form.checkOutDate} onChange={(e) => setForm({ ...form, checkOutDate: e.target.value })} />
          </label>
          <button type="submit">Tạo đơn</button>
        </form>
      </div>

      <div className="card">
        <div className="filter-row">
          <select value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
          <label>
            Có khách ở đêm <input type="date" value={filters.date} onChange={(e) => changeFilter("date", e.target.value)} />
          </label>
          <label>
            Số đêm tối thiểu{" "}
            <input
              type="text"
              inputMode="numeric"
              placeholder="VD: 2"
              style={{ width: "80px" }}
              value={filters.minNights}
              onChange={(e) => changeFilter("minNights", e.target.value)}
            />
          </label>
        </div>
        <table>
          <thead>
            <tr>
              <th>ID</th><th>Phòng</th><th>Khách</th><th>Nhận → Trả</th><th>Tiền phòng</th><th>Phí đổi</th><th>Trạng thái</th><th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {bookings.map((booking) => (
              <tr key={booking.id}>
                <td>{booking.id}</td>
                <td>{booking.room?.name}</td>
                <td>{booking.guestName}</td>
                <td>{booking.checkInDate} → {booking.checkOutDate}</td>
                <td>{money(booking.roomCharge)}</td>
                <td>
                  {money(booking.changeFee)}
                  {booking.changeCount > 0 ? ` (${booking.changeCount}/2)` : ""}
                </td>
                <td>{STATUS_LABELS[booking.status] || booking.status}</td>
                <td>
                  <div className="actions">
                    {booking.status === "BOOKED" && (
                      <>
                        <button type="button" onClick={() => handleCheckIn(booking.id)}>
                          Nhận phòng
                        </button>
                        <button
                          type="button"
                          className="secondary"
                          onClick={() => openChangeDateModal(booking)}
                        >
                          Đổi ngày
                        </button>
                      </>
                    )}
                    <button
                      type="button"
                      className="secondary"
                      onClick={() => handleViewHistory(booking)}
                    >
                      Lịch sử
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {changeDateTarget && (
        <div className="modal-backdrop" onClick={() => setChangeDateTarget(null)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <h3>Đổi ngày nhận phòng — Đơn #{changeDateTarget.id}</h3>
            <p className="meta">
              Khách: {changeDateTarget.guestName} · Phòng: {changeDateTarget.room?.name} · Hiện tại:{" "}
              {changeDateTarget.checkInDate} → {changeDateTarget.checkOutDate} (đã đổi {changeDateTarget.changeCount}/2 lần)
            </p>
            <form onSubmit={handleChangeDateSubmit}>
              <label>
                Ngày nhận phòng mới{" "}
                <input
                  type="date"
                  value={newCheckInDate}
                  onChange={(e) => setNewCheckInDate(e.target.value)}
                />
              </label>
              <div className="modal-actions">
                <button type="button" className="secondary" onClick={() => setChangeDateTarget(null)}>
                  Đóng
                </button>
                <button type="submit">Xác nhận đổi ngày</button>
              </div>
            </form>
          </div>
        </div>
      )}

      {historyView && (
        <div className="modal-backdrop" onClick={() => setHistoryView(null)}>
          <div className="modal" onClick={(e) => e.stopPropagation()}>
            <h3>Lịch sử đổi ngày — Đơn #{historyView.booking.id}</h3>
            <p className="meta">
              Khách: {historyView.booking.guestName} · Phòng: {historyView.booking.room?.name}
            </p>
            {historyView.history.length === 0 ? (
              <p>Chưa có lịch sử đổi ngày nào trong hệ thống.</p>
            ) : (
              <table>
                <thead>
                  <tr>
                    <th>#</th>
                    <th>Ngày cũ</th>
                    <th>Ngày mới</th>
                    <th>Báo trước</th>
                    <th>Phí đổi</th>
                    <th>Ngày thao tác</th>
                  </tr>
                </thead>
                <tbody>
                  {historyView.history.map((item, idx) => (
                    <tr key={item.id}>
                      <td>{idx + 1}</td>
                      <td>{item.oldCheckInDate}</td>
                      <td>{item.newCheckInDate}</td>
                      <td>{item.noticeDays} ngày</td>
                      <td>{money(item.fee)}</td>
                      <td>{item.changedDate}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
            <div className="modal-actions">
              <button type="button" className="secondary" onClick={() => setHistoryView(null)}>
                Đóng
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
