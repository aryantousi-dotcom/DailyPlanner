package ir.dailyplanner.app;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.SeekBar;
import android.widget.TextView;

public class ThemeUtils {
    private static Typeface SHABNAM;
    private static final int DARK_BG=Color.rgb(18,20,29), DARK_CARD=Color.rgb(37,42,57);
    private static final int DARK_TEXT=Color.rgb(238,240,248), DARK_MUTED=Color.rgb(170,176,194);
    private static final int LIGHT_BG=Color.rgb(245,246,250), LIGHT_CARD=Color.rgb(232,235,250);
    private static final int LIGHT_TEXT=Color.rgb(37,43,69), LIGHT_MUTED=Color.rgb(110,118,140);

    public static boolean dark(Context c){return c.getSharedPreferences("settings",0).getBoolean("dark_mode",false);}
    public static int accent(Context c){return c.getSharedPreferences("settings",0).getInt("accent_color",Color.rgb(69,87,165));}
    public static int backgroundTheme(Context c){return c.getSharedPreferences("settings",0).getInt("background_theme",0);}

    // Each theme is a layered, atmospheric gradient with soft glowing shapes.
    private static class ArtBackground extends Drawable {
        private final Paint p=new Paint(3);
        private final int[] colors;
        private final boolean dark;
        private final int theme;
        ArtBackground(int[] colors,boolean dark,int theme){this.colors=colors;this.dark=dark;this.theme=theme;}
        @Override public void draw(Canvas c){
            Rect b=getBounds();float w=b.width(),h=b.height();
            p.setShader(new LinearGradient(0,0,w,h,colors,null,Shader.TileMode.CLAMP));
            c.drawRect(b,p);p.setShader(null);
            int glow=dark?0x42FFFFFF:0x55FFFFFF;
            int accent=dark?0x365EC8FF:0x556B5BCE;
            blob(c,w*.92f,h*.12f,w*.72f,glow);
            blob(c,w*.08f,h*.68f,w*.82f,accent);
            blob(c,w*.78f,h*.92f,w*.52f,dark?0x3046E0B8:0x4470C8D8);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(2f,w*.004f));
            p.setColor(dark?0x18FFFFFF:0x35FFFFFF);
            c.drawCircle(w*.94f,h*.18f,w*.22f,p);
            c.drawCircle(w*.94f,h*.18f,w*.29f,p);
            c.drawCircle(w*.06f,h*.78f,w*.18f,p);
            p.setStyle(Paint.Style.FILL);
            // Fine translucent diagonal ribbons add depth without competing with text.
            p.setColor(dark?0x0FFFFFFF:0x20FFFFFF);
            Path path=new Path();path.moveTo(0,h*.36f);path.cubicTo(w*.35f,h*.22f,w*.62f,h*.52f,w,h*.30f);
            path.lineTo(w,h*.38f);path.cubicTo(w*.62f,h*.60f,w*.35f,h*.30f,0,h*.44f);path.close();c.drawPath(path,p);
        }
        private void blob(Canvas c,float x,float y,float radius,int color){
            p.setShader(new RadialGradient(x,y,radius,new int[]{color,color&0x00FFFFFF},null,Shader.TileMode.CLAMP));
            c.drawCircle(x,y,radius,p);p.setShader(null);
        }
        @Override public void setAlpha(int a){p.setAlpha(a);}
        @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
        // Required Drawable contract; retained for compatibility with the Android graphics API.
        @SuppressWarnings("deprecation")
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }

    public static Drawable backgroundDrawable(Context c){
        boolean d=dark(c);int theme=Math.max(0,Math.min(4,backgroundTheme(c)));
        int[][] light={
            {0xFF3B327D,0xFF8064B5,0xFFE0A6D2},
            {0xFF075B69,0xFF20A6A0,0xFFB4E6D7},
            {0xFF8F4562,0xFFE58B69,0xFFFFD6A5},
            {0xFF164D43,0xFF398B70,0xFFB4D7A5},
            {0xFF754B80,0xFFD58CA8,0xFFF4D8E5}
        };
        int[][] dark={
            {0xFF17132F,0xFF382B68,0xFF603D70},
            {0xFF092B39,0xFF075D67,0xFF1C7776},
            {0xFF321D39,0xFF813F57,0xFFB66A51},
            {0xFF102E2A,0xFF1C594A,0xFF47744E},
            {0xFF302039,0xFF65405F,0xFF874D69}
        };
        return new ArtBackground((d?dark:light)[theme],d,theme);
    }

    // System-bar color APIs are retained for older Android releases; API 35+ edge-to-edge needs a separate inset-aware UI migration.
    @SuppressWarnings("deprecation")
    public static void apply(Activity a,View root){
        if(root==null)return;
        if(SHABNAM==null){try{SHABNAM=Typeface.createFromAsset(a.getAssets(),"fonts/Shabnam-Light.ttf");}catch(Exception ignored){SHABNAM=Typeface.create("sans-serif",Typeface.NORMAL);}}
        boolean d=dark(a);int bg=d?DARK_BG:LIGHT_BG;
        Window w=a.getWindow();
        // Keep the selected theme behind the content from the very first frame.
        w.setBackgroundDrawable(backgroundDrawable(a));
        w.setStatusBarColor(bg);w.setNavigationBarColor(bg);
        if(Build.VERSION.SDK_INT>=23)w.getDecorView().setSystemUiVisibility(d?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        root.setBackground(backgroundDrawable(a));paint(root,d,accent(a),true);
    }
    private static Drawable rounded(int color,float radiusDp,Context context){
        android.graphics.drawable.GradientDrawable shape=new android.graphics.drawable.GradientDrawable();
        shape.setColor(color);shape.setCornerRadius(radiusDp*context.getResources().getDisplayMetrics().density);
        shape.setStroke(Math.max(1,(int)(context.getResources().getDisplayMetrics().density)),darker(color,0.08f));
        return shape;
    }
    private static int darker(int color,float amount){
        return Color.rgb((int)(Color.red(color)*(1f-amount)),(int)(Color.green(color)*(1f-amount)),(int)(Color.blue(color)*(1f-amount)));
    }
    private static int blend(int first,int second,float amount){
        return Color.rgb((int)(Color.red(first)*(1-amount)+Color.red(second)*amount),(int)(Color.green(first)*(1-amount)+Color.green(second)*amount),(int)(Color.blue(first)*(1-amount)+Color.blue(second)*amount));
    }
    private static int readableText(int color){
        double lum=(0.2126*Color.red(color)+0.7152*Color.green(color)+0.0722*Color.blue(color))/255.0;
        return lum>0.58?Color.rgb(31,35,51):Color.WHITE;
    }
    public static Drawable cardBackground(Context context){
        boolean d=dark(context);return rounded(d?DARK_CARD:Color.WHITE,18,context);
    }
    public static Drawable choiceBackground(Context context){
        boolean d=dark(context);return rounded(d?Color.rgb(43,48,64):Color.rgb(246,247,252),16,context);
    }
    private static void paint(View v,boolean d,int accent,boolean isRoot){
        int text=d?DARK_TEXT:LIGHT_TEXT,muted=d?DARK_MUTED:LIGHT_MUTED;
        int card=d?DARK_CARD:LIGHT_CARD;
        if(v instanceof Button){
            Button b=(Button)v;
            int fill=blend(card,accent,d?0.48f:0.86f);
            b.setTextColor(readableText(fill));
            b.setBackground(rounded(fill,18,b.getContext()));
            if(Build.VERSION.SDK_INT>=21)b.setBackgroundTintList(null);
        } else if(v instanceof EditText){
            EditText e=(EditText)v;e.setTextColor(text);e.setHintTextColor(muted);
            e.setBackground(rounded(d?DARK_CARD:LIGHT_CARD,14,e.getContext()));
        } else if(v instanceof TextView){
            TextView t=(TextView)v;t.setTextColor(text);t.setHintTextColor(muted);
            if(SHABNAM!=null){int style=t.getTypeface()==null?Typeface.NORMAL:t.getTypeface().getStyle();t.setTypeface(Typeface.create(SHABNAM,style));}
            if(t.getBackground() instanceof ColorDrawable){
                int old=((ColorDrawable)t.getBackground()).getColor();
                if(Color.alpha(old)>0)t.setBackground(rounded(card,16,t.getContext()));
            }
        }
        if(v instanceof CompoundButton){CompoundButton c=(CompoundButton)v;if(!(v instanceof RadioButton))c.setButtonTintList(ColorStateList.valueOf(accent));if(v instanceof CheckBox)c.setTextColor(text);}
        if(v instanceof SeekBar){SeekBar s=(SeekBar)v;s.setProgressTintList(ColorStateList.valueOf(accent));s.setThumbTintList(ColorStateList.valueOf(accent));}
        else if(v instanceof ProgressBar)((ProgressBar)v).setProgressTintList(ColorStateList.valueOf(accent));
        if(v instanceof ViewGroup){ViewGroup group=(ViewGroup)v;
            if(!isRoot&&group.getBackground() instanceof ColorDrawable){
                int old=((ColorDrawable)group.getBackground()).getColor();
                if(Color.alpha(old)>0){
                    int target=(old==Color.WHITE||old==0xFFFFFFFF)?card:(d?DARK_BG:LIGHT_BG);
                    group.setBackground(rounded(target,20,group.getContext()));
                }
            }
            for(int i=0;i<group.getChildCount();i++)paint(group.getChildAt(i),d,accent,false);
        }
    }
}
