package com.retrofit.backend.service;

import com.retrofit.backend.entity.WardrobeItem;
import com.retrofit.backend.service.BuyCheckService.Piece;

import java.time.LocalDate;
import java.time.Month;
import java.util.*;
import java.util.function.ToDoubleFunction;

/**
 * Compune ținute complete din garderoba ta pentru o anumită vreme. Folosit de "Today" și de "Trip packing".
 *
 * Pași:
 *  1. Vremea → "clima" zilei (Cold / Cool / Mild / Hot) și anotimpul pieselor potrivite.
 *  2. Filtrăm piesele: anotimpul lor, fără tricotaje pe caniculă, fără piele întoarsă (suede) pe ploaie,
 *     încălțăminte care ține de cald pe frig etc.
 *  3. Încercăm toate combinațiile top + jos + încălțăminte (+ un strat peste, când e frig / răcoare) și le păstrăm
 *     doar pe cele în care toate piesele se potrivesc între ele (aceleași reguli ca la "Should I buy it?").
 *  4. Le dăm un scor (paleta de pământ, stilul tău, numărul de culori, stratul potrivit vremii + un bonus dat de
 *     cel care cheamă, ex. "n-ai mai purtat piesa asta de 3 săptămâni") și le ordonăm.
 */
final class OutfitPlanner {

    private OutfitPlanner() {}

    enum Climate {
        COLD("Cold"), COOL("Cool"), MILD("Mild"), HOT("Hot");
        final String label;
        Climate(String label) { this.label = label; }
    }

    /** O ținută: piesele în ordinea în care le îmbraci (strat, top, jos, încălțăminte) + scorul. */
    record Outfit(WardrobeItem layer, WardrobeItem top, WardrobeItem bottom, WardrobeItem shoes, double score) {
        List<WardrobeItem> items() {
            List<WardrobeItem> out = new ArrayList<>();
            if (layer != null) out.add(layer);
            out.add(top);
            out.add(bottom);
            out.add(shoes);
            return out;
        }
    }

    static Climate climate(double feel) {
        if (feel < 8) return Climate.COLD;
        if (feel < 15) return Climate.COOL;
        if (feel < 22) return Climate.MILD;
        return Climate.HOT;
    }

    /** Anotimpul pieselor potrivite: răcoare / blând = primăvară sau toamnă, după lună. */
    static String season(Climate c, LocalDate date) {
        return switch (c) {
            case COLD -> "Winter";
            case HOT -> "Summer";
            default -> {
                Month m = date.getMonth();
                yield m.getValue() >= 2 && m.getValue() <= 7 ? "Spring" : "Autumn";
            }
        };
    }

    static String climateText(Climate c, boolean rain) {
        String base = switch (c) {
            case COLD -> "Cold: a warm coat and footwear that keeps the cold out.";
            case COOL -> "Cool: a light layer over the top.";
            case MILD -> "Mild: no coat needed — a jacket is optional.";
            case HOT -> "Hot: light fabrics, no layers.";
        };
        return rain ? base + " Rain likely: no suede." : base;
    }

    private static boolean warm(Piece p) { return p.kind() != null && p.kind().warm(); }
    private static boolean suede(Piece p) { return p.fabric().equalsIgnoreCase("Suede"); }
    private static boolean shorts(Piece p) { return p.kind() != null && p.kind().label().equals("Shorts"); }

    /**
     * Cele mai bune ținute pentru o zi, diferite între ele (nu se repetă același top cu aceiași pantaloni).
     * itemBonus = puncte în plus / în minus pentru fiecare piesă (ex. de când n-a mai fost purtată).
     */
    static List<Outfit> best(Map<WardrobeItem, Piece> pieces, Climate c, String season, boolean rain, String style,
                             ToDoubleFunction<WardrobeItem> itemBonus, int limit) {
        List<WardrobeItem> tops = new ArrayList<>(), bottoms = new ArrayList<>(), shoes = new ArrayList<>(), layers = new ArrayList<>();
        for (Map.Entry<WardrobeItem, Piece> e : pieces.entrySet()) {
            Piece p = e.getValue();
            if (!p.coversSeason(season)) continue;
            switch (p.category()) {
                case "Tops" -> { if (!(c == Climate.HOT && warm(p))) tops.add(e.getKey()); }
                case "Bottoms" -> { if (!shorts(p) || c == Climate.HOT) bottoms.add(e.getKey()); }
                case "Footwear" -> { if (!(rain && suede(p))) shoes.add(e.getKey()); }
                case "Outerwear" -> { if (c != Climate.HOT && !(c == Climate.MILD && warm(p))) layers.add(e.getKey()); }
                case "Tailoring" -> { if (c == Climate.COOL || c == Climate.MILD) layers.add(e.getKey()); }
                default -> { }
            }
        }
        // pe frig: dacă ai încălțăminte care ține de cald (ghete), pantofii obișnuiți nu mai intră în calcul
        if (c == Climate.COLD && shoes.stream().anyMatch(s -> warm(pieces.get(s)))) {
            shoes.removeIf(s -> !warm(pieces.get(s)));
        }
        // pe frig stratul e obligatoriu; pe răcoare și vreme blândă e opțional (null = fără strat)
        List<WardrobeItem> layerOptions = new ArrayList<>(layers);
        if (c != Climate.COLD || layers.isEmpty()) layerOptions.add(null);

        List<Outfit> all = new ArrayList<>();
        for (WardrobeItem t : tops) {
            Piece pt = pieces.get(t);
            for (WardrobeItem b : bottoms) {
                Piece pb = pieces.get(b);
                if (!BuyCheckService.goTogether(pt, pb)) continue;
                for (WardrobeItem s : shoes) {
                    Piece ps = pieces.get(s);
                    if (!BuyCheckService.goTogether(ps, pt) || !BuyCheckService.goTogether(ps, pb)) continue;
                    for (WardrobeItem l : layerOptions) {
                        Piece pl = l == null ? null : pieces.get(l);
                        if (pl != null && (!BuyCheckService.goTogether(pl, pt) || !BuyCheckService.goTogether(pl, pb)
                                || !BuyCheckService.goTogether(pl, ps))) continue;
                        int colours = BuyCheckService.colourCount(pl, pt, pb, ps);
                        if (colours > 4) continue;
                        double score = itemBonus.applyAsDouble(t) + itemBonus.applyAsDouble(b) + itemBonus.applyAsDouble(s)
                                + (l == null ? 0 : itemBonus.applyAsDouble(l));
                        if (colours <= 3) score += 3; // Regula VI
                        for (Piece p : new Piece[]{pl, pt, pb, ps}) {
                            if (p == null) continue;
                            if (!p.colorNames().isEmpty() && BuyCheckService.EARTH.contains(p.colorNames().get(0))) score += 1;
                            if (style != null && p.kind() != null
                                    && BuyCheckService.STYLE_FAVOURS.getOrDefault(style, Set.of()).contains(p.kind().label())) score += 2;
                        }
                        if (c == Climate.COLD) {
                            if (pl != null) score += warm(pl) ? 3 : -4;
                            if (warm(ps)) score += 2;
                        } else if (c == Climate.COOL) {
                            score += pl != null ? 3 : -2;
                        } else if (c == Climate.MILD) {
                            if (warm(pt)) score -= 4;   // pulover gros la 18° = prea cald
                            if (warm(ps)) score -= 1;   // ghetele merg, dar pantofii sunt mai potriviți
                            if (pl != null && warm(pt)) score -= 3; // strat peste pulover
                        }
                        if (rain && pl != null && pl.kind() != null
                                && Set.of("Trench coat", "Parka", "Puffer jacket").contains(pl.kind().label())) score += 2;
                        all.add(new Outfit(l, t, b, s, score));
                    }
                }
            }
        }
        all.sort(Comparator.comparingDouble(Outfit::score).reversed());

        // Diversitate: variantele trebuie să arate DIFERIT, nu doar să schimbe un tricou alb cu altul.
        //  - o variantă nouă are alt top ȘI (alți pantaloni SAU alți pantofi) față de toate cele alese deja
        //  - fiecare piesă deja folosită într-o variantă aleasă scade scorul (-3 de fiecare dată), ca să apară și altele
        List<Outfit> pool = all.size() > 400 ? all.subList(0, 400) : all;
        List<Outfit> out = new ArrayList<>();
        Map<Long, Integer> used = new HashMap<>();
        while (out.size() < limit) {
            Outfit best = null;
            double bestScore = Double.NEGATIVE_INFINITY;
            for (Outfit o : pool) {
                if (out.contains(o) || !differentEnough(o, out)) continue;
                double adjusted = o.score();
                for (WardrobeItem i : o.items()) adjusted -= 3 * used.getOrDefault(i.getId(), 0);
                if (adjusted > bestScore) {
                    bestScore = adjusted;
                    best = o;
                }
            }
            if (best == null) break;
            out.add(best);
            for (WardrobeItem i : best.items()) used.merge(i.getId(), 1, Integer::sum);
        }
        return out;
    }

    private static boolean differentEnough(Outfit o, List<Outfit> chosen) {
        for (Outfit c : chosen) {
            boolean sameTop = c.top().getId().equals(o.top().getId());
            boolean sameBottom = c.bottom().getId().equals(o.bottom().getId());
            boolean sameShoes = c.shoes().getId().equals(o.shoes().getId());
            if (sameTop || (sameBottom && sameShoes)) return false;
        }
        return true;
    }

    /** De ce nu se poate face nicio ținută: ce lipsește pentru vremea asta. */
    static String missing(Map<WardrobeItem, Piece> pieces, Climate c, String season, boolean rain) {
        boolean top = false, bottom = false, shoe = false, layer = false;
        for (Piece p : pieces.values()) {
            if (!p.coversSeason(season)) continue;
            switch (p.category()) {
                case "Tops" -> top |= !(c == Climate.HOT && warm(p));
                case "Bottoms" -> bottom |= !shorts(p) || c == Climate.HOT;
                case "Footwear" -> shoe |= !(rain && suede(p));
                case "Outerwear" -> layer = true;
                default -> { }
            }
        }
        String when = season.toLowerCase(Locale.ROOT);
        if (!top) return "Add a top you can wear in " + when + " to get outfits for this weather.";
        if (!bottom) return "Add trousers you can wear in " + when + " to get outfits for this weather.";
        if (!shoe) return c == Climate.COLD ? "Add warm footwear (boots) to get outfits for cold days."
                : "Add footwear you can wear in " + when + (rain ? " that isn't suede" : "") + ".";
        if (c == Climate.COLD && !layer) return "Add a winter coat to get outfits for cold days.";
        return "Your pieces for this weather don't combine well yet — check their colours and seasons.";
    }
}
