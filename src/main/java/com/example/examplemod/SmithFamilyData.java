package com.example.examplemod;

import java.util.List;
import java.util.Locale;
import java.util.Random;

public final class SmithFamilyData {

    private static final List<String> RICK_VARIANTS = List.of(
            "Рик C-137", "Простой Рик", "Толстый Рик", "Рик-Кроненберг", "Офисный Рик"
    );
    private static final List<String> MORTY_VARIANTS = List.of(
            "Морти", "Умный Морти", "Морти-боец", "Сонный Морти", "Морти с бластером"
    );
    private static final List<String> BETH_VARIANTS = List.of(
            "Бет", "Доктор Бет", "Бет-хирург", "Космическая Бет", "Бет с вином"
    );
    private static final List<String> JERRY_VARIANTS = List.of(
            "Джерри", "Джерри-пчеловод", "Джерри-маркетолог", "Джерри-выживальщик", "Джерри с клюшками"
    );
    private static final List<String> SUMMER_VARIANTS = List.of(
            "Саммер", "Саммер-лидер", "Саммер-механик", "Саммер с катаной", "Саммер-стример"
    );

    private SmithFamilyData() {}

    public record Family(
            String universeCode,
            String rick,
            String morty,
            String beth,
            String jerry,
            String summer
    ) {
        public List<String> allMembers() {
            return List.of(rick, morty, beth, jerry, summer);
        }
    }

    public static Family forUniverse(String rawCode) {
        String code = rawCode == null ? "c-137" : rawCode.trim().toLowerCase(Locale.ROOT);
        long seed = fnv1a64(code);
        Random rng = new Random(seed);

        return new Family(
                code.toUpperCase(Locale.ROOT),
                RICK_VARIANTS.get(rng.nextInt(RICK_VARIANTS.size())),
                MORTY_VARIANTS.get(rng.nextInt(MORTY_VARIANTS.size())),
                BETH_VARIANTS.get(rng.nextInt(BETH_VARIANTS.size())),
                JERRY_VARIANTS.get(rng.nextInt(JERRY_VARIANTS.size())),
                SUMMER_VARIANTS.get(rng.nextInt(SUMMER_VARIANTS.size()))
        );
    }

    private static long fnv1a64(String text) {
        long hash = 0xcbf29ce484222325L;
        for (int i = 0; i < text.length(); i++) {
            hash ^= text.charAt(i);
            hash *= 0x100000001b3L;
        }
        return hash;
    }
}