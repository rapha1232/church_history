/* Android app, first start on its new origin: take back what assets/migrate.html copied from the old one (Migrate.kt).
   Runs before every other script, so they all see the reader's data. A key already here is kept; a file is deleted only
   once its contents are stored, so an interrupted copy is finished next start. */
(function(){
  var A = window.HCCApp, n;
  if(!A || !A.migrateNames || location.protocol !== "https:") return;
  try{ n = JSON.parse(A.migrateNames() || "[]"); }catch(e){ return; }
  if(!n.length) return;
  if(n.indexOf("ls.json") >= 0) try{
    var o = JSON.parse(A.migrateGet("ls.json") || "{}");
    Object.keys(o).forEach(function(k){ if(localStorage.getItem(k) == null) localStorage.setItem(k, o[k]); });
    A.migrateDrop("ls.json");
  }catch(e){}
  var eds = n.filter(function(x){ return /^ed-/.test(x); });
  if(!eds.length) return;
  var r = indexedDB.open("hcc-editions", 1);
  r.onupgradeneeded = function(){ r.result.createObjectStore("eds"); };
  r.onsuccess = function(){
    eds.forEach(function(f){
      try{
        var x = JSON.parse(A.migrateGet(f) || "null"); if(!x || !x.id) return A.migrateDrop(f);
        var t = r.result.transaction("eds", "readwrite"), s = t.objectStore("eds"), g = s.get(x.id);
        g.onsuccess = function(){ if(!g.result) s.put(x, x.id); };
        t.oncomplete = function(){ A.migrateDrop(f); };
      }catch(e){}
    });
  };
})();
