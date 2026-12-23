const encoder = new TextEncoder();

function decode(value: string): ArrayBuffer {
  return Uint8Array.from(atob(value), char => char.charCodeAt(0)).buffer;
}

export async function authorized(request: Request, secret: string, body: string): Promise<boolean> {
  const grant = request.headers.get("Authorization")?.match(/^Installation ([A-Za-z0-9+/]{43}=)$/);
  const timestamp = request.headers.get("X-Timestamp") ?? "";
  const key = request.headers.get("X-Public-Key") ?? "";
  const signature = request.headers.get("X-Signature") ?? "";
  if (!secret || !grant || !/^\d{10}$/.test(timestamp) ||
      Math.abs(Date.now() / 1000 - Number(timestamp)) > 90 ||
      key.length !== 392 || signature.length !== 344) return false;

  try {
    const spki = decode(key);
    const digest = await crypto.subtle.digest("SHA-256", spki);
    const id = btoa(String.fromCharCode(...new Uint8Array(digest)));
    const root = await crypto.subtle.importKey(
      "raw", encoder.encode(secret), { name: "HMAC", hash: "SHA-256" }, false, ["verify"],
    );
    if (!await crypto.subtle.verify(
      "HMAC", root, decode(grant[1]), encoder.encode("metadata-v1:" + id),
    )) return false;

    const publicKey = await crypto.subtle.importKey(
      "spki", spki, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"],
    );
    return await crypto.subtle.verify(
      "RSASSA-PKCS1-v1_5", publicKey, decode(signature),
      encoder.encode("POST /v1/game-metadata\n" + timestamp + "\n" + body),
    );
  } catch {
    return false;
  }
}
