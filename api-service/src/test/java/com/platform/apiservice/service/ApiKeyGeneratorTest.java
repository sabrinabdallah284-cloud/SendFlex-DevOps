package com.platform.apiservice.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiKeyGeneratorTest {

    private final ApiKeyGenerator generator = new ApiKeyGenerator();

    private static final String CLE_CONNUE =
            "pk_f0e96932_5e844cc6c4ad67b05e10b3f82a161574492b3b68f9156506";

    @Test
    void le_prefix_contient_8_caracteres_hexadecimaux() {
        String prefix = generator.genererPrefix();
        assertTrue(prefix.matches("[0-9a-f]{8}"));
    }

    @Test
    void le_secret_contient_48_caracteres_hexadecimaux() {
        String secret = generator.genererSecret();
        assertTrue(secret.matches("[0-9a-f]{48}"));
    }

    @Test
    void deux_secrets_generes_sont_differents() {
        assertNotEquals(generator.genererSecret(), generator.genererSecret());
    }

    @Test
    void le_hash_a_64_caracteres_et_il_est_stable() {
        String hash = generator.hasher(CLE_CONNUE);
        assertEquals(64, hash.length());
        assertEquals(hash, generator.hasher(CLE_CONNUE));
    }

    @Test
    void le_hash_change_si_la_cle_change() {
        assertNotEquals(generator.hasher("pk_aaaa_1"), generator.hasher("pk_aaaa_2"));
    }

    @Test
    void le_hash_correspond_a_la_valeur_calculee_a_la_main() {
        assertEquals(
                "7b436e9ba594d5c50198dd81a91f001252ee9bfe7f89498a71b56a6eb6a3ef4f",
                generator.hasher(CLE_CONNUE));
    }
}