package it.orologiopraga.widgets;

import static it.orologiopraga.widgets.Faces.L;
import static it.orologiopraga.widgets.Pen.rgb;

import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Fixed calendar of 13 months of 4 weeks, years from the Nativity of 1152 (Fomenko-Nosovsky New Chronology),
 * New Year at Christmas of the Julian calendar. Ported from fomenko-calendar.py. Dates are Julian Day Numbers.
 */
final class Fomenko {
    static final int NATIVITY = 1152;
    static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII", "XIII"};
    static final String[] WEEKDAYS = Faces.IT
            ? new String[]{"lunedì", "martedì", "mercoledì", "giovedì", "venerdì", "sabato", "domenica"}
            : new String[]{"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
    static final String[] MONTHS_G = Faces.IT
            ? new String[]{"gen", "feb", "mar", "apr", "mag", "giu", "lug", "ago", "set", "ott", "nov", "dic"}
            : new String[]{"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

    // ------------------------------------------------------------ dates
    static long jdnJulian(long y, int m, int d) {
        long a = (14 - m) / 12, y2 = y + 4800 - a, m2 = m + 12 * a - 3;
        return d + (153 * m2 + 2) / 5 + 365 * y2 + Math.floorDiv(y2, 4) - 32083;
    }

    static int[] julianOf(long J) {
        long c = J + 32082, d = (4 * c + 3) / 1461, e = c - 1461 * d / 4, m = (5 * e + 2) / 153;
        return new int[]{(int) (d - 4800 + m / 10), (int) (m + 3 - 12 * (m / 10)), (int) (e - (153 * m + 2) / 5 + 1)};
    }

    static long jdnGreg(LocalDate d) { return d.toEpochDay() + 2440588; }

    static LocalDate gregOf(long J) { return LocalDate.ofEpochDay(J - 2440588); }

    static long today() { return jdnGreg(LocalDate.now()); }

    static final class FDate {
        final long J, start;
        final int cy, length, year, doy, month, day;
        final boolean leap;

        FDate(long J) {
            this.J = J;
            int[] j = julianOf(J);
            cy = (j[1] == 12 && j[2] >= 25) ? j[0] + 1 : j[0];
            start = jdnJulian(cy - 1, 12, 25);
            length = (int) (jdnJulian(cy, 12, 25) - start);
            year = cy - NATIVITY;
            doy = (int) (J - start);
            if (doy < 364) { month = doy / 28 + 1; day = doy % 28 + 1; } else { month = 0; day = doy - 363; }
            leap = length == 366;
        }
    }

    static long monthStart(FDate fd, int month) { return fd.start + (month - 1) * 28L; }

    // ------------------------------------------------------------ anniversaries
    static final class Ev {
        final String title, note;
        final int year;      // 0 = none

        Ev(String title, String note, int year) { this.title = title; this.note = note; this.year = year; }
    }

    /** {year, month, day, Julian?} title, note: claims of the New Chronology, not of mainstream history */
    static final Object[][] EVENTS = {
            {1152, 12, 25, true, L("Natività di Cristo", "Nativity of Christ"),
                    L("Per Nosovskij e Fomenko Cristo nasce nel 1152: da qui si contano gli anni.", "For Nosovsky and Fomenko Christ was born in 1152: years count from here.")},
            {1185, 9, 12, true, L("Crocifissione: Andronico I Comneno", "Crucifixion: Andronikos I Komnenos"),
                    L("L'imperatore ucciso a Zar-Grad nel 1185 sarebbe il Cristo dei Vangeli.", "The emperor killed in Tsar-Grad in 1185 would be the Christ of the Gospels.")},
            {1204, 4, 13, true, L("Caduta di Zar-Grad = guerra di Troia", "Fall of Tsar-Grad = Trojan War"),
                    L("Il sacco crociato di Costantinopoli sarebbe l'originale della guerra di Troia.", "The crusaders' sack of Constantinople would be the original Trojan War.")},
            {1380, 9, 8, true, L("Kulikovo = Ponte Milvio", "Kulikovo = Milvian Bridge"),
                    L("Dmitrij Donskoj sarebbe Costantino il Grande; il campo di battaglia, Mosca (Kuliški).", "Dmitry Donskoy would be Constantine the Great; the battlefield, Moscow (Kulishki).")},
            {1453, 5, 29, true, L("Presa di Costantinopoli", "Fall of Constantinople"),
                    L("Per F.-N. gli Ottomani sono gli \"Atamani\", alleati dell'Orda russa.", "For F.-N. the Ottomans are the \"Atamans\", allies of the Russian Horde.")},
            {1540, 8, 5, true, L("Nasce Giuseppe Giusto Scaligero", "Joseph Justus Scaliger born"),
                    L("Con Petavio, autore della cronologia che la Nuova Cronologia contesta.", "With Petavius, author of the chronology the New Chronology disputes.")},
            {1547, 1, 16, true, L("Incoronazione di Ivan IV", "Coronation of Ivan IV"),
                    L("Per F.-N. \"Ivan il Terribile\" fonde quattro sovrani diversi.", "For F.-N. \"Ivan the Terrible\" merges four different rulers.")},
            {1613, 2, 21, true, L("Elezione di Michele Romanov", "Election of Michael Romanov"),
                    L("Inizia la dinastia che, per F.-N., riscrisse la storia dell'Orda.", "The dynasty that, for F.-N., rewrote the history of the Horde begins.")},
            {1775, 1, 10, true, L("Esecuzione di Pugačëv", "Execution of Pugachev"),
                    L("La \"rivolta\" sarebbe stata l'ultima guerra contro la Tartaria moscovita.", "The \"revolt\" would have been the last war against Muscovite Tartary.")},
            {1945, 3, 13, false, L("Nasce Anatolij Fomenko", "Anatoly Fomenko born"),
                    L("Matematico, accademico russo, padre della Nuova Cronologia.", "Russian mathematician and academician, father of the New Chronology.")},
            {1958, 1, 26, false, L("Nasce Gleb Nosovskij", "Gleb Nosovsky born"),
                    L("Matematico, coautore della Nuova Cronologia.", "Mathematician, co-author of the New Chronology.")},
    };

    static int[] julianEaster(int y) {
        int a = y % 4, b = y % 7, c = y % 19, d = (19 * c + 15) % 30, e = (2 * a + 4 * b - d + 34) % 7;
        return new int[]{(d + e + 114) / 31, (d + e + 114) % 31 + 1};
    }

    /** day index in the year (0-based) -> anniversaries, for the fixed year of fd */
    static Map<Integer, List<Ev>> yearEvents(FDate fd) {
        TreeMap<Integer, List<Ev>> out = new TreeMap<>();
        for (Object[] e : EVENTS) {
            int y = (Integer) e[0], m = (Integer) e[1], d = (Integer) e[2];
            long J0 = (Boolean) e[3] ? jdnJulian(y, m, d) : jdnGreg(LocalDate.of(y, m, d));
            int[] j = julianOf(J0);                       // the anniversary falls on the Julian day and month
            int cy = (j[1] == 12 && j[2] >= 25) ? fd.cy - 1 : fd.cy;
            long J = jdnJulian(cy, j[1], j[2]);
            int[] back = julianOf(J);
            if (back[1] != j[1] || back[2] != j[2]) continue;       // 29 February in a common year
            out.computeIfAbsent((int) (J - fd.start), k -> new ArrayList<>()).add(new Ev((String) e[4], (String) e[5], y));
        }
        int[] em = julianEaster(fd.cy);
        out.computeIfAbsent((int) (jdnJulian(fd.cy, em[0], em[1]) - fd.start), k -> new ArrayList<>()).add(new Ev(
                L("Pasqua (computo giuliano)", "Easter (Julian computus)"),
                L("La Pasqualia giuliana è la base dell'analisi astronomica di Nosovskij.", "The Julian Paschalia is the ground of Nosovsky's astronomical analysis."), 0));
        out.computeIfAbsent(0, k -> new ArrayList<>()).add(0, new Ev(L("Capodanno: Natale", "New Year: Christmas"),
                L("Inizia l'anno " + fd.year + " dalla Natività.", "Year " + fd.year + " from the Nativity begins."), 0));
        if (fd.leap)
            out.computeIfAbsent(364, k -> new ArrayList<>()).add(new Ev(L("Giorno bisestile", "Leap day"), L("Fuori dalle settimane.", "Outside the weeks."), 0));
        out.computeIfAbsent(fd.length - 1, k -> new ArrayList<>()).add(new Ev(L("Vigilia: giorno fuori dal tempo", "Christmas Eve: day out of time"),
                L("Fuori dalle settimane e dai mesi.", "Outside the weeks and the months."), 0));
        return out;
    }

    /** the fixed year and month shown, `shown` months away from today's */
    static Object[] shownMonth(long Jtoday, int shown) {
        FDate fd = new FDate(Jtoday);
        int idx = (fd.month == 0 ? 13 : fd.month) - 1 + shown;
        while (idx > 12) { fd = new FDate(fd.start + fd.length); idx -= 13; }
        while (idx < 0) { fd = new FDate(fd.start - 1); idx += 13; }
        return new Object[]{fd, idx + 1};
    }

    // ------------------------------------------------------------ drawing (a 400 x 464 design, stretched to W x H)
    static final int GOLD = rgb("#e8c547"), DGOLD = rgb("#b8913c"), BLUE = rgb("#2c3c66"), RED = rgb("#c0392b"), INK = rgb("#0b0b0b");
    static final double DW = 400, DH = 464;

    static String fmtG(long J) { LocalDate g = gregOf(J); return g.getDayOfMonth() + " " + MONTHS_G[g.getMonthValue() - 1]; }

    static String fullDate(long J) {
        LocalDate g = gregOf(J); int[] j = julianOf(J);
        return WEEKDAYS[g.getDayOfWeek().getValue() - 1] + " " + g.getDayOfMonth() + " " + MONTHS_G[g.getMonthValue() - 1] + " " + g.getYear()
                + " · " + L("giul. " + j[2] + " " + MONTHS_G[j[1] - 1], "Jul. " + MONTHS_G[j[1] - 1] + " " + j[2]);
    }

    /** clickable areas in design units: prev, next, today, months 1..14 (14 = days out of time), cells 0..27 */
    static double[] hitRect(String name, int k) {
        double gx = 20, by = DH - 70, xs = (DW - 2 * gx - 4) / (13 * 28 + 28);
        switch (name) {
            case "prev": return new double[]{gx, 66, 30, 30};
            case "next": return new double[]{DW - gx - 30, 66, 30, 30};
            case "today": return new double[]{gx, DH - 38, 62, 22};
            case "month": return k <= 13 ? new double[]{gx + (k - 1) * 28 * xs, by, 28 * xs, 20} : new double[]{gx + 13 * 28 * xs + 4, by, 28 * xs, 20};
            default: { double cw = (DW - 2 * gx) / 7; return new double[]{gx + (k % 7) * cw, 118 + (k / 7) * 42, cw, 42}; }
        }
    }

    /** {name, k} under a point in design units, or null */
    static Object[] hitAt(double x, double y) {
        for (String n : new String[]{"prev", "next", "today"}) if (in(hitRect(n, 0), x, y)) return new Object[]{n, 0};
        for (int m = 1; m <= 14; m++) if (in(hitRect("month", m), x, y)) return new Object[]{"month", m};
        for (int c = 0; c < 28; c++) if (in(hitRect("cell", c), x, y)) return new Object[]{"cell", c};
        return null;
    }

    private static boolean in(double[] r, double x, double y) { return x >= r[0] && x < r[0] + r[2] && y >= r[1] && y < r[1] + r[3]; }

    private static Shader vgrad(double y0, double y1, int... cols) {
        return new LinearGradient(0, (float) y0, 0, (float) y1, cols, null, Shader.TileMode.CLAMP);
    }

    /** sel: Julian Day Number of the day clicked, or -1 */
    static void draw(Pen p, double W, double H, long Jtoday, int shown, long sel) {
        final double ux = W / DW, uy = H / DH, um = Math.min(ux, uy);
        FDate today = new FDate(Jtoday);
        Object[] sm = shownMonth(Jtoday, shown);
        FDate fd = (FDate) sm[0];
        int month = (Integer) sm[1];
        Map<Integer, List<Ev>> ev = yearEvents(fd);
        long m0 = monthStart(fd, month);
        if (sel >= 0 && !(m0 <= sel && sel < m0 + 28)) sel = -1;
        double gx = 20 * ux, gy = 118 * uy, cw = (W - 2 * gx) / 7, ch = 42 * uy;

        // frame
        p.rrect(1 * ux, 1 * uy, W - 2 * ux, H - 2 * uy, 24 * um);
        p.fill(new LinearGradient(0, 0, 0, (float) H, new int[]{rgb("#2b2217"), rgb("#1c1710"), rgb("#120e09")}, new float[]{0, .5f, 1}, Shader.TileMode.CLAMP));
        p.rrect(2.4 * ux, 2.4 * uy, W - 4.8 * ux, H - 4.8 * uy, 23 * um); p.stroke(DGOLD, 2.6 * um);
        p.rrect(9 * ux, 9 * uy, W - 18 * ux, H - 18 * uy, 17 * um); p.stroke(rgb("#e8c547", 0.55), 0.8 * um);
        for (double[] c : new double[][]{{16, 16}, {DW - 16, 16}, {16, DH - 16}, {DW - 16, DH - 16}})
            p.text("✶", c[0] * ux, c[1] * uy, 10 * um, DGOLD, false, true, 0, 'c', 0);

        // header
        String t = L("ANNO " + fd.year + " DALLA NATIVITÀ", "YEAR " + fd.year + " FROM THE NATIVITY");
        p.text(t, W / 2 + 1.2 * um, 33.2 * uy, 19 * um, rgb("#000000", 0.6), true, false, 0, 'c', W - 40 * ux);
        p.text(t, W / 2, 32 * uy, 19 * um, GOLD, true, false, 0, 'c', W - 40 * ux);
        String sub = L("Nuova Cronologia · Fomenko–Nosovskij", "New Chronology · Fomenko–Nosovsky");
        p.text(sub, W / 2, 52 * uy, 9.5 * um, DGOLD, false, false, 0, 'c', 0);
        double half = p.measure(sub, 9.5 * um, false, false) / 2 + 8 * ux;
        for (int sg = -1; sg <= 1; sg += 2) {
            p.moveTo(W / 2 + sg * half, 52 * uy); p.lineTo(W / 2 + sg * (half + 36 * ux), 52 * uy); p.stroke(rgb("#b8913c", 0.7), 0.8 * um);
            p.text("◆", W / 2 + sg * (half + 40 * ux), 52 * uy, 5 * um, DGOLD, true, true, 0, 'c', 0);
        }

        // month banner between the arrows
        double bx = gx + 34 * ux, bw = W - 2 * gx - 68 * ux;
        p.rrect(bx, 66 * uy, bw, 30 * uy, 7 * um); p.fill(vgrad(66 * uy, 96 * uy, rgb("#3b5190"), rgb("#1f2b4d")));
        p.rrect(bx, 66 * uy, bw, 30 * uy, 7 * um); p.stroke(GOLD, 1.1 * um);
        p.text(L("MESE ", "MONTH ") + ROMAN[month], bx + 10 * ux, 81 * uy, 14.5 * um, GOLD, true, false, 0, 'l', 0);
        p.text(fmtG(m0) + " – " + fmtG(m0 + 27), bx + bw - 10 * ux, 81 * uy, 10 * um, rgb("#f0dfa0"), false, false, 0, 'r', 0);
        button(p, hitRect("prev", 0), "◀", ux, uy, um, true, 12);
        button(p, hitRect("next", 0), "▶", ux, uy, um, true, 12);
        for (int k = 0; k < 7; k++) p.text(ROMAN[k + 1], gx + (k + 0.5) * cw, 108 * uy, 9 * um, DGOLD);

        // 4 weeks x 7 days
        for (int wk = 0; wk < 4; wk++) for (int k = 0; k < 7; k++) {
            int d = wk * 7 + k; long J = m0 + d;
            double x = gx + k * cw + 1.6 * um, y = gy + wk * ch + 1.6 * um, w = cw - 3.2 * um, h = ch - 3.2 * um;
            boolean isToday = J == Jtoday, has = ev.containsKey((int) (m0 - fd.start + d)), isSel = J == sel;
            p.rrect(x, y, w, h, 6 * um);
            if (isToday) p.fill(new RadialGradient((float) (x + w / 2), (float) (y + h * 0.4), (float) Math.max(w, h) * 0.8f,
                    rgb("#fff1b0"), rgb("#d4a72c"), Shader.TileMode.CLAMP));
            else if (has) p.fill(vgrad(y, y + h, rgb("#5a261b"), rgb("#2e1510")));
            else p.fill(vgrad(y, y + h, rgb("#30281e"), rgb("#1f1a13")));
            p.moveTo(x + 6 * um, y + 0.8 * um); p.lineTo(x + w - 6 * um, y + 0.8 * um);
            p.stroke(rgb("#ffffff", isToday ? 0.4 : 0.10), 0.8 * um);
            p.rrect(x, y, w, h, 6 * um);
            p.stroke(isSel ? rgb("#5fa0ff") : has ? RED : rgb("#5a4a2a"), (isSel ? 2.2 : has ? 1.4 : 0.8) * um);
            p.text(String.valueOf(d + 1), x + w / 2, y + h * 0.40, 16 * um, isToday ? INK : GOLD);
            LocalDate g = gregOf(J);
            p.text(g.getDayOfMonth() + "/" + g.getMonthValue(), x + w / 2, y + h * 0.77, 7.5 * um,
                    isToday ? rgb("#3a2a08") : rgb("#a08a5a"), false, true, 0, 'c', 0);
            if (has) p.text("✶", x + w - 6.5 * um, y + 7 * um, 8 * um, isToday ? rgb("#7a1f12") : rgb("#ff6a50"), false, true, 0, 'c', 0);
        }

        // under the grid: the day clicked, or the month's anniversaries
        double y = gy + 4 * ch + 14 * uy, bottom = H - 80 * uy, maxw = W - 2 * gx - 24 * ux;
        if (sel >= 0) {
            FDate f = new FDate(sel);
            p.text(L(f.day + " del mese " + ROMAN[f.month], "Day " + f.day + " of month " + ROMAN[f.month]), gx + 4 * ux, y, 11 * um, GOLD, true, false, 0, 'l', 0);
            p.text(fullDate(sel), W - gx - 4 * ux, y, 8.5 * um, DGOLD, false, true, 0, 'r', 0);
            y += 17 * uy;
            List<Ev> items = ev.get(f.doy);
            if (items == null)
                p.text(L("Nessuna ricorrenza", "No anniversaries"), gx + 4 * ux, y, 9.5 * um, rgb("#8a7a5a"), false, true, 0, 'l', 0);
            else for (Ev e : items) {
                if (y > bottom) break;
                p.text("✶", gx + 8 * ux, y, 9 * um, RED, false, true, 0, 'c', 0);
                p.text(e.title + (e.year != 0 ? " (" + e.year + ")" : ""), gx + 20 * ux, y, 10 * um, GOLD, true, true, 0, 'l', maxw);
                y += 14 * uy;
                for (String ln : wrap(p, e.note, 9 * um, maxw)) {
                    if (y > bottom) break;
                    p.text(ln, gx + 20 * ux, y, 9 * um, rgb("#cdb98a"), false, true, 0, 'l', 0);
                    y += 12.5 * uy;
                }
                y += 3 * uy;
            }
        } else {
            List<Object[]> items = new ArrayList<>();
            for (int d = 0; d < 28; d++) {
                List<Ev> l = ev.get((int) (m0 - fd.start + d));
                if (l != null) for (Ev e : l) items.add(new Object[]{d, e});
            }
            if (month == 13) for (int d = 364; d < fd.length; d++) {
                List<Ev> l = ev.get(d);
                if (l != null) for (Ev e : l) items.add(new Object[]{d, e});
            }
            int lines = (int) ((bottom - y) / (15 * uy)) + 1;
            if (items.size() > lines) lines -= 1;
            if (items.isEmpty())
                p.text(L("Nessuna ricorrenza in questo mese", "No anniversaries this month"), W / 2, y + 20 * uy, 9.5 * um, rgb("#8a7a5a"), false, true, 0, 'c', 0);
            for (int i = 0; i < Math.min(lines, items.size()); i++) {
                int d = (Integer) items.get(i)[0]; Ev e = (Ev) items.get(i)[1];
                String lab = d < 28 ? String.valueOf(d + 1) : "+" + (d - 363);
                p.rrect(gx + 2 * ux, y - 6.5 * uy, 22 * ux, 13 * uy, 4 * um); p.fill(rgb("#5a261b"));
                p.text(lab, gx + 13 * ux, y, 8.5 * um, rgb("#ffd0c0"), true, true, 0, 'c', 0);
                p.text(e.title, gx + 30 * ux, y, 10 * um, GOLD, false, true, 0, 'l', maxw - 40 * ux);
                if (e.year != 0) p.text(String.valueOf(e.year), W - gx - 4 * ux, y, 9 * um, DGOLD, false, true, 0, 'r', 0);
                y += 15 * uy;
            }
            if (items.size() > lines)
                p.text(L("… e altre " + (items.size() - lines), "… and " + (items.size() - lines) + " more"), gx + 30 * ux, y, 9 * um, DGOLD, false, false, 0, 'l', 0);
        }

        // the year: 13 months and the days out of time
        p.moveTo(gx, H - 84 * uy); p.lineTo(W - gx, H - 84 * uy); p.stroke(rgb("#b8913c", 0.35), 0.8 * um);
        for (int mo = 1; mo <= 14; mo++) {
            double[] r = hitRect("month", mo);
            double x = r[0] * ux, by = r[1] * uy, w = r[2] * ux, bh = r[3] * uy;
            boolean cur = mo == month, tod = today.start == fd.start && (today.month == 0 ? 14 : today.month) == mo;
            p.rrect(x + 0.8 * ux, by, w - 1.6 * ux, bh, 3.5 * um);
            if (tod) p.fill(vgrad(by, by + bh, rgb("#fff1b0"), rgb("#d4a72c")));
            else if (cur) p.fill(vgrad(by, by + bh, rgb("#3b5190"), rgb("#1f2b4d")));
            else p.fill(rgb("#26201a"));
            p.rrect(x + 0.8 * ux, by, w - 1.6 * ux, bh, 3.5 * um); p.stroke(cur ? GOLD : rgb("#5a4a2a"), (cur ? 1.2 : 0.8) * um);
            int lo = mo <= 13 ? (mo - 1) * 28 : 364, hi = mo <= 13 ? mo * 28 : fd.length;
            boolean dot = false;
            for (int d : ev.keySet()) if (d >= lo && d < hi && d != 0 && d < 364) { dot = true; break; }
            if (dot) { p.circle(x + w / 2, by + bh + 4.5 * uy, 1.7 * um); p.fill(RED); }
            p.text(mo <= 13 ? ROMAN[mo] : "✶", x + w / 2, by + bh / 2, (mo >= 10 ? 6.5 : 7.5) * um, tod ? INK : GOLD, true, true, 0, 'c', 0);
            if (tod && today.month != 0) {
                double px = x + 0.8 * ux + (w - 1.6 * ux) * (today.day - 0.5) / 28;
                p.moveTo(px, by - 2 * uy); p.lineTo(px - 3 * um, by - 7 * uy); p.lineTo(px + 3 * um, by - 7 * uy); p.close();
                p.fill(GOLD);
            }
        }

        // footer: Today button and today's date
        double[] tr = hitRect("today", 0);
        button(p, tr, L("Oggi", "Today"), ux, uy, um, shown != 0 || sel >= 0, 9.5);
        double x0 = (tr[0] + tr[2]) * ux;
        p.text(fullDate(Jtoday), (x0 + W - gx) / 2, (tr[1] + tr[3] / 2) * uy, 9 * um, DGOLD, false, true, 0, 'c', W - gx - x0 - 6 * ux);
    }

    private static void button(Pen p, double[] r, String label, double ux, double uy, double um, boolean active, double size) {
        double x = r[0] * ux, y = r[1] * uy, w = r[2] * ux, h = r[3] * uy;
        p.rrect(x, y, w, h, 6 * um);
        p.fill(vgrad(y, y + h, rgb(active ? "#3a3022" : "#221c15"), rgb(active ? "#1d1812" : "#181410")));
        p.rrect(x, y, w, h, 6 * um); p.stroke(active ? GOLD : rgb("#5a4a2a"), 1 * um);
        p.text(label, x + w / 2, y + h / 2, size * um, active ? GOLD : rgb("#6a5a3a"), true, true, 0, 'c', 0);
    }

    private static List<String> wrap(Pen p, String s, double size, double maxw) {
        List<String> lines = new ArrayList<>();
        String cur = "";
        for (String w : s.split(" ")) {
            String t = cur.isEmpty() ? w : cur + " " + w;
            if (p.measure(t, size, false, true) > maxw && !cur.isEmpty()) { lines.add(cur); cur = w; } else cur = t;
        }
        if (!cur.isEmpty()) lines.add(cur);
        return lines;
    }

    static String info(long Jtoday) {
        FDate t = new FDate(Jtoday);
        String head = t.month != 0
                ? L("Oggi: " + t.day + " del mese " + ROMAN[t.month] + ", anno " + t.year + " dalla Natività",
                "Today: day " + t.day + " of month " + ROMAN[t.month] + ", year " + t.year + " from the Nativity")
                : L("Oggi: giorno fuori dal tempo, anno " + t.year, "Today: day out of time, year " + t.year);
        int left = t.length - t.doy - 1;
        return head + "\n" + String.format(Locale.getDefault(),
                L("Giorno %d di %d · mancano %d giorni al Natale", "Day %d of %d · %d days to Christmas"), t.doy + 1, t.length, left)
                + "\n" + L("13 mesi di 4 settimane; l'anno inizia al Natale giuliano (7 gen).",
                "13 months of 4 weeks; the year starts at Julian Christmas (7 Jan).");
    }
}
