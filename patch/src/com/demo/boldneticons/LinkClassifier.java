package com.demo.boldneticons;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Logique pure (aucune dépendance Android) : décide quelle icône afficher à partir
 * d'un instantané de l'état radio. Testable sur PC (voir patch/test).
 *
 * Règles voulues :
 *  - ADVANCED (5G+) : 5G SA connecté sur n78 (nom « Free 5G+ »)
 *  - EVOLUTION (5G E) : LTE + 5G NSA sur n28, OU >= 3 porteuses LTE agrégées
 *  - NORMAL : tout le reste, dont LTE + 5G NSA n78 (5G normale) et 2 porteuses LTE (4G+)
 *  - Nom « Free 4Ge » : >= 2 porteuses LTE agrégées sans 5G NR
 */
final class LinkClassifier {
    static final int UNDECIDED = -1;
    static final int NORMAL = 0;
    static final int ADVANCED = 1;
    static final int EVOLUTION = 2;
    static final int LTE_PLUS = 3;    // dessine l'icône 4G+ (2 porteuses LTE, aucun NR connecté)
    static final int LTE_PLAIN = 4;   // dessine la vraie 4G (1 porteuse, aucun NR connecté)

    static final int LABEL_NONE = 0;
    static final int LABEL_SA = 1;        // « Free 5G+ »
    static final int LABEL_LTE_CA = 2;    // « Free 4Ge »
    static final int LABEL_ICON_ONLY = 4; // pas de nom, mais Samsung ne dessine plus la fausse « 5G disponible »
    static final int LABEL_LTE_CA_2 = 3;  // « Free 4Ge » + Samsung forcé à afficher sa vraie 4G+ (exactement 2 porteuses LTE)

    static final int RAT_LTE = 13;
    static final int RAT_LTE_CA = 19;
    static final int RAT_NR = 20;

    // TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_*
    static final int OVR_LTE_CA = 1;
    static final int OVR_LTE_ADV_PRO = 2;
    static final int OVR_NR_NSA = 3;
    static final int OVR_NR_NSA_MMWAVE = 4;
    static final int OVR_NR_ADVANCED = 5;

    /** Une porteuse physique (PhysicalChannelConfig aplati). */
    static final class Cell {
        int rat = -1;          // 13 = LTE, 20 = NR
        int role = -1;         // 1 = primaire, 2 = secondaire, autre = inconnu
        int band = -1;         // numéro de bande (peut être masqué : <=0 ou MAX_VALUE)
        int channel = -1;      // EARFCN / NR-ARFCN downlink
        int pci = -1;
        int bandwidthKhz = -1;
        int freqRange = -1;    // 1 low, 2 mid, 3 high, 4 mmwave
        int freqKhz = -1;      // fréquence DL si connue

        Cell(int rat, int role, int band, int channel, int pci, int bandwidthKhz, int freqRange, int freqKhz) {
            this.rat = rat; this.role = role; this.band = band; this.channel = channel;
            this.pci = pci; this.bandwidthKhz = bandwidthKhz; this.freqRange = freqRange; this.freqKhz = freqKhz;
        }
    }

    /** Instantané de l'état radio. Les valeurs -1 = inconnu. */
    static final class Snapshot {
        boolean registered = true;
        int dataRat = -1;          // RAT PS du ServiceState
        int nrState = -1;          // NetworkRegistrationInfo.getNrState (3 = connected)
        int displayNetwork = -1;   // TelephonyDisplayInfo.getNetworkType
        int displayOverride = -1;  // TelephonyDisplayInfo.getOverrideNetworkType
        boolean pccKnown = false;  // au moins un callback PCC reçu
        int cellBwMaxKhz = 0;      // plus grande largeur de bande des porteuses (ServiceState) ; une porteuse LTE fait au plus 20 MHz
        int lteBwCount = 0;        // nombre de porteuses annoncées par ServiceState.getCellBandwidths() (indépendant du PCC)
        boolean usingCa = false;   // ServiceState.isUsingCarrierAggregation()
        boolean idN78 = false;     // bande n78 lue dans l'identité de cellule du ServiceState (indépendant du PCC)
        List<Cell> cells = new ArrayList<>();
    }

    static final class Decision {
        final int mode;
        final String reason;
        final int label;   // nom d'opérateur à afficher : LABEL_NONE / LABEL_SA / LABEL_LTE_CA
        Decision(int mode, String reason) { this(mode, reason, LABEL_NONE); }
        Decision(int mode, String reason, int label) { this.mode = mode; this.reason = reason; this.label = label; }
    }

    static boolean isLte(int rat) { return rat == RAT_LTE || rat == RAT_LTE_CA; }

    static boolean isN28(Cell c) {
        if (c.rat != RAT_NR) return false;
        if (c.band == 28) return true;
        if (c.channel >= 151600 && c.channel <= 160600) return true;          // NR-ARFCN n28
        if (c.freqKhz >= 758000 && c.freqKhz <= 803000) return true;
        boolean bandMasked = c.band <= 0 || c.band == Integer.MAX_VALUE;
        boolean channelMasked = c.channel <= 0 || c.channel == Integer.MAX_VALUE;
        if (!(bandMasked && channelMasked)) return false;
        // Samsung masque parfois la bande : porteuse bande basse, ou étroite (<= 30 MHz) hors mid-band = n28
        if (c.freqRange == 1) return true;
        return c.freqRange != 2 && c.bandwidthKhz > 0 && c.bandwidthKhz <= 30000;
    }

    static boolean isN78(Cell c) {
        if (c.rat != RAT_NR) return false;
        if (c.band == 78) return true;
        if (c.channel >= 620000 && c.channel <= 653333) return true;          // NR-ARFCN n78
        if (c.freqKhz >= 3300000 && c.freqKhz <= 3800000) return true;
        boolean bandMasked = c.band <= 0 || c.band == Integer.MAX_VALUE;
        boolean channelMasked = c.channel <= 0 || c.channel == Integer.MAX_VALUE;
        // Dernier recours (modem qui masque tout) : porteuse mid-band large = TDD n78
        return bandMasked && channelMasked && c.freqRange == 2 && c.bandwidthKhz >= 40000;
    }

    /** Porteuses d'une techno qui servent réellement (primaire/secondaire). */
    static List<Cell> serving(List<Cell> all, int rat) {
        List<Cell> ofRat = new ArrayList<>();
        List<Cell> withRole = new ArrayList<>();
        for (Cell c : all) {
            if (c.rat != rat) continue;
            ofRat.add(c);
            if (c.role == 1 || c.role == 2) withRole.add(c);
        }
        return withRole.isEmpty() ? ofRat : withRole;
    }

    static int distinctCount(List<Cell> cells) {
        Set<String> keys = new HashSet<>();
        int anonymous = 0;
        for (Cell c : cells) {
            if (c.channel > 0 && c.channel != Integer.MAX_VALUE) keys.add(c.channel + ":" + c.pci);
            else anonymous++;
        }
        return keys.size() + anonymous;
    }

    /**
     * Nombre de porteuses LTE agrégées, en croisant PLUSIEURS sources (Samsung ne liste pas toujours
     * les cellules secondaires dans le PCC) : on prend le maximum, sans jamais descendre sous 2 si
     * le modem / l'OS déclarent une agrégation.
     */
    static int lteCarriers(Snapshot s, List<Cell> lte) {
        int carriers = distinctCount(lte);                       // PCC : source la plus directe
        if (carriers >= 2) return carriers;
        // Indices secondaires : un seul ne suffit JAMAIS (faux positifs). OVR_LTE_ADV_PRO n'est volontairement
        // PAS un indice : c'est le « 5G E » déclenché par le flag SIB2 (upperLayerIndication), pas une CA.
        boolean displayCa = s.displayOverride == OVR_LTE_CA;
        int weak = (s.lteBwCount >= 2 ? 1 : 0) + (s.usingCa ? 1 : 0) + (displayCa ? 1 : 0);
        if (weak >= 2) return Math.max(2, s.lteBwCount);
        if (!s.pccKnown && displayCa) return 2;                  // PCC indisponible : DisplayInfo LTE_CA est la seule source
        return carriers;
    }

    static Decision decide(Snapshot s) {
        if (!s.registered) return new Decision(NORMAL, "hors service");

        List<Cell> lte = serving(s.cells, RAT_LTE);
        List<Cell> nr = serving(s.cells, RAT_NR);

        boolean lteAnchor = isLte(s.dataRat) || (s.dataRat < 0 && isLte(s.displayNetwork))
                || (s.dataRat < 0 && s.displayNetwork < 0 && !lte.isEmpty());
        boolean sa = s.dataRat == RAT_NR || (s.dataRat < 0 && s.displayNetwork == RAT_NR)
                || (s.dataRat < 0 && s.displayNetwork < 0 && !nr.isEmpty() && lte.isEmpty());

        // ---- 5G SA ----
        if (sa && !lteAnchor) {
            for (Cell c : nr) {
                if (isN78(c)) return new Decision(ADVANCED, "SA sur n78", LABEL_SA);
            }
            // L'identité de cellule du ServiceState donne la bande même si le PCC est absent ou en retard
            if (s.idN78) return new Decision(ADVANCED, "SA sur n78 (identité de cellule)", LABEL_SA);
            if (nr.isEmpty()) {
                return new Decision(UNDECIDED, "SA : PCC NR pas encore reçu");
            }
            return new Decision(NORMAL, "SA hors n78");
        }

        // ---- LTE ancre ----
        if (lteAnchor) {
            boolean displayNsa = s.displayOverride == OVR_NR_NSA || s.displayOverride == OVR_NR_NSA_MMWAVE
                    || s.displayOverride == OVR_NR_ADVANCED;
            boolean serviceNsa = s.nrState == 3;                                  // NR réellement connecté selon le modem
            boolean pccNsa = !nr.isEmpty() && (s.nrState < 0 || s.nrState == 3);
            // L'affichage Samsung dit « 5G » dès que la 5G est seulement disponible (NR non connecté) :
            // ce n'est un indice qu'en dernier recours, quand ni le PCC ni le ServiceState ne renseignent
            boolean hintOnly = !s.pccKnown && s.nrState < 0 && displayNsa;
            if (serviceNsa || pccNsa || hintOnly) {
                boolean n78 = false, n28 = false;
                for (Cell c : nr) {
                    if (isN78(c)) n78 = true;
                    else if (isN28(c)) n28 = true;
                }
                if (n78) return new Decision(NORMAL, "LTE + NSA n78 (5G normale)", LABEL_ICON_ONLY);
                if (n28) return new Decision(EVOLUTION, "LTE + NSA n28 (5G E)", LABEL_ICON_ONLY);
                // NR connecté mais bande inconnue : largeurs de bande du ServiceState (une porteuse LTE fait au plus 20 MHz)
                if (serviceNsa && s.cellBwMaxKhz >= 40000) return new Decision(NORMAL, "LTE + NSA : porteuse large -> n78 inféré (5G normale)");
                if (serviceNsa && s.cellBwMaxKhz > 0) return new Decision(EVOLUTION, "LTE + NSA : aucune porteuse large -> n28 inféré (5G E)");
                if (nr.isEmpty()) return new Decision(UNDECIDED, "NSA : PCC NR pas encore reçu");
                return new Decision(NORMAL, "LTE + NSA bande NR inconnue (5G normale)");
            }
            int carriers = lteCarriers(s, lte);
            if (carriers >= 3) {
                return new Decision(EVOLUTION, "LTE agrégée x" + carriers + " (5G E)", LABEL_LTE_CA);
            }
            if (carriers == 2) {
                return new Decision(LTE_PLUS, "LTE agrégée x2 (4G+)", LABEL_LTE_CA_2);
            }
            return new Decision(LTE_PLAIN, "LTE simple (vraie 4G)", LABEL_ICON_ONLY);
        }

        return new Decision(NORMAL, "autre techno");
    }
}
