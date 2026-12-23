import { createHmac } from "node:crypto";

const id = process.argv[2];
if (!/^[A-Za-z0-9+/]{43}=$/.test(id) || !process.env.APP_TOKEN) {
  throw new Error("Provide an installation ID and set APP_TOKEN in the environment");
}
console.log(createHmac("sha256", process.env.APP_TOKEN).update("metadata-v1:" + id).digest("base64"));
