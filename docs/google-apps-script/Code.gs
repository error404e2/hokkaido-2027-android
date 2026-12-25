/**
 * 北海道 2027 记账 Webhook（Google Apps Script）
 *
 * 部署步骤：
 * 1. 打开你的谷歌预算表格 → 顶部菜单「扩展程序」→「Apps Script」
 * 2. 清空原有代码，完整粘贴本文件并保存（可修改下方 SECRET_TOKEN 为自己的密钥）
 * 3. 右上角「部署」→「新建部署」→ 类型选「网页应用」：
 *    - 执行身份：我（你本人）
 *    - 谁可以访问：所有人（Anyone）
 * 4. 授权后复制生成的 https://script.google.com/macros/s/.../exec 链接，
 *    填入 App「工具 → 旅行记账 → 配置」即可。
 *
 * 注意：脚本严格只写入「工作表1」的 A–I 列，绝不触碰右侧 J–N 列的实时汇率看板！
 */

const SHEET_NAME = "工作表1";
const SECRET_TOKEN = "hokkaido2027";
const DEDUP_PROP_KEY = "PUSHED_IDS";
const MAX_DEDUP_IDS = 200;

function jsonResponse(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

function findNextRowInColA(sheet) {
  const maxRows = Math.max(sheet.getLastRow(), 1);
  const colA = sheet.getRange(1, 1, maxRows, 1).getValues();
  let lastNonEmpty = 1;
  for (let i = colA.length - 1; i >= 0; i--) {
    const v = colA[i][0];
    if (v !== "" && v !== null && String(v).trim() !== "") {
      lastNonEmpty = i + 1;
      break;
    }
  }
  return Math.max(lastNonEmpty + 1, 2);
}

function loadDedupIds() {
  try {
    const raw = PropertiesService.getScriptProperties().getProperty(DEDUP_PROP_KEY);
    if (!raw) return [];
    const arr = JSON.parse(raw);
    return Array.isArray(arr) ? arr : [];
  } catch (err) {
    return [];
  }
}

function saveDedupId(id, ids) {
  ids.push(id);
  const trimmed = ids.length > MAX_DEDUP_IDS ? ids.slice(ids.length - MAX_DEDUP_IDS) : ids;
  PropertiesService.getScriptProperties().setProperty(DEDUP_PROP_KEY, JSON.stringify(trimmed));
}

function doGet(e) {
  const params = (e && e.parameter) || {};
  if (params.token !== SECRET_TOKEN) {
    return jsonResponse({ ok: false, error: "unauthorized" });
  }
  const sheet = SpreadsheetApp.getActiveSpreadsheet().getSheetByName(SHEET_NAME);
  if (!sheet) {
    return jsonResponse({ ok: false, error: "sheet_not_found: " + SHEET_NAME });
  }
  const nextRow = findNextRowInColA(sheet);
  return jsonResponse({
    ok: true,
    sheet: SHEET_NAME,
    lastRow: nextRow - 1,
  });
}

function doPost(e) {
  const lock = LockService.getScriptLock();
  lock.waitLock(15000);
  try {
    const raw = (e && e.postData && e.postData.contents) ? e.postData.contents : "{}";
    const data = JSON.parse(raw);
    if (data.token !== SECRET_TOKEN) {
      return jsonResponse({ ok: false, error: "unauthorized" });
    }
    const sheet = SpreadsheetApp.getActiveSpreadsheet().getSheetByName(SHEET_NAME);
    if (!sheet) {
      return jsonResponse({ ok: false, error: "sheet_not_found: " + SHEET_NAME });
    }

    const reqId = String(data.id || "").trim();
    const dedupIds = loadDedupIds();
    if (reqId && dedupIds.indexOf(reqId) !== -1) {
      return jsonResponse({ ok: true, duplicate: true, row: -1 });
    }

    const targetRow = findNextRowInColA(sheet);
    const rowValues = [
      String(data.name || ""),
      String(data.date || ""),
      String(data.payer || ""),
      data.cny !== undefined && data.cny !== null ? data.cny : "",
      data.hkd !== undefined && data.hkd !== null ? data.hkd : "无",
      data.jpy !== undefined && data.jpy !== null ? data.jpy : "无",
      data.cashback !== undefined && data.cashback !== null ? data.cashback : 0,
      data.perPerson !== undefined && data.perPerson !== null ? data.perPerson : "无",
      String(data.status || "待结"),
    ];

    sheet.getRange(targetRow, 1, 1, 9).setValues([rowValues]);
    sheet.getRange(targetRow, 2).setNumberFormat("yyyy/m/d");

    if (reqId) {
      saveDedupId(reqId, dedupIds);
    }

    return jsonResponse({ ok: true, duplicate: false, row: targetRow });
  } catch (err) {
    return jsonResponse({ ok: false, error: String(err && err.message ? err.message : err) });
  } finally {
    lock.releaseLock();
  }
}
