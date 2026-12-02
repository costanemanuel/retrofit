package com.retrofit.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.retrofit.backend.dto.BuyCheckDtos.Alternative;
import com.retrofit.backend.dto.BuyCheckDtos.BuyCheckResult;
import com.retrofit.backend.dto.BuyCheckDtos.ColourOption;
import com.retrofit.backend.dto.BuyCheckDtos.NextBuy;
import com.retrofit.backend.dto.BuyCheckDtos.RuleCheck;
import com.retrofit.backend.dto.WardrobeDtos.ScanResult;
import com.retrofit.backend.dto.WardrobeDtos.WardrobeItemRequest;
import com.retrofit.backend.entity.User;
import com.retrofit.backend.entity.WardrobeItem;
import com.retrofit.backend.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * "Should I buy it?" — un sistem hibrid:
 *   1. AI-ul (Gemini) RECUNOAȘTE haina din poză (aceeași scanare ca la "Scan a piece").
 *   2. Codul de aici CALCULEAZĂ, din garderoba reală, exact și mereu la fel:
 *        - dubluri: piese de ACELAȘI TIP (ex. Chelsea boots), din aceeași familie de culoare, purtate în același anotimp
 *        - potriviri: piesele cu care se combină (Color Theory + anotimp + un singur model)
 *        - ținute noi complete: top + jos + încălțăminte, toate compatibile și cu maximum 3 culori (Regula VI)
 *        - goluri: categorii / anotimpuri / culori / tipuri pe care nu le ai (ex. "primele ghete maro de iarnă")
 *        - verificarea REGULILOR din pagina Rules of Fashion (II, III, IV, V, VI, VII, VIII, IX) + stilul tău
 *        - cea mai bună CULOARE pentru piesa asta: o "probăm" în fiecare culoare din paletă și o păstrăm pe cea cu scorul cel mai mare
 *        - ALTERNATIVE: alte tipuri din aceeași categorie, fiecare în culoarea cea mai bună, ordonate după scor
 *        - cost per wear, dacă userul a scris prețul
 *      și din toate acestea un scor 0–100 → BUY / THINK / SKIP.
 *   3. AI-ul scrie 2–3 fraze de sfat DOAR pe baza rezultatelor de mai sus (nu inventează).
 */
@Service
public class BuyCheckService {

    /** Culorile din formular, cu codurile lor (aceleași ca în site și în aplicație). */
    static final Map<String, String> PALETTE = new LinkedHashMap<>();
    static {
        PALETTE.put("Cream", "#F3EAD9");
        PALETTE.put("Ivory White", "#FAFAFA");
        PALETTE.put("Sand Beige", "#D8C8B0");
        PALETTE.put("Camel", "#C19A6B");
        PALETTE.put("Taupe", "#8B7D6B");
        PALETTE.put("Espresso Brown", "#3B281E");
        PALETTE.put("Chocolate Brown", "#5C3A21");
        PALETTE.put("Olive", "#4A5D23");
        PALETTE.put("Sage Green", "#7A8B74");
        PALETTE.put("Forest Green", "#1B2D1E");
        PALETTE.put("Navy", "#1B2A4A");
        PALETTE.put("Slate Blue", "#536878");
        PALETTE.put("Light Blue", "#AFC4D6");
        PALETTE.put("Charcoal", "#36454F");
        PALETTE.put("Heather Grey", "#9AA0A6");
        PALETTE.put("Burgundy", "#631D28");
        PALETTE.put("Terracotta", "#A44A3F");
        PALETTE.put("Mustard Ochre", "#C49133");
        PALETTE.put("Black", "#1A1A1A");
    }

    /** Neutrele merg cu aproape orice (regula de bază din Color Theory). */
    static final Set<String> NEUTRALS = Set.of("Cream", "Ivory White", "Sand Beige", "Camel", "Taupe",
            "Espresso Brown", "Chocolate Brown", "Navy", "Charcoal", "Heather Grey", "Black");

    /** Regula V (The Earth Palette): tonurile de pământ, piatră și piele veche. */
    static final Set<String> EARTH = Set.of("Cream", "Camel", "Navy", "Olive", "Charcoal", "Forest Green",
            "Burgundy", "Taupe", "Espresso Brown", "Chocolate Brown", "Sand Beige");

    /** Familia de culoare: două piese din aceeași familie arată "la fel" pentru ochi (ex. Espresso și Chocolate = maro). */
    private static final Map<String, String> FAMILY = Map.ofEntries(
            Map.entry("Cream", "cream"), Map.entry("Ivory White", "white"), Map.entry("Sand Beige", "beige"),
            Map.entry("Camel", "camel"), Map.entry("Taupe", "taupe"), Map.entry("Espresso Brown", "brown"),
            Map.entry("Chocolate Brown", "brown"), Map.entry("Olive", "green"), Map.entry("Sage Green", "green"),
            Map.entry("Forest Green", "green"), Map.entry("Navy", "navy"), Map.entry("Slate Blue", "blue"),
            Map.entry("Light Blue", "blue"), Map.entry("Charcoal", "grey"), Map.entry("Heather Grey", "grey"),
            Map.entry("Burgundy", "burgundy"), Map.entry("Terracotta", "red"), Map.entry("Mustard Ochre", "yellow"),
            Map.entry("Black", "black"));

    /** Regula IV: țesături naturale, cu greutate și textură. */
    private static final Set<String> NATURAL = Set.of("Wool", "Cashmere", "Merino Wool", "Cotton", "Linen", "Tweed",
            "Flannel", "Denim", "Corduroy", "Leather", "Suede", "Silk", "Heavyweight Cotton / Fleece", "French Terry");
    private static final Set<String> SYNTHETIC = Set.of("Polyester / Dry-Fit", "Performance / Technical Knit");

    /** Regula II: croieli extreme, care se luptă cu proporțiile corpului. */
    private static final Set<String> EXTREME_FITS = Set.of("Skinny Fit", "Oversized Fit", "Balloon Fit", "Barrel Fit");

    /** Regula VIII: logo-uri, imprimeuri, scris. */
    private static final Pattern LOGO = Pattern.compile("logo|graphic|print|slogan|lettering|monogram|branded",
            Pattern.CASE_INSENSITIVE);

    /**
     * Tipul piesei, recunoscut din nume / croială (ex. "Brown Leather Chelsea Boots" → Chelsea boots).
     * warm = se poartă iarna. essential = îl propunem ca alternativă.
     * Ordinea contează: primul tip care se potrivește câștigă (ex. "T-shirt" înaintea lui "Shirt").
     */
    record Kind(String category, String label, Pattern re, boolean warm, boolean essential) {}

    private static Kind kind(String category, String label, String regex, boolean warm, boolean essential) {
        return new Kind(category, label, Pattern.compile(regex, Pattern.CASE_INSENSITIVE), warm, essential);
    }

    static final List<Kind> KINDS = List.of(
            kind("Footwear", "Chelsea boots", "chels", true, true),
            kind("Footwear", "Chukka boots", "chukka|desert", true, true),
            kind("Footwear", "Boots", "boot", true, false),
            kind("Footwear", "Sneakers", "sneaker|trainer|running|tennis", false, true),
            kind("Footwear", "Loafers", "loafer|moccasin|driver", false, true),
            kind("Footwear", "Derby shoes", "derby", false, true),
            kind("Footwear", "Oxford shoes", "oxford|dress shoe", false, false),
            kind("Footwear", "Brogues", "brogue|wingtip", false, false),
            kind("Footwear", "Monk straps", "monk", false, false),
            kind("Footwear", "Sandals", "sandal|espadrille|slide|flip", false, false),
            kind("Outerwear", "Puffer jacket", "puffer|down jacket|quilted", true, true),
            kind("Outerwear", "Parka", "parka", true, false),
            kind("Outerwear", "Trench coat", "trench|\\bmac\\b", false, true),
            kind("Outerwear", "Leather jacket", "leather jacket|biker", false, false),
            kind("Outerwear", "Bomber jacket", "bomber", false, false),
            kind("Outerwear", "Denim jacket", "denim|trucker", false, false),
            kind("Outerwear", "Overcoat", "coat", true, true),
            kind("Tops", "Knitwear", "sweater|jumper|knit|cardigan|pullover|turtleneck", true, true),
            kind("Tops", "Polo shirt", "polo", false, true),
            kind("Tops", "T-shirt", "t-?shirt|\\btee\\b", false, true),
            kind("Tops", "Shirt", "shirt", false, true),
            kind("Bottoms", "Jeans", "jean|denim", false, true),
            kind("Bottoms", "Chinos", "chino", false, true),
            kind("Bottoms", "Shorts", "shorts", false, false),
            kind("Bottoms", "Trousers", "trouser|pant|slack", false, true),
            kind("Tailoring", "Suit", "suit", false, true),
            kind("Tailoring", "Blazer", "blazer|sport coat|jacket", false, true),
            // accesoriile: doar ca să le recunoaștem tipul (un ceas nu e „aproape” de o pereche de mănuși)
            kind("Accessories", "Pocket square", "pocket square", false, false),
            kind("Accessories", "Watch", "watch", false, false),
            kind("Accessories", "Belt", "belt", false, false),
            kind("Accessories", "Gloves", "glove", true, false),
            kind("Accessories", "Tie", "\\btie\\b|bowtie|necktie", false, false),
            kind("Accessories", "Scarf", "scarf|muffler", true, false),
            kind("Accessories", "Sunglasses", "sunglass", false, false),
            kind("Accessories", "Bag", "bag|briefcase|weekender|tote|backpack", false, false),
            kind("Accessories", "Wallet", "wallet|cardholder", false, false),
            kind("Accessories", "Hat", "\\bhat\\b|\\bcap\\b|beanie", false, false));

    /** Stilul ales în onboarding → tipurile care i se potrivesc / care îl contrazic. */
    static final Map<String, Set<String>> STYLE_FAVOURS = Map.of(
            "Classic & Tailored", Set.of("Suit", "Blazer", "Oxford shoes", "Derby shoes", "Loafers", "Brogues", "Monk straps",
                    "Chelsea boots", "Overcoat", "Trench coat", "Shirt", "Trousers", "Knitwear"),
            "Smart Casual", Set.of("Chinos", "Knitwear", "Loafers", "Chelsea boots", "Chukka boots", "Shirt", "Polo shirt",
                    "Blazer", "Derby shoes", "Trench coat", "Overcoat"),
            "Quiet Luxury", Set.of("Knitwear", "Overcoat", "Loafers", "Trousers", "Polo shirt", "Chelsea boots", "Shirt",
                    "Blazer", "Suit"),
            "Minimalist", Set.of("Sneakers", "T-shirt", "Trousers", "Overcoat", "Knitwear", "Chelsea boots", "Shirt"),
            "Rugged & Workwear", Set.of("Jeans", "Boots", "Chukka boots", "Chelsea boots", "Denim jacket", "Leather jacket",
                    "Parka", "Shirt", "Knitwear"),
            "Streetwear", Set.of("Sneakers", "T-shirt", "Jeans", "Bomber jacket", "Puffer jacket", "Denim jacket"));
    private static final Map<String, Set<String>> STYLE_AVOIDS = Map.of(
            "Classic & Tailored", Set.of("Sneakers", "Shorts", "Bomber jacket", "Puffer jacket"),
            "Quiet Luxury", Set.of("Bomber jacket", "Puffer jacket", "Shorts"),
            "Streetwear", Set.of("Suit", "Oxford shoes", "Monk straps", "Brogues"));

    /**
     * Culorile care au sens pentru un tip de piesă (nu propunem ghete crem de iarnă sau sneakers bordo).
     * Căutăm întâi după tip, apoi după categorie; altfel, toată paleta.
     */
    private static final List<String> BOOT_COLOURS = List.of("Espresso Brown", "Chocolate Brown", "Camel", "Taupe",
            "Sand Beige", "Black", "Burgundy");
    private static final List<String> SHOE_COLOURS = List.of("Espresso Brown", "Chocolate Brown", "Camel", "Burgundy",
            "Black", "Taupe");
    private static final Map<String, List<String>> KIND_COLOURS = Map.ofEntries(
            Map.entry("Chelsea boots", BOOT_COLOURS), Map.entry("Chukka boots", BOOT_COLOURS), Map.entry("Boots", BOOT_COLOURS),
            Map.entry("Loafers", SHOE_COLOURS), Map.entry("Derby shoes", SHOE_COLOURS), Map.entry("Oxford shoes", SHOE_COLOURS),
            Map.entry("Brogues", SHOE_COLOURS), Map.entry("Monk straps", SHOE_COLOURS),
            Map.entry("Sneakers", List.of("Ivory White", "Cream", "Black", "Navy", "Heather Grey", "Sand Beige")),
            Map.entry("Sandals", List.of("Camel", "Chocolate Brown", "Espresso Brown", "Black", "Sand Beige")),
            Map.entry("Jeans", List.of("Navy", "Slate Blue", "Light Blue", "Black", "Charcoal", "Ivory White")),
            Map.entry("Shirt", List.of("Ivory White", "Light Blue", "Cream", "Sand Beige", "Navy", "Olive", "Sage Green",
                    "Heather Grey", "Charcoal", "Black")));
    private static final Map<String, List<String>> CATEGORY_COLOURS = Map.of(
            "Footwear", SHOE_COLOURS,
            "Outerwear", List.of("Camel", "Navy", "Charcoal", "Olive", "Black", "Taupe", "Sand Beige", "Espresso Brown", "Forest Green"),
            "Tailoring", List.of("Navy", "Charcoal", "Heather Grey", "Camel", "Olive", "Taupe", "Espresso Brown",
                    "Forest Green", "Black", "Sand Beige"),
            "Bottoms", List.of("Navy", "Charcoal", "Heather Grey", "Sand Beige", "Cream", "Olive", "Taupe", "Camel", "Black",
                    "Espresso Brown"));

    private static List<String> coloursFor(Kind kind, String category) {
        if (kind != null && KIND_COLOURS.containsKey(kind.label())) return KIND_COLOURS.get(kind.label());
        return CATEGORY_COLOURS.getOrDefault(category, new ArrayList<>(PALETTE.keySet()));
    }

    private static final List<String> ALL_SEASONS = List.of("Spring", "Summer", "Autumn", "Winter");
    private static final Pattern COLOR_PART = Pattern.compile("^(.*?)\\s*\\((#[0-9A-Fa-f]{6})\\)$");
    private static final int MAX_COUNT = 999;

    /** „12 new complete outfits” sau, peste limita de numărare, „hundreds of new complete outfits” (999+ părea inventat). */
    static String outfitsText(int n) {
        if (n >= MAX_COUNT) return "hundreds of new complete outfits";
        return n + " new complete outfit" + (n == 1 ? "" : "s");
    }

    private final GarmentScanService scanner;
    private final WardrobeService wardrobe;
    private final GeminiClient gemini;
    private final UserRepository users;

    public BuyCheckService(GarmentScanService scanner, WardrobeService wardrobe, GeminiClient gemini, UserRepository users) {
        this.scanner = scanner;
        this.wardrobe = wardrobe;
        this.gemini = gemini;
        this.users = users;
    }

    /** Poza din magazin → recunoaștere AI → analiză. */
    public BuyCheckResult scanAndAnalyze(Long userId, String base64, Double price) {
        ScanResult scan = scanner.scan(userId, base64);
        return analyze(userId, toRequest(scan), price);
    }

    /** Analiza unei piese (deja recunoscută sau corectată de user). */
    public BuyCheckResult analyze(Long userId, WardrobeItemRequest piece, Double price) {
        Piece cand = Piece.of(piece.customName(), piece.category(), piece.color(), piece.fabric(), piece.pattern(),
                piece.fit(), piece.season());
        Map<WardrobeItem, Piece> pieces = new LinkedHashMap<>();
        for (WardrobeItem item : wardrobe.list(userId)) {
            pieces.put(item, Piece.of(item.getEffectiveName(), item.getEffectiveCategory(), item.getEffectiveColor(),
                    item.getEffectiveFabric(), item.getEffectivePattern(), item.getFit(), item.getSeason()));
        }
        String style = userId == null ? null : users.findById(userId).map(User::getPreferredStyle).orElse(null);

        Eval e = evaluate(cand, piece.notes(), pieces, style, true);

        // Cea mai bună culoare: aceeași piesă, "probată" în fiecare culoare din paletă
        //   (doar culorile care au sens pentru tipul piesei; la egalitate câștigă mai multe ținute, apoi mai multe potriviri)
        List<ColourOption> bestColours = coloursFor(cand.kind, cand.category).stream()
                .map(name -> {
                    Eval v = evaluate(cand.withColour(name, PALETTE.get(name)), piece.notes(), pieces, style, false);
                    return Map.entry(new ColourOption(name, PALETTE.get(name), v.score, v.outfits, v.similar.size()), rank(v));
                })
                .sorted(Map.Entry.<ColourOption, Long>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .limit(3).toList();

        String verdict = e.score >= 65 ? "BUY" : e.score >= 40 ? "THINK" : "SKIP";

        // Alternative: alte tipuri din aceeași categorie, fiecare în culoarea lui cea mai bună.
        // La BUY le calculăm ca și cum ai cumpărat deja piesa (ce ar merita luat PE LÂNGĂ ea, nu în locul ei).
        Map<WardrobeItem, Piece> base = pieces;
        if ("BUY".equals(verdict)) {
            base = new LinkedHashMap<>(pieces);
            base.put(new WardrobeItem(), cand);
        }
        List<Alternative> alternatives = alternatives(cand, piece, base, style, "BUY".equals(verdict) ? 0 : e.score);

        // Cost per wear: cât de des l-ai purta, estimat din câte ținute deschide
        Integer wears = null;
        Double cpw = null;
        if (price != null && price > 0) {
            int m = e.matches.size();
            wears = e.outfits >= 10 ? 52 : e.outfits >= 4 ? 26 : e.outfits >= 1 ? 12 : m >= 3 ? 8 : 4;
            if ("Accessories".equals(cand.category) || "Footwear".equals(cand.category)) wears = Math.max(wears, m >= 5 ? 52 : 26);
            if (!e.similar.isEmpty()) wears = Math.max(2, wears / (e.similar.size() + 1)); // o dublură împarte purtările
            cpw = Math.round(price / wears * 100.0) / 100.0;
        }

        String headline = switch (verdict) {
            case "BUY" -> "Buy it — it earns its place.";
            case "THINK" -> "Think twice.";
            default -> "Skip it.";
        };
        List<String> suggestions = suggestions(cand, pieces);
        String advice = advice(piece, verdict, e, bestColours, alternatives, suggestions, cpw);

        return new BuyCheckResult(piece, e.score, verdict, headline, advice, e.reasons, e.similar, e.matches.size(),
                e.matches.stream().limit(8).toList(), e.outfits, e.examples, e.gaps, e.rules, bestColours, alternatives,
                suggestions, price, wears, cpw);
    }

    /** Ordinea "cea mai bună": scorul, apoi numărul de ținute, apoi numărul de potriviri. */
    private static long rank(Eval v) {
        return v.score * 1_000_000L + Math.min(v.outfits, 999) * 1_000L + Math.min(v.matches.size(), 999);
    }

    // ------------------------------------------------------------------ „Your next best buy”

    /** Croiala din formular pentru un tip (încălțămintea are stiluri, restul croieli). */
    private static String fitFor(Kind k) {
        return switch (k.label()) {
            case "Chelsea boots" -> "Chelsea Boots";
            case "Chukka boots" -> "Chukka / Desert Boots";
            case "Loafers" -> "Penny Loafers";
            case "Derby shoes" -> "Derby / Brogues";
            case "Sneakers" -> "Minimalist Leather Sneakers";
            default -> "Regular Fit";
        };
    }

    /**
     * Ordinea pentru „next best buy”: scorul, apoi CÂT DE MARE e golul umplut (un anotimp fără nimic > o culoare nouă
     * > un tip nou), apoi numărul de ținute și de potriviri.
     */
    private static long nextRank(Eval v) {
        int gapWeight = 0;
        for (String g : v.gaps) {
            if (g.startsWith("No ") || g.startsWith("You don't own")) gapWeight += 3;
            else if (g.startsWith("Your first") && !KINDS.stream().anyMatch(k -> g.equalsIgnoreCase("Your first " + k.label() + "."))) gapWeight += 2;
            else gapWeight += 1;
        }
        return v.score * 10_000_000L + Math.min(gapWeight, 9) * 1_000_000L + Math.min(v.outfits, 999) * 1_000L
                + Math.min(v.matches.size(), 999);
    }

    private static final List<String> NEXT_BUY_CATEGORIES = List.of("Tops", "Bottoms", "Footwear", "Outerwear", "Tailoring");

    /**
     * „Dacă îți iei un singur lucru luna asta, ia-l pe ăsta”: încercăm fiecare tip esențial de piesă, în fiecare culoare
     * care are sens pentru el, peste garderoba ta (aceeași evaluare ca la „Should I buy it?”) și păstrăm
     * piesele care adaugă cele mai multe ținute și umplu cele mai mari goluri. Sărim peste ce ai deja.
     * Diversitate: cel mult o piesă din fiecare categorie.
     */
    public List<NextBuy> nextBestBuys(Long userId) {
        Map<WardrobeItem, Piece> pieces = new LinkedHashMap<>();
        for (WardrobeItem item : wardrobe.list(userId)) {
            pieces.put(item, Piece.of(item.getEffectiveName(), item.getEffectiveCategory(), item.getEffectiveColor(),
                    item.getEffectiveFabric(), item.getEffectivePattern(), item.getFit(), item.getSeason()));
        }
        String style = users.findById(userId).map(User::getPreferredStyle).orElse(null);

        List<Map.Entry<NextBuy, Long>> best = new ArrayList<>();
        for (Kind k : KINDS) {
            if (!k.essential() || !NEXT_BUY_CATEGORIES.contains(k.category())) continue;
            String season = k.warm() ? "Autumn, Winter" : "All-Season";
            Map.Entry<NextBuy, Long> top = null;
            for (String colour : coloursFor(k, k.category())) {
                String colourValue = colour + " (" + PALETTE.get(colour) + ")";
                String fabric = altFabric(k, "");
                Piece alt = Piece.of(k.label(), k.category(), colourValue, fabric, "Solid", fitFor(k), season);
                if (pieces.values().stream().anyMatch(p -> isDuplicate(alt, p))) continue;
                Eval v = evaluate(alt, null, pieces, style, false);
                long r = nextRank(v);
                if (top == null || r > top.getValue()) {
                    List<String> reasons = new ArrayList<>(v.gaps.stream().limit(2).toList());
                    if (v.outfits > 0) reasons.add("Creates " + outfitsText(v.outfits) + ".");
                    reasons.add("Goes with " + v.matches.size() + " of your pieces.");
                    WardrobeItemRequest piece = new WardrobeItemRequest(colour + " " + k.label().toLowerCase(Locale.ROOT),
                            k.category(), colourValue, fabric.isEmpty() ? null : fabric, "Solid", fitFor(k), season,
                            null, null, null);
                    top = Map.entry(new NextBuy(piece, k.label(), colour, PALETTE.get(colour), v.score, v.outfits,
                            v.matches.size(), reasons), r);
                }
            }
            if (top != null) best.add(top);
        }
        best.sort(Map.Entry.<NextBuy, Long>comparingByValue().reversed());

        List<NextBuy> out = new ArrayList<>();
        Map<String, Integer> perCategory = new HashMap<>();
        for (Map.Entry<NextBuy, Long> e : best) {
            String cat = e.getKey().piece().category();
            if (perCategory.getOrDefault(cat, 0) >= 1) continue;
            perCategory.merge(cat, 1, Integer::sum);
            out.add(e.getKey());
            if (out.size() >= 5) break;
        }
        return out;
    }

    // ------------------------------------------------------------------ evaluarea unei piese (reală sau "probată")

    /** Tot ce calculăm pentru o piesă; folosit pentru piesa ta, pentru fiecare culoare și pentru fiecare alternativă. */
    private record Eval(int score, List<WardrobeItem> similar, List<WardrobeItem> matches, int outfits,
                        List<List<WardrobeItem>> examples, List<String> gaps, List<RuleCheck> rules, List<String> reasons) {}

    private Eval evaluate(Piece cand, String notes, Map<WardrobeItem, Piece> pieces, String style, boolean withExamples) {
        // 1. Dubluri: același tip, aceeași familie de culoare, același model, purtate în același anotimp
        List<WardrobeItem> similar = pieces.entrySet().stream()
                .filter(en -> isDuplicate(cand, en.getValue()))
                .map(Map.Entry::getKey).limit(6).toList();

        // 2. Potriviri: alte categorii, culoare + anotimp + model compatibile
        List<WardrobeItem> matches = pieces.entrySet().stream()
                .filter(en -> !en.getValue().category.equals(cand.category))
                .filter(en -> goTogether(cand, en.getValue()))
                .map(Map.Entry::getKey).toList();

        // 3. Ținute noi complete
        List<List<WardrobeItem>> examples = new ArrayList<>();
        int outfits = countOutfits(cand, pieces, withExamples ? examples : null);

        // 4. Goluri
        List<String> gaps = new ArrayList<>();
        String cat = cand.category.toLowerCase(Locale.ROOT);
        List<String> candSeasons = cand.seasons.isEmpty() ? ALL_SEASONS : cand.seasons;
        boolean majorGap = false;
        boolean ownsCategory = pieces.values().stream().anyMatch(p -> p.category.equals(cand.category));
        if (!ownsCategory) {
            gaps.add("You don't own any " + cat + " yet.");
            majorGap = true;
        } else {
            // a) anotimpuri fără nimic din categoria asta (regula "Matching the weather")
            List<String> noCategory = candSeasons.stream().filter(season -> pieces.values().stream()
                    .noneMatch(p -> p.category.equals(cand.category) && p.coversSeason(season))).toList();
            if (!noCategory.isEmpty()) {
                gaps.add("No " + cat + " for " + seasonList(noCategory) + " yet.");
                majorGap = true;
            }
            // b) culoarea: ai categoria, dar nu în familia asta de culoare pentru anotimpul respectiv
            String fam = cand.family();
            List<String> noColour = candSeasons.stream().filter(season -> !noCategory.contains(season))
                    .filter(season -> pieces.values().stream().noneMatch(p -> p.category.equals(cand.category)
                            && p.family().equals(fam) && p.coversSeason(season))).toList();
            if (!noColour.isEmpty()) {
                boolean none = pieces.values().stream().noneMatch(p -> p.category.equals(cand.category) && p.family().equals(fam));
                gaps.add(none ? "Your first " + fam + " " + cat + "."
                        : "Your first " + fam + " " + cat + " for " + seasonList(noColour) + ".");
                majorGap = true;
            }
        }
        // c) tipul: primele Chelsea boots, primul trench etc.
        boolean typeGap = ownsCategory && cand.kind != null
                && pieces.values().stream().noneMatch(p -> p.kind != null && sameKind(cand.kind, p.kind));
        if (typeGap) gaps.add("Your first " + cand.kind.label().toLowerCase(Locale.ROOT) + ".");

        // 5. Regulile din Rules of Fashion + stilul tău
        List<RuleNote> notesList = rules(cand, notes, pieces, matches.size(), style);

        // 6. Scorul
        List<String> reasons = new ArrayList<>();
        int score = 45;
        score += Math.min(25, outfits * 2);
        if (outfits > 0) reasons.add("Creates " + outfitsText(outfits) + " with what you own.");
        if (matches.size() < 2) {
            score -= 15;
            reasons.add("Goes with only " + matches.size() + " of your pieces.");
        } else {
            reasons.add("Goes with " + matches.size() + " of your pieces.");
        }
        int gapBonus = Math.min(25, (majorGap ? 15 : 0) + (typeGap ? 10 : 0));
        if (gapBonus > 0) {
            score += gapBonus;
            reasons.add(gaps.get(0));
        }
        if (!similar.isEmpty()) {
            score -= Math.min(40, 25 * similar.size());
            reasons.add("You already own " + similar.size() + " very similar piece" + (similar.size() == 1 ? "" : "s") + ".");
        }
        // regulile: minusurile contează întregi, plusurile cel mult +10 (o piesă bună nu se "salvează" doar din reguli)
        int rulePlus = 0;
        for (RuleNote n : notesList) {
            if (n.delta > 0) rulePlus += n.delta;
            else score += n.delta;
            if (n.delta <= -10) reasons.add(n.check.text());
        }
        score += Math.min(10, rulePlus);
        // Ai deja exact piesa asta (același tip, aceeași culoare) și nu umple niciun gol → nu merită
        boolean exactDuplicate = cand.kind != null && pieces.entrySet().stream()
                .anyMatch(en -> similar.contains(en.getKey()) && cand.kind.equals(en.getValue().kind));
        if (exactDuplicate && gapBonus == 0) score = Math.min(score, 35);
        score = Math.max(0, Math.min(100, score));
        return new Eval(score, similar, matches, outfits, examples, gaps,
                notesList.stream().map(RuleNote::check).toList(), reasons);
    }

    // ------------------------------------------------------------------ regulile

    private record RuleNote(RuleCheck check, int delta) {}

    private static RuleNote note(String rule, String status, String text, int delta) {
        return new RuleNote(new RuleCheck(rule, status, text), delta);
    }

    /**
     * Verifică piesa față de regulile din pagina Rules of Fashion (și Color Theory). Fiecare regulă dă:
     * PASS (respectă), FAIL (încalcă) sau TIP (un sfat), plus câteva puncte în plus / în minus la scor.
     */
    private static List<RuleNote> rules(Piece cand, String notes, Map<WardrobeItem, Piece> pieces, int matchCount, String style) {
        List<RuleNote> out = new ArrayList<>();
        String text = cand.name + " " + (notes == null ? "" : notes);
        boolean active = "Activewear".equals(cand.category);

        // II · Fit & Proportions
        if (EXTREME_FITS.contains(cand.fit) && !"Streetwear".equals(style)) {
            out.add(note("II · Fit & Proportions", "FAIL", cand.fit + " fights your proportions and dates quickly.", -5));
        } else if (!cand.fit.isBlank() && !"Footwear".equals(cand.category) && !"Accessories".equals(cand.category)) {
            out.add(note("II · Fit & Proportions", "PASS", cand.fit + " — a cut that keeps clean proportions.", 0));
        }

        // III · Two-Thirds (pantaloni cu talie înaltă)
        if ("Bottoms".equals(cand.category)) {
            if (Pattern.compile("high[- ]?(rise|waist)|pleat", Pattern.CASE_INSENSITIVE).matcher(text).find()) {
                out.add(note("III · Two-Thirds", "PASS", "High rise / pleats: the leg line takes two thirds of the body.", 3));
            } else if (Pattern.compile("low[- ]?rise", Pattern.CASE_INSENSITIVE).matcher(text).find() || "Skinny Fit".equals(cand.fit)) {
                out.add(note("III · Two-Thirds", "FAIL", "A low rise shortens the legs — look for a higher waist.", -5));
            } else {
                out.add(note("III · Two-Thirds", "TIP", "Wear them at the natural waist: one third above, two thirds below.", 0));
            }
        }

        // IV · Fabric & Texture
        if (!cand.fabric.isBlank() && !"Accessories".equals(cand.category)) {
            if (SYNTHETIC.contains(cand.fabric) && !active) {
                out.add(note("IV · Fabric & Texture", "FAIL", cand.fabric + " has no weight or drape — choose a natural fabric.", -10));
            } else if (NATURAL.contains(cand.fabric)) {
                boolean newTexture = pieces.values().stream().noneMatch(p -> p.category.equals(cand.category)
                        && p.fabric.equalsIgnoreCase(cand.fabric));
                out.add(note("IV · Fabric & Texture", "PASS", newTexture
                        ? cand.fabric + " — a natural fabric and a new texture in your " + cand.category.toLowerCase(Locale.ROOT) + "."
                        : cand.fabric + " — a natural fabric that ages well.", newTexture ? 5 : 3));
            }
        }

        // V · Earth Palette + Color Theory
        String colour = cand.colorNames.isEmpty() ? "" : cand.colorNames.get(0);
        if (EARTH.contains(colour)) {
            out.add(note("V · Earth Palette", "PASS", colour + " is one of the timeless earth tones.", 5));
        } else if (NEUTRALS.contains(colour)) {
            out.add(note("V · Earth Palette", "PASS", colour + " is a neutral — it combines with almost everything.", 3));
        } else if (!colour.isEmpty()) {
            out.add(note("V · Earth Palette", "TIP", colour + " is an accent colour — keep it to one per outfit.", 0));
        }
        int others = (int) pieces.values().stream().filter(p -> !p.category.equals(cand.category)).count();
        if (others >= 4) {
            int pct = Math.round(100f * matchCount / others);
            if (pct >= 50) out.add(note("Colour Theory", "PASS", "Harmonises with " + pct + "% of the rest of your wardrobe.", 0));
            else out.add(note("Colour Theory", "FAIL", "Harmonises with only " + pct + "% of the rest of your wardrobe.", -5));
        }

        // VI · Three Colours, No More
        long colourCount = cand.colorNames.stream().map(n -> FAMILY.getOrDefault(n, n)).distinct().count();
        if (colourCount >= 3) {
            out.add(note("VI · Three Colours", "FAIL", "It already has " + colourCount + " colours — it will crowd every outfit.", -10));
        }

        // VII · Layering
        if ("Knitwear".equals(label(cand)) || "Outerwear".equals(cand.category) || "Tailoring".equals(cand.category)) {
            long base = pieces.values().stream().filter(p -> "Tops".equals(p.category) && !"Knitwear".equals(label(p))
                    && goTogether(cand, p)).count();
            out.add(base > 0
                    ? note("VII · Layering", "PASS", "Layers over " + base + " of your shirts and tees.", 0)
                    : note("VII · Layering", "TIP", "You have no shirt or tee that layers well under it yet.", 0));
        }

        // VIII · No Logos, No Prints
        if (LOGO.matcher(text).find()) {
            out.add(note("VIII · No Logos, No Prints", "FAIL", "Logos and graphics turn you into a billboard and date fast.", -20));
        } else if ("Floral".equalsIgnoreCase(cand.pattern)) {
            out.add(note("VIII · No Logos, No Prints", "FAIL", "A loud print — plain surfaces last longer.", -10));
        } else if (cand.pattern.equalsIgnoreCase("Solid")) {
            out.add(note("VIII · No Logos, No Prints", "PASS", "Plain and discreet — quality speaks through cut and cloth.", 0));
        }

        // IX · The Final Touch: curea și pantofi din aceeași piele / culoare
        boolean leather = cand.fabric.equalsIgnoreCase("Leather") || cand.fabric.equalsIgnoreCase("Suede");
        if ("Footwear".equals(cand.category) && leather) {
            boolean hasBelt = pieces.values().stream().anyMatch(p -> isBelt(p) && p.family().equals(cand.family()));
            out.add(hasBelt
                    ? note("IX · The Final Touch", "PASS", "You have a " + cand.family() + " belt to match these shoes.", 3)
                    : note("IX · The Final Touch", "TIP", "Add a " + cand.family() + " leather belt to match them.", 0));
        } else if (isBelt(cand)) {
            boolean hasShoes = pieces.values().stream().anyMatch(p -> "Footwear".equals(p.category) && p.family().equals(cand.family()));
            out.add(hasShoes
                    ? note("IX · The Final Touch", "PASS", "Matches your " + cand.family() + " shoes.", 3)
                    : note("IX · The Final Touch", "FAIL", "You have no " + cand.family() + " shoes to match this belt.", -5));
        }

        // Stilul tău (din onboarding)
        if (style != null && cand.kind != null) {
            if (STYLE_FAVOURS.getOrDefault(style, Set.of()).contains(cand.kind.label())) {
                out.add(note("Your style", "PASS", cand.kind.label() + " — a core piece of the " + style + " style you chose.", 5));
            } else if (STYLE_AVOIDS.getOrDefault(style, Set.of()).contains(cand.kind.label())) {
                out.add(note("Your style", "FAIL", cand.kind.label() + " — not a fit for the " + style + " style you chose.", -5));
            }
        }
        return out;
    }

    private static boolean isBelt(Piece p) {
        return "Accessories".equals(p.category)
                && (p.name.toLowerCase(Locale.ROOT).contains("belt") || p.fit.toLowerCase(Locale.ROOT).contains("belt"));
    }

    private static String label(Piece p) {
        return p.kind == null ? "" : p.kind.label();
    }

    // ------------------------------------------------------------------ alternative

    /**
     * Pentru fiecare tip esențial din categoria piesei, încercăm toate culorile din paletă și păstrăm culoarea
     * cu scorul cel mai mare. Sărim peste ce ai deja (dubluri). Întoarcem cele mai bune 3.
     */
    private List<Alternative> alternatives(Piece cand, WardrobeItemRequest piece, Map<WardrobeItem, Piece> pieces,
                                           String style, int candScore) {
        List<Map.Entry<Alternative, Long>> out = new ArrayList<>();
        for (Kind k : KINDS) {
            if (!k.category().equals(cand.category) || !k.essential()) continue;
            if (cand.kind != null && sameKind(k, cand.kind)) continue; // alte culori ale aceleiași piese = "best colours"
            Map.Entry<Alternative, Long> best = null;
            for (String colour : coloursFor(k, k.category())) {
                String season = k.warm() || !"Footwear".equals(k.category()) ? piece.season() : "All-Season";
                Piece alt = Piece.of(k.label(), k.category(), colour + " (" + PALETTE.get(colour) + ")", altFabric(k, cand),
                        "Solid", k.label(), season);
                if (pieces.values().stream().anyMatch(p -> isDuplicate(alt, p))) continue;
                Eval v = evaluate(alt, null, pieces, style, false);
                long r = rank(v);
                if (best == null || r > best.getValue()) {
                    best = Map.entry(new Alternative(k.label(), colour, PALETTE.get(colour), v.score, v.outfits,
                            v.gaps.isEmpty() ? "Combines with " + v.matches.size() + " of your pieces." : v.gaps.get(0)), r);
                }
            }
            if (best != null) out.add(best);
        }
        return out.stream()
                .filter(a -> a.getKey().score() > candScore || a.getKey().score() >= 65)
                .sorted(Map.Entry.<Alternative, Long>comparingByValue().reversed())
                .map(Map.Entry::getKey)
                .limit(3).toList();
    }

    /** Ce țesătură presupunem pentru o alternativă: aceeași ca a piesei, dacă e potrivită tipului. */
    private static String altFabric(Kind k, Piece cand) {
        return altFabric(k, NATURAL.contains(cand.fabric) ? cand.fabric : "");
    }

    private static String altFabric(Kind k, String fallback) {
        return switch (k.label()) {
            case "Jeans", "Denim jacket" -> "Denim";
            case "Knitwear" -> "Merino Wool";
            case "Overcoat" -> "Wool";
            case "Sneakers" -> "Leather";
            case "T-shirt", "Polo shirt", "Shirt", "Chinos" -> "Cotton";
            case "Chelsea boots", "Chukka boots", "Loafers", "Derby shoes" -> fallback.isEmpty() ? "Leather" : fallback;
            case "Trousers", "Blazer", "Suit" -> fallback.isEmpty() ? "Wool" : fallback;
            default -> fallback;
        };
    }

    // ------------------------------------------------------------------ dubluri, sugestii

    /** Dublură = același tip (dacă îl știm la amândouă), aceeași familie de culoare, același model, anotimp comun. */
    static boolean isDuplicate(Piece cand, Piece p) {
        if (!p.category.equals(cand.category)) return false;
        if (cand.kind != null && p.kind != null && !sameKind(cand.kind, p.kind)) return false;
        if (!p.family().equals(cand.family())) return false;
        if (!p.pattern.equalsIgnoreCase(cand.pattern)) return false;
        return p.sharesSeasonWith(cand);
    }

    /** Același tip; "Boots" (gheată fără alt detaliu în nume) se consideră la fel cu orice fel de gheată. */
    static boolean sameKind(Kind a, Kind b) {
        if (a.equals(b)) return true;
        boolean aBoot = a.label().endsWith("oots"), bBoot = b.label().endsWith("oots");
        return aBoot && bBoot && (a.label().equals("Boots") || b.label().equals("Boots"));
    }

    /** Golurile mari din restul garderobei (ex. nimic de încălțat iarna, nicio haină groasă) + cureaua potrivită. */
    private static List<String> suggestions(Piece cand, Map<WardrobeItem, Piece> pieces) {
        List<String> out = new ArrayList<>();
        boolean leather = cand.fabric.equalsIgnoreCase("Leather") || cand.fabric.equalsIgnoreCase("Suede");
        if ("Footwear".equals(cand.category) && leather
                && pieces.values().stream().noneMatch(p -> isBelt(p) && p.family().equals(cand.family()))) {
            out.add("A " + cand.family() + " leather belt — to match these shoes (Rule IX).");
        }
        for (String category : List.of("Outerwear", "Footwear", "Tops", "Bottoms")) {
            if (category.equals(cand.category)) continue;
            // haina groasă contează doar iarna; restul, iarna și vara
            for (String season : category.equals("Outerwear") ? List.of("Winter") : List.of("Winter", "Summer")) {
                boolean covered = pieces.values().stream().anyMatch(p -> p.category.equals(category) && p.coversSeason(season));
                if (!covered) out.add(category + " for " + season.toLowerCase(Locale.ROOT) + " — you have none.");
            }
        }
        return out.stream().distinct().limit(4).toList();
    }

    private static String seasonList(List<String> seasons) {
        List<String> s = seasons.stream().map(x -> x.toLowerCase(Locale.ROOT)).toList();
        if (s.size() == 1) return s.get(0);
        return String.join(", ", s.subList(0, s.size() - 1)) + " and " + s.get(s.size() - 1);
    }

    // ------------------------------------------------------------------ ținute

    private enum Slot { TOP, BOTTOM, SHOES, LAYER, ONE, OTHER }

    private static Slot slotOf(String category) {
        return switch (category) {
            case "Tops" -> Slot.TOP;
            case "Bottoms" -> Slot.BOTTOM;
            case "Footwear" -> Slot.SHOES;
            case "Tailoring", "Outerwear" -> Slot.LAYER;
            case "One-pieces" -> Slot.ONE;
            default -> Slot.OTHER; // Activewear, Accessories: doar potriviri, nu ținute
        };
    }

    /**
     * Ținută completă = top + jos + încălțăminte (sau o piesă întreagă + încălțăminte), toate compatibile între ele
     * și cu maximum 3 culori în total (Regula VI). examples = null când nu ne trebuie exemple (doar numărul).
     */
    private int countOutfits(Piece cand, Map<WardrobeItem, Piece> pieces, List<List<WardrobeItem>> examples) {
        Slot slot = slotOf(cand.category);
        if (slot == Slot.OTHER) return 0;
        List<WardrobeItem> tops = bySlot(pieces, Slot.TOP, cand);
        List<WardrobeItem> bottoms = bySlot(pieces, Slot.BOTTOM, cand);
        List<WardrobeItem> shoes = bySlot(pieces, Slot.SHOES, cand);
        int count = 0;

        if (slot == Slot.ONE) {
            for (WardrobeItem s : shoes) {
                if (!threeColours(cand, pieces.get(s))) continue;
                count++;
                addExample(examples, List.of(s));
            }
            return Math.min(count, MAX_COUNT);
        }

        for (WardrobeItem t : slot == Slot.TOP ? Collections.<WardrobeItem>singletonList(null) : tops) {
            for (WardrobeItem b : slot == Slot.BOTTOM ? Collections.<WardrobeItem>singletonList(null) : bottoms) {
                if (t != null && b != null && !goTogether(pieces.get(t), pieces.get(b))) continue;
                for (WardrobeItem s : slot == Slot.SHOES ? Collections.<WardrobeItem>singletonList(null) : shoes) {
                    if (s != null && t != null && !goTogether(pieces.get(s), pieces.get(t))) continue;
                    if (s != null && b != null && !goTogether(pieces.get(s), pieces.get(b))) continue;
                    if (!threeColours(cand, t == null ? null : pieces.get(t), b == null ? null : pieces.get(b),
                            s == null ? null : pieces.get(s))) continue;
                    count++;
                    List<WardrobeItem> outfit = new ArrayList<>();
                    if (t != null) outfit.add(t);
                    if (b != null) outfit.add(b);
                    if (s != null) outfit.add(s);
                    addExample(examples, outfit);
                    if (count >= MAX_COUNT) return count;
                }
            }
        }
        return count;
    }

    /** Regula VI: o ținută are cel mult 3 culori (numărăm familiile tuturor culorilor pieselor). */
    static boolean threeColours(Piece... outfit) {
        return colourCount(outfit) <= 3;
    }

    /** Câte familii de culoare are o ținută (toate culorile tuturor pieselor). */
    static int colourCount(Piece... outfit) {
        Set<String> families = new HashSet<>();
        for (Piece p : outfit) {
            if (p == null) continue;
            for (int i = 0; i < p.colorNames.size(); i++) families.add(p.familyOf(i));
        }
        return families.size();
    }

    /** Piesele dintr-un slot care se potrivesc cu piesa nouă. */
    private List<WardrobeItem> bySlot(Map<WardrobeItem, Piece> pieces, Slot slot, Piece cand) {
        return pieces.entrySet().stream()
                .filter(e -> slotOf(e.getValue().category) == slot && goTogether(cand, e.getValue()))
                .map(Map.Entry::getKey).toList();
    }

    private static void addExample(List<List<WardrobeItem>> examples, List<WardrobeItem> outfit) {
        if (examples != null && examples.size() < 3 && !outfit.isEmpty()) examples.add(outfit);
    }

    // ------------------------------------------------------------------ reguli de potrivire a culorilor

    /** Două piese merg împreună dacă: au un anotimp comun, nu sunt amândouă cu model și culorile se armonizează. */
    static boolean goTogether(Piece a, Piece b) {
        if (!a.sharesSeasonWith(b)) return false;
        boolean aPattern = !a.pattern.equalsIgnoreCase("Solid") && !a.pattern.isEmpty();
        boolean bPattern = !b.pattern.equalsIgnoreCase("Solid") && !b.pattern.isEmpty();
        if (aPattern && bPattern) return false; // regula: un singur model într-o ținută
        return colorsHarmonise(a, b);
    }

    /** Rezultatele deja calculate pentru o pereche de culori (sunt puține culori, dar mii de comparații). */
    private static final Map<String, Boolean> HARMONY = new java.util.concurrent.ConcurrentHashMap<>();

    /** Color Theory: neutre cu orice; altfel culori analoage (vecine pe cerc) sau complementare (opuse). */
    static boolean colorsHarmonise(Piece a, Piece b) {
        if (a.mainNeutral() || b.mainNeutral()) return true;
        return HARMONY.computeIfAbsent(a.mainHex() + b.mainHex(), k -> harmonise(a.mainHex(), b.mainHex()));
    }

    private static boolean harmonise(String hexA, String hexB) {
        double[] x = hsl(hexA);
        double[] y = hsl(hexB);
        if (x[1] < 0.15 || y[1] < 0.15) return true; // aproape gri = se comportă ca un neutru
        double d = Math.abs(x[0] - y[0]);
        d = Math.min(d, 360 - d);
        return d <= 40 || (d >= 150 && d <= 210);
    }

    private static int[] rgb(String hex) {
        String h = hex == null || hex.length() < 7 ? "#BFB3A0" : hex;
        return new int[]{Integer.parseInt(h.substring(1, 3), 16), Integer.parseInt(h.substring(3, 5), 16),
                Integer.parseInt(h.substring(5, 7), 16)};
    }

    /** Hex → HSL (nuanță 0–360, saturație 0–1, luminozitate 0–1). */
    private static double[] hsl(String hex) {
        int[] c = rgb(hex);
        double r = c[0] / 255.0, g = c[1] / 255.0, b = c[2] / 255.0;
        double max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        double l = (max + min) / 2, h = 0, s = 0;
        if (max != min) {
            double d = max - min;
            s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
            if (max == r) h = (g - b) / d + (g < b ? 6 : 0);
            else if (max == g) h = (b - r) / d + 2;
            else h = (r - g) / d + 4;
            h *= 60;
        }
        return new double[]{h, s, l};
    }

    // ------------------------------------------------------------------ piesa, în forma folosită la calcule

    record Piece(String name, Kind kind, String category, List<String> colorNames, List<String> hexes, String fabric,
                 String pattern, String fit, List<String> seasons) {

        static Piece of(String name, String category, String color, String fabric, String pattern, String fit, String season) {
            String cat = category == null || category.isBlank() ? "Tops" : category;
            List<String> names = new ArrayList<>();
            List<String> hexes = new ArrayList<>();
            if (color != null) {
                for (String part : color.split("\\s\\+\\s")) {
                    Matcher m = COLOR_PART.matcher(part.trim());
                    if (m.matches()) {
                        names.add(m.group(1).trim());
                        hexes.add(m.group(2));
                    } else if (!part.isBlank()) {
                        names.add(part.trim());
                        hexes.add(PALETTE.getOrDefault(part.trim(), "#BFB3A0"));
                    }
                }
            }
            String text = (name == null ? "" : name) + " " + (fit == null ? "" : fit);
            Kind kind = KINDS.stream().filter(k -> k.category().equals(cat) && k.re().matcher(text).find())
                    .findFirst().orElse(null);
            List<String> seasons = season == null || season.isBlank() || season.equalsIgnoreCase("All-Season")
                    ? List.of()
                    : Arrays.stream(season.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
            // Încălțămintea "pentru tot anul" care nu e gheată nu ține de cald: loafers, sneakers… nu sunt de iarnă.
            if (seasons.isEmpty() && "Footwear".equals(cat) && kind != null && !kind.warm()) {
                seasons = kind.label().equals("Sandals") ? List.of("Summer") : List.of("Spring", "Summer", "Autumn");
            }
            return new Piece(name == null ? "" : name, kind, cat, names, hexes,
                    fabric == null ? "" : fabric, pattern == null ? "Solid" : pattern, fit == null ? "" : fit, seasons);
        }

        /** Aceeași piesă, într-o singură altă culoare (pentru "cea mai bună culoare"). */
        Piece withColour(String colourName, String hex) {
            return new Piece(name, kind, category, List.of(colourName), List.of(hex), fabric, pattern, fit, seasons);
        }

        String mainHex() { return hexes.isEmpty() ? "#BFB3A0" : hexes.get(0); }
        boolean mainNeutral() { return !colorNames.isEmpty() && NEUTRALS.contains(colorNames.get(0)); }
        boolean coversSeason(String s) { return seasons.isEmpty() || seasons.contains(s); }
        boolean sharesSeasonWith(Piece o) {
            return seasons.isEmpty() || o.seasons.isEmpty() || seasons.stream().anyMatch(o.seasons::contains);
        }

        String family() { return colorNames.isEmpty() ? familyOfHex("#BFB3A0") : familyOf(0); }

        /** Familia culorii i: din paletă, sau (culoare personalizată) din nuanță și luminozitate. */
        String familyOf(int i) {
            String n = colorNames.get(i);
            return FAMILY.containsKey(n) ? FAMILY.get(n) : familyOfHex(hexes.get(i));
        }

        private static String familyOfHex(String hex) {
            double[] c = hsl(hex);
            if (c[1] < 0.12) return c[2] < 0.2 ? "black" : c[2] > 0.85 ? "white" : "grey";
            double h = c[0];
            if (h < 15 || h >= 345) return "red";
            if (h < 45) return c[2] < 0.5 ? "brown" : "beige";
            if (h < 70) return "yellow";
            if (h < 170) return "green";
            if (h < 260) return c[2] < 0.25 ? "navy" : "blue";
            return "purple";
        }
    }

    /** Rezultatul scanării → aceeași formă ca formularul (culorile cu codurile lor). */
    static WardrobeItemRequest toRequest(ScanResult scan) {
        List<String> colors = scan.colors().isEmpty() ? List.of("Cream") : scan.colors();
        String color = colors.stream().map(n -> n + " (" + PALETTE.getOrDefault(n, "#BFB3A0") + ")")
                .collect(Collectors.joining(" + "));
        String season = scan.seasons().isEmpty() || scan.seasons().size() == 4 ? "All-Season" : String.join(", ", scan.seasons());
        return new WardrobeItemRequest(scan.name(), scan.category(), color, scan.fabric(), scan.pattern(), scan.fit(),
                season, scan.notes(), null, null);
    }

    // ------------------------------------------------------------------ sfatul AI (doar pe baza rezultatelor)

    private String advice(WardrobeItemRequest piece, String verdict, Eval e, List<ColourOption> colours,
                          List<Alternative> alternatives, List<String> suggestions, Double cpw) {
        String rulesText = e.rules.stream().filter(r -> !"PASS".equals(r.status()))
                .map(r -> r.rule() + ": " + r.text()).collect(Collectors.joining(" "));
        String rulesPassed = e.rules.stream().filter(r -> "PASS".equals(r.status()))
                .map(RuleCheck::rule).collect(Collectors.joining(", "));
        String colourText = colours.isEmpty() ? "unknown" : colours.get(0).name() + " (score " + colours.get(0).score() + ")";
        String altText = alternatives.isEmpty() ? "none better"
                : alternatives.stream().map(a -> a.label() + " in " + a.colour() + " (score " + a.score() + ")")
                .collect(Collectors.joining("; "));
        String facts = """
                Piece considered: %s (%s, %s, %s).
                Verdict computed by the app: %s (score %d/100).
                Very similar pieces already owned: %d. Pieces it goes with: %d. New complete outfits: %s (never write the number 999; say "hundreds" if it is that many).
                Gaps it fills: %s. Estimated cost per wear: %s.
                Style rules passed: %s. Rules broken or tips: %s.
                Best colour for this piece in this wardrobe: %s.
                Better alternatives: %s. Other things the wardrobe lacks: %s.
                """.formatted(piece.customName(), piece.category(), piece.color(), piece.fabric(), verdict, e.score,
                e.similar.size(), e.matches.size(), e.outfits >= MAX_COUNT ? "hundreds" : String.valueOf(e.outfits), e.gaps.isEmpty() ? "none" : String.join(" ", e.gaps),
                cpw == null ? "unknown (no price)" : String.valueOf(cpw),
                rulesPassed.isEmpty() ? "none" : rulesPassed, rulesText.isEmpty() ? "none" : rulesText,
                colourText, altText, suggestions.isEmpty() ? "nothing specific" : String.join(" ", suggestions));
        String instruction = """
                You are a menswear stylist helping a client decide in a shop whether to buy a piece.
                Use ONLY the facts below, computed from the client's real wardrobe and the app's style rules.
                Do not invent other numbers. Write 2 or 3 short sentences in English, no markdown.
                If the verdict is BUY: say why it earns its place (the strongest facts) and how to wear it.
                If it is THINK or SKIP: say clearly why not, then recommend the first better alternative
                by name AND colour (or the best colour, if that is the main problem).
                Answer ONLY with JSON: {"advice": "..."}

                FACTS:
                """ + facts;
        try {
            Optional<JsonNode> json = gemini.generateJson(instruction, null);
            String text = json.map(j -> j.path("advice").asText("")).orElse("").trim();
            if (!text.isEmpty()) return text.length() > 700 ? text.substring(0, 700) : text;
        } catch (Exception ignored) {
            // fără AI rămâne textul de rezervă de mai jos
        }
        Alternative first = alternatives.isEmpty() ? null : alternatives.get(0);
        return switch (verdict) {
            case "BUY" -> "It works with " + e.matches.size() + " of your pieces and adds " + outfitsText(e.outfits) + " — a smart addition.";
            case "THINK" -> "It adds something, but not much."
                    + (first != null ? " " + first.label() + " in " + first.colour() + " would do more for your wardrobe." : "");
            default -> (e.similar.isEmpty() ? "It combines with too few of your pieces." : "You already own something very similar.")
                    + (first != null ? " Look for " + first.label().toLowerCase(Locale.ROOT) + " in " + first.colour() + " instead." : "");
        };
    }
}
