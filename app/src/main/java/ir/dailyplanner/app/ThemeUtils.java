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
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.WeakHashMap;

public class ThemeUtils {
    private static Typeface SHABNAM;
    private static final int DARK_BG=Color.rgb(18,20,29), DARK_CARD=Color.rgb(37,42,57);
    private static final int DARK_TEXT=Color.rgb(238,240,248), DARK_MUTED=Color.rgb(170,176,194);
    private static final int LIGHT_BG=Color.rgb(245,246,250), LIGHT_CARD=Color.rgb(232,235,250);
    private static final int LIGHT_TEXT=Color.rgb(37,43,69), LIGHT_MUTED=Color.rgb(110,118,140);
    private static final WeakHashMap<View,String> ROOT_BACKGROUND_KEYS=new WeakHashMap<>();

    public static boolean dark(Context c){return c.getSharedPreferences("settings",0).getBoolean("dark_mode",false);}
    public static int accent(Context c){return c.getSharedPreferences("settings",0).getInt("accent_color",Color.rgb(69,87,165));}
    public static int backgroundTheme(Context c){return c.getSharedPreferences("settings",0).getInt("background_theme",0);}

    /** Spinner rows use explicit theme colors instead of the platform's always-light defaults. */
    public static ArrayAdapter<String> spinnerAdapter(Context context,String[] values){
        return new ArrayAdapter<String>(context,android.R.layout.simple_spinner_item,values){
            private TextView style(TextView view,boolean dropdown){
                boolean isDark=dark(context);
                view.setTextColor(isDark?DARK_TEXT:LIGHT_TEXT);
                view.setTextSize(14);
                view.setPadding(dp(context,12),dp(context,8),dp(context,12),dp(context,8));
                if(dropdown)view.setBackgroundColor(isDark?DARK_CARD:Color.WHITE);
                return view;
            }
            @Override public View getView(int position,View convertView,ViewGroup parent){
                return style((TextView)super.getView(position,convertView,parent),false);
            }
            @Override public View getDropDownView(int position,View convertView,ViewGroup parent){
                return style((TextView)super.getDropDownView(position,convertView,parent),true);
            }
        };
    }

    private static int dp(Context context,int value){
        return (int)(value*context.getResources().getDisplayMetrics().density+0.5f);
    }

    // Each theme is a layered, atmospheric gradient with soft glowing shapes.
    private static class ArtBackground extends Drawable {
        private final Paint p=new Paint(3);
        private final int[] colors;
        private final boolean dark;
        ArtBackground(int[] colors,boolean dark){this.colors=colors;this.dark=dark;}
        @Override public void draw(Canvas c){
            p.setAlpha(255);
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
            p.setColor(dark?0x0FFFFFFF:0x20FFFFFF);
            Path path=new Path();path.moveTo(0,h*.36f);path.cubicTo(w*.35f,h*.22f,w*.62f,h*.52f,w,h*.30f);
            path.lineTo(w,h*.38f);path.cubicTo(w*.62f,h*.60f,w*.35f,h*.30f,0,h*.44f);path.close();c.drawPath(path,p);
        }
        private void blob(Canvas c,float x,float y,float radius,int color){
            p.setShader(new RadialGradient(x,y,radius,new int[]{color,color&0x00FFFFFF},null,Shader.TileMode.CLAMP));
            c.drawCircle(x,y,radius,p);p.setShader(null);
        }
        @Override public void setAlpha(int a){p.setAlpha(255);invalidateSelf();}
        @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
        @SuppressWarnings("deprecation")
        @Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }

    public static Drawable backgroundDrawable(Context c){
        boolean d=dark(c);int theme=Math.max(0,Math.min(4,backgroundTheme(c)));
        // Light-mode palettes must stay pastel so the dark foreground text remains readable.
        // Dark, saturated versions are reserved for the explicit dark-mode palettes below.
        int[][] light={
            {0xFFDCD7F4,0xFFEAE3F7,0xFFF5ECFA},
            {0xFFD2EEEA,0xFFE1F4EF,0xFFF0FAF5},
            {0xFFF2D5DF,0xFFF8E3D5,0xFFFFF1DE},
            {0xFFD8EBDD,0xFFE6F1DF,0xFFF3F7E5},
            {0xFFEBDCF0,0xFFF3E3EB,0xFFFAEDF2}
        };
        int[][] dark={
            {0xFF17132F,0xFF382B68,0xFF603D70},
            {0xFF092B39,0xFF075D67,0xFF1C7776},
            {0xFF321D39,0xFF813F57,0xFFB66A51},
            {0xFF102E2A,0xFF1C594A,0xFF47744E},
            {0xFF302039,0xFF65405F,0xFF874D69}
        };
        return new ArtBackground((d?dark:light)[theme],d);
    }

    @SuppressWarnings("deprecation")
    public static void apply(Activity a,View root){
        if(root==null)return;
        if(SHABNAM==null){
            try{SHABNAM=Typeface.createFromAsset(a.getAssets(),"fonts/Shabnam-Light.ttf");}
            catch(Exception ignored){SHABNAM=Typeface.create("sans-serif",Typeface.NORMAL);}
        }
        boolean d=dark(a);int bg=d?DARK_BG:LIGHT_BG;
        Window w=a.getWindow();
        // BaseActivity sets the window drawable once, before content inflation. Do not reset
        // it on every resume/focus change: that caused visible flashes during navigation.
        if(w.getStatusBarColor()!=bg)w.setStatusBarColor(bg);
        if(w.getNavigationBarColor()!=bg)w.setNavigationBarColor(bg);
        if(Build.VERSION.SDK_INT>=23){
            int flags=d?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            if(w.getDecorView().getSystemUiVisibility()!=flags)w.getDecorView().setSystemUiVisibility(flags);
        }

        String backgroundKey=(d?"dark":"light")+":"+backgroundTheme(a);
        synchronized(ROOT_BACKGROUND_KEYS){
            if(!backgroundKey.equals(ROOT_BACKGROUND_KEYS.get(root))){
                root.setBackground(backgroundDrawable(a));
                ROOT_BACKGROUND_KEYS.put(root,backgroundKey);
            }
        }
        paint(root,d,accent(a),true);
        styleMainChrome(root,d,accent(a));
    }

    /** Keeps the home summary and floating bottom navigation readable in both themes. */
    private static void styleMainChrome(View root,boolean dark,int accent){
        View navigation=root.findViewById(R.id.bottomNavigation);
        if(navigation!=null){
            navigation.setBackground(rounded(dark?DARK_CARD:Color.WHITE,24,navigation.getContext()));
            navigation.setElevation(dp(navigation.getContext(),12));
            int active=dark?Color.rgb(183,195,255):accent;
            int inactive=dark?DARK_MUTED:LIGHT_MUTED;
            int[] itemIds={R.id.navSettings,R.id.navCalendar,R.id.navHome,R.id.navHabits,R.id.navTimer};
            for(int itemId:itemIds){
                View item=root.findViewById(itemId);
                if(!(item instanceof ViewGroup))continue;
                int color=itemId==R.id.navHome?active:inactive;
                ViewGroup group=(ViewGroup)item;
                for(int i=0;i<group.getChildCount();i++){
                    View child=group.getChildAt(i);
                    if(child instanceof TextView)((TextView)child).setTextColor(color);
                }
            }
        }
        View summary=root.findViewById(R.id.summaryText);
        if(summary instanceof TextView){
            summary.setBackground(rounded(dark?DARK_CARD:LIGHT_CARD,16,summary.getContext()));
            ((TextView)summary).setTextColor(dark?DARK_TEXT:accent);
            summary.setElevation(dp(summary.getContext(),2));
        }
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
        if(v instanceof Button){
            Button b=(Button)v;
            int card=d?DARK_CARD:LIGHT_CARD;
            int fill=blend(card,accent,d?0.48f:0.86f);
            b.setTextColor(readableText(fill));
            b.setBackground(rounded(fill,18,b.getContext()));
            if(Build.VERSION.SDK_INT>=21)b.setBackgroundTintList(null);
        }else if(v instanceof EditText){
            EditText e=(EditText)v;
            e.setTextColor(text);
            e.setHintTextColor(muted);
        }else if(v instanceof TextView){
            TextView t=(TextView)v;
            t.setTextColor(text);
            t.setHintTextColor(muted);
            if(SHABNAM!=null){
                int style=t.getTypeface()==null?Typeface.NORMAL:t.getTypeface().getStyle();
                t.setTypeface(Typeface.create(SHABNAM,style));
            }
        }
        if(v instanceof Spinner){
            Spinner spinner=(Spinner)v;
            spinner.setBackground(choiceBackground(v.getContext()));
            if(Build.VERSION.SDK_INT>=16)
                spinner.setPopupBackgroundDrawable(new ColorDrawable(d?DARK_CARD:Color.WHITE));
        }
        if(v instanceof CompoundButton){
            CompoundButton c=(CompoundButton)v;
            if(!(v instanceof RadioButton))c.setButtonTintList(ColorStateList.valueOf(accent));
            c.setTextColor(text);
        }
        if(v instanceof SeekBar){
            SeekBar s=(SeekBar)v;
            s.setProgressTintList(ColorStateList.valueOf(accent));
            s.setThumbTintList(ColorStateList.valueOf(accent));
        }else if(v instanceof ProgressBar){
            ((ProgressBar)v).setProgressTintList(ColorStateList.valueOf(accent));
        }
        // Preserve layout-owned backgrounds. Recursive recoloring of arbitrary containers
        // and text backgrounds caused unrelated screens and popup surfaces to change tone.
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++)
                paint(group.getChildAt(i),d,accent,false);
        }
    }
}
