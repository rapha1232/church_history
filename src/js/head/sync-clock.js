/* Sync clock: remembers when each of the reader's own settings and notes last changed (hcc.sync.t), so that two
   copies of the app's data can be merged key by key, the newer one winning (js/sync.js). It wraps localStorage's
   setItem and removeItem, so it runs before any other script. Nothing here leaves the device. */
(function(){ try{
  var S = Storage.prototype, set = S.setItem, rem = S.removeItem, K = "hcc.sync.t", T = null, tm = 0;
  function mine(k){ return (k.indexOf("hcc.") === 0 || k === "theme" || k === "marks" || k === "hcc-rscale") && k.indexOf("hcc.sync") !== 0 && k !== "hcc.useds" && k !== "hcc.restored"; }
  function load(){ if(!T){ try{ T = JSON.parse(localStorage.getItem(K) || "{}") || {}; }catch(e){ T = {}; } } return T; }
  function flush(){ clearTimeout(tm); if(T) try{ set.call(localStorage, K, JSON.stringify(T)); }catch(e){} }
  function mark(st, k){ k = String(k); if(st !== localStorage || !mine(k)) return; load()[k] = Date.now(); clearTimeout(tm); tm = setTimeout(function(){ flush(); try{ dispatchEvent(new Event("hcc:changed")); }catch(e){} }, 400); }
  function full(e){ if(e && (e.name === "QuotaExceededError" || e.name === "NS_ERROR_DOM_QUOTA_REACHED" || e.code === 22 || e.code === 1014)) try{ dispatchEvent(new Event("hcc:storage-full")); }catch(x){} }
  S.setItem = function(k, v){ var old = this.getItem(k); try{ set.apply(this, arguments); }catch(e){ full(e); throw e; } if(old !== String(v)) mark(this, k); };
  S.removeItem = function(k){ var had = this.getItem(k) != null; rem.apply(this, arguments); if(had) mark(this, k); };
  window.HCCSyncClock = {times: load, flush: flush, mine: mine, setRaw: function(k, v, t){ try{ set.call(localStorage, k, v); }catch(e){ full(e); throw e; } load()[k] = t; }, removeRaw: function(k, t){ rem.call(localStorage, k); load()[k] = t; }};
  addEventListener("pagehide", flush);
}catch(e){} })();
