/* Local data store (localStorage). Everything the dashboard shows is backed by this. */
(function () {
  const KEY = "agx_v2";
  const DEFAULTS = {
    name: "Operator",
    tasks: [],
    memories: [],
    docs: [],
    workflows: [],
    convos: [],
    tools: { device: true, agent: true, chat: true, note: true, remind: true, csv: true, wait: true },
    agents: { coding: true, research: true, memory: true, browser: true, task: true, system: true },
    settings: { lang: "bn-BD", rate: 1, speak: true, provider: "" },
  };
  let data;
  try {
    data = Object.assign({}, JSON.parse(JSON.stringify(DEFAULTS)), JSON.parse(localStorage.getItem(KEY) || "{}"));
  } catch (e) {
    data = JSON.parse(JSON.stringify(DEFAULTS));
  }
  data.tools = Object.assign({}, DEFAULTS.tools, data.tools || {});
  data.agents = Object.assign({}, DEFAULTS.agents, data.agents || {});
  data.settings = Object.assign({}, DEFAULTS.settings, data.settings || {});

  window.STORE = {
    data,
    save() {
      try { localStorage.setItem(KEY, JSON.stringify(data)); } catch (e) {}
    },
    uid() {
      return Date.now().toString(36) + Math.random().toString(36).slice(2, 7);
    },
    clear() {
      try { localStorage.removeItem(KEY); } catch (e) {}
    },
  };
})();
