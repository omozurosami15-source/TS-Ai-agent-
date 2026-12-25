/* M3: a real 3D renderer for the web layer.
   Perspective projection, rotation on X/Y/Z, directional lighting, back-face culling,
   depth sorting, emissive glow, and rim light. Built on canvas, so it runs in any WebView. */
(function () {
  const TAU = Math.PI * 2;
  function norm(v) { const l = Math.hypot(v[0], v[1], v[2]) || 1; return [v[0] / l, v[1] / l, v[2] / l]; }
  function cross(a, b) { return [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]; }
  function sub(a, b) { return [a[0] - b[0], a[1] - b[1], a[2] - b[2]]; }
  function dot(a, b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
  function clamp(v, a, b) { return v < a ? a : v > b ? b : v; }
  function cc(v) { return Math.round(clamp(v, 0, 255)); }
  const LIGHT = norm([-0.45, -0.55, -0.7]);

  // local point -> world point (scale, then rotate X,Y,Z, then move)
  function xf(p, o, t) {
    let x = p[0], y = p[1], z = p[2];
    const s = o.scale || [1, 1, 1];
    x *= s[0]; y *= s[1]; z *= s[2];
    const r = o.rot || [0, 0, 0], sp = o.spin || [0, 0, 0];
    const ax = r[0] + sp[0] * t, ay = r[1] + sp[1] * t, az = r[2] + sp[2] * t;
    let c = Math.cos(ax), sn = Math.sin(ax);
    let y1 = y * c - z * sn, z1 = y * sn + z * c; y = y1; z = z1;
    c = Math.cos(ay); sn = Math.sin(ay);
    let x1 = x * c + z * sn; z1 = -x * sn + z * c; x = x1; z = z1;
    c = Math.cos(az); sn = Math.sin(az);
    x1 = x * c - y * sn; y1 = x * sn + y * c; x = x1; y = y1;
    const pos = o.pos || [0, 0, 0];
    return [x + pos[0], y + pos[1], z + pos[2]];
  }

  // ---------- geometry builders ----------
  function icosphere(sub) {
    const t = (1 + Math.sqrt(5)) / 2;
    let v = [[-1, t, 0], [1, t, 0], [-1, -t, 0], [1, -t, 0], [0, -1, t], [0, 1, t], [0, -1, -t], [0, 1, -t],
      [t, 0, -1], [t, 0, 1], [-t, 0, -1], [-t, 0, 1]].map(norm);
    let f = [[0, 11, 5], [0, 5, 1], [0, 1, 7], [0, 7, 10], [0, 10, 11], [1, 5, 9], [5, 11, 4], [11, 10, 2],
      [10, 7, 6], [7, 1, 8], [3, 9, 4], [3, 4, 2], [3, 2, 6], [3, 6, 8], [3, 8, 9], [4, 9, 5], [2, 4, 11], [6, 2, 10], [8, 6, 7], [9, 8, 1]];
    for (let s = 0; s < sub; s++) {
      const cache = {};
      const mid = (a, b) => {
        const key = a < b ? a + "_" + b : b + "_" + a;
        if (cache[key] !== undefined) return cache[key];
        v.push(norm([(v[a][0] + v[b][0]) / 2, (v[a][1] + v[b][1]) / 2, (v[a][2] + v[b][2]) / 2]));
        return (cache[key] = v.length - 1);
      };
      const nf = [];
      f.forEach(([a, b, c]) => {
        const ab = mid(a, b), bc = mid(b, c), ca = mid(c, a);
        nf.push([a, ab, ca], [b, bc, ab], [c, ca, bc], [ab, bc, ca]);
      });
      f = nf;
    }
    return { v, f };
  }
  // brain-shaped mesh: ellipsoid, two hemispheres, folds, flat underside
  function brainMesh(sub) {
    const ico = icosphere(sub);
    const v = ico.v.map((p) => {
      let X = p[0], Y = p[1] * 0.78, Z = p[2] * 0.92;
      X += Math.sign(X || 1) * 0.06 * Math.exp(-(X * X) / 0.01);
      const k = 1 + 0.07 * Math.sin(X * 7 + Z * 2) * Math.cos(Y * 6) + 0.04 * Math.sin(Z * 11 + Y * 3);
      X *= k; Y *= k; Z *= k;
      if (Y > 0.35) Y = 0.35 + (Y - 0.35) * 0.6;
      if (Y > 0.1 && Z < -0.4) Y -= 0.12;
      return [X, Y, Z];
    });
    return { v, f: ico.f };
  }
  function box() {
    return {
      v: [[-1, -1, -1], [1, -1, -1], [1, 1, -1], [-1, 1, -1], [-1, -1, 1], [1, -1, 1], [1, 1, 1], [-1, 1, 1]],
      f: [[0, 1, 2], [0, 2, 3], [4, 6, 5], [4, 7, 6], [0, 4, 5], [0, 5, 1], [3, 2, 6], [3, 6, 7], [1, 5, 6], [1, 6, 2], [0, 3, 7], [0, 7, 4]],
    };
  }
  function disk(seg) {
    const v = [[0, 0, 0]], f = [];
    for (let i = 0; i < seg; i++) { const a = (i / seg) * TAU; v.push([Math.cos(a), 0, Math.sin(a)]); }
    for (let i = 0; i < seg; i++) f.push([0, 1 + i, 1 + ((i + 1) % seg)]);
    return { v, f };
  }
  function circle(n) {
    const out = [];
    for (let i = 0; i < n; i++) { const a = (i / n) * TAU; out.push([Math.cos(a), 0, Math.sin(a)]); }
    return out;
  }
  // latitude + longitude lines of a unit sphere
  function sphereLoops(n) {
    const loops = [];
    for (let i = 1; i < n; i++) {
      const phi = (i / n) * Math.PI, r = Math.sin(phi), y = Math.cos(phi);
      const L = [];
      for (let k = 0; k < 48; k++) { const a = (k / 48) * TAU; L.push([Math.cos(a) * r, y, Math.sin(a) * r]); }
      loops.push(L);
    }
    for (let j = 0; j < n; j++) {
      const a0 = (j / n) * Math.PI, L = [];
      for (let k = 0; k < 48; k++) {
        const phi = (k / 47) * Math.PI;
        L.push([Math.sin(phi) * Math.cos(a0), Math.cos(phi), Math.sin(phi) * Math.sin(a0)]);
      }
      loops.push(L);
    }
    return loops;
  }

  // ---------- scene ----------
  function create(canvas, opt) {
    opt = opt || {};
    const S = {
      objs: [], canvas, ctx: canvas.getContext("2d"), W: 1, H: 1, dpr: 1,
      zoom: opt.zoom || 0.9, camZ: opt.camZ || 3.2, running: false, onFrame: opt.onFrame || null,
    };
    function fit() {
      S.dpr = window.devicePixelRatio || 1;
      const r = canvas.getBoundingClientRect();
      S.W = Math.max(1, r.width); S.H = Math.max(1, r.height);
      canvas.width = Math.max(1, Math.round(S.W * S.dpr));
      canvas.height = Math.max(1, Math.round(S.H * S.dpr));
      S.ctx.setTransform(S.dpr, 0, 0, S.dpr, 0, 0);
    }
    fit();
    window.addEventListener("resize", fit);
    S.add = (o) => { S.objs.push(o); return o; };

    S.render = function (t) {
      const ctx = S.ctx, W = S.W, H = S.H, cam = S.camZ;
      ctx.clearRect(0, 0, W, H);
      const k = Math.min(W, H), F = k * S.zoom, cx = W / 2, cy = H / 2, u = k / 400;
      const P = (q) => { const s = F / (q[2] + cam); return [cx + q[0] * s, cy + q[1] * s]; };
      const items = [];
      for (const o of S.objs) {
        if (o.hidden) continue;
        const op = o.pos || [0, 0, 0];
        if (o.type === "mesh") {
          const T = o.v.map((p) => xf(p, o, t));
          for (const f of o.f) {
            const a = T[f[0]], b = T[f[1]], c = T[f[2]];
            let n = norm(cross(sub(b, a), sub(c, a)));
            const cen = [(a[0] + b[0] + c[0]) / 3, (a[1] + b[1] + c[1]) / 3, (a[2] + b[2] + c[2]) / 3];
            if (dot(n, sub(cen, op)) < 0) n = [-n[0], -n[1], -n[2]];
            if (n[2] >= 0) continue;
            if (a[2] + cam < 0.15 || b[2] + cam < 0.15 || c[2] + cam < 0.15) continue;
            items.push({ k: "f", o, a, b, c, z: cen[2], diff: Math.max(0, dot(n, LIGHT)), facing: -n[2] });
          }
        } else if (o.type === "points") {
          for (const p of o.p) {
            const q = xf(p, o, t);
            if (q[2] + cam < 0.15) continue;
            items.push({ k: "p", o, q, z: q[2] });
          }
        } else if (o.type === "lines") {
          for (const loop of o.loops) {
            const n = loop.length, T = loop.map((p) => xf(p, o, t));
            const segs = o.closed === false ? n - 1 : n;
            for (let i = 0; i < segs; i++) {
              const a = T[i], b = T[(i + 1) % n];
              if (a[2] + cam < 0.15 || b[2] + cam < 0.15) continue;
              items.push({ k: "l", o, a, b, z: (a[2] + b[2]) / 2 });
            }
          }
        }
      }
      items.sort((p, q) => q.z - p.z);
      for (const it of items) {
        const o = it.o;
        ctx.globalCompositeOperation = o.glow ? "lighter" : "source-over";
        if (it.k === "f") {
          const A = P(it.a), B = P(it.b), C = P(it.c);
          const shade = 0.25 + 0.75 * it.diff;
          const e = (o.emissive || 0) * 70;
          const col = o.color;
          let al = o.alpha == null ? 1 : o.alpha;
          if (o.rim) al *= 0.12 + 0.88 * Math.pow(1 - it.facing, 2.2);
          al *= 0.55 + 0.45 * clamp((it.z + 1) / 2, 0, 1); // depth fog
          ctx.fillStyle = "rgba(" + cc(col[0] * shade + e) + "," + cc(col[1] * shade + e) + "," + cc(col[2] * shade + e) + "," + al.toFixed(3) + ")";
          ctx.beginPath(); ctx.moveTo(A[0], A[1]); ctx.lineTo(B[0], B[1]); ctx.lineTo(C[0], C[1]); ctx.closePath(); ctx.fill();
        } else if (it.k === "p") {
          const s = F / (it.q[2] + cam), px = cx + it.q[0] * s, py = cy + it.q[1] * s;
          const r = (o.size || 2) * u * (cam / (it.q[2] + cam));
          const al = (o.alpha == null ? 0.9 : o.alpha) * clamp(0.35 + 0.65 * ((it.q[2] + 1) / 2), 0, 1);
          const col = o.color;
          ctx.fillStyle = "rgba(" + cc(col[0]) + "," + cc(col[1]) + "," + cc(col[2]) + "," + al.toFixed(3) + ")";
          if (o.glow) {
            ctx.fillStyle = "rgba(" + cc(col[0]) + "," + cc(col[1]) + "," + cc(col[2]) + "," + (al * 0.18).toFixed(3) + ")";
            ctx.beginPath(); ctx.arc(px, py, Math.max(1, r * 3.2), 0, TAU); ctx.fill();
          }
          ctx.beginPath(); ctx.arc(px, py, Math.max(0.4, r), 0, TAU); ctx.fill();
        } else {
          const A = P(it.a), B = P(it.b);
          const al = (o.alpha == null ? 0.5 : o.alpha) * clamp(0.3 + 0.7 * ((it.z + 1) / 2), 0, 1);
          const col = o.color;
          ctx.strokeStyle = "rgba(" + cc(col[0]) + "," + cc(col[1]) + "," + cc(col[2]) + "," + al.toFixed(3) + ")";
          ctx.lineWidth = Math.max(0.5, (o.width || 1) * u);
          ctx.beginPath(); ctx.moveTo(A[0], A[1]); ctx.lineTo(B[0], B[1]); ctx.stroke();
        }
      }
      ctx.globalCompositeOperation = "source-over";
    };

    S.start = function () {
      if (S.running) return;
      S.running = true;
      const loop = (now) => {
        if (!document.hidden) {
          const t = now / 1000;
          if (S.onFrame) S.onFrame(t, S);
          S.render(t);
        }
        requestAnimationFrame(loop);
      };
      requestAnimationFrame(loop);
    };
    return S;
  }

  window.M3 = { create, icosphere, brainMesh, box, disk, circle, sphereLoops, xf };
})();
