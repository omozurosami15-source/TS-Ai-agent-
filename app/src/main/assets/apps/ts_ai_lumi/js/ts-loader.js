/* TS loader: shows the app logo, then fades out once the page is ready (minimum 1.6 s). */
(function () {
  var start = Date.now();
  function hide() {
    var wait = Math.max(0, 1600 - (Date.now() - start));
    setTimeout(function () {
      var el = document.getElementById("ts-loader");
      if (el) { el.classList.add("done"); setTimeout(function () { el.remove(); }, 800); }
    }, wait);
  }
  if (document.readyState === "complete") hide(); else window.addEventListener("load", hide);
  setTimeout(hide, 4000);
})();
