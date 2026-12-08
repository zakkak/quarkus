package io.quarkus.deployment.pkg.steps;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import io.quarkus.runtime.graal.GraalVM.Version;

class NativeImageMarchTest {

    private static final String AMD64 = """
            On AMD64, the following machine types are available:

            'haswell'
              CPU features: all of 'x86-64' + SSE3 + SSSE3 + SSE4_1 + SSE4_2 + POPCNT + LZCNT + AVX + AVX2 + AES + CLMUL + BMI1 + BMI2 + FMA + F16C
            'native'
              CPU features: CX8 + CMOV + FXSR + MMX + SSE + SSE2 + SSE3 + SSSE3 + SSE4_1 + SSE4_2 + POPCNT + LZCNT + AVX + AVX2 + AES + CLMUL + BMI1 + BMI2 + FMA + F16C + AVX512F
            """;
    private static final String AARCH64 = """
            On AArch64, the following machine types are available:

            'armv8-a'
              CPU features: FP + ASIMD
            'armv8.1-a'
              CPU features: all of 'armv8-a' + CRC32 + LSE
            'native'
              CPU features: FP + ASIMD + AES + PMULL + CRC32 + LSE + SHA1 + SHA2
            """;

    @Test
    void selectsHaswellOnlyWhenAllFeaturesAreAvailable() {
        assertThat(NativeImageMarch.select(AMD64)).contains("haswell");
        assertThat(NativeImageMarch
                .select(AMD64.replace("CLMUL + BMI1 + BMI2 + FMA + F16C + AVX512F", "BMI1 + BMI2 + FMA + F16C")))
                .contains("compatibility");
    }

    @Test
    void selectsAarch64TargetOnlyWhenAllFeaturesAreAvailable() {
        assertThat(NativeImageMarch.select(AARCH64)).contains("armv8.1-a+aes");
        assertThat(NativeImageMarch.select(AARCH64.replace(" + PMULL", ""))).contains("compatibility");
        assertThat(NativeImageMarch.select(AARCH64.replace(" + LSE + SHA1", " + SHA1"))).contains("compatibility");
    }

    @Test
    void leavesUnknownOutputAndArchitecturesToNativeImage() {
        assertThat(NativeImageMarch.select("Unexpected native-image output")).isEmpty();
        assertThat(NativeImageMarch.select(AARCH64.replace("AArch64", "RISCV64"))).isEmpty();
    }

    @Test
    void probesOnlyNativeImage25_0() {
        assertThat(NativeImageMarch.shouldProbe(Version.VERSION_25_0_4, List.of("-O2"))).isTrue();
        assertThat(NativeImageMarch.shouldProbe(Version.VERSION_24_2_0, List.of())).isFalse();
        assertThat(NativeImageMarch.shouldProbe(Version.VERSION_25_1_0, List.of())).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = { "-march=native", "-march=compatibility", "-H:MicroArchitecture=x86-64-v2",
            "-H:CPUFeatures=AES", "-H:TargetPlatform=linux-aarch64", "@native-image.args", "--bundle-apply=app.nib" })
    void respectsExplicitOrOpaqueTargetOptions(String arg) {
        assertThat(NativeImageMarch.shouldProbe(Version.VERSION_25_0_4, List.of(arg))).isFalse();
    }
}
