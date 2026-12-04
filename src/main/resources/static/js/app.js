/* SABH / AHU-Sinergi - interaksi kecil di sisi peramban (tanpa pustaka luar). */
(function () {
  "use strict";

  function semua(pemilih, akar) { return Array.prototype.slice.call((akar || document).querySelectorAll(pemilih)); }

  // Tombol menu samping pada layar sempit
  semua("[data-buka-menu]").forEach(function (t) {
    t.addEventListener("click", function () { document.body.classList.toggle("menu-terbuka"); });
  });

  // Tampilkan atau sembunyikan kata sandi
  semua("[data-lihat-sandi]").forEach(function (t) {
    t.addEventListener("click", function () {
      var isian = document.getElementById(t.getAttribute("data-lihat-sandi"));
      if (!isian) { return; }
      var tampil = isian.type === "password";
      isian.type = tampil ? "text" : "password";
      t.setAttribute("aria-label", tampil ? "Sembunyikan kata sandi" : "Tampilkan kata sandi");
      t.setAttribute("aria-pressed", tampil ? "true" : "false");
    });
  });

  // Salin ke papan klip
  semua("[data-salin]").forEach(function (t) {
    t.addEventListener("click", function () {
      var teks = t.getAttribute("data-salin");
      var label = t.querySelector("[data-label]") || t;
      var asli = label.textContent;
      function selesai() { label.textContent = "Tersalin"; setTimeout(function () { label.textContent = asli; }, 1600); }
      if (navigator.clipboard && window.isSecureContext !== false) {
        navigator.clipboard.writeText(teks).then(selesai, selesai);
      } else {
        var area = document.createElement("textarea");
        area.value = teks; document.body.appendChild(area); area.select();
        try { document.execCommand("copy"); } catch (e) { /* abaikan */ }
        document.body.removeChild(area); selesai();
      }
    });
  });

  // Format rupiah saat mengetik: 500000000 -> 500.000.000
  semua("[data-rupiah]").forEach(function (isian) {
    function rapikan() {
      var angka = isian.value.replace(/\D/g, "");
      isian.value = angka ? Number(angka).toLocaleString("id-ID") : "";
    }
    isian.addEventListener("blur", rapikan);
    rapikan();
  });

  // Pemeriksaan nama perseroan langsung saat mengetik (BR-07)
  semua("[data-cek-nama]").forEach(function (isian) {
    var wadah = document.getElementById(isian.getAttribute("data-cek-nama"));
    var perorangan = isian.getAttribute("data-perorangan") === "true";
    var tombol = document.querySelector("[data-butuh-nama]");
    var pewaktu;
    function tampilkan(hasil) {
      if (!wadah) { return; }
      var ikonStatus = isian.parentNode.querySelector("[data-ikon-nama]");
      isian.classList.toggle("berhasil", hasil.tersedia);
      isian.classList.toggle("galat", !hasil.tersedia);
      if (ikonStatus) { ikonStatus.classList.toggle("sembunyi", !hasil.tersedia); }
      var html = '<p class="bantuan-isian ' + (hasil.tersedia ? "hijau" : "merah") + '">' + esc(hasil.pesan) + "</p>";
      if (hasil.mirip && hasil.mirip.length) {
        html += '<div class="mt-16"><h3>Nama mirip yang sudah terdaftar</h3><p class="kecil redup">Ditampilkan sebagai pembanding agar Anda yakin, bukan sebagai penghalang.</p>'
          + '<ul class="daftar-garis mt-8">';
        hasil.mirip.forEach(function (m) {
          html += '<li><svg class="ikon redup" aria-hidden="true"><use href="/img/ikon.svg#building-2"/></svg><div class="isi-butir tebal">'
            + esc(m.nama) + '</div><span class="kecil redup">' + esc(m.keterangan) + "</span></li>";
        });
        html += "</ul></div>";
      }
      wadah.innerHTML = html;
      if (tombol) { tombol.disabled = !hasil.tersedia; }
    }
    function periksa() {
      var nilai = isian.value.trim();
      if (nilai.length < 3) { if (wadah) { wadah.innerHTML = ""; } isian.classList.remove("berhasil", "galat"); return; }
      fetch("/api/nama/cek?nama=" + encodeURIComponent(nilai) + "&perorangan=" + perorangan, { headers: { "Accept": "application/json" } })
        .then(function (r) { return r.ok ? r.json() : null; })
        .then(function (h) { if (h) { tampilkan(h); } })
        .catch(function () { /* jaringan terputus: pemeriksaan tetap dilakukan saat formulir dikirim */ });
    }
    isian.addEventListener("input", function () { clearTimeout(pewaktu); pewaktu = setTimeout(periksa, 350); });
    if (isian.value.trim().length >= 3) { periksa(); }
  });

  // Pemantauan status berkas: muat ulang halaman saat status berubah (proses berjalan di belakang lewat event)
  semua("[data-pantau-status]").forEach(function (el) {
    var url = el.getAttribute("data-pantau-status");
    var awal = el.getAttribute("data-versi");
    var jeda = Number(el.getAttribute("data-jeda") || 2000);
    var percobaan = 0;
    function cek() {
      percobaan++;
      fetch(url, { headers: { "Accept": "application/json" } })
        .then(function (r) { return r.ok ? r.json() : null; })
        .then(function (h) {
          if (h && h.versi !== awal) { window.location.reload(); return; }
          if (percobaan < 450) { setTimeout(cek, jeda); }
        })
        .catch(function () { setTimeout(cek, jeda * 2); });
    }
    setTimeout(cek, jeda);
  });

  // Alasan cepat untuk catatan verifikator
  semua("[data-sisip]").forEach(function (t) {
    t.addEventListener("click", function () {
      var area = document.getElementById(t.getAttribute("data-target"));
      if (!area) { return; }
      var teks = t.getAttribute("data-sisip");
      area.value = area.value ? area.value.replace(/\s*$/, "") + "; " + teks : teks;
      area.focus();
    });
  });

  // Pesan validasi bawaan peramban dalam bahasa Indonesia
  semua("[data-pesan-galat]").forEach(function (isian) {
    isian.addEventListener("invalid", function () { isian.setCustomValidity(isian.getAttribute("data-pesan-galat")); });
    isian.addEventListener("input", function () { isian.setCustomValidity(""); });
  });

  // Cetak halaman (profil, laporan)
  semua("[data-cetak]").forEach(function (t) {
    t.addEventListener("click", function () { window.print(); });
  });

  // Kirim formulir saat pilihan berubah (filter)
  semua("[data-kirim-otomatis]").forEach(function (el) {
    el.addEventListener("change", function () { if (el.form) { el.form.submit(); } });
  });

  // Cegah klik ganda pada tombol kirim
  semua("form").forEach(function (f) {
    f.addEventListener("submit", function () {
      semua("button[type=submit]", f).forEach(function (b) {
        setTimeout(function () { b.disabled = true; }, 0);
        setTimeout(function () { b.disabled = false; }, 8000);
      });
    });
  });

  function esc(s) {
    return String(s == null ? "" : s).replace(/[&<>"']/g, function (c) {
      return { "&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;" }[c];
    });
  }
})();
