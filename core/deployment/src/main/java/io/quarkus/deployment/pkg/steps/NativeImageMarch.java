package io.quarkus.deployment.pkg.steps;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import io.quarkus.runtime.graal.GraalVM.Version;

final class NativeImageMarch {

    private static final Pattern NATIVE_FEATURES = Pattern.compile("(?m)^'native'\\R +CPU features: ([A-Z0-9_ +]+)$");
    // Feature sets of haswell and armv8.1-a+aes in Native Image 25.0.
    private static final List<String> HASWELL_FEATURES = List.of("CX8", "CMOV", "FXSR", "MMX", "SSE", "SSE2",
            "SSE3", "SSSE3", "SSE4_1", "SSE4_2", "POPCNT", "LZCNT", "AVX", "AVX2", "AES", "CLMUL",
            "BMI1", "BMI2", "FMA", "F16C");
    private static final List<String> ARMV8_1_AES_FEATURES = List.of("FP", "ASIMD", "CRC32", "LSE", "AES", "PMULL");

    private NativeImageMarch() {
    }

    static boolean shouldProbe(Version version, List<String> args) {
        // Leave other release lines to Native Image. In particular, newer versions select their own AES defaults.
        return version.compareTo(Version.VERSION_25_0_0) >= 0 && version.compareTo(Version.VERSION_25_1_0) < 0
                && args.stream().noneMatch(arg -> arg.startsWith("-march=") || arg.startsWith("-H:MicroArchitecture=")
                        || arg.startsWith("-H:CPUFeatures=") || arg.startsWith("-H:TargetPlatform=")
                        || arg.startsWith("@") || arg.startsWith("--bundle-apply"));
    }

    static Optional<String> select(String machineTypes) {
        var matcher = NATIVE_FEATURES.matcher(machineTypes);
        if (!matcher.find()) {
            return Optional.empty();
        }
        var features = List.of(matcher.group(1).trim().split(" +\\+ +"));
        if (machineTypes.contains("On AMD64, the following machine types are available:")
                && machineTypes.contains("'haswell'")) {
            return Optional.of(features.containsAll(HASWELL_FEATURES) ? "haswell" : "compatibility");
        }
        if (machineTypes.contains("On AArch64, the following machine types are available:")
                && machineTypes.contains("'armv8.1-a'")) {
            return Optional.of(features.containsAll(ARMV8_1_AES_FEATURES) ? "armv8.1-a+aes" : "compatibility");
        }
        return Optional.empty();
    }
}
