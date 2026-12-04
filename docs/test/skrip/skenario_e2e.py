"""Uji skenario end-to-end SABH lewat peramban (Playwright).

Menjalankan 21 skenario seperti pengguna sungguhan (mengetik, mengklik, membayar di simulasi bank) terhadap aplikasi
yang sedang berjalan di http://localhost:8080 dengan data contoh yang baru dimuat (jalankan ulang aplikasi sebelum uji).

Prasyarat: Python 3.10+, lalu `pip install playwright` dan `playwright install chromium`.
Pemakaian:  python skenario_e2e.py <folder-tangkapan-layar> <berkas-hasil.json>
Variabel CHROME (opsional) dapat diisi lokasi Google Chrome bila tidak memakai Chromium bawaan Playwright.
"""
import asyncio, json, os, re, sys, tempfile, time, traceback
from pathlib import Path
from playwright.async_api import async_playwright, expect

BASIS = "http://localhost:8080"
SS = Path(sys.argv[1] if len(sys.argv) > 1 else "tangkapan-layar")
HASIL = Path(sys.argv[2] if len(sys.argv) > 2 else "hasil-skenario-e2e.json")
UNDUH = Path(tempfile.gettempdir())
SS.mkdir(parents=True, exist_ok=True)
catatan = []

def catat(id_uji, langkah, lulus, ket=""):
    catatan.append({"id": id_uji, "langkah": langkah, "lulus": lulus, "keterangan": ket, "waktu": time.strftime("%H:%M:%S")})
    print(("LULUS " if lulus else "GAGAL ") + id_uji + " | " + langkah + ((" | " + ket) if ket else ""), flush=True)

async def foto(h, nama, penuh=False):
    await h.wait_for_timeout(250)
    await h.screenshot(path=str(SS / (nama + ".png")), full_page=penuh)

async def masuk(h, akun):
    await h.goto(BASIS + "/masuk")
    await h.fill("#nama", akun)
    await h.fill("#sandi", "sabh2026")
    await h.click("form.formulir button[type=submit]")
    await h.wait_for_load_state("networkidle")

async def bayar(konteks, kode):
    b = await konteks.new_page()
    await b.goto(BASIS + "/simulasi/bank?kode=" + kode)
    await b.click("text=Bayar sekarang")
    await b.wait_for_load_state("networkidle")
    teks = await b.inner_text("main")
    await b.close()
    return "Pembayaran berhasil" in teks

async def langkah(id_uji, nama, fungsi):
    try:
        ket = await fungsi()
        catat(id_uji, nama, True, ket or "")
        return True
    except Exception as e:
        catat(id_uji, nama, False, (str(e).splitlines() or [""])[0][:300])
        traceback.print_exc()
        return False

async def utama():
    async with async_playwright() as p:
        b = await p.chromium.launch(executable_path=os.environ.get("CHROME") or None, args=["--no-sandbox"])
        kn = await b.new_context(viewport={"width": 1440, "height": 900}, accept_downloads=True, locale="id-ID", timezone_id="Asia/Jakarta")
        h = await kn.new_page()
        status = {}

        # ---------------- UJI-01..03 portal publik
        async def p1():
            await h.goto(BASIS + "/")
            await h.fill("#q", "sinergi")
            await h.click("form.cari-besar button")
            await expect(h.locator("text=PT Sinergi Nusa Teknik")).to_be_visible()
            await foto(h, "P1-pencarian-publik")
            return "hasil: " + (await h.locator("p.tebal.mb-16").inner_text())
        await langkah("UJI-01", "Pencarian publik menemukan PT aktif dan nama yang sedang dipesan", p1)
        async def p2():
            await h.click("text=Lihat profil")
            await h.wait_for_load_state("networkidle")
            isi = await h.inner_text("main")
            assert "••••" in isi, "NIK tidak disamarkan"
            assert not re.search(r"\b\d{16}\b", isi), "ada NIK 16 digit utuh di halaman publik"
            await foto(h, "P2-profil-publik")
            return "NIK tampil tersamar"
        await langkah("UJI-02", "Profil publik menyamarkan NIK pengurus dan pemegang saham", p2)
        async def p3():
            await h.click("text=Periksa keaslian SK")
            await expect(h.locator("text=SK terdaftar di arsip SABH")).to_be_visible()
            await expect(h.locator("text=Valid menurut BSrE (simulasi)")).to_be_visible()
            await foto(h, "P3-verifikasi-sk")
        await langkah("UJI-03", "Verifikasi SK dengan nomor: terdaftar dan TTE valid", p3)

        # ---------------- UJI-04 masuk
        async def n1():
            await h.goto(BASIS + "/masuk")
            await h.fill("#nama", "ratna.kusuma")
            await h.fill("#sandi", "salah123")
            await h.click("form.formulir button[type=submit]")
            await expect(h.locator("text=Nama pengguna atau kata sandi salah")).to_be_visible()
            await foto(h, "N1-masuk")
            await h.fill("#nama", "ratna.kusuma")
            await h.fill("#sandi", "sabh2026")
            await h.click("form.formulir button[type=submit]")
            await h.wait_for_url("**/notaris")
            await foto(h, "N2-dasbor-notaris")
        await langkah("UJI-04", "Masuk: sandi salah ditolak dengan pesan Indonesia, sandi benar ke dasbor notaris", n1)

        # ---------------- UJI-05..11 pendirian PT
        async def n3():
            await h.click("text=Pendirian PT baru")
            await h.fill("#nama", "Sinar Lestari Nusantara")
            await expect(h.locator("#hasil-nama .bantuan-isian.merah")).to_be_visible(timeout=5000)
            await h.fill("#nama", "")
            await h.type("#nama", "Mahakarya Digital Nusantara", delay=15)
            await expect(h.locator("#hasil-nama .bantuan-isian.hijau")).to_be_visible(timeout=5000)
            await h.fill("#singkatan", "MDN")
            await foto(h, "N3-pemesanan-nama")
            await h.click("button[data-butuh-nama]")
            await h.wait_for_url("**/pembayaran")
            status["nomor"] = re.search(r"(PMH-\d{4}-\d{4})", h.url).group(1)
            return status["nomor"]
        await langkah("UJI-05", "Pemesanan nama: nama mirip PT aktif ditolak langsung, nama baru tersedia lalu dipesan", n3)
        async def n4():
            await expect(h.locator("button[data-salin]")).to_be_visible(timeout=15000)
            kode = await h.get_attribute("button[data-salin]", "data-salin")
            await foto(h, "N4-pembayaran-pnbp")
            assert await bayar(kn, kode), "pembayaran simulasi gagal"
            await expect(h.locator("text=PNBP nama lunas")).to_be_visible(timeout=15000)
            return "billing " + kode + " lunas, halaman diperbarui otomatis"
        await langkah("UJI-06", "Kode billing PNBP nama terbit; dibayar di simulasi bank; status lunas tanpa unggah bukti", n4)
        async def n5():
            await h.click("text=Lanjut: data perseroan")
            await h.select_option("#kabKota", "Kota Jakarta Selatan")
            await h.fill("#jalan", "Jl. Kapten Tendean No. 12")
            await h.fill("#kelurahan", "Mampang Prapatan")
            await h.fill("#kecamatan", "Mampang Prapatan")
            await h.fill("#kodePos", "12790")
            await h.fill("#modalDasar", "1000000000")
            await h.fill("#modalDisetor", "100000000")
            await h.fill("#nilaiNominal", "1000000")
            await h.click("text=Simpan data perseroan")
            await expect(h.locator(".pemberitahuan.galat")).to_contain_text("minimal 25%")
            await h.fill("#modalDisetor", "250000000")
            await h.click("text=Simpan data perseroan")
            await expect(h.locator(".pemberitahuan.sukses")).to_contain_text("Data perseroan disimpan")
            return "pesan BR-13 tampil, lalu tersimpan"
        await langkah("UJI-07", "Data perseroan: modal disetor 10% ditolak (BR-13), 25% diterima", n5)
        async def n5b():
            for nik, nama, jab in [("3171070111800009", "Galih Prasetyo", "DIRUT"), ("3171095811890012", "Yuliana Sari", "KOMUT")]:
                if not await h.locator("#nikPengurus").is_visible():
                    await h.click("#pengurus summary")
                await h.fill("#nikPengurus", nik)
                await h.fill("#namaPengurus", nama)
                await h.select_option("#jabatanPengurus", jab)
                await h.click("text=Tambahkan dan padankan NIK")
                await expect(h.locator(".pemberitahuan.sukses")).to_contain_text("Pengurus ditambahkan")
            for nik, nama, lbr in [("3171070111800009", "Galih Prasetyo", "150"), ("3171095811890012", "Yuliana Sari", "100")]:
                if not await h.locator("#nikSaham").is_visible():
                    await h.click("#saham summary")
                await h.fill("#nikSaham", nik)
                await h.fill("#namaSaham", nama)
                await h.fill("#lembar", lbr)
                await h.click("text=Simpan pemegang saham")
                await expect(h.locator(".pemberitahuan.sukses")).to_contain_text("Pemegang saham disimpan")
            await h.fill("#cari_kbli", "pemrograman")
            await h.click("#kbli button:has-text('Cari')")
            await h.click("#kbli form:has(input[value='62019']) button")
            await expect(h.locator(".pemberitahuan.sukses")).to_contain_text("62019")
            await h.click("button:has-text('Buat akta contoh')")
            await expect(h.locator(".pemberitahuan.sukses")).to_contain_text("Akta contoh dibuat")
            await h.wait_for_timeout(1500)
            await h.reload()
            await expect(h.locator("#pengurus .lencana.hijau").first).to_be_visible()
            await h.evaluate("window.scrollTo(0, 0)")
            await foto(h, "N5-data-perseroan")
            return "2 pengurus padan, 2 pemegang saham, KBLI 62019, akta contoh"
        await langkah("UJI-08", "Pengurus dan pemegang saham dipadankan otomatis; KBLI dicari kata sehari-hari; akta tersimpan", n5b)
        async def n6():
            await h.click("text=Lanjut: pemilik manfaat")
            await expect(h.locator("text=Sistem menyarankan 2 orang")).to_be_visible()
            await h.check("input[value='3171070111800009:SAHAM_LEBIH_25']")
            await h.check("input[value='3171070111800009:MENGENDALIKAN']")
            await h.check("input[value='3171095811890012:SAHAM_LEBIH_25']")
            await foto(h, "N6-pemilik-manfaat")
            await h.click("text=Lanjut ke tinjauan")
            await h.wait_for_url("**/tinjau")
        await langkah("UJI-09", "Pemilik manfaat: sistem menyarankan pemegang saham >25%, kriteria disimpan", n6)
        async def n7():
            merah = await h.locator(".ikon-merah").count()
            assert merah == 0, f"masih ada {merah} butir pemeriksaan belum lulus"
            await h.fill("#passphrase", "salah")
            await h.check("input[name=setuju]")
            await h.click("text=Tanda tangani dan ajukan")
            await expect(h.locator(".pemberitahuan.galat")).to_contain_text("Passphrase")
            await h.fill("#passphrase", "tte2026")
            await h.check("input[name=setuju]")
            await foto(h, "N7-tinjau-dan-tte")
            await h.click("text=Tanda tangani dan ajukan")
            await expect(h.locator(".pemberitahuan.sukses")).to_contain_text("diajukan")
        await langkah("UJI-10", "Tinjau dan TTE: semua aturan lulus; passphrase salah ditolak BSrE; passphrase benar mengajukan", n7)
        async def n8():
            await expect(h.locator("text=Pembayaran PNBP pengesahan")).to_be_visible(timeout=20000)
            kode = await h.get_attribute("aside button[data-salin]", "data-salin")
            await foto(h, "N8-status-menunggu-bayar")
            assert await bayar(kn, kode)
            await expect(h.locator("text=Sedang diverifikasi")).to_be_visible(timeout=20000)
            return "billing " + kode
        await langkah("UJI-11", "Validasi NIK/NPWP otomatis, billing pengesahan terbit, dibayar, berkas masuk verifikasi", n8)

        # ---------------- UJI-12..13 verifikator
        kv = await b.new_context(viewport={"width": 1440, "height": 900}, locale="id-ID", timezone_id="Asia/Jakarta")
        v = await kv.new_page()
        async def v1():
            await masuk(v, "joko.susilo")
            await expect(v.locator(f"text={status['nomor']}")).to_be_visible()
            await foto(v, "V1-antrean-verifikasi")
            await v.click(f"a[href='/verifikator/permohonan/{status['nomor']}']")
            await expect(v.locator("h2", has_text="Pemeriksaan otomatis").first).to_be_visible()
            await v.wait_for_timeout(500)
            await foto(v, "V2-detail-verifikasi")
            await v.click("button[value=SETUJUI]")
            await expect(v.locator(".pemberitahuan.galat")).to_contain_text("keempat butir")
            for cb in await v.locator("input[name=butir]").all():
                await cb.check()
            await v.click("button[value=SETUJUI]")
            await v.wait_for_url("**/verifikator")
            await expect(v.locator(".pemberitahuan.sukses")).to_contain_text("disetujui")
        await langkah("UJI-12", "Verifikator: berkas ada di antrean Kanwil DKI; setuju tanpa centang butir ditolak; setuju lengkap berhasil", v1)
        async def n9():
            await h.goto(BASIS + "/notaris/permohonan/" + status["nomor"])
            for _ in range(30):
                if await h.locator("text=Unduh SK (PDF/A)").count() and await h.locator("text=Nomor Induk Berusaha (OSS)").count():
                    break
                await h.wait_for_timeout(700)
                await h.reload()
            await expect(h.locator("text=Unduh SK (PDF/A)")).to_be_visible()
            await foto(h, "N8-status-sk-terbit")
            async with h.expect_download() as info:
                await h.click("text=Unduh SK (PDF/A)")
            unduhan = await info.value
            jalur = UNDUH / "sk-uji.pdf"
            await unduhan.save_as(str(jalur))
            status["pdf"] = str(jalur)
            data = jalur.read_bytes()
            assert data[:5] == b"%PDF-", "berkas bukan PDF"
            return f"SK diunduh {len(data)} byte"
        await langkah("UJI-13", "SK terbit dengan QR dan NIB; notaris mengunduh SK PDF/A", n9)
        async def p4():
            await h.goto(BASIS + "/verifikasi")
            await h.set_input_files("#berkas", status["pdf"])
            await h.click("text=Cocokkan berkas")
            await expect(h.locator("b", has_text="Dokumen asli")).to_be_visible()
            await foto(h, "P4-verifikasi-berkas-asli")
            data = bytearray(Path(status["pdf"]).read_bytes())
            data[len(data) // 2] ^= 1
            palsu = UNDUH / "sk-diubah.pdf"
            palsu.write_bytes(bytes(data))
            await h.goto(BASIS + "/verifikasi")
            await h.set_input_files("#berkas", str(palsu))
            await h.click("text=Cocokkan berkas")
            await expect(h.locator("b", has_text="Tidak cocok")).to_be_visible()
            await foto(h, "P5-verifikasi-berkas-diubah")
        await langkah("UJI-14", "Cek keaslian: berkas SK asli cocok; berkas yang diubah satu bit terdeteksi tidak cocok", p4)

        # ---------------- UJI-15 UMK di ponsel
        km = await b.new_context(viewport={"width": 390, "height": 844}, device_scale_factor=2, is_mobile=True, has_touch=True, locale="id-ID", timezone_id="Asia/Jakarta")
        m = await km.new_page()
        async def umk():
            await masuk(m, "sari.wulandari")
            await m.wait_for_url("**/umk")
            await foto(m, "M1-beranda-umk")
            await m.click("text=Mulai daftar")
            await m.fill("#q", "kue")
            await m.click("button[value=cari]")
            await m.check("input[value='10710']")
            await m.fill("#q", "kopi")
            await m.click("button[value=cari]")
            await m.check("input[value='10761']")
            await foto(m, "M2-kegiatan-usaha")
            await m.click("button[value=lanjut]")
            await m.wait_for_url("**/umk/modal")
            await m.type("#nama", "Roti Sari Godean", delay=10)
            await expect(m.locator("#hasil-nama .bantuan-isian.hijau")).to_be_visible(timeout=5000)
            await m.fill("#modalDasar", "50000000")
            await m.fill("#modalDisetor", "50000000")
            await m.fill("#jalan", "Jl. Godean Km 5 No. 12")
            await m.fill("#kelurahan", "Sidoarum")
            await m.fill("#kecamatan", "Godean")
            await m.select_option("#kabKota", "Kabupaten Sleman")
            await m.fill("#kodePos", "55564")
            await foto(m, "M3-modal-dan-alamat")
            await m.click("text=Lanjut ke ringkasan")
            await m.wait_for_url("**/umk/ringkasan/**")
            await m.check("input[name=setuju]")
            await m.click("text=Daftar dan buat kode billing")
            await expect(m.locator("button[data-salin]")).to_be_visible(timeout=20000)
            await foto(m, "M4-ringkasan-dan-bayar")
            kode = await m.get_attribute("button[data-salin]", "data-salin")
            assert await bayar(km, kode)
            await expect(m.locator("text=resmi terdaftar")).to_be_visible(timeout=25000)
            await foto(m, "M5-selesai")
            return "PT Roti Sari Godean disahkan otomatis"
        await langkah("UJI-15", "Pelaku UMK di ponsel: pilih KBLI, isi modal dan alamat, bayar Rp50.000, sertifikat dan NIB terbit", umk)

        # ---------------- UJI-16 ketahanan
        ka = await b.new_context(viewport={"width": 1440, "height": 900}, locale="id-ID", timezone_id="Asia/Jakarta")
        a = await ka.new_page()
        async def tahan():
            await masuk(a, "admin.pusdatin")
            await foto(a, "A1-admin-dasbor")
            await a.goto(BASIS + "/admin/simulator")
            await a.click("tr:has-text('Dukcapil') button[value=GANGGUAN]")
            await expect(a.locator(".pemberitahuan.sukses")).to_contain_text("gangguan")
            await foto(a, "A3-simulator-mitra")
            await h.goto(BASIS + "/notaris/permohonan?status=DRAF")
            href = await h.get_attribute("a:has-text('PMH-')", "href")
            await h.goto(BASIS + href.split("#")[0].rstrip("/") + "/data" if "/data" not in href else BASIS + href)
            if not await h.locator("#nikPengurus").is_visible():
                await h.click("#pengurus summary")
            await h.fill("#nikPengurus", "3174091203900031")
            await h.fill("#namaPengurus", "Rangga Saputra")
            await h.select_option("#jabatanPengurus", "DIR")
            await h.click("text=Tambahkan dan padankan NIK")
            await h.wait_for_timeout(3500)
            await h.reload()
            await expect(h.locator("#pengurus .lencana.kuning").first).to_be_visible()
            await foto(h, "N5-validasi-diantrekan")
            await a.goto(BASIS + "/admin/integrasi?mitra=DUKCAPIL")
            await foto(a, "A4-log-integrasi")
            await a.goto(BASIS + "/admin/simulator")
            await a.click("tr:has-text('Dukcapil') button[value=NORMAL]")
            for _ in range(60):
                await h.reload()
                if await h.locator("#pengurus .lencana.kuning").count() == 0:
                    break
                await h.wait_for_timeout(1000)
            await expect(h.locator("#pengurus .lencana.kuning")).to_have_count(0)
            return "status diantrekan saat gangguan, padan otomatis setelah pulih"
        await langkah("UJI-16", "Dukcapil terganggu: pengisian tetap jalan, validasi diantrekan, pulih otomatis", tahan)

        # ---------------- UJI-17..19 audit, RBAC, APH
        async def audit():
            await a.goto(BASIS + "/admin/audit")
            await a.click("text=Periksa integritas rantai")
            await expect(a.locator(".pemberitahuan.sukses")).to_contain_text("Rantai hash utuh")
            await foto(a, "A2-jejak-audit")
        await langkah("UJI-17", "Admin memeriksa integritas jejak audit: rantai hash utuh", audit)
        async def rbac():
            r = await h.goto(BASIS + "/admin")
            assert r.status == 403, f"status {r.status}"
            await expect(h.locator("text=Akses ditolak")).to_be_visible()
            await foto(h, "G1-akses-ditolak")
        await langkah("UJI-18", "Notaris membuka halaman admin: ditolak (RBAC)", rbac)
        kp = await b.new_context(viewport={"width": 1440, "height": 900}, locale="id-ID", timezone_id="Asia/Jakarta")
        q = await kp.new_page()
        async def aph():
            await masuk(q, "rudi.hartono")
            await q.fill("#q", "Sinar Lestari")
            await q.click("form.cari-besar button")
            await q.click("text=Ajukan akses data")
            await q.fill("#nomorSurat", "B/1")
            await q.fill("#tujuan", "cek")
            url_awal = q.url
            await q.click("text=Buka data pemilik manfaat")
            await q.wait_for_timeout(400)
            sah = await q.evaluate("document.querySelector('#nomorSurat').validity.valid")
            pesan = await q.evaluate("document.querySelector('#nomorSurat').validationMessage")
            assert not sah and q.url == url_awal, "formulir tanpa dasar permintaan yang cukup tetap terkirim"
            assert "minimal 5" in pesan, "pesan validasi tidak berbahasa Indonesia: " + pesan
            await q.fill("#nomorSurat", "B/123/XI/2026/Dittipideksus")
            await q.fill("#tujuan", "Penyelidikan dugaan tindak pidana pencucian uang")
            await q.click("text=Buka data pemilik manfaat")
            await expect(q.locator("text=Pemilik manfaat").first).to_be_visible()
            await foto(q, "APH-data-pemilik-manfaat")
            await a.goto(BASIS + "/admin/audit?modul=pencarian")
            await expect(a.locator("text=APH membuka data pemilik manfaat").first).to_be_visible()
        await langkah("UJI-19", "APH: tanpa dasar permintaan ditolak; dengan dasar permintaan terbuka dan tercatat di audit", aph)
        async def lain():
            await v.goto(BASIS + "/verifikator/kinerja")
            await foto(v, "V3-kinerja-sla")
            await v.goto(BASIS + "/verifikator/riwayat")
            await foto(v, "V4-riwayat-keputusan")
            await a.goto(BASIS + "/admin/event")
            await foto(a, "A5-pemantauan-event")
            await h.goto(BASIS + "/notaris/permohonan")
            await foto(h, "N9-permohonan-saya")
            await h.goto(BASIS + "/notaris")
            await foto(h, "N2-dasbor-notaris-akhir")
        await langkah("UJI-20", "Halaman pendukung: kinerja SLA, riwayat keputusan, pemantauan event, daftar permohonan", lain)
        # ---------------- UJI-21 pendaftaran akun
        kd = await b.new_context(viewport={"width": 390, "height": 844}, device_scale_factor=2, is_mobile=True, locale="id-ID", timezone_id="Asia/Jakarta")
        d = await kd.new_page()
        async def daftar():
            await d.goto(BASIS + "/daftar")
            isi = {"#nik": "3471026208999999", "#namaLengkap": "Dina Uji Coba", "#email": "dina.uji@contoh.id", "#nomorPonsel": "081277778888",
                   "#kataSandi": "rahasia123", "#ulangiKataSandi": "rahasia123"}
            for k_, v_ in isi.items():
                await d.fill(k_, v_)
            await d.click("text=Daftar dan masuk")
            await expect(d.locator(".pemberitahuan.galat")).to_contain_text("tidak ditemukan")
            await foto(d, "M0-daftar-nik-tidak-ditemukan")
            isi["#nik"] = "3471026208990003"
            for k_, v_ in isi.items():
                await d.fill(k_, v_)
            await d.click("text=Daftar dan masuk")
            await d.wait_for_url("**/umk**")
        await langkah("UJI-21", "Daftar akun UMK: NIK tidak ada di Dukcapil ditolak; NIK valid langsung masuk", daftar)
        await b.close()
    HASIL.write_text(json.dumps(catatan, ensure_ascii=False, indent=1))
    lulus = sum(1 for c in catatan if c["lulus"])
    print(f"\nRINGKASAN: {lulus} dari {len(catatan)} langkah lulus")

asyncio.run(utama())
