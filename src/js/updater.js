/* The app's own update screen (Android app only). The native side (Updater.kt) checks GitHub for a newer
   release and calls window.HCCUpdate({state, ...}); this draws the offer, the download with its progress, and
   any error, in the app's own sheet. Only the last step, the install confirmation, is Android's own screen.
   States: available, allow, progress, installing, aborted, cancelled, failed, key, latest, offline, store. */
(function(){
"use strict";
var APP = window.HCCApp && window.HCCApp.isApp ? window.HCCApp : null;
function has(f){ try{ return !!(APP && typeof APP[f] === "function"); }catch(e){ return false; } }
if(!has("updateStart")) return;
function t(s){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(s) : s; }
function esc(s){ return String(s == null ? "" : s).replace(/[&<>"]/g, function(c){ return {"&":"&amp;","<":"&lt;",">":"&gt;","\"":"&quot;"}[c]; }); }
function mb(n){ return (n / 1048576).toLocaleString(lang(), {maximumFractionDigits: 1, minimumFractionDigits: 1}); }
function lang(){ var l = window.HCCSettings && HCCSettings.lang ? HCCSettings.lang() : "en"; return l === "ar" ? "ar-SY-u-nu-latn" : l; }
function toast(s){ if(window.HCCToast) HCCToast(t(s), {ms: 5000}); }

var box = null, offer = null, waitAllow = false;

function close(){
  if(!box) return;
  box.remove(); box = null; document.body.classList.remove("ed21-modal"); document.removeEventListener("keydown", key, true);
}
function key(e){ if(e.key === "Escape" && box && !box.querySelector("[data-up=cancel]") && !box.querySelector(".upd-wait")){ e.stopPropagation(); later(); } }
function later(){ try{ APP.updateLater(); }catch(e){} close(); }

/* the sheet: title, body, buttons; kept open and redrawn as the state changes */
function sheet(title, body, buttons, dismiss){
  if(!box){
    box = document.createElement("div"); box.className = "ed21-dlg upd";
    box.innerHTML = '<div class="ed21-scrim"></div><div class="ed21-panel" role="dialog" aria-modal="true" aria-labelledby="updH" aria-describedby="updB"></div>';
    document.body.appendChild(box); document.body.classList.add("ed21-modal");
    document.addEventListener("keydown", key, true);
    box.addEventListener("click", function(e){
      var b = e.target.closest("[data-up]"); if(!b) return;
      var d = b.dataset.up;
      if(d === "go"){ APP.updateStart(); }
      else if(d === "later"){ later(); }
      else if(d === "skip"){ try{ APP.updateSkip(offer && offer.tag || ""); }catch(err){} close(); }
      else if(d === "cancel"){ APP.updateCancel(); }
      else if(d === "allow"){ waitAllow = true; APP.updateAllow(); }
      else if(d === "install"){ APP.updateInstall(); }
      else if(d === "close"){ close(); }
    });
  }
  var panel = box.querySelector(".ed21-panel"), focused = panel.contains(document.activeElement);
  box.querySelector(".ed21-scrim").toggleAttribute("data-dx", !!dismiss);
  panel.innerHTML = '<div class="ed21-body"><p class="upd-k">' + esc(t("App update")) + '</p><h3 id="updH">' + esc(title) + '</h3><div id="updB">' + body + '</div></div>' +
    '<div class="ed21-dact">' + buttons.map(function(b){ return '<button type="button" class="btn-sm' + (b[2] ? " pri" : "") + '" data-up="' + b[0] + '">' + esc(t(b[1])) + '</button>'; }).join("") + '</div>';
  if(dismiss) box.querySelector(".ed21-scrim").onclick = later; else box.querySelector(".ed21-scrim").onclick = null;
  var first = panel.querySelector(".btn-sm.pri") || panel.querySelector(".btn-sm");
  if(first && !focused) setTimeout(function(){ try{ first.focus(); }catch(e){} }, 30);
  else if(first && focused) try{ first.focus(); }catch(e){}
}

function title(){ return t("Version %s is available").replace("%s", String(offer && offer.name || "").replace(/^v(?=\d)/i, "")); }
function bar(got, len){
  var pct = len > 0 ? Math.min(100, Math.round(100 * got / len)) : 0;
  return '<div class="upd-bar' + (len > 0 ? "" : " upd-ind") + '" role="progressbar" aria-valuemin="0" aria-valuemax="100"' + (len > 0 ? ' aria-valuenow="' + pct + '"' : '') + ' aria-label="' + esc(t("Download progress")) + '"><i style="width:' + (len > 0 ? pct : 30) + '%"></i></div>' +
    '<p class="upd-n">' + (len > 0 ? esc(t("%1 of %2 MB").replace("%1", mb(got)).replace("%2", mb(len))) + ' · ' + pct + '%' : esc(t("Downloading…"))) + '</p>';
}

window.HCCUpdate = function(ev){
  if(!ev || !ev.state) return;
  var s = ev.state;
  if(s === "latest"){ toast(t("You have the latest version (%s).").replace("%s", ev.current || "")); return; }
  if(s === "offline"){ toast("Could not check for updates. Are you online?"); return; }
  if(s === "store"){ toast("Your app store keeps this app up to date."); return; }
  if(s === "available"){
    if(box && offer && offer.tag === ev.tag) return;   /* already shown */
    offer = ev;
    var notes = String(ev.notes || "").split("\n").map(function(x){ return x.replace(/^[-*#\s]+/, "").trim(); }).filter(Boolean);
    sheet(title(),
      '<p>' + esc(t("You have version %s. Your reading, notes and settings are kept.").replace("%s", ev.current || "")) + '</p>' +
      (ev.size > 0 ? '<p class="upd-n">' + esc(t("Download size: %s MB").replace("%s", mb(ev.size))) + '</p>' : '') +
      (notes.length ? '<p class="upd-k2">' + esc(t("What is new")) + '</p><ul class="upd-notes" lang="en">' + notes.map(function(x){ return '<li>' + esc(x) + '</li>'; }).join("") + '</ul>' : ''),
      (ev.auto ? [["skip", "Skip this version"]] : []).concat([["later", "Later"], ["go", "Update", 1]]), true);
    return;
  }
  if(!offer && s !== "key" && s !== "failed") return;
  if(s === "allow"){
    sheet(title(), '<p>' + esc(t("To install updates, Android needs your permission for Church History to install apps. Turn on “Allow from this source”, then come back: the download starts on its own.")) + '</p>',
      [["later", "Later"], ["allow", "Open Android settings", 1]], true);
  } else if(s === "progress"){
    var b = box && box.querySelector(".upd-bar");
    if(b && box.querySelector("[data-up=cancel]")){   /* update in place, so screen readers are not flooded */
      var pct = ev.len > 0 ? Math.min(100, Math.round(100 * ev.got / ev.len)) : 0;
      b.querySelector("i").style.width = (ev.len > 0 ? pct : 30) + "%"; if(ev.len > 0) b.setAttribute("aria-valuenow", pct);
      var n = box.querySelector(".upd-n"); if(n && ev.len > 0) n.textContent = t("%1 of %2 MB").replace("%1", mb(ev.got)).replace("%2", mb(ev.len)) + " · " + pct + "%";
      return;
    }
    sheet(t("Downloading the update"), '<p>' + esc(title()) + '</p>' + bar(ev.got || 0, ev.len || 0), [["cancel", "Cancel"]], false);
  } else if(s === "installing"){
    sheet(t("Ready to install"), '<p class="upd-wait">' + esc(t("Android will now ask you to confirm the update. The app closes and reopens on the new version.")) + '</p>' + bar(1, 1), [], false);
  } else if(s === "aborted"){
    sheet(t("Ready to install"), '<p>' + esc(t("The update is downloaded. Install it when you are ready.")) + '</p>', [["later", "Later"], ["install", "Install", 1]], true);
  } else if(s === "cancelled"){
    close(); toast("Download cancelled.");
  } else if(s === "key"){
    sheet(t("This update cannot be installed"), '<p>' + esc(t("This update was signed with a different key and cannot replace the installed app.")) + '</p>', [["close", "Close", 1]], true);
  } else if(s === "failed"){
    sheet(t("The update did not finish"), '<p>' + esc(t("The download or the install did not finish. Check your connection and try again.")) + '</p>',
      offer ? [["later", "Later"], ["go", "Try again", 1]] : [["close", "Close", 1]], true);
  }
};

/* coming back from Android's settings after allowing installs: carry on */
document.addEventListener("visibilitychange", function(){
  if(document.visibilityState === "visible" && waitAllow){ waitAllow = false; try{ APP.updateStart(); }catch(e){} }
});
/* an offer made before the page was ready */
function poll(){ try{ var j = APP.updatePoll(); if(j) window.HCCUpdate(JSON.parse(j)); }catch(e){} }
if(document.readyState === "loading") document.addEventListener("DOMContentLoaded", function(){ setTimeout(poll, 1500); }); else setTimeout(poll, 1500);
})();
