package id.go.ahu.sabh.arsitektur;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/**
 * Menjaga agar susunan modul tetap sesuai rancangan arsitektur P12: modul inti saling bergantung satu arah,
 * basis data zona hanya diakses pemiliknya, dan simulator mitra hanya dipanggil lewat Gateway Integrasi K/L.
 */
@DisplayName("Aturan arsitektur modul (ArchUnit)")
class ArsitekturTest {

    private static final String DASAR = "id.go.ahu.sabh";
    private static final JavaClasses KELAS = new ClassFileImporter().withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
            .importPackages(DASAR);

    @Test
    @DisplayName("Tidak ada ketergantungan melingkar antarmodul inti")
    void tanpaSiklus() {
        slices().matching(DASAR + ".(*)..").should().beFreeOfCycles()
                .ignoreDependency(com.tngtech.archunit.base.DescribedPredicate.alwaysTrue(),
                        com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage(DASAR + ".web..", DASAR + ".contoh.."))
                .check(KELAS);
    }

    @Test
    @DisplayName("Modul bersama tidak bergantung pada modul layanan")
    void bersamaMandiri() {
        noClasses().that().resideInAPackage(DASAR + ".bersama..").should().dependOnClassesThat()
                .resideInAnyPackage(DASAR + ".akun..", DASAR + ".nama..", DASAR + ".pengajuan..", DASAR + ".pnbp..", DASAR + ".verifikasi..",
                        DASAR + ".dokumen..", DASAR + ".pencarian..", DASAR + ".notifikasi..", DASAR + ".integrasi..", DASAR + ".simulasi..",
                        DASAR + ".web..", DASAR + ".contoh..")
                .check(KELAS);
    }

    @Test
    @DisplayName("Simulator mitra hanya dipanggil Gateway Integrasi K/L (dan alat demonstrasi)")
    void simulatorLewatGateway() {
        noClasses().that().resideOutsideOfPackages(DASAR + ".simulasi..", DASAR + ".integrasi..", DASAR + ".contoh..", DASAR + ".web.admin..")
                .should().dependOnClassesThat().resideInAPackage(DASAR + ".simulasi..")
                .because("layanan inti hanya boleh berbicara dengan sistem mitra lewat anti-corruption layer")
                .check(KELAS);
    }

    @Test
    @DisplayName("Basis data zona hanya diakses modul pemiliknya")
    void aksesZona() {
        classes().that().haveSimpleName("Zona2Jdbc").should().onlyBeAccessed().byAnyPackage(DASAR + ".pencarian..", DASAR + ".bersama..").check(KELAS);
        classes().that().haveSimpleName("Zona3Jdbc").should().onlyBeAccessed().byAnyPackage(DASAR + ".integrasi..", DASAR + ".bersama..").check(KELAS);
        classes().that().haveSimpleName("DokumenJdbc").should().onlyBeAccessed().byAnyPackage(DASAR + ".dokumen..", DASAR + ".bersama..").check(KELAS);
    }

    @Test
    @DisplayName("Modul dokumen dan pencarian tidak membaca tabel pengajuan secara langsung (hanya lewat event)")
    void lewatEvent() {
        noClasses().that().resideInAnyPackage(DASAR + ".dokumen..", DASAR + ".pencarian..").should().dependOnClassesThat()
                .resideInAPackage(DASAR + ".pengajuan..").check(KELAS);
    }
}
