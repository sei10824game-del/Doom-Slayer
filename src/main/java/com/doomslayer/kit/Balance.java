package com.doomslayer.kit;

import java.util.HashMap;
import java.util.Map;

/**
 * Damage factors that bring every kit's measured output (SELFTEST KIT lines, executions excluded) into the 15-32 dps band, so slayers can be pitted against each other.
 * After changing a kit's attacks: run the self-test, and adjust its factor if the reported dps leaves the band.
 */
final class Balance {
    private Balance() {}
    private static final Map<String, Float> F = factors();
    static void apply(SlayerKit k) { k.dmgMult *= F.getOrDefault(k.id, 1f); }
    private static Map<String, Float> factors() {
        Map<String, Float> m = new HashMap<>();
        m.put("doom1_marine", 0.78f); m.put("doom64_marine", 0.72f); m.put("doom_eternal_slayer", 0.89f); m.put("dark_ages_slayer", 0.87f); m.put("brutal_doom_marine", 0.71f);
        m.put("halo2_chief", 0.87f); m.put("omori", 1.65f); m.put("chara", 1.28f); m.put("sekiro_wolf", 0.82f); m.put("siffrin", 1.09f);
        m.put("zelda_loz_link", 1.08f); m.put("zelda2_link", 1.23f); m.put("zelda_alttp_link", 1.61f); m.put("zelda_la_link", 1.88f); m.put("zelda_oot_link", 1.76f);
        m.put("zelda_oot_young_link", 1.92f); m.put("zelda_mm_link", 1.15f); m.put("zelda_oracle_link", 1.7f); m.put("zelda_fs_link", 1.11f); m.put("zelda_ww_link", 2.14f);
        m.put("zelda_mc_link", 1.65f); m.put("zelda_tp_link", 1.79f); m.put("zelda_tp_wolf_link", 1.9f); m.put("zelda_ph_link", 1.61f); m.put("zelda_st_link", 1.67f);
        m.put("zelda_st_zelda", 1.74f); m.put("zelda_ss_link", 1.56f); m.put("zelda_albw_link", 1.81f); m.put("zelda_tfh_link", 1.26f); m.put("zelda_botw_link", 1.28f);
        m.put("zelda_totk_link", 1.43f); m.put("zelda_eow_zelda", 1.17f); m.put("zelda_hw_link", 1.49f); m.put("zelda_hw_zelda", 1.58f); m.put("zelda_hw_impa", 1.21f);
        m.put("zelda_hw_lana", 1.34f); m.put("zelda_hw_linkle", 1.18f); m.put("zelda_aoc_link", 1.55f); m.put("zelda_aoc_zelda", 1.74f); m.put("eastward_sam", 1.5f);
        m.put("doom2016_slayer", .83f);
        m.put("eastward_john", 1.18f);
        m.put("dead_space_extraction_gabe", 1.12f);
        m.put("blasphemous_penitent", 1.1f);
        return m;
    }
}
