async function parseResponse(res) {
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.error || `Request failed (${res.status})`);
  }
  return data;
}

export async function fetchHealth() {
  return parseResponse(await fetch("/api/health"));
}

export async function fetchRooms() {
  return parseResponse(await fetch("/api/rooms"));
}

export async function fetchBookings({ status = "", date = "" } = {}) {
  const params = new URLSearchParams();
  if (status) params.set("status", status);
  if (date) params.set("date", date);
  const query = params.toString();
  return parseResponse(await fetch(`/api/bookings${query ? `?${query}` : ""}`));
}

export async function createBooking(payload) {
  return parseResponse(
    await fetch("/api/bookings", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    })
  );
}
