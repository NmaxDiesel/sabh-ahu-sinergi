package id.go.ahu.sabh.pengajuan;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import id.go.ahu.sabh.akun.Notaris;
import id.go.ahu.sabh.akun.NotarisRepository;
import id.go.ahu.sabh.akun.Pengguna;
import id.go.ahu.sabh.akun.PenggunaRepository;
import id.go.ahu.sabh.bersama.event.DataLegalitas;
import id.go.ahu.sabh.bersama.util.DataTidakDitemukan;

/**
 * Antarmuka baca Layanan Pengajuan. Modul lain (verifikasi, notifikasi, tampilan) membaca data permohonan
 * lewat kelas ini dan tidak pernah menulis tabel milik Layanan Pengajuan.
 */
@Service
@Transactional(readOnly = true)
public class KueriPermohonan {

    public record BarisPengurus(String nik, String nama, String kodeJabatan, String namaJabatan, String organ,
            StatusPadan statusPadan, String statusKswp, Instant waktuPadan, Instant waktuKswp, LocalDate tanggalMulai) {

        public boolean isDireksi() {
            return "DIREKSI".equals(organ);
        }
    }

    public record BarisSaham(String nik, String nama, long lembar, BigDecimal nilai, BigDecimal persen,
            StatusPadan statusPadan, String statusKswp) {
    }

    public record BarisBo(String nik, String nama, Set<KriteriaBo> kriteria, LocalDate tanggalDeklarasi,
            StatusPadan statusPadan) {
    }

    private final PermohonanRepository permohonanRepo;
    private final PerseroanRepository perseroanRepo;
    private final OrangRepository orangRepo;
    private final JabatanRepository jabatanRepo;
    private final PengurusRepository pengurusRepo;
    private final KepemilikanSahamRepository sahamRepo;
    private final PemilikManfaatRepository boRepo;
    private final KriteriaPemilikManfaatRepository kriteriaRepo;
    private final KbliRepository kbliRepo;
    private final KegiatanUsahaRepository kegiatanRepo;
    private final AktaRepository aktaRepo;
    private final NotarisRepository notarisRepo;
    private final PenggunaRepository penggunaRepo;

    public KueriPermohonan(PermohonanRepository permohonanRepo, PerseroanRepository perseroanRepo, OrangRepository orangRepo,
            JabatanRepository jabatanRepo, PengurusRepository pengurusRepo, KepemilikanSahamRepository sahamRepo,
            PemilikManfaatRepository boRepo, KriteriaPemilikManfaatRepository kriteriaRepo, KbliRepository kbliRepo,
            KegiatanUsahaRepository kegiatanRepo, AktaRepository aktaRepo, NotarisRepository notarisRepo,
            PenggunaRepository penggunaRepo) {
        this.permohonanRepo = permohonanRepo;
        this.perseroanRepo = perseroanRepo;
        this.orangRepo = orangRepo;
        this.jabatanRepo = jabatanRepo;
        this.pengurusRepo = pengurusRepo;
        this.sahamRepo = sahamRepo;
        this.boRepo = boRepo;
        this.kriteriaRepo = kriteriaRepo;
        this.kbliRepo = kbliRepo;
        this.kegiatanRepo = kegiatanRepo;
        this.aktaRepo = aktaRepo;
        this.notarisRepo = notarisRepo;
        this.penggunaRepo = penggunaRepo;
    }

    public Permohonan permohonan(String nomor) {
        return permohonanRepo.findById(nomor).orElseThrow(() -> new DataTidakDitemukan("Permohonan " + nomor + " tidak ditemukan."));
    }

    public Optional<Permohonan> cariPermohonan(String nomor) {
        return nomor == null ? Optional.empty() : permohonanRepo.findById(nomor);
    }

    /** Permohonan milik pengguna tertentu; selain itu dianggap tidak ada (mencegah akses berkas orang lain). */
    public Permohonan permohonanMilik(String nomor, Long idPengguna) {
        Permohonan p = permohonan(nomor);
        if (!p.getIdPengguna().equals(idPengguna)) {
            throw new DataTidakDitemukan("Permohonan " + nomor + " tidak ditemukan.");
        }
        return p;
    }

    public Perseroan perseroan(String idPerseroan) {
        return perseroanRepo.findById(idPerseroan).orElseThrow(() -> new DataTidakDitemukan("Perseroan tidak ditemukan."));
    }

    public List<Permohonan> milik(Long idPengguna) {
        return permohonanRepo.findByIdPenggunaOrderByDiperbaruiPadaDesc(idPengguna);
    }

    public List<Permohonan> berstatus(StatusPermohonan status) {
        return permohonanRepo.findByStatusPermohonan(status);
    }

    public Map<String, Perseroan> perseroanUntuk(Collection<Permohonan> daftar) {
        Map<String, Perseroan> hasil = new HashMap<>();
        for (Perseroan s : perseroanRepo.findAllById(daftar.stream().map(Permohonan::getIdPerseroan).toList())) {
            hasil.put(s.getIdPerseroan(), s);
        }
        return hasil;
    }

    public List<BarisPengurus> pengurus(String idPerseroan) {
        Map<String, Jabatan> jabatan = jabatanRepo.findAll().stream().collect(Collectors.toMap(Jabatan::getKodeJabatan, j -> j));
        List<BarisPengurus> hasil = new ArrayList<>();
        for (Pengurus p : pengurusRepo.findByIdPerseroan(idPerseroan)) {
            Orang o = orangRepo.findById(p.getNik()).orElseThrow();
            Jabatan j = jabatan.get(p.getKodeJabatan());
            hasil.add(new BarisPengurus(o.getNik(), o.getNamaLengkap(), j.getKodeJabatan(), j.getNamaJabatan(), j.getOrgan(),
                    o.getStatusPadanDukcapil(), o.getStatusKswp(), o.getWaktuPadanDukcapil(), o.getWaktuCekKswp(), p.getTanggalMulai()));
        }
        List<String> urutan = List.of("DIRUT", "DIR", "KOMUT", "KOM");
        hasil.sort((a, b) -> Integer.compare(urutan.indexOf(a.kodeJabatan()), urutan.indexOf(b.kodeJabatan())));
        return hasil;
    }

    public List<BarisSaham> saham(String idPerseroan) {
        Perseroan s = perseroan(idPerseroan);
        List<KepemilikanSaham> daftar = sahamRepo.findByIdPerseroanOrderByJumlahLembarDesc(idPerseroan);
        long total = daftar.stream().mapToLong(KepemilikanSaham::getJumlahLembar).sum();
        BigDecimal nominal = s.getNilaiNominalSaham() == null ? BigDecimal.ZERO : s.getNilaiNominalSaham();
        List<BarisSaham> hasil = new ArrayList<>();
        for (KepemilikanSaham k : daftar) {
            Orang o = orangRepo.findById(k.getNik()).orElseThrow();
            BigDecimal persen = total == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(k.getJumlahLembar() * 100)
                    .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
            hasil.add(new BarisSaham(o.getNik(), o.getNamaLengkap(), k.getJumlahLembar(),
                    nominal.multiply(BigDecimal.valueOf(k.getJumlahLembar())), persen, o.getStatusPadanDukcapil(), o.getStatusKswp()));
        }
        return hasil;
    }

    public List<BarisBo> pemilikManfaat(String idPerseroan) {
        Map<String, Set<KriteriaBo>> kriteria = new HashMap<>();
        for (KriteriaPemilikManfaat k : kriteriaRepo.findByIdPerseroan(idPerseroan)) {
            kriteria.computeIfAbsent(k.getNik(), x -> EnumSet.noneOf(KriteriaBo.class)).add(KriteriaBo.valueOf(k.getKriteriaBo()));
        }
        List<BarisBo> hasil = new ArrayList<>();
        for (PemilikManfaat bo : boRepo.findByIdPerseroan(idPerseroan)) {
            Orang o = orangRepo.findById(bo.getNik()).orElseThrow();
            hasil.add(new BarisBo(o.getNik(), o.getNamaLengkap(), kriteria.getOrDefault(o.getNik(), EnumSet.noneOf(KriteriaBo.class)),
                    bo.getTanggalDeklarasi(), o.getStatusPadanDukcapil()));
        }
        return hasil;
    }

    public List<Kbli> kbli(String idPerseroan) {
        List<String> kode = kegiatanRepo.findByIdPerseroan(idPerseroan).stream().map(KegiatanUsaha::getKodeKbli).sorted().toList();
        return kbliRepo.findAllById(kode).stream().sorted((a, b) -> a.getKodeKbli().compareTo(b.getKodeKbli())).toList();
    }

    public Optional<Akta> akta(String nomorPermohonan) {
        return aktaRepo.findByNomorPermohonan(nomorPermohonan);
    }

    /** Semua orang yang terkait perseroan (pengurus, pemegang saham, pemilik manfaat) tanpa duplikasi. */
    public List<Orang> orangTerkait(String idPerseroan) {
        Map<String, Orang> hasil = new LinkedHashMap<>();
        pengurusRepo.findByIdPerseroan(idPerseroan).forEach(p -> hasil.computeIfAbsent(p.getNik(), n -> orangRepo.findById(n).orElseThrow()));
        sahamRepo.findByIdPerseroanOrderByJumlahLembarDesc(idPerseroan)
                .forEach(k -> hasil.computeIfAbsent(k.getNik(), n -> orangRepo.findById(n).orElseThrow()));
        boRepo.findByIdPerseroan(idPerseroan).forEach(b -> hasil.computeIfAbsent(b.getNik(), n -> orangRepo.findById(n).orElseThrow()));
        return new ArrayList<>(hasil.values());
    }

    public Optional<Notaris> notarisPemohon(Permohonan p) {
        return notarisRepo.findByIdPengguna(p.getIdPengguna());
    }

    public Optional<Pengguna> pemohon(Permohonan p) {
        return penggunaRepo.findById(p.getIdPengguna());
    }

    public List<Kbli> cariKbli(String kataKunci) {
        if (kataKunci == null || kataKunci.isBlank()) {
            return kbliRepo.findByTingkatOrderByKodeKbli("KELOMPOK");
        }
        return kbliRepo.cariKelompok(kataKunci.trim());
    }

    public Optional<Kbli> kbliKode(String kode) {
        return kbliRepo.findById(kode);
    }

    /** Menyusun data legalitas lengkap untuk event (skema baku DataLegalitas). */
    public DataLegalitas dataLegalitas(String nomor) {
        Permohonan p = permohonan(nomor);
        Perseroan s = perseroan(p.getIdPerseroan());
        Optional<Notaris> notaris = notarisPemohon(p);
        Optional<Akta> akta = akta(nomor);
        List<DataLegalitas.Pengurus> pengurus = pengurus(s.getIdPerseroan()).stream()
                .map(b -> new DataLegalitas.Pengurus(b.nik(), b.nama(), b.namaJabatan(), b.organ())).toList();
        List<DataLegalitas.Saham> saham = saham(s.getIdPerseroan()).stream()
                .map(b -> new DataLegalitas.Saham(b.nik(), b.nama(), b.lembar(), b.nilai(), b.persen())).toList();
        List<DataLegalitas.PemilikManfaat> bo = pemilikManfaat(s.getIdPerseroan()).stream()
                .map(b -> new DataLegalitas.PemilikManfaat(b.nik(), b.nama(), b.kriteria().stream().map(KriteriaBo::name).toList()))
                .toList();
        List<DataLegalitas.Kegiatan> kbli = kbli(s.getIdPerseroan()).stream()
                .map(k -> new DataLegalitas.Kegiatan(k.getKodeKbli(), k.getJudulKbli())).toList();
        String namaPemohon = pemohon(p).map(Pengguna::getNamaLengkap).orElse("-");
        return new DataLegalitas(p.getNomorPermohonan(), p.getJenisLayanan().name(), s.getIdPerseroan(), s.getNamaPerseroan(),
                s.getSingkatan(), s.getJenisPerseroan().name(), s.getJalan(), s.getKelurahan(), s.getKecamatan(), s.getKabKota(),
                s.getProvinsi(), s.getKodePos(), s.getModalDasar(), s.getModalDisetor(), s.getNilaiNominalSaham(),
                notaris.map(Notaris::getNamaNotaris).orElse(null), notaris.map(Notaris::getKedudukan).orElse(null),
                akta.map(Akta::getNomorAkta).orElse(null), akta.map(Akta::getTanggalAkta).orElse(null),
                pengurus, saham, bo, kbli, p.getIdPengguna(), namaPemohon, p.getTanggalDiajukan());
    }
}
