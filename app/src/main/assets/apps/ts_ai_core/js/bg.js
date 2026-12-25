/* 3D starfield: points drift toward the viewer in depth. */
(function () {
  const M = window.M3;
  const sc = M.create(document.getElementById("bg"), { zoom: 1, camZ: 1.6 });
  const seeds = [];
  const p = [];
  for (let i = 0; i < 260; i++) {
    seeds.push({ x: (Math.random() * 2 - 1) * 2.6, y: (Math.random() * 2 - 1) * 1.6, z: Math.random() * 2.2 });
    p.push([0, 0, 0]);
  }
  sc.add({ type: "points", p, color: [120, 255, 230], size: 1.6, alpha: 0.75, glow: true });
  sc.onFrame = (t) => {
    seeds.forEach((s, i) => {
      const z = ((s.z - t * 0.12) % 2.2 + 2.2) % 2.2 - 0.9;
      p[i] = [s.x, s.y, z];
    });
  };
  sc.start();
})();
