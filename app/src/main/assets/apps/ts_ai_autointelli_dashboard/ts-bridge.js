(function(){
  var pending = {}, n = 0;
  window.TSAgent = {
    /** Asks TS Agent's main AI (the owner's own API setting). Returns a Promise of the answer text. */
    ask: function(prompt){
      return new Promise(function(resolve, reject){
        var id = 'r' + (++n) + '_' + Date.now();
        pending[id] = {ok: resolve, err: reject};
        try { window.TSAgentBridge.ask(String(prompt || ''), id); }
        catch(e){ delete pending[id]; reject(e); }
      });
    },
    _done: function(id, text, failed){
      var p = pending[id]; if(!p) return; delete pending[id];
      failed ? p.err(text) : p.ok(text);
    }
  };

  // Apps built on the Lumi engine expose AG.setChat: connect it to TS Agent's main AI when it exists.
  (function connectChat(tries){
    var AGo = window.AG;
    if (AGo && typeof AGo.setChat === "function") {
      AGo.setChat(function(msgs){
        var sys = ""; var convo = [];
        (msgs || []).forEach(function(m){
          if (m.role === "system") sys += m.content + "\n";
          else convo.push((m.role === "user" ? "User: " : "Assistant: ") + m.content);
        });
        return window.TSAgent.ask(sys + "\n" + convo.join("\n") + "\nAssistant:");
      });
      return;
    }
    if (tries < 50) setTimeout(function(){ connectChat(tries + 1); }, 100);
  })(0);
})();
