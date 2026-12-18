interface Env {
  SCREENSCRAPER_DEV_ID: string;
  SCREENSCRAPER_DEV_PASSWORD: string;
  SCREENSCRAPER_USER?: string;
  SCREENSCRAPER_USER_PASSWORD?: string;
  APP_TOKEN: string;
  SOFTWARE_NAME: string;
  CACHE_SECONDS: string;
  SCREEN_SCRAPER_SYSTEM_MAP: string;
  RATE_LIMITER: RateLimit;
}

interface MetadataRequest {
  platformId: string;
  systemId?: number;
  romName: string;
  romSize: number;
  sha1?: string;
  md5?: string;
  crc?: string;
}

interface NormalizedMetadata {
  provider: "screenscraper";
  providerGameId: string | null;
  title: string | null;
  description: string | null;
  primaryGenre: string | null;
  developer: string | null;
  publisher: string | null;
  releaseYear: number | null;
  boxArtUrl: string | null;
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    if (url.pathname === "/health" && request.method === "GET") {
      return json({ ok: true, service: "retrorental-metadata-proxy" });
    }
    if (url.pathname !== "/v1/game-metadata" || request.method !== "POST") {
      return json({ error: "Not found" }, 404);
    }

    const token = request.headers.get("Authorization");
    if (token !== "Bearer " + env.APP_TOKEN) {
      return json({ error: "Unauthorized" }, 401);
    }

    const clientKey = request.headers.get("CF-Connecting-IP") ?? "unknown";
    const rateLimit = await env.RATE_LIMITER.limit({ key: clientKey });
    if (!rateLimit.success) {
      return json({ error: "Too many requests" }, 429);
    }

    let input: MetadataRequest;
    try {
      input = validate(await request.json());
    } catch (error) {
      return json({ error: messageOf(error) }, 400);
    }

    const cacheKey = await metadataCacheKey(input);
    const defaultCache = (caches as unknown as { default: Cache }).default;
    const cached = await defaultCache.match(cacheKey);
    if (cached) return cached;

    try {
      const metadata = await fetchScreenScraper(input, env);
      const response = json(metadata, 200, {
        "Cache-Control": "public, max-age=" + cacheSeconds(env),
      });
      await defaultCache.put(cacheKey, response.clone());
      return response;
    } catch (error) {
      return json({ error: messageOf(error) }, 502);
    }
  },
} satisfies ExportedHandler<Env>;

function validate(value: unknown): MetadataRequest {
  if (!value || typeof value !== "object") throw new Error("Invalid JSON body");
  const raw = value as Record<string, unknown>;
  const platformId = String(raw.platformId ?? "").trim();
  const systemId = raw.systemId == null ? undefined : Number(raw.systemId);
  const romName = String(raw.romName ?? "").trim();
  const romSize = Number(raw.romSize);

  if (!platformId || platformId.length > 80) throw new Error("Invalid platformId");
  if (systemId != null && (!Number.isInteger(systemId) || systemId <= 0)) {
    throw new Error("systemId must be a positive integer");
  }
  if (!romName || romName.length > 512) throw new Error("Invalid romName");
  if (!Number.isFinite(romSize) || romSize < 0) throw new Error("Invalid romSize");

  const result: MetadataRequest = { platformId, romName, romSize };
  if (systemId != null) result.systemId = systemId;
  for (const key of ["sha1", "md5", "crc"] as const) {
    const candidate = raw[key];
    if (candidate != null && String(candidate).trim()) {
      result[key] = String(candidate).trim().toLowerCase();
    }
  }
  if (!result.sha1 && !result.md5 && !result.crc) {
    throw new Error("At least one ROM hash is required");
  }
  return result;
}

async function fetchScreenScraper(
  input: MetadataRequest,
  env: Env,
): Promise<NormalizedMetadata> {
  const systemId = input.systemId ?? systemIdFor(input.platformId, env);
  const params = new URLSearchParams({
    devid: env.SCREENSCRAPER_DEV_ID,
    devpassword: env.SCREENSCRAPER_DEV_PASSWORD,
    softname: env.SOFTWARE_NAME,
    output: "json",
    systemeid: String(systemId),
    romtype: "rom",
    romnom: input.romName,
    romtaille: String(input.romSize),
  });
  if (input.sha1) params.set("sha1", input.sha1);
  if (input.md5) params.set("md5", input.md5);
  if (input.crc) params.set("crc", input.crc);
  if (env.SCREENSCRAPER_USER) params.set("ssid", env.SCREENSCRAPER_USER);
  if (env.SCREENSCRAPER_USER_PASSWORD) {
    params.set("sspassword", env.SCREENSCRAPER_USER_PASSWORD);
  }

  const response = await fetch(
    "https://api.screenscraper.fr/api2/jeuInfos.php?" + params.toString(),
    { headers: { Accept: "application/json" } },
  );
  const body = await response.text();
  if (!response.ok) {
    throw new Error("ScreenScraper HTTP " + response.status);
  }

  const payload = JSON.parse(body) as Record<string, unknown>;
  const game = findGame(payload);
  if (!game) throw new Error("Game not found");

  return {
    provider: "screenscraper",
    providerGameId: stringValue(game.id),
    title: localizedValue(game.noms) ?? stringValue(game.nom),
    description: localizedValue(game.synopsis),
    primaryGenre: firstLocalizedGroup(game.genres),
    developer: companyName(game.developpeur),
    publisher: companyName(game.editeur),
    releaseYear: releaseYear(game.dates),
    boxArtUrl: mediaUrl(game.medias),
  };
}

function systemIdFor(platformId: string, env: Env): number {
  const raw = JSON.parse(env.SCREEN_SCRAPER_SYSTEM_MAP) as Record<string, unknown>;
  const value = Number(raw[platformId]);
  if (!Number.isInteger(value) || value <= 0) {
    throw new Error("No ScreenScraper system mapping for " + platformId);
  }
  return value;
}

function findGame(payload: Record<string, unknown>): Record<string, unknown> | null {
  const response = objectValue(payload.response);
  return objectValue(response?.jeu) ?? objectValue(payload.jeu);
}

function localizedValue(value: unknown): string | null {
  if (typeof value === "string") return value || null;
  if (!value || typeof value !== "object") return null;
  const object = value as Record<string, unknown>;
  for (const key of ["nom_us", "nom_eu", "nom_en", "nom_fr", "nom_jp", "text_us", "text_en", "text_fr"]) {
    const found = stringValue(object[key]);
    if (found) return found;
  }
  for (const entry of Object.values(object)) {
    const found = stringValue(entry);
    if (found) return found;
  }
  return null;
}

function firstLocalizedGroup(value: unknown): string | null {
  const entries = arrayValue(value) ?? arrayValue(objectValue(value)?.genre);
  const first = entries?.[0];
  return localizedValue(objectValue(first)?.noms ?? first);
}

function companyName(value: unknown): string | null {
  const object = objectValue(value);
  return stringValue(object?.nom) ?? localizedValue(value);
}

function releaseYear(value: unknown): number | null {
  const entries = arrayValue(value) ?? arrayValue(objectValue(value)?.date);
  for (const entry of entries ?? []) {
    const text = localizedValue(entry) ?? stringValue(entry);
    const match = text?.match(/\b(19|20)\d{2}\b/);
    if (match) return Number(match[0]);
  }
  return null;
}

function mediaUrl(value: unknown): string | null {
  const entries = arrayValue(value) ?? arrayValue(objectValue(value)?.media);
  const media = (entries ?? [])
    .map(objectValue)
    .filter((item): item is Record<string, unknown> => item != null);
  const preferred = media.find((item) => {
    const type = stringValue(item.type)?.toLowerCase() ?? "";
    return type.includes("box") || type.includes("wheel") || type.includes("mixrbv");
  }) ?? media[0];
  return stringValue(preferred?.url);
}

async function metadataCacheKey(input: MetadataRequest): Promise<Request> {
  const data = new TextEncoder().encode(JSON.stringify(input));
  const digest = await crypto.subtle.digest("SHA-256", data);
  const key = Array.from(new Uint8Array(digest))
    .map((byte) => byte.toString(16).padStart(2, "0"))
    .join("");
  return new Request("https://cache.retrorental.invalid/metadata/" + key);
}

function cacheSeconds(env: Env): number {
  const parsed = Number(env.CACHE_SECONDS);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : 2_592_000;
}

function objectValue(value: unknown): Record<string, unknown> | null {
  return value && typeof value === "object" && !Array.isArray(value)
    ? value as Record<string, unknown>
    : null;
}

function arrayValue(value: unknown): unknown[] | null {
  return Array.isArray(value) ? value : null;
}

function stringValue(value: unknown): string | null {
  if (typeof value === "string") return value.trim() || null;
  if (typeof value === "number") return String(value);
  return null;
}

function messageOf(error: unknown): string {
  return error instanceof Error ? error.message : "Unexpected error";
}

function json(
  body: unknown,
  status = 200,
  headers: Record<string, string> = {},
): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      ...headers,
    },
  });
}
