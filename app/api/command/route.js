let pendingCommand = { type: "idle", createdAt: Date.now() };

function authorized(req) {
  const token = req.headers.get("x-bridge-token");
  return token && token === process.env.BRIDGE_TOKEN;
}

export async function GET(req) {
  if (!authorized(req)) return Response.json({ error: "unauthorized" }, { status: 401 });
  return Response.json({ command: pendingCommand });
}

export async function POST(req) {
  if (!authorized(req)) return Response.json({ error: "unauthorized" }, { status: 401 });
  const body = await req.json();
  pendingCommand = { ...body, createdAt: Date.now() };
  return Response.json({ ok: true, command: pendingCommand });
}
