package com.demo.boldneticons;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.os.PersistableBundle;
import android.os.PowerManager;
import android.os.SystemClock;
import android.telephony.CarrierConfigManager;
import android.telephony.CellIdentity;
import android.telephony.CellIdentityNr;
import android.telephony.NetworkRegistrationInfo;
import android.telephony.PhysicalChannelConfig;
import android.telephony.ServiceState;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyDisplayInfo;
import android.telephony.TelephonyManager;
import android.util.Log;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * Remplace le N78Monitor d'origine (4.9.18).
 * Même API package-private pour Hook / N78Drawable / RadioReport, mais :
 *  - état persistant : un PCC / ServiceState reçu n'est JAMAIS effacé par un autre événement ;
 *  - source supplémentaire : TelephonyDisplayInfo (ce que l'OS utilise pour 5G / 5G+ / 4G+) ;
 *  - double SIM supportée : on suit la SIM de données active ;
 *  - jamais d'arrêt définitif : en cas d'erreur, journalisation + réabonnement automatique.
 */
public final class N78Monitor {
    private static final String TAG = "[SexyN78] ";
    private static final long UNDECIDED_HOLD_MS = 1500;
    private static final long REBIND_DELAY_MS = 5000;
    private static final int MAX_AUTO_REBINDS = 30;

    /** Nom d'opérateur affiché dans la barre d'état / l'écran verrouillé tant que la 5G+ (SA) est active. */
    private static final String SA_CARRIER_NAME = "Free 5G+";
    /** Nom affiché en agrégation LTE (2 porteuses ou plus, sans 5G). */
    private static final String LTE_CA_CARRIER_NAME = "Free 4Ge";
    /** Anciens textes déjà écrits par une version précédente : reconnus pour être remplacés puis restaurés proprement. */
    private static final String[] LEGACY_SA_NAMES = { "Free 5G Standalone", "Free Réseau 5G SA" };
    /** Stabilité exigée avant d'écrire le nom, pour ne pas recharger la config opérateur à chaque oscillation. */
    private static final long LABEL_DELAY_MS = 1000;
    /** Au plus une écriture de config opérateur toutes les 10 s (chaque écriture recharge la config télécom). */
    private static final long LABEL_MIN_INTERVAL_MS = 10_000;
    /** PLMN de Free Mobile (SIM) : le nom « Free … » n'est écrit que pour une SIM Free, jamais pour un autre opérateur. */
    private static final String[] FREE_PLMNS = { "20815", "20816" };
    private static final String KEY_NAME_OVERRIDE = "carrier_name_override_bool";
    private static final String KEY_NAME_STRING = "carrier_name_string";
    /** Quand la 5G n'est que « disponible », Samsung affiche « 5G » : on retire ces états pour qu'il dessine sa vraie 4G+. */
    private static final String KEY_ICON_CONFIG = "5g_icon_configuration_string";
    private static final String DEFAULT_ICON_CONFIG =
            "connected_mmwave:5G_Plus,connected:5G,not_restricted_rrc_idle:5G,not_restricted_rrc_con:5G";

    private final Context context;
    private final boolean allowFree;   // conservé pour compatibilité (plus utilisé)
    private final boolean diagnostics;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final WeakHashMap<Drawable, Boolean> views = new WeakHashMap<>();

    private final Method registrationNrState = getter(NetworkRegistrationInfo.class, "getNrState");
    private final Method frequencyRange = getter(PhysicalChannelConfig.class, "getFrequencyRange");
    private final Method downlinkFrequency = getter(PhysicalChannelConfig.class, "getDownlinkFrequencyKhz");

    private TelephonyManager base;
    private TelephonyManager pinned;
    private SubscriptionManager subscriptions;
    private ActiveDataCb activeDataCb;
    private RadioCb radioCb;
    private PccCb pccCb;
    private SubscriptionManager.OnSubscriptionsChangedListener subsListener;
    private int sub = -1;
    private int errors = 0;
    private boolean started = false;
    // Économie d'énergie : callbacks radio coupés écran éteint, rétablis à l'allumage
    private volatile boolean suspended = false;
    private boolean rebindOnResume = false;
    private BroadcastReceiver screenReceiver;

    // Nom d'opérateur dynamique (CarrierConfigManager.overrideConfig, sans redémarrage de SystemUI)
    private ExecutorService labelExec;
    private CarrierConfigManager carrierConfigs;
    private Method overrideConfig;
    private volatile boolean labelDisabled = false;
    private volatile String labelNote = "";
    private volatile int labelAppliedSub = -1;
    private volatile long labelWroteAt = 0;
    private volatile int labelApplied = -1;       // 0 = nom d'origine, 1 = nom SA, 2 = nom 4Ge, -1 = inconnu
    private volatile int labelKind = 0;           // nom voulu par la dernière décision
    private String originalIconConfig = null;    // config d'icônes d'origine (capturée tant qu'elle contient not_restricted)
    private boolean iconForcedApplied = false;
    private boolean originalKnown = false;
    private boolean originalOverride = false;
    private String originalName = null;
    // v4.9.19 : état d'origine mémorisé PAR SIM, SIM Free reconnue, signature pour ignorer les événements identiques
    private final java.util.HashMap<Integer, Object[]> origs = new java.util.HashMap<>();
    private volatile boolean labelAppliedFree = false;
    private volatile boolean nameWritten = false;
    private int simRetries = 0;
    private ArrowScan arrows;
    private int lastScanSub = -2;
    private long lastSig = 0;
    private int watchdogTicks = 0;

    private volatile int mode = LinkClassifier.NORMAL;
    private volatile int painted = -1;
    private long undecidedSince = 0;
    private String state = "initialisation";
    private String lastReason = "";
    private String lastCause = "";

    private final LinkClassifier.Snapshot snap = new LinkClassifier.Snapshot();
    private long pccAt = 0;

    N78Monitor(Context context, boolean allowFree, boolean diagnostics) {
        this.context = context;
        this.allowFree = allowFree;
        this.diagnostics = diagnostics;
    }

    // ------------------------------------------------------------------ API utilisée par Hook / N78Drawable / RadioReport

    int currentMode() {
        // Si on nous interroge pendant la pause, c'est que l'écran est allumé : filet de sécurité si l'événement a été manqué
        if (suspended && !main.hasCallbacks(wakeCheck)) main.post(wakeCheck);
        return mode;
    }

    private final Runnable wakeCheck = () -> guard("réveil", this::wakeIfInteractive);

    private void wakeIfInteractive() {
        if (!suspended) return;
        PowerManager pm = context.getSystemService(PowerManager.class);
        if (pm != null && pm.isInteractive()) resume();
    }

    void painted(int actual) { painted = actual; }

    void track(Drawable drawable) {
        synchronized (views) { views.put(drawable, Boolean.TRUE); }
    }

    /** Avant : arrêtait tout le suivi. Maintenant : simple journal, l'icône normale prend le relais. */
    void renderFailure() {
        log("Échec de rendu d'un drawable dynamique (ignoré, suivi conservé)");
    }

    void start() {
        main.post(() -> guard("initialisation", this::init));
    }

    String report() {
        StringBuilder sb = new StringBuilder();
        sb.append(state).append(" · SIM data ").append(sub);
        sb.append("\nDécision ").append(label(mode)).append(" · ").append(decisionText());
        sb.append("\nDernier dessin ").append(painted < 0 ? "non observé" : label(painted));
        sb.append("\n").append(snapshotText());
        sb.append("\nNom opérateur : ").append(labelDisabled ? "indisponible (" + labelNote + ")"
                : (!nameWritten && labelApplied >= 0) ? "normal" + (labelAppliedFree ? "" : " (SIM non Free)")
                : labelApplied == 1 ? SA_CARRIER_NAME : labelApplied == 2 ? LTE_CA_CARRIER_NAME
                : labelApplied == 3 ? LTE_CA_CARRIER_NAME + " + 4G+ Samsung forcée"
                : labelApplied == 0 ? "normal" : "pas encore appliqué");
        if (pccAt != 0) {
            sb.append("\nDernier PCC il y a ").append((SystemClock.elapsedRealtime() - pccAt) / 1000).append(" s");
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ initialisation / liaison

    private void init() {
        if (started) return;
        base = context.getSystemService(TelephonyManager.class);
        subscriptions = context.getSystemService(SubscriptionManager.class);
        if (base == null || subscriptions == null) {
            state = "services téléphoniques indisponibles (nouvel essai)";
            scheduleRebind();
            return;
        }
        started = true;
        activeDataCb = new ActiveDataCb();
        base.registerTelephonyCallback(context.getMainExecutor(), activeDataCb);
        subsListener = new SubscriptionManager.OnSubscriptionsChangedListener() {
            @Override public void onSubscriptionsChanged() { guard("abonnements", N78Monitor.this::bind); }
        };
        subscriptions.addOnSubscriptionsChangedListener(context.getMainExecutor(), subsListener);
        bind();
        registerScreenReceiver();
        try {
            arrows = new ArrowScan(context, main, diagnostics);
            arrows.request();
        } catch (Throwable t) {
            log("Masquage des flèches indisponible : " + t);
        }
    }

    // ------------------------------------------------------------------ pause écran éteint

    /** Écran éteint : aucune icône visible, donc aucun réveil du module. L'état courant est renvoyé dès le réabonnement. */
    private void registerScreenReceiver() {
        if (screenReceiver != null) return;
        try {
            screenReceiver = new BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent intent) {
                    String action = intent == null ? null : intent.getAction();
                    if (Intent.ACTION_SCREEN_OFF.equals(action)) guard("écran éteint", N78Monitor.this::suspend);
                    else if (Intent.ACTION_SCREEN_ON.equals(action) || Intent.ACTION_USER_PRESENT.equals(action)) {
                        guard("écran allumé", N78Monitor.this::resume);
                    }
                }
            };
            IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_OFF);
            filter.addAction(Intent.ACTION_SCREEN_ON);
            filter.addAction(Intent.ACTION_USER_PRESENT);
            context.registerReceiver(screenReceiver, filter);
            PowerManager pm = context.getSystemService(PowerManager.class);
            if (pm != null && !pm.isInteractive()) suspend();
        } catch (RuntimeException e) {
            screenReceiver = null;     // sans récepteur : suivi permanent, comme avant
            log("Pause écran éteint indisponible : " + e);
        }
    }

    private void suspend() {
        if (suspended) return;
        suspended = true;
        main.removeCallbacks(reevaluate);
        main.removeCallbacks(retry);
        main.removeCallbacks(watchdog);
        unregister(pinned, radioCb);
        unregister(pinned, pccCb);
        radioCb = null;
        pccCb = null;
        state = "En pause (écran éteint)";
    }

    private void resume() {
        if (!suspended) return;
        suspended = false;
        if (rebindOnResume || pinned == null) {
            rebindOnResume = false;
            sub = -1;
            bind();
        } else {
            subscribeRadio();   // l'état courant est livré immédiatement
            pullState();
            recompute("réveil");  // recalcul forcé : jamais d'état périmé après la pause
        }
        scheduleLabel();
        main.postDelayed(retry, 2000);   // second contrôle après la livraison des callbacks
    }

    private void subscribeRadio() {
        radioCb = new RadioCb();
        pinned.registerTelephonyCallback(context.getMainExecutor(), radioCb);
        state = "Suivi actif";
        try {
            pccCb = new PccCb();
            pinned.registerTelephonyCallback(context.getMainExecutor(), pccCb);
        } catch (LinkageError | RuntimeException denied) {
            pccCb = null;
            state = "Suivi actif (PCC indisponible : " + denied.getClass().getSimpleName() + ")";
        }
        scheduleWatchdog();
    }

    // ------------------------------------------------------------------ fiabilité : relecture et veille

    private static final long WATCHDOG_MS = 300_000;
    private long retryDelay = 3_000;

    /** Nouvel essai tant que l'état reste indécis, et second contrôle après un réveil. */
    private final Runnable retry = () -> guard("nouvel essai", () -> {
        if (suspended) return;
        pullState();
        recompute("nouvel essai");
    });

    /** Filet de sécurité écran allumé : relit le ServiceState et réabonne le PCC (livraison immédiate de l'état courant). */
    private final Runnable watchdog = () -> guard("veille", () -> {
        if (suspended || pinned == null) return;
        pullState();
        // Réabonnement PCC (coûteux) : seulement si aucun PCC n'est encore connu, sinon toutes les 5 veilles
        if (!snap.pccKnown || ++watchdogTicks % 6 == 0) resubscribePcc();
        recomputeIfChanged("veille");
        scheduleWatchdog();
    });

    private void scheduleWatchdog() {
        main.removeCallbacks(watchdog);
        if (!suspended) main.postDelayed(watchdog, WATCHDOG_MS);
    }

    /** Lecture directe du ServiceState courant (sans attendre un callback). */
    private void pullState() {
        try {
            if (pinned == null) return;
            ServiceState ss = pinned.getServiceState();
            if (ss != null) readServiceState(ss);
        } catch (RuntimeException ignored) { }
    }

    private void resubscribePcc() {
        if (pinned == null || suspended) return;
        unregister(pinned, pccCb);
        try {
            pccCb = new PccCb();
            pinned.registerTelephonyCallback(context.getMainExecutor(), pccCb);
        } catch (LinkageError | RuntimeException denied) {
            pccCb = null;
        }
    }

    /** (Re)lie les callbacks à la SIM de données active — fonctionne en simple comme en double SIM. */
    private void bind() {
        if (suspended) { rebindOnResume = true; return; }
        int id = SubscriptionManager.getActiveDataSubscriptionId();
        if (id < 0) {
            id = SubscriptionManager.getDefaultDataSubscriptionId();
        }
        if (id < 0) {
            unbind();
            state = "SIM data inconnue (en attente)";
            return;
        }
        if (id == sub && radioCb != null) return;
        unbind();
        sub = id;
        pinned = base.createForSubscriptionId(id);
        subscribeRadio();
        log("Suivi SIM data " + id + " · " + state);
        recompute("liaison");
        scheduleLabel();
        if (arrows != null && id != lastScanSub) { lastScanSub = id; arrows.request(); }   // seulement pour une SIM différente
    }

    private void unbind() {
        main.removeCallbacks(watchdog);
        main.removeCallbacks(retry);
        unregister(pinned, radioCb);
        unregister(pinned, pccCb);
        radioCb = null;
        pccCb = null;
        pinned = null;
        sub = -1;
        // nouvelle SIM / nouveau suivi : on repart d'un état propre
        snap.registered = true;
        snap.dataRat = -1;
        snap.nrState = -1;
        snap.displayNetwork = -1;
        snap.displayOverride = -1;
        snap.pccKnown = false;
        snap.cells = new ArrayList<>();
        lastSig = 0;
        setMode(LinkClassifier.NORMAL);
    }

    private void unregister(TelephonyManager manager, TelephonyCallback cb) {
        if (manager == null || cb == null) return;
        try { manager.unregisterTelephonyCallback(cb); } catch (RuntimeException ignored) { }
    }

    // ------------------------------------------------------------------ callbacks

    private final class ActiveDataCb extends TelephonyCallback
            implements TelephonyCallback.ActiveDataSubscriptionIdListener {
        @Override public void onActiveDataSubscriptionIdChanged(int subId) {
            guard("SIM data", N78Monitor.this::bind);
        }
    }

    private final class RadioCb extends TelephonyCallback
            implements TelephonyCallback.ServiceStateListener, TelephonyCallback.DisplayInfoListener {
        @Override public void onServiceStateChanged(ServiceState serviceState) {
            guard("service", () -> {
                if (radioCb != this) return;
                readServiceState(serviceState);
                recomputeIfChanged("ServiceState");
            });
        }

        @Override public void onDisplayInfoChanged(TelephonyDisplayInfo info) {
            guard("affichage", () -> {
                if (radioCb != this) return;
                snap.displayNetwork = info.getNetworkType();
                snap.displayOverride = info.getOverrideNetworkType();
                recomputeIfChanged("DisplayInfo");
            });
        }
    }

    private final class PccCb extends TelephonyCallback
            implements TelephonyCallback.PhysicalChannelConfigListener {
        @Override public void onPhysicalChannelConfigChanged(List<PhysicalChannelConfig> configs) {
            guard("PCC", () -> {
                if (pccCb != this) return;
                List<LinkClassifier.Cell> cells = new ArrayList<>();
                if (configs != null) {
                    for (PhysicalChannelConfig c : configs) cells.add(flatten(c));
                }
                pccAt = SystemClock.elapsedRealtime();
                snap.cells = cells;
                snap.pccKnown = true;
                recomputeIfChanged("PCC");
            });
        }
    }

    private Method usingCaMethod;   // ServiceState.isUsingCarrierAggregation() : API masquée, lue par réflexion

    private void readServiceState(ServiceState ss) {
        int rat = -1;
        int nr = -1;
        boolean registered = false;
        boolean idKnown = false, idN78 = false;
        List<NetworkRegistrationInfo> list = ss.getNetworkRegistrationInfoList();
        if (list != null) {
            for (NetworkRegistrationInfo nri : list) {
                if (nri.getDomain() != NetworkRegistrationInfo.DOMAIN_PS) continue;
                if (nri.getTransportType() != android.telephony.AccessNetworkConstants.TRANSPORT_TYPE_WWAN) continue;
                if (nri.isRegistered()) {
                    registered = true;
                    rat = nri.getAccessNetworkTechnology();
                    nr = readInt(registrationNrState, nri);
                    CellIdentity ci = nri.getCellIdentity();
                    if (ci instanceof CellIdentityNr) {
                        CellIdentityNr id = (CellIdentityNr) ci;
                        idKnown = true;
                        int[] bands = id.getBands();
                        if (bands != null) for (int b : bands) if (b == 78) idN78 = true;
                        int arfcn = id.getNrarfcn();
                        if (arfcn >= 620000 && arfcn <= 653333) idN78 = true;
                    }
                }
            }
        }
        snap.registered = registered;
        snap.dataRat = registered ? rat : -1;
        snap.nrState = registered ? nr : -1;
        int bwMax = 0;
        int bwCount = 0;
        int[] bws = ss.getCellBandwidths();
        if (bws != null) for (int b : bws) {
            if (b > 0 && b != Integer.MAX_VALUE) bwCount++;
            if (b > bwMax && b != Integer.MAX_VALUE) bwMax = b;
        }
        snap.cellBwMaxKhz = bwMax;
        snap.lteBwCount = bwCount;
        boolean ca = false;
        try {
            if (usingCaMethod == null) usingCaMethod = ServiceState.class.getMethod("isUsingCarrierAggregation");
            ca = (Boolean) usingCaMethod.invoke(ss);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) { }
        snap.usingCa = ca;
        if (!registered || rat != LinkClassifier.RAT_NR) snap.idN78 = false;
        else if (idKnown) snap.idN78 = idN78;      // identité masquée : on garde la dernière valeur connue
    }

    private LinkClassifier.Cell flatten(PhysicalChannelConfig c) {
        int rat = c.getNetworkType();
        int freqKhz = readInt(downlinkFrequency, c);
        return new LinkClassifier.Cell(
                rat == LinkClassifier.RAT_LTE_CA ? LinkClassifier.RAT_LTE : rat,
                c.getConnectionStatus(),
                c.getBand(),
                c.getDownlinkChannelNumber(),
                c.getPhysicalCellId(),
                c.getCellBandwidthDownlinkKhz(),
                readInt(frequencyRange, c),
                freqKhz);
    }

    // ------------------------------------------------------------------ décision

    private final Runnable reevaluate = () -> guard("réévaluation", () -> recompute("délai"));

    private static long mix(long h, long v) { return (h ^ v) * 0x100000001b3L; }

    /** Empreinte de tout ce qui entre dans la décision : même empreinte = même décision. */
    private long signature() {
        long h = 0xcbf29ce484222325L;
        h = mix(h, snap.registered ? 1 : 0); h = mix(h, snap.dataRat); h = mix(h, snap.nrState);
        h = mix(h, snap.displayNetwork); h = mix(h, snap.displayOverride); h = mix(h, snap.pccKnown ? 1 : 0);
        h = mix(h, snap.cellBwMaxKhz); h = mix(h, snap.lteBwCount); h = mix(h, snap.usingCa ? 1 : 0);
        h = mix(h, snap.idN78 ? 1 : 0);
        for (LinkClassifier.Cell c : snap.cells) {
            h = mix(h, c.rat); h = mix(h, c.role); h = mix(h, c.band); h = mix(h, c.channel);
            h = mix(h, c.pci); h = mix(h, c.bandwidthKhz); h = mix(h, c.freqRange); h = mix(h, c.freqKhz);
        }
        return h == 0 ? 1 : h;
    }

    /** Callbacks radio : rien à recalculer si l'état est identique au dernier traité (économie CPU/batterie). */
    private void recomputeIfChanged(String cause) {
        if (undecidedSince == 0 && signature() == lastSig) return;
        recompute(cause);
    }

    private void recompute(String cause) {
        lastSig = signature();
        LinkClassifier.Decision d = LinkClassifier.decide(snap);
        int target = d.mode;
        main.removeCallbacks(reevaluate);
        main.removeCallbacks(retry);
        if (d.mode == LinkClassifier.UNDECIDED) {
            long now = SystemClock.elapsedRealtime();
            if (undecidedSince == 0) undecidedSince = now;
            if (now - undecidedSince < UNDECIDED_HOLD_MS) {
                target = mode;                         // on garde l'icône en cours pendant la transition
                main.postDelayed(reevaluate, UNDECIDED_HOLD_MS - (now - undecidedSince) + 50);
            } else {
                target = LinkClassifier.NORMAL;
                // Jamais bloqué : on relit l'état et on réessaie (3 s, 6 s, 12 s… plafonné à 60 s)
                if (!suspended) main.postDelayed(retry, retryDelay);
                retryDelay = Math.min(retryDelay * 2, 60_000);
            }
        } else {
            undecidedSince = 0;
            retryDelay = 3_000;
        }
        lastReason = d.reason;
        lastCause = cause;
        int kind;
        if (d.mode == LinkClassifier.UNDECIDED) kind = target == mode ? labelKind : LinkClassifier.LABEL_NONE;
        else kind = d.label;
        if (kind != labelKind) {
            labelKind = kind;
            scheduleLabel();
        }
        setMode(target);
    }

    private String decisionText() { return lastReason + " [" + lastCause + "]"; }

    private String snapshotText() {
        return "RAT=" + snap.dataRat + " NR_STATE=" + snap.nrState
                + " affichage=" + snap.displayNetwork + "/" + snap.displayOverride
                + " id78=" + snap.idN78 + " bwMax=" + snap.cellBwMaxKhz + " bwN=" + snap.lteBwCount + " CA=" + snap.usingCa + " cellules=" + describeCells();
    }

    private String describeCells() {
        StringBuilder sb = new StringBuilder();
        for (LinkClassifier.Cell c : snap.cells) {
            sb.append(c.rat == LinkClassifier.RAT_NR ? "NR" : "LTE")
              .append(" r").append(c.role)
              .append(" b").append(c.band)
              .append(" ch").append(c.channel)
              .append(" ").append(c.bandwidthKhz / 1000).append("MHz; ");
        }
        return sb.length() == 0 ? "aucune" : sb.toString();
    }

    private void setMode(int next) {
        if (mode == next) return;
        mode = next;
        scheduleLabel();
        ArrayList<Drawable> targets;
        synchronized (views) { targets = new ArrayList<>(views.keySet()); }
        for (Drawable d : targets) {
            if (d instanceof N78Drawable) {
                try { ((N78Drawable) d).refresh(next); } catch (RuntimeException ignored) { }
            }
        }
        if (diagnostics) log("Affichage : " + label(next) + " · " + decisionText() + " · " + snapshotText());
    }

    static String label(int m) {
        return m == LinkClassifier.ADVANCED ? "5G+ (n78 SA)" : m == LinkClassifier.EVOLUTION ? "5G E"
                : m == LinkClassifier.LTE_PLUS ? "4G+ (LTE agrégée)" : m == LinkClassifier.LTE_PLAIN ? "4G (vraie LTE)" : "normal";
    }

    // ------------------------------------------------------------------ nom d'opérateur en 5G+ (SA)

    private final Runnable labelTask = () -> guard("nom opérateur", this::updateLabel);

    private void scheduleLabel() {
        if (labelDisabled) return;
        main.removeCallbacks(labelTask);
        main.postDelayed(labelTask, LABEL_DELAY_MS);
    }

    private static String simOperator(TelephonyManager tm) {
        try {
            String op = tm == null ? null : tm.getSimOperator();
            return op == null ? "" : op;
        } catch (RuntimeException e) {
            return "";
        }
    }

    private static boolean isFreePlmn(String op) {
        for (String f : FREE_PLMNS) if (f.equals(op)) return true;
        return false;
    }

    private void updateLabel() {
        if (labelDisabled || suspended || sub < 0) return;
        final int subId = sub;
        final int kind = labelKind;
        String op = simOperator(pinned);
        if (op.isEmpty() && simRetries < 10) {      // SIM pas encore chargée : on attend avant de décider
            simRetries++;
            main.removeCallbacks(labelTask);
            main.postDelayed(labelTask, 3000);
            return;
        }
        simRetries = 0;
        final boolean free = isFreePlmn(op);
        if (labelAppliedSub == subId && labelApplied == kind && labelAppliedFree == free) return;
        long wait = labelWroteAt + LABEL_MIN_INTERVAL_MS - SystemClock.elapsedRealtime();
        if (wait > 0) {                       // écrit il y a peu : on regroupe les oscillations
            main.removeCallbacks(labelTask);
            main.postDelayed(labelTask, wait);
            return;
        }
        if (labelExec == null) {
            // 0 thread au repos : le thread n'existe que le temps d'une écriture
            labelExec = new ThreadPoolExecutor(0, 1, 5, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), r -> {
                Thread t = new Thread(r, "SexyN78-label");
                t.setDaemon(true);
                return t;
            });
        }
        labelExec.execute(() -> applyLabel(subId, kind, free));
    }

    private static boolean isOurName(String name) {
        if (SA_CARRIER_NAME.equals(name) || LTE_CA_CARRIER_NAME.equals(name)) return true;
        return name != null && java.util.Arrays.asList(LEGACY_SA_NAMES).contains(name);
    }

    private static String withoutNotRestricted(String cfg) {
        if (cfg == null) return null;
        StringBuilder sb = new StringBuilder();
        for (String token : cfg.split(",")) {
            String t = token.trim();
            if (t.isEmpty() || t.startsWith("not_restricted")) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(t);
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    private void restoreName(int subId, PersistableBundle out) {
        Object[] o = origs.get(subId);
        out.putBoolean(KEY_NAME_OVERRIDE, o != null && (Boolean) o[0]);
        out.putString(KEY_NAME_STRING, o != null && o[1] != null ? (String) o[1] : "");
    }

    /** Retire notre nom sur toute autre SIM active (l'override est lié au slot : une SIM échangée en hérite). */
    private void sweepOthers(int keep) {
        try {
            java.util.List<android.telephony.SubscriptionInfo> infos =
                    subscriptions == null ? null : subscriptions.getActiveSubscriptionInfoList();
            if (infos == null) return;
            for (android.telephony.SubscriptionInfo info : infos) {
                int id = info.getSubscriptionId();
                if (id == keep) continue;
                PersistableBundle cfg = carrierConfigs.getConfigForSubId(id);
                if (cfg == null || !cfg.getBoolean(KEY_NAME_OVERRIDE, false) || !isOurName(cfg.getString(KEY_NAME_STRING))) continue;
                PersistableBundle back = new PersistableBundle();
                restoreName(id, back);
                overrideConfig.invoke(carrierConfigs, id, back);
                labelWroteAt = SystemClock.elapsedRealtime();
            }
        } catch (Throwable t) {
            log("Nettoyage des autres SIM : " + t);
        }
    }

    /**
     * Hors thread principal. N'écrit que les clés du nom et de la config d'icônes 5G, en un seul appel ;
     * ne touche jamais aux autres overrides (IMS, VoNR…). Non persistant : tout disparaît au redémarrage.
     * Le nom « Free … » n'est écrit que si la SIM de données est une SIM Free ; sinon il est retiré.
     */
    private void applyLabel(int subId, int kind, boolean free) {
        try {
            if (labelDisabled) return;
            if (carrierConfigs == null) carrierConfigs = context.getSystemService(CarrierConfigManager.class);
            if (carrierConfigs == null) { disableLabel("CarrierConfigManager indisponible"); return; }
            if (overrideConfig == null) {
                overrideConfig = CarrierConfigManager.class.getMethod("overrideConfig", int.class, PersistableBundle.class);
            }
            // La SIM de données a changé : on remet l'ancienne dans son état d'origine d'abord (sans jamais bloquer la suite)
            if (labelAppliedSub >= 0 && labelAppliedSub != subId && (nameWritten || iconForcedApplied)) {
                try {
                    PersistableBundle back = new PersistableBundle();
                    if (nameWritten) restoreName(labelAppliedSub, back);
                    if (iconForcedApplied) {
                        back.putString(KEY_ICON_CONFIG, originalIconConfig != null ? originalIconConfig : DEFAULT_ICON_CONFIG);
                    }
                    overrideConfig.invoke(carrierConfigs, labelAppliedSub, back);
                    labelWroteAt = SystemClock.elapsedRealtime();
                } catch (Throwable t) {
                    log("Restauration de l'ancienne SIM (" + labelAppliedSub + ") impossible : " + t);
                }
                iconForcedApplied = false;
                nameWritten = false;
                labelApplied = 0;
            }
            sweepOthers(subId);
            String wanted = !free ? null
                    : kind == LinkClassifier.LABEL_SA ? SA_CARRIER_NAME
                    : (kind == LinkClassifier.LABEL_LTE_CA || kind == LinkClassifier.LABEL_LTE_CA_2) ? LTE_CA_CARRIER_NAME : null;
            boolean wantIcon = kind == LinkClassifier.LABEL_LTE_CA_2;   // 4G+ native : seulement en agrégation confirmée
            PersistableBundle current = carrierConfigs.getConfigForSubId(subId);
            boolean currentOverride = current != null && current.getBoolean(KEY_NAME_OVERRIDE, false);
            String currentName = current == null ? null : current.getString(KEY_NAME_STRING);
            String currentIcon = current == null ? null : current.getString(KEY_ICON_CONFIG);
            boolean ours = currentOverride && isOurName(currentName);

            PersistableBundle values = new PersistableBundle();
            // --- nom d'opérateur
            if (wanted != null) {
                if (!(currentOverride && wanted.equals(currentName))) {
                    if (!ours) origs.put(subId, new Object[]{currentOverride, currentName});   // état d'origine de CETTE SIM
                    values.putBoolean(KEY_NAME_OVERRIDE, true);
                    values.putString(KEY_NAME_STRING, wanted);
                }
            } else if (ours) {
                restoreName(subId, values);
            }
            // --- icône : Samsung dessine sa vraie 4G+ si la 5G « disponible » n'est plus un état d'icône
            boolean currentHasAvailable = currentIcon != null && currentIcon.contains("not_restricted");
            if (wantIcon) {
                if (currentHasAvailable) {
                    String stripped = withoutNotRestricted(currentIcon);
                    if (stripped != null) {
                        originalIconConfig = currentIcon;
                        values.putString(KEY_ICON_CONFIG, stripped);
                        iconForcedApplied = true;
                    }
                } else {
                    iconForcedApplied = true;       // déjà sans « disponible »
                }
            } else if (!currentHasAvailable && currentIcon != null && (iconForcedApplied || labelApplied == -1)) {
                // à restaurer (ou reste d'un SystemUI redémarré pendant l'état 4G+)
                values.putString(KEY_ICON_CONFIG, originalIconConfig != null ? originalIconConfig : DEFAULT_ICON_CONFIG);
                iconForcedApplied = false;
            }
            if (!values.isEmpty()) {
                overrideConfig.invoke(carrierConfigs, subId, values);
                labelWroteAt = SystemClock.elapsedRealtime();
            }
            labelApplied = kind;
            labelAppliedSub = subId;
            labelAppliedFree = free;
            nameWritten = wanted != null;
            labelNote = "";
            if (diagnostics) log("Nom opérateur : " + (wanted == null ? "normal" + (free ? "" : " (SIM non Free)") : wanted)
                    + (wantIcon ? " + 4G+ Samsung forcée" : "") + " (SIM " + subId + ")");
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            if (cause instanceof SecurityException) {
                disableLabel("permission refusée (MODIFY_PHONE_STATE) : " + cause.getMessage());
            } else {
                labelNote = "erreur " + cause.getClass().getSimpleName();
                log("Nom opérateur : erreur " + cause);
                main.postDelayed(labelTask, 30_000);
            }
        } catch (NoSuchMethodException | SecurityException | IllegalAccessException e) {
            disableLabel("API indisponible : " + e);
        } catch (RuntimeException e) {
            labelNote = "erreur " + e.getClass().getSimpleName();
            log("Nom opérateur : erreur " + e);
            main.postDelayed(labelTask, 30_000);
        }
    }

    private void disableLabel(String why) {
        labelDisabled = true;
        labelNote = why;
        log("Nom opérateur désactivé : " + why);
    }

    // ------------------------------------------------------------------ robustesse

    /** Exécute et ne s'arrête jamais : en cas d'erreur, on journalise puis on se réabonne. */
    private void guard(String source, Runnable work) {
        try {
            work.run();
        } catch (Throwable failure) {
            errors++;
            log("Erreur dans « " + source + " » : " + failure + " (#" + errors + ")");
            state = "Erreur " + source + " : " + failure.getClass().getSimpleName() + " — réessai";
            scheduleRebind();
        }
    }

    private void scheduleRebind() {
        if (errors > MAX_AUTO_REBINDS) {
            state = "Trop d'erreurs, suivi suspendu";
            return;
        }
        main.removeCallbacks(rebind);
        main.postDelayed(rebind, REBIND_DELAY_MS);
    }

    private final Runnable rebind = () -> {
        try {
            if (!started) {
                init();
            } else {
                int old = sub;
                sub = -1;           // force la re-création des callbacks
                bind();
                log("Réabonnement (ancienne SIM " + old + ")");
            }
        } catch (Throwable t) {
            errors++;
            log("Réabonnement impossible : " + t);
            scheduleRebind();
        }
    };

    // ------------------------------------------------------------------ utilitaires

    private static Method getter(Class<?> owner, String name) {
        try {
            Method m = owner.getMethod(name);
            return m.getReturnType() == Integer.TYPE ? m : null;
        } catch (ReflectiveOperationException | SecurityException e) {
            return null;
        }
    }

    private static int readInt(Method method, Object target) {
        if (method == null) return -1;
        try { return (Integer) method.invoke(target); }
        catch (ReflectiveOperationException | RuntimeException e) { return -1; }
    }

    private static volatile Method bridgeLog;

    static void log(String message) {
        try {
            Method m = bridgeLog;
            if (m == null) {
                m = Class.forName("de.robv.android.xposed.XposedBridge").getMethod("log", String.class);
                bridgeLog = m;
            }
            m.invoke(null, TAG + message);
        } catch (Throwable t) {
            Log.i("SexyN78", message);
        }
    }
}
