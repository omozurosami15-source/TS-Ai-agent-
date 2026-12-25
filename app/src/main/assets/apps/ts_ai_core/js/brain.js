/* 3D neural brain: solid cortex, glowing nodes, edges, and orbit rings. */
(function () {
  const M = window.M3;
  const sc = M.create(document.getElementById("brain"), { zoom: 0.36, camZ: 3.0 });
  const b = M.brainMesh(3);
  const spin = [0, 0.25, 0], rot = [0.2, 0, 0.05];
  sc.add({ type: "mesh", v: b.v, f: b.f, color: [60, 240, 200], alpha: 0.85, rim: true, emissive: 0.45, spin, rot });
  const nodes = [];
  for (let i = 0; i < b.v.length; i += 3) nodes.push(b.v[i]);
  sc.add({ type: "points", p: nodes, color: [190, 255, 240], size: 2.2, alpha: 0.9, glow: true, spin, rot });
  const pairs = [];
  for (let i = 0; i < b.v.length && pairs.length < 700; i++) {
    for (let j = i + 1; j < b.v.length && pairs.length < 700; j++) {
      const a = b.v[i], c = b.v[j];
      if (Math.hypot(a[0] - c[0], a[1] - c[1], a[2] - c[2]) < 0.18) pairs.push([a, c]);
    }
  }
  sc.add({ type: "lines", loops: pairs, closed: false, color: [63, 245, 224], alpha: 0.2, width: 0.7, glow: true, spin, rot });
  sc.add({ type: "lines", loops: [M.circle(150)], color: [63, 245, 224], alpha: 0.6, width: 1.2, glow: true,
    rot: [1.2, 0, 0], spin: [0, 0.45, 0], scale: [1.45, 1.45, 1.45] });
  sc.add({ type: "lines", loops: [M.circle(150)], color: [168, 85, 247], alpha: 0.45, width: 1, glow: true,
    rot: [0.3, 0.9, 0.5], spin: [0.2, -0.35, 0], scale: [1.28, 1.28, 1.28] });
  sc.start();
})();
