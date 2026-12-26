let latestReport = { updatedAt: null, battery: null, notice: null, photoUrl: null };

function authorized(req) {
  const token = req.headers.get("x-bridge-token");
  return token && token === process.env.BRIDGE_TOKEN;
}

export async function GET(req) {
  if (!authorized(req)) return Response.json({ error: "unauthorized" }, { status: 401 });
  return Response.json({ report: latestReport });
}

export async function POST(req) {
  if (!authorized(req)) return Response.json({ error: "unauthorized" }, { status: 401 });
  const body = await req.json();
  latestReport = { ...latestReport, ...body, updatedAt: new Date().toISOString() };
  return Response.json({ ok: true, report: latestReport });
}
