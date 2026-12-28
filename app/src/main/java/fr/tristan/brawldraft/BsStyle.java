package fr.tristan.brawldraft;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.widget.*;

/**
 * Style de l'appli principale (v33, retours Tristan : « Pas fou »,
 * « Tu essaie de faire trop »). Sobre : fond marine, cartes plates,
 * beaucoup d'espace, hiérarchie claire. Le style Brawl Stars reste en
 * touches légères : étoile jaune, bleu et vert des boutons, titres
 * condensés. Aucun asset du jeu.
 */
final class BsStyle {
    static final int NAVY=0xFF0B1E42, BLUE=0xFF1E6FF2, RED=0xFFE5484D,
        YELLOW=0xFFFFC400, CYAN=0xFF35C4F3, GREEN=0xFF2FBF3F,
        DARK=0xFF081633, CARD=0xFF132A5E, CARD2=0xFF1B3577,
        MUTED=0xFFA9BEE6, LINE=0xFF23407E, INK=0xFF0A1E4A;

    private BsStyle(){}

    static int dp(Context c,int v){
        return (int)(v*c.getResources().getDisplayMetrics().density);}

    static GradientDrawable grad(Context c,int top,int bottom,int radius,
                                 int stroke,int sw){
        GradientDrawable g=new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,new int[]{top,bottom});
        g.setCornerRadius(dp(c,radius));
        if(sw>0)g.setStroke(dp(c,sw),stroke);
        return g;
    }
    static GradientDrawable chunky(Context c,int color,int radius,
                                   int stroke,int sw){
        GradientDrawable g=new GradientDrawable();
        g.setColor(color);g.setCornerRadius(dp(c,radius));
        if(sw>0)g.setStroke(dp(c,sw),stroke);
        return g;
    }

    /** Bouton plat : face unie, fine tranche sombre en bas, rien d'autre. */
    private static class Flat extends Drawable{
        private final Context c; private final int face,edge; private final boolean ghost;
        Flat(Context c,int face,int edge,boolean ghost){
            this.c=c;this.face=face;this.edge=edge;this.ghost=ghost;}
        public void draw(Canvas cv){
            Rect b=getBounds(); float r=dp(c,14); Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            if(!ghost){
                p.setColor(edge);
                cv.drawRoundRect(new RectF(b.left,b.top+dp(c,3),b.right,b.bottom),r,r,p);
            }
            p.setColor(face);
            cv.drawRoundRect(new RectF(b.left,b.top,b.right,b.bottom-dp(c,3)),r,r,p);
            if(ghost){
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(c,1));
                p.setColor(edge);
                cv.drawRoundRect(new RectF(b.left+dp(c,1),b.top+dp(c,1),
                    b.right-dp(c,1),b.bottom-dp(c,4)),r,r,p);
            }
        }
        public void setAlpha(int a){}
        public void setColorFilter(ColorFilter f){}
        public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    static Drawable buttonBg(Context c,int face,int edge){
        StateListDrawable s=new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed},
            new Flat(c,darken(face),edge,false));
        s.addState(new int[]{},new Flat(c,face,edge,false));
        return s;
    }
    private static int darken(int color){
        return Color.rgb((int)(Color.red(color)*.82f),
            (int)(Color.green(color)*.82f),(int)(Color.blue(color)*.82f));
    }

    static void title(Context c,TextView t,int size,int color){
        t.setTextColor(color);t.setTextSize(size);
        t.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        t.setIncludeFontPadding(false);
    }
    static void body(Context c,TextView t,int size,int color){
        t.setTextColor(color);t.setTextSize(size);
        t.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));
        t.setLineSpacing(dp(c,2),1.12f);
    }

    static TextView text(Context c,String s,int size){
        TextView t=new TextView(c);t.setText(s);
        body(c,t,size,MUTED);
        t.setPadding(0,dp(c,3),0,dp(c,3));
        return t;
    }
    /** Titre de section : petit, espacé, une barre d'accent à gauche. */
    static LinearLayout sectionHeader(Context c,String s,int accent){
        LinearLayout row=new LinearLayout(c);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        TextView bar=new TextView(c);
        bar.setBackground(chunky(c,accent,2,0,0));
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(dp(c,4),dp(c,16));
        bl.setMargins(0,0,dp(c,9),0);bar.setLayoutParams(bl);
        row.addView(bar);
        TextView t=new TextView(c);
        t.setText(s.toUpperCase(java.util.Locale.ROOT));
        title(c,t,15,Color.WHITE);t.setLetterSpacing(.08f);
        row.addView(t);
        row.setPadding(0,dp(c,2),0,dp(c,10));
        return row;
    }
    static TextView sectionTitle(Context c,String s){
        TextView t=new TextView(c);t.setText(s.toUpperCase(java.util.Locale.ROOT));
        title(c,t,15,Color.WHITE);t.setLetterSpacing(.08f);
        t.setPadding(0,dp(c,2),0,dp(c,10));
        return t;
    }
    /** Carte plate, bord fin, beaucoup d'air. */
    static LinearLayout card(Context c,LinearLayout parent,String title){
        return card(c,parent,title,YELLOW);
    }
    static LinearLayout card(Context c,LinearLayout parent,String title,int accent){
        LinearLayout card=new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(c,18),dp(c,16),dp(c,18),dp(c,18));
        card.setBackground(chunky(c,CARD,18,LINE,1));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(c,6),0,dp(c,6));
        card.setLayoutParams(lp);
        if(title!=null)card.addView(sectionHeader(c,title,accent));
        parent.addView(card);
        return card;
    }
    static Button button(Context c,String txt,int face,int edge,int size){
        Button b=new Button(c);b.setText(txt);b.setAllCaps(false);
        title(c,b,size,Color.WHITE);b.setLetterSpacing(.02f);
        b.setMinHeight(dp(c,52));
        b.setPadding(dp(c,14),dp(c,10),dp(c,14),dp(c,13));
        b.setBackground(buttonBg(c,face,edge));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(c,4),0,dp(c,4));
        b.setLayoutParams(lp);
        return b;
    }
    /** Action secondaire discrète : fond transparent, bord et texte colorés. */
    static Button ghostButton(Context c,String txt,int color,int size){
        Button b=new Button(c);b.setText(txt);b.setAllCaps(false);
        title(c,b,size,color);b.setLetterSpacing(.02f);
        b.setMinHeight(dp(c,48));
        b.setPadding(dp(c,14),dp(c,9),dp(c,14),dp(c,12));
        StateListDrawable s=new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed},
            new Flat(c,0x22FFFFFF,color,true));
        s.addState(new int[]{},new Flat(c,0x00000000,color,true));
        b.setBackground(s);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(c,4),0,dp(c,4));
        b.setLayoutParams(lp);
        return b;
    }
    static void styleInput(Context c,EditText e){
        e.setTextColor(Color.WHITE);
        e.setHintTextColor(0xFF7E96C9);
        e.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));
        e.setPadding(dp(c,14),dp(c,12),dp(c,14),dp(c,12));
        e.setBackground(chunky(c,DARK,12,LINE,1));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(c,4),0,dp(c,4));
        e.setLayoutParams(lp);
    }
}
