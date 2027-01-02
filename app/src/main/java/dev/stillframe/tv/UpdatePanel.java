package dev.stillframe.tv;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.*;
import android.graphics.drawable.*;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.util.Random;

/** Remote-first update panel. Measurements scale with the available TV viewport. */
final class UpdatePanel extends Dialog {
    private static final int WHITE=0xfff4f8ff, MINT=0xff90efd5, MUTED=0xffaec3d9, INK=0xff0e1c2d;
    private final float scale;
    private final LinearLayout content;
    private final Activity host;
    private View initial,preferred;
    private int px(float n){ return Math.round(n*scale); }
    private LinearLayout stack(boolean horizontal){
        LinearLayout row=new LinearLayout(host);
        row.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }
    private GradientDrawable shape(int bg,int edge,int radius){
        GradientDrawable d=new GradientDrawable();
        d.setCornerRadius(px(radius));d.setColor(bg);d.setStroke(Math.max(1,px(1)),edge);
        return d;
    }
    private TextView text(String label,int size,int color){
        TextView t=new TextView(host);
        t.setText(label);t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX,px(size));
        t.setIncludeFontPadding(false);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }
    private void gap(int height){content.addView(new Space(host),1,px(height));}
    UpdatePanel(Activity host,String title,String status,int color){
        super(host,android.R.style.Theme_Material_NoActionBar);
        this.host=host;
        android.util.DisplayMetrics dm=host.getResources().getDisplayMetrics();
        scale=Math.min(dm.widthPixels/800f,dm.heightPixels/540f);
        Window win=getWindow();
        win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        win.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        win.setDimAmount(.68f);
        win.setWindowAnimations(0);
        LinearLayout panel=stack(false);
        panel.setBackground(shape(INK,0xff405671,24));
        panel.setClipToOutline(true);
        FrameLayout banner=new FrameLayout(host);
        banner.addView(new Landscape(host));
        LinearLayout heading=stack(false);
        heading.setPadding(px(30),0,0,0);
        TextView brand=text("STILLFRAME   /   TV",11,0xffbcd6ec);
        brand.setLetterSpacing(.19f);
        heading.addView(brand,-1,px(25));
        TextView h=text(title,32,WHITE);
        h.setLetterSpacing(-.035f);
        heading.addView(h,-1,px(47));
        TextView state=text(status,16,color);
        state.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        heading.addView(state,-1,px(32));
        banner.addView(heading,-1,-1);
        panel.addView(banner,-1,px(142));
        content=stack(false);
        content.setPadding(px(30),px(6),px(30),px(26));
        panel.addView(content,-1,-2);
        setContentView(panel);
        win.setLayout(px(596),WindowManager.LayoutParams.WRAP_CONTENT);
        setCanceledOnTouchOutside(true);
    }
    void versions(String installed,String next,String last){
        LinearLayout row=stack(true);
        version(row,"Current version",installed,WHITE);
        TextView arrow=text(next==null?"":"→",25,MUTED);
        arrow.setGravity(Gravity.CENTER);
        row.addView(arrow,px(54),-1);
        version(row,next==null?"Last checked":"New version",next==null?last:next,next==null?WHITE:MINT);
        content.addView(row,-1,px(70));
        gap(14);
    }
    private void version(LinearLayout row,String label,String value,int color){
        LinearLayout block=stack(false);
        block.addView(text(label,14,MUTED),-1,px(23));
        TextView number=text(value,22,color);
        number.setSingleLine(true);
        if(android.os.Build.VERSION.SDK_INT>=26) number.setAutoSizeTextTypeUniformWithConfiguration(px(12),px(22),1,TypedValue.COMPLEX_UNIT_PX);
        block.addView(number,-1,px(32));
        row.addView(block,new LinearLayout.LayoutParams(0,-1,1));
    }
    void guide(String body){
        LinearLayout row=stack(true);
        TextView instructions=text(body,16,WHITE);
        instructions.setLineSpacing(px(3),1);
        instructions.setPadding(0,0,px(20),0);
        row.addView(instructions,new LinearLayout.LayoutParams(0,-2,1));
        ImageView code=new ImageView(host);
        code.setImageResource(R.drawable.home_setup_qr);
        code.setContentDescription("Home on Fire setup instructions on GitHub");
        row.addView(code,px(152),px(152));
        content.addView(row,-1,-2);
        gap(20);
    }
    void message(String body,boolean scroll){
        TextView t=text(body,16,WHITE);
        t.setLineSpacing(px(3),1);
        if(scroll){
            ScrollView notes=new ScrollView(host);
            notes.setFocusable(true);
            notes.setPadding(px(12),px(10),px(12),px(10));
            notes.setBackground(shape(0xff14273b,0xff3f566e,12));
            notes.addView(t);
            content.addView(notes,-1,px(166));
            notes.setOnFocusChangeListener((view,on)->
                    notes.setBackground(shape(0xff14273b,on?WHITE:0xff3f566e,12)));
        }else content.addView(t,-1,-2);
        gap(16);
    }
    private void interactive(View v,Runnable action){
        v.setFocusable(true);
        v.setClickable(true);
        v.setOnClickListener(view->action.run());
        if(initial==null)initial=v;
    }
    void automatic(boolean enabled,Runnable change,boolean focusToggle){
        LinearLayout bar=stack(true);
        bar.setPadding(px(16),0,px(16),0);
        bar.setBackground(shape(0xff182b40,0xff2c4056,14));
        bar.setOnFocusChangeListener((view,on)->bar.setBackground(shape(on?0xff223e55:0xff182b40,on?WHITE:0xff2c4056,14)));
        LinearLayout info=stack(false);
        info.addView(text("Automatic checks",17,WHITE),-1,px(25));
        info.addView(text(enabled?"Every 12 hours while Home is open":"Only when you select Check now",13,MUTED),-1,px(21));
        bar.addView(info,new LinearLayout.LayoutParams(0,-2,1));
        bar.addView(text(enabled?"On":"Off",15,enabled?MINT:MUTED),px(37),-1);
        FrameLayout track=new FrameLayout(host);
        track.setBackground(shape(enabled?MINT:0xff5f7184,0,15));
        View thumb=new View(host);thumb.setBackground(shape(enabled?INK:WHITE,0,10));
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(px(16),px(16),Gravity.CENTER_VERTICAL|(enabled?Gravity.RIGHT:Gravity.LEFT));
        lp.setMargins(px(4),0,px(4),0);
        track.addView(thumb,lp);bar.addView(track,px(44),px(24));
        interactive(bar,change);if(focusToggle)preferred=bar;
        content.addView(bar,-1,px(68));gap(20);
    }
    private LinearLayout actions;
    void action(String label,boolean primary,Runnable click){
        if(actions==null){actions=stack(true);content.addView(actions,-1,px(50));}
        else actions.addView(new Space(host),px(10),1);
        TextView b=text(label,16,WHITE);
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        b.setGravity(Gravity.CENTER);
        b.setSingleLine(true);
        if(android.os.Build.VERSION.SDK_INT>=26) b.setAutoSizeTextTypeUniformWithConfiguration(px(11),px(16),1,TypedValue.COMPLEX_UNIT_PX);
        b.setPadding(px(8),0,px(8),0);
        b.setBackground(shape(primary?0xff1c464b:0xff1b3046,primary?0xff538e8b:0xff354d65,14));
        b.setTextColor(primary?MINT:WHITE);
        b.setOnFocusChangeListener((v,on)->{
            b.setBackground(shape(on?(primary?MINT:0xffd9ebff):(primary?0xff1c464b:0xff1b3046),
                    on?WHITE:(primary?0xff538e8b:0xff354d65),14));
            b.setTextColor(on?INK:(primary?MINT:WHITE));
        });
        interactive(b,click);
        actions.addView(b,new LinearLayout.LayoutParams(0,-1,primary?1.25f:1));
        if(primary)initial=b;
    }
    void present(){
        show();
        View target=preferred!=null?preferred:initial;
        if(target!=null)target.requestFocusFromTouch();
    }

    // A small twilight landscape, drawn locally at the display's resolution.
    private static final class Landscape extends View {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Landscape(Activity host){super(host);}
        private void ridge(Canvas c,int color,float... points){
            Path path=new Path();path.moveTo(0,142);
            for(int i=0;i<points.length;i+=2)path.lineTo(points[i],points[i+1]);
            path.lineTo(596,142);path.close();paint.setColor(color);c.drawPath(path,paint);
        }
        @Override protected void onDraw(Canvas c){
            c.scale(getWidth()/596f,getHeight()/142f);
            paint.setShader(new LinearGradient(0,0,0,134,new int[]{0xff132843,0xff416e95,0xffe7a69f},null,Shader.TileMode.CLAMP));
            c.drawRect(0,0,596,142,paint);
            paint.setShader(new RadialGradient(472,58,78,0x88ffe5bd,0x00ffe5bd,Shader.TileMode.CLAMP));
            c.drawRect(380,0,560,142,paint);paint.setShader(null);
            Random r=new Random(24);
            for(int i=0;i<58;i++){
                paint.setColor(0xaaffffff);
                c.drawCircle(300+r.nextFloat()*300,r.nextFloat()*66,.25f+r.nextFloat()*.65f,paint);
            }
            paint.setColor(0xfffff2cf);c.drawCircle(472,58,17,paint);
            ridge(c,0xff5e7296,0,95,340,82,367,64,399,83,431,69,465,89,507,66,540,80,596,60);
            ridge(c,0xff354e76,0,114,340,88,375,97,412,80,464,102,507,84,555,52,596,67);
            ridge(c,0xff223b5a,0,114,352,91,411,110,461,114,522,98,596,69);
            ridge(c,INK,0,142,460,142,600,97);
            for(int i=0;i<60;i++){
                float x=460+r.nextFloat()*140,y=146-(x-460)*.32f,h=(7+r.nextFloat()*35)*(x-420)/150;
                for(int j=0;j<3;j++){
                    float w=h*(.105f+.033f*j),top=y-h+j*h*.25f;
                    Path tree=new Path();tree.moveTo(x,top);tree.lineTo(x-w,top+h*.54f);tree.lineTo(x+w,top+h*.54f);tree.close();
                    paint.setColor(INK);c.drawPath(tree,paint);
                }
            }
            paint.setShader(new LinearGradient(0,0,440,0,new int[]{0xff142b43,0xff162c45,0x00162c45},new float[]{0,.52f,1},Shader.TileMode.CLAMP));
            c.drawRect(0,0,596,142,paint);
            paint.setShader(new LinearGradient(0,96,0,142,0x000e1c2d,INK,Shader.TileMode.CLAMP));
            c.drawRect(0,96,596,142,paint);paint.setShader(null);
        }
    }
}
