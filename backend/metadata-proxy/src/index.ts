import { authorized } from "./auth.ts";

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

    const clientKey = request.headers.get("CF-Connecting-IP") ?? "unknown";
    const rateLimit = await env.RATE_LIMITER.limit({ key: clientKey });
    if (!rateLimit.success) {
      return json({ error: "Too many requests" }, 429);
    }

    if (!request.headers.has("Authorization")) return json({ error: "Unauthorized" }, 401);
    const reader = request.body?.getReader();
    const bytes = new Uint8Array(8192);
    let size = 0;
    while (reader) {
      const chunk = await reader.read();
      if (chunk.done) break;
      if (size + chunk.value.length > bytes.length) {
        await reader.cancel();
        return json({ error: "Request too large" }, 413);
      }
      bytes.set(chunk.value, size);
      size += chunk.value.length;
    }
    const body = new TextDecoder().decode(bytes.subarray(0, size));
    if (!await authorized(request, env.APP_TOKEN, body)) {
      return json({ error: "Unauthorized" }, 401);
    }

    let input: MetadataRequest;
    try {
      input = validate(JSON.parse(body));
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
      return json({ error: "ScreenScraper unavailable or game not found" }, 502);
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
  const systemId = input.systemId ?? await systemIdFor(input.platformId, env);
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
    { redirect: "error", headers: { Accept: "application/json" } },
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

async function systemIdFor(platformId: string, env: Env): Promise<number> {
  const overrides = parseSystemOverrides(env.SCREEN_SCRAPER_SYSTEM_MAP);
  const overridden = Number(overrides[platformId]);
  if (Number.isInteger(overridden) && overridden > 0) return overridden;

  const aliases = new Set(
    [platformId, ...(PLATFORM_ALIASES[platformId] ?? [])].map(normalizeSystemName),
  );
  const systems = await fetchOfficialSystems(env);
  const exact = systems.find((system) =>
    systemNames(system).some((name) => aliases.has(normalizeSystemName(name))),
  );
  const id = Number(exact?.id);
  if (!Number.isInteger(id) || id <= 0) {
    throw new Error(
      "No automatic ScreenScraper system match for " + platformId +
        ". Add an override to SCREEN_SCRAPER_SYSTEM_MAP.",
    );
  }
  return id;
}

function parseSystemOverrides(raw: string): Record<string, unknown> {
  if (!raw.trim()) return {};
  const parsed = JSON.parse(raw) as unknown;
  return objectValue(parsed) ?? {};
}

async function fetchOfficialSystems(env: Env): Promise<Record<string, unknown>[]> {
  const cache = (caches as unknown as { default: Cache }).default;
  const cacheKey = new Request("https://cache.retrorental.invalid/screenscraper/systems-v1");
  const cached = await cache.match(cacheKey);
  if (cached) return findSystems(await cached.json());

  const params = new URLSearchParams({
    devid: env.SCREENSCRAPER_DEV_ID,
    devpassword: env.SCREENSCRAPER_DEV_PASSWORD,
    softname: env.SOFTWARE_NAME,
    output: "json",
  });
  if (env.SCREENSCRAPER_USER) params.set("ssid", env.SCREENSCRAPER_USER);
  if (env.SCREENSCRAPER_USER_PASSWORD) {
    params.set("sspassword", env.SCREENSCRAPER_USER_PASSWORD);
  }
  const response = await fetch(
    "https://api.screenscraper.fr/api2/systemesListe.php?" + params.toString(),
    { redirect: "error", headers: { Accept: "application/json" } },
  );
  if (!response.ok) throw new Error("ScreenScraper systems HTTP " + response.status);
  const body = await response.text();
  const parsed = JSON.parse(body) as unknown;
  const systems = findSystems(parsed);
  if (systems.length === 0) throw new Error("ScreenScraper returned no systems");

  await cache.put(
    cacheKey,
    new Response(body, {
      headers: {
        "Content-Type": "application/json; charset=utf-8",
        "Cache-Control": "public, max-age=604800",
      },
    }),
  );
  return systems;
}

function findSystems(value: unknown): Record<string, unknown>[] {
  if (Array.isArray(value)) return value.flatMap(findSystems);
  const object = objectValue(value);
  if (!object) return [];
  const id = Number(object.id);
  if (
    Number.isInteger(id) &&
    id > 0 &&
    (object.noms != null || object.extensions != null || object.supporttype != null)
  ) {
    return [object];
  }
  return Object.values(object).flatMap(findSystems);
}

function systemNames(system: Record<string, unknown>): string[] {
  const names = objectValue(system.noms);
  return [
    stringValue(system.nom),
    stringValue(system.name),
    ...(names ? Object.values(names).map(stringValue) : []),
  ].filter((value): value is string => value != null);
}

function normalizeSystemName(value: string): string {
  return value
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "");
}

const PLATFORM_ALIASES: Record<string, string[]> = {
  nes: ["Nintendo Entertainment System", "Famicom"],
  fds: ["Famicom Disk System"],
  snes: ["Super Nintendo", "Super Famicom"],
  n64: ["Nintendo 64"],
  virtualboy: ["Virtual Boy"],
  gb: ["Game Boy"],
  gbc: ["Game Boy Color"],
  gba: ["Game Boy Advance"],
  nds: ["Nintendo DS"],
  "3ds": ["Nintendo 3DS"],
  gamecube: ["Nintendo GameCube"],
  wiiu: ["Nintendo Wii U"],
  switch: ["Nintendo Switch"],
  sg1000: ["Sega SG-1000"],
  mastersystem: ["Sega Master System"],
  gamegear: ["Sega Game Gear"],
  megadrive: ["Mega Drive", "Genesis", "Sega Genesis"],
  segacd: ["Sega CD", "Mega-CD"],
  sega32x: ["Sega 32X"],
  saturn: ["Sega Saturn"],
  dreamcast: ["Sega Dreamcast"],
  psx: ["PlayStation", "Sony PlayStation"],
  ps2: ["PlayStation 2"],
  psp: ["PlayStation Portable"],
  psvita: ["PlayStation Vita"],
  ps3: ["PlayStation 3"],
  xbox: ["Microsoft Xbox"],
  xbox360: ["Xbox 360"],
  pcengine: ["PC Engine", "TurboGrafx-16"],
  pcenginecd: ["PC Engine CD", "TurboGrafx-CD"],
  pcfx: ["PC-FX"],
  neogeo: ["Neo Geo AES", "Neo Geo MVS"],
  neogeocd: ["Neo Geo CD"],
  ngp: ["Neo Geo Pocket"],
  ngpc: ["Neo Geo Pocket Color"],
  atari2600: ["Atari 2600"],
  atari5200: ["Atari 5200"],
  atari7800: ["Atari 7800"],
  atarilynx: ["Atari Lynx"],
  atarijaguar: ["Atari Jaguar"],
  atarijaguarcd: ["Atari Jaguar CD"],
  wonderswan: ["WonderSwan"],
  wonderswancolor: ["WonderSwan Color"],
  "3do": ["3DO Interactive Multiplayer"],
  colecovision: ["ColecoVision"],
  intellivision: ["Intellivision"],
  odyssey2: ["Magnavox Odyssey 2", "Videopac G7000"],
  vectrex: ["Vectrex"],
  supervision: ["Watara Supervision"],
  megaduck: ["Mega Duck", "Cougar Boy"],
  naomi: ["Sega NAOMI"],
  atomiswave: ["Sammy Atomiswave"],
  amiga: ["Commodore Amiga"],
  amigacd32: ["Amiga CD32"],
  c64: ["Commodore 64"],
  msx: ["MSX", "MSX2"],
  zxspectrum: ["ZX Spectrum"],
  amstradcpc: ["Amstrad CPC"],
  apple2: ["Apple II"],
  pc98: ["NEC PC-98"],
  x68000: ["Sharp X68000"],
  fmtowns: ["FM Towns"],
  dos: ["MS-DOS", "DOS"],
  pico8: ["PICO-8"],
};

function findGame(payload: Record<string, unknown>): Record<string, unknown> | null {
  const response = objectValue(payload.response);
  return objectValue(response?.jeu) ?? objectValue(payload.jeu);
}

function localizedValue(value: unknown): string | null {
  if (Array.isArray(value)) {
    const entries = value.map(objectValue);
    for (const language of ["es", "us", "eu", "en", "fr", "jp"]) {
      const match = entries.find(item => (item?.langue ?? item?.region) === language);
      const text = stringValue(match?.text);
      if (text) return text;
    }
    return entries.map(item => stringValue(item?.text)).find(Boolean) ?? null;
  }
  if (typeof value === "string") return value || null;
  if (!value || typeof value !== "object") return null;
  const object = value as Record<string, unknown>;
  for (const key of ["text", "nom_us", "nom_eu", "nom_en", "nom_fr", "nom_jp", "text_us", "text_en", "text_fr"]) {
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
  const raw = stringValue(preferred?.url);
  if (!raw || !URL.canParse(raw)) return null;
  const url = new URL(raw);
  if (url.protocol !== "https:" || url.username || url.password || url.search || url.hash) return null;
  return url.href;
}

async function metadataCacheKey(input: MetadataRequest): Promise<Request> {
  const data = new TextEncoder().encode(JSON.stringify(input));
  const digest = await crypto.subtle.digest("SHA-256", data);
  const key = Array.from(new Uint8Array(digest))
    .map((byte) => byte.toString(16).padStart(2, "0"))
    .join("");
  return new Request("https://cache.retrorental.invalid/metadata-v2/" + key);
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
