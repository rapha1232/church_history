/* Today (the home page, #home or #today): the reader's day first, then the story.
   docs/product-audit/11-information-architecture.md §2 orders Today as:
     greeting and date → Continue → Today in the Church (season, feast, fast, readings) → Pray now →
     From the history (verse, on this day, quote) → shortcuts → the Series shelves → about this edition.
   The blocks are made by several scripts at different times; css/today.css puts them in that order (flex order on
   phones, grid order on wide screens). This script shows the one-time t("What moved") note (P1-08). */
(function(){
"use strict";
function get(k,d){ try{ var v = localStorage.getItem(k); return v ? JSON.parse(v) : d; }catch(e){ return d; } }
function put(k,v){ try{ localStorage.setItem(k, JSON.stringify(v)); }catch(e){} }

/* one-time note for readers who knew the old tabs */
function whatMoved(){
  if(get("hcc.ia2", false)) return;
  if(!get("hcc.onb", false)){ put("hcc.ia2", true); return; }   /* new readers never saw the old tabs */
  put("hcc.ia2", true);
  if(!window.HCCToast) return;
  var t = function(x){ return window.HCCSettings && HCCSettings.t ? HCCSettings.t(x) : x; };
  HCCToast(t("The tabs have changed: Today, Bible, Pray, Library and You."), {action: t("What moved"), ms: 9000, run: function(){
    if(window.HCCAsk) HCCAsk({title: t("What moved"), text: t("Every page is still here, at the same address."), list: [
      t("Home is now Today: your day first, then the story."),
      t("The Series is the first shelf of Library."),
      t("Prayers have their own tab, Pray, with the calendar."),
      t("Studies, the notebook, plans, bookmarks and Settings are under You.")
    ], ok: t("Got it"), cancel: false}, function(){});
  }});
}
setTimeout(whatMoved, 1500);
})();
