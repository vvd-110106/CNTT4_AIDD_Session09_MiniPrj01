import { useCallback, useEffect, useState } from "react";
import {
  cancelStay,
  completeStay,
  createStay,
  fetchDailyReport,
  fetchHealth,
  fetchRescheduleHistory,
  fetchStays,
  rescheduleStay,
} from "./api";

const INITIAL_FORM = {
  petName: "",
  ownerName: "",
  kennelType: "SMALL",
  checkInDate: "2026-12-24",
  nights: 2,
};

function formatVnd(amount) {
  if (amount === null || amount === undefined) {
    return "-";
  }
  return `${Number(amount).toLocaleString("vi-VN")} đ`;
}

export default function App() {
  const [today, setToday] = useState("...");
  const [stays, setStays] = useState([]);
  const [loadingStays, setLoadingStays] = useState(false);

  const [form, setForm] = useState(INITIAL_FORM);
  const [statusFilter, setStatusFilter] = useState("");
  const [petNameFilter, setPetNameFilter] = useState("");

  const [rescheduleTarget, setRescheduleTarget] = useState(null);
  const [newDateInput, setNewDateInput] = useState("");

  const [completeTarget, setCompleteTarget] = useState(null);
  const [loyaltyCodeInput, setLoyaltyCodeInput] = useState("");

  const [historyPanel, setHistoryPanel] = useState(null);

  const [reportDate, setReportDate] = useState("2026-12-26");
  const [dailyReport, setDailyReport] = useState(null);

  const [banner, setBanner] = useState(null);

  const loadStays = useCallback(async (petName = "", status = "") => {
    setLoadingStays(true);
    try {
      const data = await fetchStays({ petName, status });
      setStays(data);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    } finally {
      setLoadingStays(false);
    }
  }, []);

  const loadDailyReport = useCallback(async (date) => {
    try {
      const data = await fetchDailyReport(date);
      setDailyReport(data);
    } catch (err) {
      setDailyReport(null);
      setBanner({ type: "err", text: err.message });
    }
  }, []);

  useEffect(() => {
    fetchHealth()
      .then((data) => setToday(data.today || "2026-12-20"))
      .catch(() => setBanner({ type: "err", text: "Chưa kết nối được Backend tại cổng 8080." }));

    loadStays("", "");
    loadDailyReport("2026-12-26");
  }, [loadStays, loadDailyReport]);

  async function handleCreateStay(e) {
    e.preventDefault();
    setBanner(null);
    try {
      const created = await createStay({
        petName: form.petName,
        ownerName: form.ownerName,
        kennelType: form.kennelType,
        checkInDate: form.checkInDate,
        nights: Number(form.nights),
      });
      setBanner({
        type: "ok",
        text: `Đã tạo đơn #${created.id} cho ${created.petName} (${created.kennelType}, ${created.nights} đêm) – Tổng tiền: ${formatVnd(created.totalPrice)}.`,
      });
      setForm((prev) => ({ ...prev, petName: "", ownerName: "" }));
      await loadStays(petNameFilter, statusFilter);
      if (reportDate) {
        await loadDailyReport(reportDate);
      }
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleFilterSubmit(e) {
    e.preventDefault();
    setBanner(null);
    await loadStays(petNameFilter, statusFilter);
  }

  async function handleResetFilter() {
    setPetNameFilter("");
    setStatusFilter("");
    setBanner(null);
    await loadStays("", "");
  }

  async function handleCancelStay(stay) {
    setBanner(null);
    try {
      const updated = await cancelStay(stay.id);
      setBanner({
        type: "ok",
        text: `Đã huỷ đơn #${updated.id} (${updated.petName}). Trạng thái hiện tại: ${updated.status}.`,
      });
      if (rescheduleTarget && rescheduleTarget.id === stay.id) {
        setRescheduleTarget(null);
      }
      if (completeTarget && completeTarget.id === stay.id) {
        setCompleteTarget(null);
      }
      await loadStays(petNameFilter, statusFilter);
      if (reportDate) {
        await loadDailyReport(reportDate);
      }
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function openReschedulePanel(stay) {
    setCompleteTarget(null);
    setRescheduleTarget(stay);
    setNewDateInput(stay.checkInDate);
    setBanner(null);
  }

  async function handleRescheduleSubmit(e) {
    e.preventDefault();
    if (!rescheduleTarget) return;
    setBanner(null);
    try {
      const result = await rescheduleStay(rescheduleTarget.id, newDateInput);
      setBanner({
        type: "ok",
        text: `Đã đổi lịch đơn #${result.stay.id} (${result.stay.petName}) sang ngày ${result.stay.checkInDate}. Phí lần đổi này: ${formatVnd(result.fee)} (tổng phí: ${formatVnd(result.stay.totalFee)}).`,
      });
      setHistoryPanel({
        stayId: result.stay.id,
        petName: result.stay.petName,
        rescheduleCount: result.stay.rescheduleCount,
        totalFee: result.stay.totalFee,
        history: result.history,
      });
      setRescheduleTarget(null);
      await loadStays(petNameFilter, statusFilter);
      if (reportDate) {
        await loadDailyReport(reportDate);
      }
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleViewHistory(stay) {
    setBanner(null);
    try {
      const data = await fetchRescheduleHistory(stay.id);
      setHistoryPanel(data);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function openCompletePanel(stay) {
    setRescheduleTarget(null);
    setCompleteTarget(stay);
    setLoyaltyCodeInput("");
    setBanner(null);
  }

  async function handleCompleteSubmit(e) {
    e.preventDefault();
    if (!completeTarget) return;
    setBanner(null);
    try {
      const updated = await completeStay(completeTarget.id, loyaltyCodeInput);
      setBanner({
        type: "ok",
        text: `Đã hoàn tất đơn #${updated.id} (${updated.petName}). Giảm giá: ${formatVnd(updated.discount)}, Thực thu: ${formatVnd(updated.finalAmount)}.`,
      });
      setCompleteTarget(null);
      setLoyaltyCodeInput("");
      await loadStays(petNameFilter, statusFilter);
      if (reportDate) {
        await loadDailyReport(reportDate);
      }
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleViewReport(e) {
    e.preventDefault();
    setBanner(null);
    await loadDailyReport(reportDate);
  }

  return (
    <div>
      <h1>PawCare - Quản lý lịch lưu trú thú cưng</h1>
      <div className="meta">Ngày hệ thống (TODAY): {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Tạo đơn lưu trú mới</h3>
        <form className="form-grid" onSubmit={handleCreateStay}>
          <input
            placeholder="Tên thú cưng"
            value={form.petName}
            onChange={(e) => setForm({ ...form, petName: e.target.value })}
            required
          />
          <input
            placeholder="Tên chủ nuôi"
            value={form.ownerName}
            onChange={(e) => setForm({ ...form, ownerName: e.target.value })}
            required
          />
          <select
            value={form.kennelType}
            onChange={(e) => setForm({ ...form, kennelType: e.target.value })}
          >
            <option value="SMALL">Chuồng SMALL (200.000/đêm)</option>
            <option value="LARGE">Chuồng LARGE (250.000/đêm)</option>
          </select>
          <input
            type="date"
            value={form.checkInDate}
            onChange={(e) => setForm({ ...form, checkInDate: e.target.value })}
            required
          />
          <input
            type="number"
            min="1"
            max="30"
            value={form.nights}
            onChange={(e) => setForm({ ...form, nights: e.target.value })}
            required
          />
          <button type="submit">Đặt lịch</button>
        </form>
      </div>

      <div className="card">
        <h3>Danh sách đơn lưu trú</h3>
        <form className="filter-row" onSubmit={handleFilterSubmit}>
          <input
            placeholder="Tìm theo tên thú cưng..."
            value={petNameFilter}
            onChange={(e) => setPetNameFilter(e.target.value)}
          />
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            <option value="BOOKED">BOOKED</option>
            <option value="CANCELLED">CANCELLED</option>
            <option value="COMPLETED">COMPLETED</option>
          </select>
          <button type="submit">Lọc</button>
          <button type="button" className="secondary" onClick={handleResetFilter}>
            Đặt lại
          </button>
        </form>

        {rescheduleTarget && (
          <div className="action-panel">
            <strong>
              Đổi ngày nhận chuồng cho đơn #{rescheduleTarget.id} ({rescheduleTarget.petName} – ngày cũ:{" "}
              {rescheduleTarget.checkInDate})
            </strong>
            <form className="inline-form" onSubmit={handleRescheduleSubmit}>
              <input
                type="date"
                value={newDateInput}
                onChange={(e) => setNewDateInput(e.target.value)}
                required
              />
              <button type="submit">Xác nhận đổi lịch</button>
              <button
                type="button"
                className="secondary"
                onClick={() => setRescheduleTarget(null)}
              >
                Đóng
              </button>
            </form>
          </div>
        )}

        {completeTarget && (
          <div className="action-panel">
            <strong>
              Hoàn tất & chốt thanh toán đơn #{completeTarget.id} ({completeTarget.petName} –{" "}
              {completeTarget.nights} đêm, gốc {formatVnd(completeTarget.totalPrice)}, phí đổi{" "}
              {formatVnd(completeTarget.totalFee)})
            </strong>
            <form className="inline-form" onSubmit={handleCompleteSubmit}>
              <input
                placeholder="Mã ưu đãi (tuỳ chọn, vd: PAW10)"
                value={loyaltyCodeInput}
                onChange={(e) => setLoyaltyCodeInput(e.target.value)}
              />
              <button type="submit">Xác nhận hoàn tất</button>
              <button
                type="button"
                className="secondary"
                onClick={() => setCompleteTarget(null)}
              >
                Đóng
              </button>
            </form>
          </div>
        )}

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>ID</th>
                <th>Thú cưng</th>
                <th>Chủ nuôi</th>
                <th>Chuồng</th>
                <th>Ngày nhận</th>
                <th>Số đêm</th>
                <th>Tổng tiền</th>
                <th>Phí đổi</th>
                <th>Số lần đổi</th>
                <th>Giảm giá / Thực thu</th>
                <th>Trạng thái</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {loadingStays ? (
                <tr>
                  <td colSpan="12">Đang tải danh sách đơn...</td>
                </tr>
              ) : stays.length === 0 ? (
                <tr>
                  <td colSpan="12">Không tìm thấy đơn lưu trú phù hợp.</td>
                </tr>
              ) : (
                stays.map((stay) => (
                  <tr key={stay.id}>
                    <td>{stay.id}</td>
                    <td>{stay.petName}</td>
                    <td>{stay.ownerName}</td>
                    <td>{stay.kennelType}</td>
                    <td>{stay.checkInDate}</td>
                    <td>{stay.nights}</td>
                    <td>{formatVnd(stay.totalPrice)}</td>
                    <td>{formatVnd(stay.totalFee)}</td>
                    <td>{stay.rescheduleCount}</td>
                    <td>
                      {stay.status === "COMPLETED" ? (
                        <div className="amount-col">
                          <span>Giảm: {formatVnd(stay.discount)}</span>
                          <strong>Thu: {formatVnd(stay.finalAmount)}</strong>
                        </div>
                      ) : (
                        "-"
                      )}
                    </td>
                    <td>
                      <span className={`badge badge-${stay.status.toLowerCase()}`}>
                        {stay.status}
                      </span>
                    </td>
                    <td className="actions-cell">
                      {stay.status === "BOOKED" && (
                        <>
                          <button
                            type="button"
                            className="secondary small-btn"
                            onClick={() => openReschedulePanel(stay)}
                          >
                            Đổi lịch
                          </button>
                          <button
                            type="button"
                            className="success small-btn"
                            onClick={() => openCompletePanel(stay)}
                          >
                            Hoàn tất
                          </button>
                          <button
                            type="button"
                            className="small-btn"
                            onClick={() => handleCancelStay(stay)}
                          >
                            Huỷ
                          </button>
                        </>
                      )}
                      <button
                        type="button"
                        className="outline small-btn"
                        onClick={() => handleViewHistory(stay)}
                      >
                        Lịch sử
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {historyPanel && (
        <div className="card">
          <div className="card-header">
            <h3>
              Lịch sử đổi lịch – Đơn #{historyPanel.stayId} ({historyPanel.petName}) | Số lần đổi:{" "}
              {historyPanel.rescheduleCount} | Tổng phí: {formatVnd(historyPanel.totalFee)}
            </h3>
            <button
              type="button"
              className="secondary small-btn"
              onClick={() => setHistoryPanel(null)}
            >
              Đóng
            </button>
          </div>
          {historyPanel.history.length === 0 ? (
            <p className="muted">Đơn này chưa có lần đổi lịch nào.</p>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>Lần</th>
                  <th>Ngày cũ</th>
                  <th>Ngày mới</th>
                  <th>Số ngày báo trước</th>
                  <th>Phí đổi</th>
                  <th>Ngày thực hiện</th>
                </tr>
              </thead>
              <tbody>
                {historyPanel.history.map((item, idx) => (
                  <tr key={item.id}>
                    <td>#{idx + 1}</td>
                    <td>{item.oldDate}</td>
                    <td>{item.newDate}</td>
                    <td>{item.daysBefore} ngày</td>
                    <td>{formatVnd(item.fee)}</td>
                    <td>{item.rescheduledAt}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      <div className="card">
        <h3>Báo cáo công suất và doanh thu theo ngày</h3>
        <form className="filter-row" onSubmit={handleViewReport}>
          <input
            type="date"
            value={reportDate}
            onChange={(e) => setReportDate(e.target.value)}
            required
          />
          <button type="submit">Xem báo cáo</button>
        </form>

        {dailyReport && (
          <div className="report-grid">
            <div className="report-box">
              <h4>Công suất chuồng BOOKED ({dailyReport.date})</h4>
              <div className="metric-row">
                <span>Chuồng SMALL:</span>
                <strong>
                  {dailyReport.capacity.SMALL.used} / {dailyReport.capacity.SMALL.limit} đã dùng (còn
                  trống {dailyReport.capacity.SMALL.available})
                </strong>
              </div>
              <div className="metric-row">
                <span>Chuồng LARGE:</span>
                <strong>
                  {dailyReport.capacity.LARGE.used} / {dailyReport.capacity.LARGE.limit} đã dùng (còn
                  trống {dailyReport.capacity.LARGE.available})
                </strong>
              </div>
            </div>

            <div className="report-box">
              <h4>Doanh thu đơn COMPLETED ({dailyReport.date})</h4>
              <div className="metric-row">
                <span>Số đơn hoàn tất:</span>
                <strong>{dailyReport.revenue.completedCount}</strong>
              </div>
              <div className="metric-row">
                <span>Doanh thu gốc (totalPrice):</span>
                <strong>{formatVnd(dailyReport.revenue.baseRevenue)}</strong>
              </div>
              <div className="metric-row">
                <span>Tổng phí đổi lịch (totalFee):</span>
                <strong>{formatVnd(dailyReport.revenue.totalRescheduleFee)}</strong>
              </div>
              <div className="metric-row">
                <span>Tổng giảm giá (discount):</span>
                <strong>{formatVnd(dailyReport.revenue.totalDiscount)}</strong>
              </div>
              <div className="metric-row total-row">
                <span>Doanh thu thực thu (finalAmount):</span>
                <strong>{formatVnd(dailyReport.revenue.netRevenue)}</strong>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
