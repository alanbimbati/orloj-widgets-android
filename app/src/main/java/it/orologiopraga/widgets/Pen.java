package it.orologiopraga.widgets;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

/** The cairo helpers of the desktop widgets, on an Android Canvas: build a path, then fill or stroke it. */
final class Pen {
    static final Typeface SERIF_B = Typeface.create(Typeface.SERIF, Typeface.BOLD);
    static final Typeface SERIF = Typeface.create(Typeface.SERIF, Typeface.NORMAL);
    static final Typeface SANS_B = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
    static final Typeface SANS = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL);

    final Canvas c;
    final Path cur = new Path();
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect b = new Rect();

    Pen(Canvas c) {
        this.c = c;
        p.setSubpixelText(true);
    }

    static int rgb(String h) { return Color.parseColor(h); }

    static int rgb(String h, double a) {
        int c = Color.parseColor(h);
        return Color.argb((int) Math.round(a * 255), Color.red(c), Color.green(c), Color.blue(c));
    }

    void circle(double x, double y, double r) { cur.addCircle((float) x, (float) y, (float) r, Path.Direction.CW); }

    void moveTo(double x, double y) { cur.moveTo((float) x, (float) y); }

    void lineTo(double x, double y) { cur.lineTo((float) x, (float) y); }

    void moveTo(double[] q) { moveTo(q[0], q[1]); }

    void lineTo(double[] q) { lineTo(q[0], q[1]); }

    void close() { cur.close(); }

    void poly(double[][] pts, boolean close) {
        for (int i = 0; i < pts.length; i++) {
            if (i == 0) moveTo(pts[i][0], pts[i][1]); else lineTo(pts[i][0], pts[i][1]);
        }
        if (close) cur.close();
    }

    void rrect(double x, double y, double w, double h, double r) {
        cur.addRoundRect(new RectF((float) x, (float) y, (float) (x + w), (float) (y + h)), (float) r, (float) r, Path.Direction.CW);
    }

    void fill(int col) {
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(col);
        c.drawPath(cur, p); cur.reset();
    }

    void fillEvenOdd(int col) {
        cur.setFillType(Path.FillType.EVEN_ODD); fill(col); cur.setFillType(Path.FillType.WINDING);
    }

    void fill(Shader s) {
        p.setStyle(Paint.Style.FILL); p.setColor(Color.BLACK); p.setShader(s);
        c.drawPath(cur, p); p.setShader(null); cur.reset();
    }

    void stroke(int col, double w) { stroke(col, w, null); }

    void stroke(int col, double w, float[] dash) {
        p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth((float) w); p.setColor(col);
        p.setPathEffect(dash == null ? null : new DashPathEffect(dash, 0));
        c.drawPath(cur, p); p.setPathEffect(null); cur.reset();
    }

    void clip() { c.save(); c.clipPath(cur); cur.reset(); }

    void restore() { c.restore(); }

    void text(String s, double x, double y, double size, int col) { text(s, x, y, size, col, true, false, 0, 'c', 0); }

    /** centred on the ink of the string, like the cairo version: align c, l or r; maxw > 0 truncates with an ellipsis */
    void text(String s, double x, double y, double size, int col, boolean bold, boolean sans, double angle, char align, double maxw) {
        if (size < 4) return;
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(col); p.setTextSize((float) size);
        p.setTypeface(sans ? (bold ? SANS_B : SANS) : (bold ? SERIF_B : SERIF));
        if (maxw > 0 && p.measureText(s) > maxw) {
            while (s.length() > 2 && p.measureText(s + "…") > maxw) s = s.substring(0, s.length() - 1);
            s += "…";
        }
        p.getTextBounds(s, 0, s.length(), b);
        float w = b.width(), h = b.height();
        c.save(); c.translate((float) x, (float) y);
        if (angle != 0) c.rotate((float) angle);
        float dx = align == 'l' ? -b.left : align == 'r' ? -w - b.left : -w / 2 - b.left;
        c.drawText(s, dx, -b.top - h / 2, p);
        c.restore();
    }

    float measure(String s, double size, boolean bold, boolean sans) {
        p.setTextSize((float) size);
        p.setTypeface(sans ? (bold ? SANS_B : SANS) : (bold ? SERIF_B : SERIF));
        return p.measureText(s);
    }
}
