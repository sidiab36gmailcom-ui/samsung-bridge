"use client";
import { useState } from "react";

export default function Home() {
  const [token, setToken] = useState("");
  const [status, setStatus] = useState("جاهز");
  const [report, setReport] = useState(null);

  async function sendCmd(type) {
    setStatus("جاري الإرسال...");
    const res = await fetch("/api/command", {
      method: "POST",
      headers: { "Content-Type": "application/json", "x-bridge-token": token },
      body: JSON.stringify({ type }),
    });
    setStatus(res.ok ? `تم إرسال: ${type}` : "تحقق من الرمز");
  }

  async function loadReport() {
    const res = await fetch("/api/report", {
      headers: { "x-bridge-token": token },
    });
    if (res.ok) {
      const data = await res.json();
      setReport(data.report);
      setStatus("تم التحديث");
    } else {
      setStatus("تحقق من الرمز");
    }
  }

  return (
    <main style={{ padding: 20, fontFamily: "sans-serif", maxWidth: 480, margin: "0 auto" }}>
      <h2>Samsung Bridge (iPhone)</h2>
      <input
        type="password"
        placeholder="BRIDGE_TOKEN"
        value={token}
        onChange={(e) => setToken(e.target.value)}
        style={{ width: "100%", padding: 10, marginBottom: 12 }}
      />
      <div style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 12 }}>
        <button onClick={() => sendCmd("ping")}>فحص الحالة</button>
        <button onClick={() => sendCmd("request_photo")}>طلب آخر صورة</button>
        <button onClick={loadReport}>تحديث التقرير</button>
      </div>
      <p>الحالة: {status}</p>
      <pre style={{ background: "#f4f4f4", padding: 12, overflowX: "auto" }}>
        {JSON.stringify(report, null, 2)}
      </pre>
    </main>
  );
}
