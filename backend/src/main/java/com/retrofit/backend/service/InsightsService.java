package com.retrofit.backend.service;

import com.retrofit.backend.dto.InsightsDtos.CategoryStat;
import com.retrofit.backend.dto.InsightsDtos.InsightsResult;
import com.retrofit.backend.dto.InsightsDtos.ItemStat;
import com.retrofit.backend.entity.OutfitLog;
import com.retrofit.backend.entity.WardrobeItem;
import com.retrofit.backend.repository.OutfitLogRepository;
import com.retrofit.backend.service.BuyCheckService.Piece;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Insights: ce porți DE FAPT, calculat din Outfit Journal (fiecare ținută salvată = o purtare pentru fiecare piesă
 * din ea) și din prețurile pieselor.
 *  - cost per wear REAL = preț ÷ de câte ori ai purtat piesa
 *  - garderoba activă = câte piese ai purtat în ultimele 30 de zile
 *  - bani "blocați" = valoarea pieselor nepurtate de 60+ zile
 *  - Sell / Donate = piese nepurtate de mult (sau niciodată), ori dubluri pe care nu le alegi
 *  - streak = zile la rând în care ai salvat o ținută (bucla zilnică cu "Today")
 */
@Service
public class InsightsService {

    private static final int UNWORN_DAYS = 60;
    private static final int LET_GO_DAYS = 180;
    private static final int NEW_PIECE_DAYS = 30; // piesele adăugate de curând nu sunt "nepurtate" încă
    private static final double SELL_FROM = 150;  // lei: de la prețul ăsta merită vândută, sub el donată

    private final WardrobeService wardrobe;
    private final OutfitLogRepository logs;

    public InsightsService(WardrobeService wardrobe, OutfitLogRepository logs) {
        this.wardrobe = wardrobe;
        this.logs = logs;
    }

    private static final int BEST_VALUE_MIN_WEARS = 3;

    private record Usage(int wears, LocalDate last) {}

    @Transactional(readOnly = true)
    public InsightsResult insights(Long userId) {
        LocalDate today = LocalDate.now();
        List<WardrobeItem> items = wardrobe.list(userId);
        List<OutfitLog> journal = logs.findByUserId(userId);

        // 1. Purtările fiecărei piese
        Map<Long, Usage> usage = new HashMap<>();
        Set<LocalDate> loggedDays = new HashSet<>();
        int thisMonth = 0;
        for (OutfitLog log : journal) {
            LocalDate d = log.getWornDate() != null ? log.getWornDate()
                    : log.getCreatedAt() != null ? log.getCreatedAt().toLocalDate() : null;
            if (d == null) continue;
            loggedDays.add(d);
            if (d.getYear() == today.getYear() && d.getMonth() == today.getMonth()) thisMonth++;
            for (WardrobeItem i : log.getItems()) {
                usage.merge(i.getId(), new Usage(1, d),
                        (a, b) -> new Usage(a.wears() + 1, a.last().isAfter(b.last()) ? a.last() : b.last()));
            }
        }

        // 2. Cifrele pe piesă
        List<ItemStat> stats = new ArrayList<>();
        for (WardrobeItem i : items) {
            Usage u = usage.getOrDefault(i.getId(), new Usage(0, null));
            LocalDate since = u.last() != null ? u.last()
                    : i.getAddedAt() != null ? i.getAddedAt().toLocalDate() : today;
            Double price = i.getPrice() != null && i.getPrice() > 0 ? i.getPrice() : null;
            Double cpw = price == null ? null : round(price / Math.max(1, u.wears()));
            stats.add(new ItemStat(i, u.wears(), u.last(), ChronoUnit.DAYS.between(since, today), price, cpw, null, null));
        }

        // 3. Totaluri
        int priced = (int) stats.stream().filter(s -> s.price() != null).count();
        double totalValue = round(stats.stream().filter(s -> s.price() != null).mapToDouble(ItemStat::price).sum());
        int active = (int) stats.stream().filter(s -> s.lastWorn() != null && s.daysSince() <= 30).count();
        int activePct = items.isEmpty() ? 0 : Math.round(100f * active / items.size());

        List<ItemStat> unworn = stats.stream()
                .filter(s -> s.daysSince() >= UNWORN_DAYS && (s.lastWorn() != null || addedDaysAgo(s.item(), today) >= NEW_PIECE_DAYS))
                .sorted(Comparator.comparingLong(ItemStat::daysSince).reversed())
                .toList();
        double stuck = round(unworn.stream().filter(s -> s.price() != null).mapToDouble(ItemStat::price).sum());

        List<ItemStat> mostWorn = stats.stream().filter(s -> s.wears() > 0)
                .sorted(Comparator.comparingInt(ItemStat::wears).reversed()).limit(5).toList();
        // „Best value” are sens doar după câteva purtări (altfel o piesă purtată o dată ar fi și cea mai bună, și cea mai scumpă)
        List<ItemStat> bestValue = stats.stream().filter(s -> s.costPerWear() != null && s.wears() >= BEST_VALUE_MIN_WEARS)
                .sorted(Comparator.comparingDouble(ItemStat::costPerWear)).limit(3).toList();
        List<ItemStat> worstValue = stats.stream().filter(s -> s.costPerWear() != null && !bestValue.contains(s))
                .sorted(Comparator.comparingDouble(ItemStat::costPerWear).reversed()).limit(3).toList();

        // 4. De ce te poți despărți: nepurtate de 6 luni / niciodată în 3 luni, sau dubluri pe care nu le alegi
        Map<WardrobeItem, Piece> pieces = new LinkedHashMap<>();
        for (WardrobeItem i : items) {
            pieces.put(i, Piece.of(i.getEffectiveName(), i.getEffectiveCategory(), i.getEffectiveColor(),
                    i.getEffectiveFabric(), i.getEffectivePattern(), i.getFit(), i.getSeason()));
        }
        List<ItemStat> letGo = new ArrayList<>();
        for (ItemStat s : stats) {
            String note = null;
            if (s.lastWorn() == null && addedDaysAgo(s.item(), today) >= 90) {
                note = "Never worn in " + addedDaysAgo(s.item(), today) + " days.";
            } else if (s.lastWorn() != null && s.daysSince() >= LET_GO_DAYS) {
                note = "Not worn in " + s.daysSince() + " days.";
            } else if (s.daysSince() >= UNWORN_DAYS) {
                Piece mine = pieces.get(s.item());
                Optional<ItemStat> twin = stats.stream()
                        .filter(o -> o != s && o.wears() > s.wears() * 2 + 2
                                && BuyCheckService.isDuplicate(mine, pieces.get(o.item())))
                        .findFirst();
                if (twin.isPresent()) note = "You always pick the " + twin.get().item().getEffectiveName() + " instead.";
            }
            if (note != null) {
                String action = s.price() != null && s.price() >= SELL_FROM ? "SELL" : "DONATE";
                letGo.add(new ItemStat(s.item(), s.wears(), s.lastWorn(), s.daysSince(), s.price(), s.costPerWear(), action, note));
            }
        }
        letGo.sort(Comparator.comparingLong(ItemStat::daysSince).reversed());

        // 5. Categoriile
        int totalWears = stats.stream().mapToInt(ItemStat::wears).sum();
        Map<String, int[]> byCat = new LinkedHashMap<>();
        for (ItemStat s : stats) {
            int[] c = byCat.computeIfAbsent(s.item().getEffectiveCategory() == null ? "Other" : s.item().getEffectiveCategory(), k -> new int[2]);
            c[0]++;
            c[1] += s.wears();
        }
        List<CategoryStat> categories = byCat.entrySet().stream()
                .map(e -> new CategoryStat(e.getKey(), e.getValue()[0], e.getValue()[1],
                        totalWears == 0 ? 0 : Math.round(100f * e.getValue()[1] / totalWears)))
                .sorted(Comparator.comparingInt(CategoryStat::items).reversed()).toList();

        int streak = streak(loggedDays, today);

        // 6. Concluziile, în cuvinte
        List<String> headlines = new ArrayList<>();
        if (journal.isEmpty()) {
            headlines.add("Log what you wear (Today → “I wore this”) and your insights appear here.");
        } else {
            headlines.add("You wore " + activePct + "% of your wardrobe in the last 30 days.");
            if (stuck > 0) headlines.add(money(stuck) + " lei is sitting in pieces you haven't worn in 60+ days.");
            if (!bestValue.isEmpty()) {
                ItemStat b = bestValue.get(0);
                headlines.add("Best value so far: " + b.item().getEffectiveName() + " — " + money(b.costPerWear()) + " lei per wear after " + b.wears() + " wears.");
            }
            if (streak >= 2) headlines.add(streak + "-day streak — keep logging with Today.");
        }
        if (priced < items.size() / 2 && !items.isEmpty()) {
            headlines.add("Add prices to your pieces to see what each wear really costs.");
        }

        return new InsightsResult(items.size(), priced, totalValue, active, activePct, stuck, journal.size(), thisMonth,
                streak, headlines, mostWorn, bestValue, worstValue, unworn.stream().limit(8).toList(),
                letGo.stream().limit(8).toList(), categories);
    }

    /** Zile la rând cu ținută salvată, numărate de azi (sau de ieri, dacă azi încă n-ai salvat). */
    static int streak(Set<LocalDate> days, LocalDate today) {
        LocalDate d = days.contains(today) ? today : today.minusDays(1);
        int n = 0;
        while (days.contains(d)) {
            n++;
            d = d.minusDays(1);
        }
        return n;
    }

    private static long addedDaysAgo(WardrobeItem i, LocalDate today) {
        return i.getAddedAt() == null ? 999 : ChronoUnit.DAYS.between(i.getAddedAt().toLocalDate(), today);
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static String money(double v) {
        return v == Math.floor(v) ? String.format(Locale.ROOT, "%,.0f", v) : String.format(Locale.ROOT, "%,.2f", v);
    }
}
