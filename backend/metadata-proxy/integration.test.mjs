import test from "node:test";
import assert from "node:assert/strict";
import { generateKeyPairSync, sign, createHash } from "node:crypto";
import { execFileSync } from "node:child_process";
import worker from "./src/index.ts";

const env = {
  APP_TOKEN: "test-root", SCREENSCRAPER_DEV_ID: "test-id",
  SCREENSCRAPER_DEV_PASSWORD: "test-password", SOFTWARE_NAME: "RetroRental",
  SCREEN_SCRAPER_SYSTEM_MAP: "{}", RATE_LIMITER: { limit: async () => ({success:true}) },
};
const { privateKey, publicKey } = generateKeyPairSync("rsa", { modulusLength: 2048 });
const key = publicKey.export({ type: "spki", format: "der" });
const id = createHash("sha256").update(key).digest("base64");
const grant = execFileSync(process.execPath, ["grant.mjs", id], {
  env: { APP_TOKEN: env.APP_TOKEN },
}).toString().trim();
const body = JSON.stringify({platformId:"nes", romName:"Example.nes", romSize:123, sha1:"a".repeat(40)});
function query(headers = {}, data = body, time = Math.floor(Date.now()/1000)) {
  const signature = sign("sha256", Buffer.from("POST /v1/game-metadata\n"+time+"\n"+body), privateKey);
  return worker.fetch(new Request("https://example.org/v1/game-metadata", {
    method:"POST", body:data, headers:{
      Authorization:"Installation "+grant, "X-Timestamp":String(time),
      "X-Public-Key":key.toString("base64"), "X-Signature":signature.toString("base64"), ...headers,
    },
  }), env);
}

test("rejects legacy bearer, stale signatures, changed payload and wrong grants", async () => {
  assert.equal((await query({Authorization:"Bearer "+env.APP_TOKEN})).status, 401);
  assert.equal((await query({},body,Math.floor(Date.now()/1000)-100)).status, 401);
  assert.equal((await query({},body+" ")).status, 401);
  assert.equal((await query({Authorization:"Installation "+id})).status, 401);
  assert.equal((await query({},"x".repeat(8193))).status, 413);
});

test("discovers NES, normalizes localized game data and protects cached results", async t => {
  const cache = new Map();
  globalThis.caches = { default: {
    put: async (req,res) => cache.set(req.url,res),
    match: async req => cache.get(req.url)?.clone(),
  }};
  const upstream = t.mock.method(globalThis, "fetch", async raw => {
    const url = new URL(raw);
    assert.equal(url.searchParams.get("devpassword"), env.SCREENSCRAPER_DEV_PASSWORD);
    if (url.pathname.endsWith("/systemesListe.php")) {
      return Response.json({response:{systemes:[{id:"3", noms:{nom_us:"Nintendo Entertainment System"}}]}});
    }
    assert.equal(url.pathname,"/api2/jeuInfos.php");
    assert.equal(url.searchParams.get("systemeid"),"3");
    assert.equal(url.searchParams.get("sha1"),"a".repeat(40));
    return Response.json({response:{jeu:{
      id:"42", noms:[{region:"us",text:"Example"}], dates:[{region:"us",text:"1987-05-01"}],
      synopsis:[{langue:"fr",text:"Jeu"},{langue:"es",text:"Juego"}],
      medias:[{type:"box-2D", url:"https://example.org/art?devpassword=test-password"}],
    }}});
  });
  const result = await (await query()).json();
  assert.equal(result.title,"Example");
  assert.equal(result.description,"Juego");
  assert.equal(result.releaseYear,1987);
  assert.equal(result.boxArtUrl,null);
  assert.equal((await query()).status,200);
  assert.equal((await query({"X-Signature":""})).status,401);
  assert.equal(upstream.mock.callCount(),2);
});
