/*
  Talk with the agent: tap the neural brain to open a live conversation.
  - Text or voice input (speech recognition when the device supports it)
  - Spoken replies (speech synthesis)
  - Agent commands (open / tap / type / agent: ...) run from the chat
  - Free conversation uses AG.setChat(fn) once the cloud AI is connected
*/
(function () {
  const AG = window.AG;
  const $ = (id) => document.getElementById(id);
  const overlay = $("talk"), msgs = $("tmsgs"), input = $("tinput");
  const sendB = $("tsend"), micB = $("tmic"), spkB = $("tspk"), closeB = $("tclose");
  const wave = $("twave"), stateEl = $("tstate"), brain = $("brain");
  const scene = document.querySelector(".scene");

  const SYSTEM = "তুমি একটি এআই অটোমেশন এজেন্ট। ব্যবহারকারীর সাথে সংক্ষেপে, বন্ধুত্বপূর্ণভাবে বাংলায় কথা বলো। " +
                 "অ্যাপ খোলা, স্ক্রিনে কাজ করা ইত্যাদি বলা হলে কী করবে তা ধাপে ধাপে জানাও।";
  const history = [];
  let speakOn = true, listening = false, rec = null;
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition;

  AG.setChat = (fn) => { AG.provider.chat = fn; };
  AG.provider.chat = async () => { throw new Error("এআই সংযোগ এখনো যুক্ত হয়নি"); };

  function bubble(text, kind) {
    const d = document.createElement("div");
    d.className = "bubble " + kind;
    if (kind.indexOf("typing") >= 0) {
      d.innerHTML = "<span></span><span></span><span></span>";
    } else {
      d.textContent = text;
    }
    msgs.appendChild(d);
    msgs.scrollTop = msgs.scrollHeight;
    return d;
  }

  function speak(text) {
    if (!speakOn || !("speechSynthesis" in window)) return;
    speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    u.lang = "bn-BD";
    u.rate = 1;
    speechSynthesis.speak(u);
  }

  async function reply(text) {
    bubble(text, "ai");
    let shown = false;
    try {
      const AT = nativeAT();
      if (AT && AT.overlayReply) shown = !!(await AT.overlayReply({ text })).shown;
    } catch (e) {}
    if (!shown) speak(text);
  }

  function nativeAT() {
    return window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.AgentAccess;
  }

  async function send(raw) {
    const text = (raw || "").trim();
    if (!text) return;
    input.value = "";
    bubble(text, "user");

    const task = AG.parse(text);
    if (task.type !== "ai") {
      AG.enqueue(task);
      reply("কাজটি শুরু করলাম: " + task.title + ". টাইমলাইনে ধাপগুলো দেখতে পারবেন।");
      return;
    }

    history.push({ role: "user", content: text });
    stateEl.textContent = "ভাবছি…";
    const typing = bubble("", "ai typing");
    try {
      const out = await AG.provider.chat([{ role: "system", content: SYSTEM }].concat(history.slice(-12)));
      typing.remove();
      history.push({ role: "assistant", content: out });
      reply(out);
    } catch (e) {
      typing.remove();
      reply(e.message + ". এখনও কমান্ড দিতে পারেন, যেমন: open YouTube বা note: আজকের কাজ");
    } finally {
      stateEl.textContent = "প্রস্তুত";
    }
  }

  function startListen() {
    if (!SR) {
      reply("এই ডিভাইসে ভয়েস ইনপুট পাওয়া যাচ্ছে না। লিখে কথা বলুন।");
      return;
    }
    rec = new SR();
    rec.lang = "bn-BD";
    rec.interimResults = true;
    rec.continuous = false;
    rec.onresult = (e) => {
      input.value = Array.from(e.results).map((r) => r[0].transcript).join(" ");
    };
    rec.onerror = () => stopListen();
    rec.onend = () => {
      const had = input.value.trim();
      stopListen();
      if (had) send(had);
    };
    try {
      rec.start();
    } catch (e) {
      reply("ভয়েস শুরু করা যায়নি।");
      return;
    }
    listening = true;
    micB.classList.add("on");
    wave.classList.add("on");
    stateEl.textContent = "শুনছি…";
  }

  function stopListen() {
    listening = false;
    micB.classList.remove("on");
    wave.classList.remove("on");
    stateEl.textContent = "প্রস্তুত";
    try { if (rec) rec.stop(); } catch (e) {}
  }

  function open() {
    overlay.hidden = false;
    scene.classList.add("talking");
    if (!history.length && !msgs.children.length) {
      reply("বলুন, আমি কী করতে পারি? কথা বলতে পারেন, লিখতে পারেন, বা অ্যাপে কাজ করতে বলতে পারেন।");
    }
    setTimeout(() => input.focus(), 250);
  }

  function close() {
    stopListen();
    if ("speechSynthesis" in window) speechSynthesis.cancel();
    overlay.hidden = true;
    scene.classList.remove("talking");
  }

  // icons
  $("torb").innerHTML = AG.icon("cpu");
  closeB.innerHTML = AG.icon("x");
  micB.innerHTML = AG.icon("mic");
  sendB.innerHTML = AG.icon("send");
  spkB.innerHTML = AG.icon("volume");

  // ----- native bridge: floating orb + messages from outside the app -----
  const AT = nativeAT();
  const ovl = $("tovl");
  ovl.innerHTML = AG.icon("eye");
  async function refreshOverlay() {
    if (!AT || !AT.overlayStatus) { ovl.style.display = "none"; return; }
    try {
      const st = await AT.overlayStatus();
      ovl.classList.toggle("on", !!st.granted);
      if (st.granted) AT.showOrb();
    } catch (e) {}
  }
  ovl.addEventListener("click", async () => {
    if (!AT || !AT.overlayStatus) return;
    const st = await AT.overlayStatus();
    if (!st.granted) {
      AT.requestOverlay();
      reply("অ্যাপের বাইরে কথা বলতে ওভারলে অনুমতি দিন। তারপর আবার এই বোতামে চাপ দিন।");
    } else {
      AT.showOrb();
      reply("ভাসমান এজেন্ট চালু হলো। অ্যাপের বাইরে থেকেও কথা বলতে পারবেন।");
    }
  });
  if (AT && AT.addListener) AT.addListener("overlayMessage", (d) => { if (d && d.text) send(d.text); });
  document.addEventListener("visibilitychange", () => {
    if (AT && AT.setOrbVisible) AT.setOrbVisible({ visible: !document.hidden }).catch(() => {});
  });
  refreshOverlay();

  // events
  brain.addEventListener("click", open);
  closeB.addEventListener("click", close);
  sendB.addEventListener("click", () => send(input.value));
  input.addEventListener("keydown", (e) => { if (e.key === "Enter") send(input.value); });
  micB.addEventListener("click", () => (listening ? stopListen() : startListen()));
  spkB.addEventListener("click", () => {
    speakOn = !speakOn;
    spkB.classList.toggle("on", speakOn);
    spkB.innerHTML = AG.icon(speakOn ? "volume" : "mute");
    if (!speakOn && "speechSynthesis" in window) speechSynthesis.cancel();
  });
  overlay.addEventListener("click", (e) => { if (e.target === overlay) close(); });
  spkB.classList.add("on");
  if (!SR) micB.style.opacity = "0.5";
})();
