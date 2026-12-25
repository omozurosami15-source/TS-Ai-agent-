/* Holographic 3D brain: solid translucent cortex with glowing nodes, edges, orbit rings, platform, sparks. */
(function () {
  const M = window.M3;
  const canvas = document.getElementById("brain");
  const sc = M.create(canvas, { zoom: 0.34, camZ: 3.0 });
  const state = { boost: 0 };

  const b = M.brainMesh(3);
  const spin = [0, 0.22, 0], rot = [0.2, 0, 0.06];

  const body = sc.add({ type: "mesh", v: b.v, f: b.f, color: [60, 255, 150], alpha: 0.82, rim: true, emissive: 0.45, spin, rot });
  const nodes = [];
  for (let i = 0; i < b.v.length; i += 2) nodes.push(b.v[i]);
  sc.add({ type: "points", p: nodes, color: [200, 255, 226], size: 2.1, alpha: 0.95, glow: true, spin, rot });

  const pairs = [];
  for (let i = 0; i < b.v.length && pairs.length < 900; i++) {
    for (let j = i + 1; j < b.v.length && pairs.length < 900; j++) {
      const a = b.v[i], c = b.v[j];
      if (Math.hypot(a[0] - c[0], a[1] - c[1], a[2] - c[2]) < 0.2) pairs.push([a, c]);
    }
  }
  sc.add({ type: "lines", loops: pairs, closed: false, color: [80, 255, 170], alpha: 0.22, width: 0.7, glow: true, spin, rot });

  const ring1 = sc.add({ type: "lines", loops: [M.circle(160)], color: [60, 255, 160], alpha: 0.75, width: 1.3, glow: true,
    rot: [1.3, 0, 0], spin: [0, 0.6, 0], scale: [1.5, 1.5, 1.5] });
  const ring2 = sc.add({ type: "lines", loops: [M.circle(160)], color: [157, 255, 208], alpha: 0.4, width: 1, glow: true,
    rot: [0.4, 0.5, 0.9], spin: [0.3, -0.45, 0], scale: [1.32, 1.32, 1.32] });

  // platform: glowing disk and ring under the brain
  sc.add({ type: "mesh", ...M.disk(120), color: [40, 220, 130], alpha: 0.14, emissive: 0.6, pos: [0, 0.98, 0], scale: [1.2, 0.02, 1.2] });
  sc.add({ type: "lines", loops: [M.circle(180)], color: [60, 255, 150], alpha: 0.85, width: 1.4, glow: true,
    pos: [0, 0.98, 0], scale: [1.2, 1.2, 1.2] });
  sc.add({ type: "lines", loops: [M.circle(180)], color: [60, 255, 150], alpha: 0.4, width: 1, glow: true,
    pos: [0, 1.06, 0], scale: [0.85, 0.85, 0.85], spin: [0, -0.3, 0] });

  // sparks orbiting the brain
  const sparks = [];
  for (let i = 0; i < 46; i++) {
    const a = (i / 46) * Math.PI * 2, r = 1.55 + 0.22 * Math.sin(i * 2.7);
    sparks.push([Math.cos(a) * r, 0.5 * Math.sin(i * 1.9), Math.sin(a) * r]);
  }
  sc.add({ type: "points", p: sparks, color: [157, 255, 208], size: 1.6, alpha: 0.85, glow: true, spin: [0.05, 0.25, 0] });

  sc.onFrame = (t) => {
    const sp = 1 + 3.2 * state.boost;
    spin[1] = 0.22 * sp;
    ring1.spin[1] = 0.6 * sp;
    ring2.spin[1] = -0.45 * sp;
    const pulse = 1 + 0.035 * Math.sin(t * (state.boost > 0.2 ? 6 : 1.6));
    body.scale = [pulse, pulse, pulse];
    body.emissive = 0.45 + 0.5 * state.boost;
    state.boost *= 0.985;
  };
  sc.start();

  window.HOLO = {
    activity(level) { state.boost = Math.max(state.boost, level); },
  };
})();
