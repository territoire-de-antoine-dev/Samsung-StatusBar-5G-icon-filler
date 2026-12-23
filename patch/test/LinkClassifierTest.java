package com.demo.boldneticons;

import com.demo.boldneticons.LinkClassifier.*;

public class LinkClassifierTest {
    static int fails = 0;
    static void check(String name, int expected, Snapshot s) {
        Decision d = LinkClassifier.decide(s);
        boolean ok = d.mode == expected;
        System.out.println((ok ? "OK   " : "FAIL ") + name + " -> " + d.mode + " (" + d.reason + ")");
        if (!ok) fails++;
    }
    static void checkLabel(String name, int expected, Snapshot s) {
        Decision d = LinkClassifier.decide(s);
        boolean ok = d.label == expected;
        System.out.println((ok ? "OK   " : "FAIL ") + name + " -> " + d.label);
        if (!ok) fails++;
    }
    static Cell lte(int role, int ch, int pci) { return new Cell(13, role, 3, ch, pci, 20000, 2, -1); }
    static Cell nr(int role, int band, int ch, int bw, int range) { return new Cell(20, role, band, ch, 1, bw, range, -1); }
    static Snapshot snap(int rat) { Snapshot s = new Snapshot(); s.dataRat = rat; s.pccKnown = true; return s; }

    public static void main(String[] a) {
        Snapshot s = snap(13); s.cells.add(lte(1, 1650, 10));
        check("LTE 1 bande -> vraie 4G", 4, s);

        s = snap(13); s.cells.add(lte(1, 1650, 10)); s.cells.add(lte(2, 6400, 11));
        check("LTE CA 2 bandes -> 4G+ dessinée", 3, s); checkLabel("  nom 4Ge", LinkClassifier.LABEL_LTE_CA_2, s);

        s = snap(19); s.cells.add(lte(1, 1650, 10)); s.cells.add(lte(2, 3050, 12)); s.cells.add(lte(2, 6400, 11));
        check("LTE CA 3 bandes -> 5G E", 2, s); checkLabel("  nom 4Ge", LinkClassifier.LABEL_LTE_CA, s);

        s = snap(13); s.cells.add(lte(1, 1650, 10)); s.cells.add(lte(2, 1650, 10));
        check("doublon UL/DL même cellule", 4, s);

        s = snap(13); s.nrState = 3; s.cells.add(lte(1, 1650, 10)); s.cells.add(nr(2, 28, 155000, 10000, 1));
        check("LTE + NSA n28", 2, s);

        s = snap(13); s.cells.add(lte(1, 1650, 10)); s.cells.add(nr(2, 1, 428000, 20000, 2));
        check("LTE + NSA n1 (PCC seul) -> 5G normale", 0, s);

        s = snap(13); s.nrState = 3; s.cells.add(lte(1, 1650, 10)); s.cells.add(nr(2, 78, 640000, 90000, 2));
        check("LTE + NSA n78 -> 5G normale", 0, s); checkLabel("  pas de nom, vraie icône (pas de fausse 5G)", LinkClassifier.LABEL_ICON_ONLY, s);

        s = snap(13); s.displayOverride = 3; s.pccKnown = false;
        check("NSA via DisplayInfo seul (bande inconnue) -> indécis", -1, s);

        s = snap(13); s.nrState = 0; s.cells.add(lte(1, 1650, 10)); s.cells.add(nr(2, 78, 640000, 90000, 2));
        check("PCC NR périmé, nrState=NONE", 4, s);

        s = snap(20); s.cells.add(nr(1, 78, 640000, 90000, 2));
        check("SA n78", 1, s); checkLabel("  nom 5G+", LinkClassifier.LABEL_SA, s);

        s = snap(20); s.cells.add(nr(1, 28, 155000, 10000, 1));
        check("SA n28", 0, s);

        s = snap(20); s.cells.add(nr(1, 1, 428000, 20000, 2));
        check("SA n1", 0, s);

        s = snap(20); s.cells.add(nr(1, 0, 0, 90000, 2));
        check("SA bande masquée, mid 90 MHz -> n78 inféré", 1, s);

        s = snap(20); s.cells.add(nr(1, 0, 0, 20000, 2));
        check("SA bande masquée, mid 20 MHz -> pas n78", 0, s);

        s = snap(20);
        check("SA sans PCC -> indécis", -1, s);

        s = snap(20); s.cells.add(nr(-1, 78, 640000, 90000, 2));
        check("SA rôle inconnu mais n78", 1, s);

        s = snap(-1); s.displayNetwork = 20; s.cells.add(nr(1, 78, 640000, 90000, 2));
        check("RAT ServiceState inconnu, DisplayInfo NR", 1, s);

        s = snap(13); s.registered = false;
        check("hors service", 0, s);

        s = snap(13); s.pccKnown = false; s.displayOverride = 1;
        check("CA via DisplayInfo (PCC jamais reçu) -> 4G+", 3, s); checkLabel("  nom 4Ge", LinkClassifier.LABEL_LTE_CA_2, s);

        s = snap(13); s.pccKnown = true; s.displayOverride = 1; s.cells.add(lte(1, 1650, 10));
        check("DisplayInfo LTE_CA seul + PCC 1 bande -> vraie 4G", 4, s);

        s = snap(20); s.pccKnown = false; s.idN78 = true;
        check("SA sans PCC mais identité n78 -> 5G+", 1, s);

        s = snap(20); s.cells.add(nr(1, 28, 155000, 10000, 1)); s.idN78 = true;
        check("SA : PCC n28 mais identité n78 -> 5G+", 1, s);

        s = snap(20); s.pccKnown = false;
        check("SA sans aucune info de bande -> indécis", -1, s);

        s = snap(20); s.cells.add(nr(1, 28, 155000, 10000, 1));
        check("SA n28 seul -> normal", 0, s);

        s = snap(13); s.nrState = 3; s.cells.add(lte(1, 1650, 10)); s.cells.add(lte(2, 6400, 11));
        s.cells.add(nr(2, 28, 155000, 10000, 1));
        check("2 LTE + NSA n28 -> 5G E", 2, s); checkLabel("  pas de nom 4Ge avec NR", LinkClassifier.LABEL_ICON_ONLY, s);

        s = snap(13); s.nrState = 3; s.cells.add(lte(1, 1650, 10)); s.cells.add(nr(2, 28, 155000, 10000, 1)); s.cells.add(nr(2, 78, 640000, 90000, 2));
        check("LTE + NSA n28 + n78 -> 5G normale (n78 prioritaire)", 0, s);

        s = snap(13); s.nrState = 3; s.cells.add(lte(1, 1650, 10));
        check("NSA sans PCC NR -> indécis", -1, s);

        s = snap(13); s.cells.add(lte(1, 1650, 10)); s.cells.add(lte(2, 6400, 11)); s.cells.add(lte(2, 3050, 12));
        s.cells.add(nr(2, 78, 640000, 90000, 2)); s.nrState = 3;
        check("3 LTE + NSA n78 -> 5G normale", 0, s);

        s = snap(13); s.nrState = 3; s.cells.add(lte(1, 1675, 455)); s.cells.add(nr(2, 0, 0, 15000, 1));
        check("NSA n28 bande masquée (plage basse) -> 5G E", 2, s);

        s = snap(13); s.nrState = 3; s.cells.add(lte(1, 1675, 455)); s.cells.add(nr(2, 0, 0, 15000, 0));
        check("NSA n28 bande masquée (largeur 15 MHz) -> 5G E", 2, s);

        s = snap(13); s.nrState = 3; s.cells.add(lte(1, 1675, 455)); s.cells.add(nr(2, 0, 0, 90000, 2));
        check("NSA n78 bande masquée (mid 90 MHz) -> 5G normale", 0, s);

        s = snap(13); s.nrState = 3; s.cellBwMaxKhz = 90000;
        check("NSA sans PCC NR, largeur 90 MHz -> n78 -> 5G normale", 0, s);

        s = snap(13); s.nrState = 3; s.cellBwMaxKhz = 20000;
        check("NSA sans PCC NR, largeurs <= 20 MHz -> n28 -> 5G E", 2, s);

        // Capture réelle : B3 + B1 agrégées, NR non connecté, Samsung affiche « 5G » (5G seulement disponible)
        s = snap(13); s.displayOverride = 3; s.nrState = 2; s.cells.add(lte(1, 1675, 455)); s.cells.add(lte(2, 375, 455));
        check("2 LTE, NR disponible non connecté, affichage Samsung 5G -> 4G+", 3, s); checkLabel("  nom 4Ge", LinkClassifier.LABEL_LTE_CA_2, s);

        s = snap(13); s.displayOverride = 3; s.nrState = 2; s.cells.add(lte(1, 1675, 455)); s.cells.add(lte(2, 375, 455)); s.cells.add(lte(2, 6400, 12));
        check("3 LTE, NR non connecté, affichage Samsung 5G -> 5G E", 2, s); checkLabel("  nom 4Ge", LinkClassifier.LABEL_LTE_CA, s);

        s = snap(13); s.displayOverride = 3; s.nrState = 2; s.cells.add(lte(1, 1675, 455));
        check("1 LTE, NR non connecté -> vraie 4G", 4, s); checkLabel("  pas de nom, vraie icône (pas de fausse 5G)", LinkClassifier.LABEL_ICON_ONLY, s);


        // ---- détection multi-sources de l'agrégation LTE (PCC Samsung incomplet) ----
        s = snap(13); s.cells.add(lte(1, 1650, 10)); s.lteBwCount = 2;
        check("PCC = 1 porteuse, 2 largeurs seules (1 indice) -> vraie 4G", 4, s); checkLabel("  pas de 4G+ forcée (1 seul indice)", LinkClassifier.LABEL_ICON_ONLY, s);

        s = snap(13); s.cells.add(lte(1, 1650, 10)); s.lteBwCount = 3;
        check("PCC = 1 porteuse, 3 largeurs seules (1 indice) -> vraie 4G", 4, s); checkLabel("  pas de nom 4Ge (1 seul indice)", LinkClassifier.LABEL_ICON_ONLY, s);

        s = snap(13); s.cells.add(lte(1, 1650, 10)); s.usingCa = true;
        check("isUsingCarrierAggregation seul (1 indice) -> vraie 4G", 4, s); checkLabel("  pas de 4G+ forcée (1 seul indice)", LinkClassifier.LABEL_ICON_ONLY, s);

        s = snap(13); s.cells.add(lte(1, 1650, 10)); s.displayOverride = 1;
        checkLabel("DisplayInfo LTE_CA seul, PCC 1 bande -> vraie 4G", LinkClassifier.LABEL_ICON_ONLY, s);

        s = snap(19); s.pccKnown = true;
        checkLabel("RAT LTE_CA (19), PCC vide, aucun indice -> vraie 4G", LinkClassifier.LABEL_ICON_ONLY, s);

        s = snap(13); s.cells.add(lte(1, 1650, 10)); s.lteBwCount = 1;
        checkLabel("1 largeur annoncée = 1 porteuse -> vraie 4G", LinkClassifier.LABEL_ICON_ONLY, s);

        s = snap(13); s.nrState = 3; s.cells.add(lte(1, 1650, 10)); s.cells.add(nr(2, 28, 155000, 10000, 1)); s.lteBwCount = 3;
        check("NSA connecté : largeurs ServiceState ignorées pour la CA LTE", 2, s);

        s = snap(13); s.nrState = 0; s.cells.add(lte(1, 1650, 10)); s.displayOverride = 3;
        check("SIB2 / override NSA sans NR connecté -> vraie 4G, pas de 5G", 4, s); checkLabel("  Samsung ne dessine plus 5G", LinkClassifier.LABEL_ICON_ONLY, s);


        // ---- faux positif « LTE+ fantôme » : ADV_PRO = flag SIB2 (5Ge), pas une agrégation ----
        s = snap(13); s.cells.add(lte(1, 1675, 455)); s.displayOverride = 2; s.nrState = 0;
        check("override LTE_ADVANCED_PRO (SIB2) + 1 porteuse -> vraie 4G", 4, s);

        s = snap(13); s.cells.add(lte(1, 1675, 455)); s.displayOverride = 2; s.usingCa = true;
        check("ADV_PRO ne compte pas : seul usingCa -> vraie 4G", 4, s);

        s = snap(13); s.cells.add(lte(1, 1675, 455)); s.lteBwCount = 2; s.usingCa = true;
        check("2 indices indépendants (largeurs + CA) -> 4G+", 3, s);

        s = snap(13); s.cells.add(lte(1, 1675, 455)); s.usingCa = true; s.displayOverride = 1;
        check("2 indices (CA + DisplayInfo LTE_CA) -> 4G+", 3, s);

        s = snap(13); s.cells.add(lte(1, 1675, 455)); s.cells.add(lte(2, 375, 455));
        check("B3 + B1 vus dans le PCC -> 4G+", 3, s);

        if (fails > 0) { System.out.println(fails + " test(s) en échec"); System.exit(1); }
        System.out.println("Tous les tests passent");
    }
}
