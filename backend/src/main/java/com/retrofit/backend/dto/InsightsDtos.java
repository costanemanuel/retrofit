package com.retrofit.backend.dto;

import com.retrofit.backend.entity.WardrobeItem;

import java.time.LocalDate;
import java.util.List;

/** Insights: ce porți de fapt, calculat din Outfit Journal + prețurile pieselor. */
public final class InsightsDtos {

    private InsightsDtos() {}

    /**
     * O piesă cu cifrele ei. daysSince = zile de la ultima purtare (sau de când ai adăugat-o, dacă n-ai purtat-o).
     * action = SELL / DONATE pentru piesele de care te poți despărți (altfel null); note = de ce.
     */
    public record ItemStat(WardrobeItem item, int wears, LocalDate lastWorn, long daysSince, Double price,
                           Double costPerWear, String action, String note) {}

    /** O categorie: câte piese ai și ce procent din purtări are. */
    public record CategoryStat(String category, int items, int wears, int share) {}

    public record InsightsResult(
            int totalItems,
            int pricedItems,
            double totalValue,       // suma prețurilor completate
            int activeLast30,        // piese purtate în ultimele 30 de zile
            int activePercent,
            double stuckValue,       // valoarea pieselor nepurtate de 60+ zile
            int outfitsLogged,
            int outfitsThisMonth,
            int streak,              // zile la rând cu o ținută în jurnal
            List<String> headlines,  // concluziile principale, în cuvinte
            List<ItemStat> mostWorn,
            List<ItemStat> bestValue,
            List<ItemStat> worstValue,
            List<ItemStat> unworn,
            List<ItemStat> letGo,
            List<CategoryStat> categories
    ) {}
}
