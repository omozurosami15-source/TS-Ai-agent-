/* 3D effects for the command center: rotating AI globe, 3D memory network, 3D sound bars, UI load. */
(function () {
  const M = window.M3;
  const TAU = Math.PI * 2;

  function globe(id) {
    const c = document.getElementById(id);
    if (!c) return;
    const sc = M.create(c, { zoom: 0.36, camZ: 3.0 });
    const s = M.icosphere(2);
    const spin = [0, 0.2, 0], rot = [0.25, 0, 0];
    sc.add({ type: "mesh", v: s.v, f: s.f, color: [60, 240, 190], alpha: 0.14, rim: true, emissive: 0.25, spin, rot });
    sc.add({ type: "lines", loops: M.sphereLoops(12), color: [63, 245, 224], alpha: 0.32, width: 1, spin, rot });
    sc.add({ type: "points", p: s.v, color: [205, 251, 245], size: 1.7, alpha: 0.85, glow: true, spin, rot });
    const rings = [
      { rot: [1.2, 0, 0], spin: [0, 0.6, 0], scale: 1.25, col: [63, 245, 224] },
      { rot: [0.3, 0.9, 0.2], spin: [0, -0.9, 0], scale: 1.12, col: [168, 85, 247] },
      { rot: [1.45, 0.4, 0.6], spin: [0.3, 0.4, 0], scale: 1.38, col: [63, 245, 224] },
    ].map((r) => sc.add({ type: "lines", loops: [M.circle(140)], color: r.col, alpha: 0.7, width: 1.1, glow: true,
      rot: r.rot, spin: r.spin, scale: [r.scale, r.scale, r.scale] }));
    const travel = [];
    for (let i = 0; i < 3; i++) travel.push([0, 0, 0]);
    const dotsObj = sc.add({ type: "points", p: travel, color: [63, 245, 224], size: 3.2, alpha: 1, glow: true });
    sc.onFrame = (t) => {
      rings.forEach((r, k) => {
        const a = t * (0.9 + k * 0.4) + k * 2.1;
        const R = 1.25 + 0.13 * k;
        travel[k] = [Math.cos(a) * R, 0, Math.sin(a) * R];
      });
      dotsObj.p = travel;
    };
    sc.start();
  }

  // 3D memory network: memories as nodes on a sphere shell, shared tags as links
  let net = null;
  function memGraph(id) {
    const c = document.getElementById(id);
    if (!c) return { update() {} };
    const sc = M.create(c, { zoom: 0.36, camZ: 3.0 });
    const spin = [0, 0.25, 0], rot = [0.3, 0, 0];
    const nodesObj = sc.add({ type: "points", p: [], color: [168, 85, 247], size: 3, alpha: 0.95, glow: true, spin, rot });
    const linksObj = sc.add({ type: "lines", loops: [], closed: false, color: [63, 245, 224], alpha: 0.35, width: 1, glow: true, spin, rot });
    sc.add({ type: "lines", loops: M.sphereLoops(6), color: [63, 245, 224], alpha: 0.1, width: 0.8, spin, rot });
    sc.onFrame = () => {};
    sc.start();
    let lastKey = "";
    function update(items) {
      const arr = items.slice(0, 40);
      const key = arr.map((m) => m.id).join(",");
      if (key === lastKey) return;
      lastKey = key;
      const n = arr.length;
      const pos = arr.map((_, i) => {
        const y = 1 - (2 * (i + 0.5)) / Math.max(1, n), r = Math.sqrt(Math.max(0, 1 - y * y));
        const th = i * 2.399;
        return [Math.cos(th) * r * 0.95, y * 0.95, Math.sin(th) * r * 0.95];
      });
      const edges = [];
      for (let i = 0; i < n; i++) {
        for (let j = i + 1; j < n; j++) {
          if ((arr[i].tags || []).some((w) => (arr[j].tags || []).indexOf(w) >= 0)) edges.push([pos[i], pos[j]]);
        }
      }
      nodesObj.p = pos;
      linksObj.loops = edges;
    }
    net = { update };
    return net;
  }

  // 3D sound bars for the voice panels
  let waveOn = false, amp = 0;
  function wave(id) {
    const c = document.getElementById(id);
    if (!c) return;
    const box = M.box();
    const sc = M.create(c, { zoom: 0.8, camZ: 2.8 });
    const bars = [];
    const n = 16;
    for (let i = 0; i < n; i++) {
      bars.push(sc.add({ type: "mesh", v: box.v, f: box.f, color: [63, 245, 224], alpha: 0.95, emissive: 0.5, glow: true,
        pos: [(i - (n - 1) / 2) * 0.14, 0, 0], spin: [0, 0.5, 0], scale: [0.04, 0.1, 0.04] }));
    }
    sc.onFrame = (t) => {
      amp += ((waveOn ? 1 : 0.08) - amp) * 0.08;
      bars.forEach((o, i) => {
        const h = (0.12 + 0.7 * Math.abs(Math.sin(t * 3 + i * 0.6) * Math.cos(t * 1.6 + i * 0.3))) * (0.25 + 0.75 * amp);
        o.scale = [0.04, Math.max(0.04, h * 0.5), 0.04];
      });
    };
    sc.start();
  }

  // UI load: how much each frame overruns 60fps, sampled over the last second.
  let last = performance.now(), acc = 0, cnt = 0;
  (function sample(now) {
    acc += Math.max(0, now - last - 16.7);
    cnt++;
    last = now;
    requestAnimationFrame(sample);
  })(last);
  function cpu() {
    const avg = cnt ? acc / cnt : 0;
    acc = 0; cnt = 0;
    return Math.max(0, Math.min(100, Math.round((avg / 16.7) * 100)));
  }

  window.FX = {
    globe,
    memGraph,
    memUpdate: (items) => { if (net) net.update(items); },
    wave,
    waveActive: (v) => { waveOn = !!v; },
    cpu,
  };
})();
