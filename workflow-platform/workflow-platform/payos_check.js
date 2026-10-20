const crypto = require('crypto');

const KEY_HEX = "f153db8adfb814f0799faefbf0decde44fb492f188521b5516c2f19d75e26f7d";
const TARGET  = "faa196cc920b43db915beb0183a79c9f928873ef05dc9380559e1721805e83b3";

const LOG_CANONICAL = "accountNumber=6513607292&amount=2000&code=00&counterAccountBankId=&counterAccountBankName=&counterAccountName=null&counterAccountNumber=0&currency=VND&desc=success&description=CSBY9TM7KR7 TT ORDMVH4EEJN73579E&orderCode=17925271813235&paymentLinkId=f6b0e7509d5849cd9323dfe3ff9b513e&reference=b2a2a668-8e83-488c-9669-ee6baeebb947&transactionDateTime=2026-10-21 03:13:20&virtualAccountName=&virtualAccountNumber=V3CAS6513607292";
const LOG_EXPECTED  = "69ab88470ac453e39f07fce423783643c957fd3780ccb6fb38eb00c73c48f7db";

const RAW_BODY = '{"code":"00","desc":"success","success":true,"data":{"accountNumber":"6513607292","amount":2000,"description":"CSBY9TM7KR7 TT ORDMVH4EEJN73579E","reference":"b2a2a668-8e83-488c-9669-ee6baeebb947","transactionDateTime":"2026-10-21 03:13:20","virtualAccountNumber":"V3CAS6513607292","counterAccountBankId":"","counterAccountBankName":"","counterAccountName":null,"counterAccountNumber":"0","virtualAccountName":"","currency":"VND","orderCode":17925271813235,"paymentLinkId":"f6b0e7509d5849cd9323dfe3ff9b513e","code":"00","desc":"success"},"signature":"faa196cc920b43db915beb0183a79c9f928873ef05dc9380559e1721805e83b3"}';
const root = JSON.parse(RAW_BODY);
const DATA = root.data;

const KEYS = {
  "utf8(64)":   Buffer.from(KEY_HEX, "utf8"),
  "hexdec(32)": Buffer.from(KEY_HEX, "hex"),
};

function hmac(keyBuf, msg) {
  return crypto.createHmac('sha256', keyBuf).update(msg, 'utf8').digest('hex');
}

function encode(v, enc) {
  if (enc === "raw") return v;
  if (enc === "urlencode_plus") return encodeURIComponent(v).replace(/%20/g, "+");
  if (enc === "urlencode_pct")  return encodeURIComponent(v);
  return v;
}

function buildKV(data, nullRepr, emptyH, enc) {
  const items = [];
  for (const [k, v] of Object.entries(data)) {
    if (v === null) {
      if (nullRepr === "SKIP") continue;
      items.push([k, nullRepr]);
    } else if (v === "") {
      if (emptyH === "skip") continue;
      else if (emptyH === "empty") items.push([k, ""]);
      else if (emptyH === "null") items.push([k, "null"]);
    } else {
      items.push([k, String(v)]);
    }
  }
  items.sort((a, b) => a[0] < b[0] ? -1 : a[0] > b[0] ? 1 : 0);
  return items.map(([k, v]) => k + "=" + encode(v, enc)).join("&");
}

console.log("============================================================");
console.log("PHASE 1: Kiem tra key trong DB co khop key ban paste khong");
console.log("============================================================");
console.log();

let keyOk = false;
for (const [kName, kB] of Object.entries(KEYS)) {
  const computed = hmac(kB, LOG_CANONICAL);
  const match = computed === LOG_EXPECTED;
  console.log("  " + kName.padEnd(12) + " -> " + computed + "  " + (match ? "OK - KHOP" : ""));
  if (match) keyOk = true;
}
console.log("  Java expected -> " + LOG_EXPECTED);
console.log();
console.log(keyOk
  ? "KEY TRONG DB = key ban paste. Bug nam o CANONICAL VARIANT."
  : "KEY TRONG DB KHAC key ban paste. Phai ROTATE LAI tu terminal.");
console.log();

console.log("============================================================");
console.log("PHASE 2: Brute-force canonical variant");
console.log("============================================================");
console.log();

const NR = ["SKIP", "", "null", "undefined"];
const EH = ["skip", "empty", "null", "undefined"];
const ENC = ["raw", "urlencode_plus", "urlencode_pct"];
let found = 0;

for (const nr of NR) for (const eh of EH) for (const enc of ENC) {
  try {
    const canonical = buildKV(DATA, nr, eh, enc);
    for (const [kName, kB] of Object.entries(KEYS)) {
      if (hmac(kB, canonical) === TARGET) {
        found++;
        console.log("MATCH: null=" + JSON.stringify(nr) + " empty=" + eh + " enc=" + enc + " key=" + kName);
        console.log("   canonical: " + canonical);
        console.log();
      }
    }
  } catch (e) {}
}

if (found === 0) {
  console.log("KHONG variant nao match signature " + TARGET);
  console.log();
  if (!keyOk) {
    console.log("-> Key trong DB sai (Phase 1 da confirm).");
    console.log("-> Rotate lai tu terminal.");
  } else {
    console.log("-> Key dung, canonical variant la. Gui output cho AI.");
  }
} else {
  console.log("Tim duoc " + found + " variant match. Ap dung fix theo variant dau tien.");
}