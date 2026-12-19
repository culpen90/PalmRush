package dev.palmrush.game;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.opengl.GLSurfaceView;
import java.util.Locale;
import static dev.palmrush.game.Art.*;
import static dev.palmrush.game.City.*;
import static dev.palmrush.game.Maths.*;
import static dev.palmrush.game.Game.Screen;
import static dev.palmrush.game.Actors.Car;

/** Overlay and hit regions share the exact same logical layout, including display cutouts. */
@android.annotation.SuppressLint("ViewConstructor") // Code-only overlay requires a live simulation.
final class Hud extends View {
    static final class Point {float x,y;boolean visible;}
    final Point marker=new Point(),target=new Point();
    volatile boolean ready;
    private final Art a=new Art();
    private final Game g;
    private final Profile profile;
    private float w,h,scale,left,top,fullW,fullH;
    private int insetLeft,insetRight,insetTop,insetBottom;
    private static final int PLAY=50,RESUME=51,OPEN_MAP=52,OPEN_JOBS=53,OPEN_SHOP=54,OPEN_HELP=55,
            OPTIONS=56,FREEROAM=57,RETRY=58,NEXT=59,STICK=60,MAP_AREA=61,REPAIR=62,RESET_ROUTE=63,OPEN_ARCADE=64,ARCADE_START=80,
            TOGGLE=70,JOB=100,UPGRADE=120,COLOR=130;
    private static final int MAX_TOUCH=32;
    private final int[] held=new int[MAX_TOUCH],key=new int[256];
    private final float[] bx=new float[170],by=new float[170],bw=new float[170],bh=new float[170];
    private final int[] buttons=new int[170];
    private int buttonCount;
    private float stickX,stickY,stickDX,stickDY,lookX,lookY,mapX,mapZ,mapScale;
    private int lookId=-1;
    private Screen lastScreen;
    private boolean lastDrive;
    private String shopMessage="";
    private final RectF tmpRect=new RectF();
    private final Path clip=new Path();
    private final Paint mapPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Bitmap map;
    private final GLSurfaceView surface;
    Hud(Context context,Game game,GLSurfaceView surface){
        super(context);g=game;profile=g.profile;this.surface=surface;
        map=createMap();mapPaint.setFilterBitmap(true);
        setFocusable(true);setFocusableInTouchMode(true);setClickable(true);
        setOnApplyWindowInsetsListener((v,insets)->{
            if(android.os.Build.VERSION.SDK_INT>=28){
                DisplayCutout cut=insets.getDisplayCutout();
                insetLeft=cut==null?0:cut.getSafeInsetLeft();
                insetRight=cut==null?0:cut.getSafeInsetRight();
                insetTop=cut==null?0:cut.getSafeInsetTop();
                insetBottom=cut==null?0:cut.getSafeInsetBottom();
            }
            return insets;
        });
    }
    private Bitmap createMap(){
        Bitmap bmp=Bitmap.createBitmap(1120,1120,Bitmap.Config.ARGB_8888);
        a.c=new Canvas(bmp);a.c.drawColor(0xff125570);a.c.scale(1.25f,1.25f);a.c.translate(448,448);
        a.rect(-420,-420,194,840,2,0xff26344c);a.rect(-174,-420,510,840,2,0xff26344c);
        a.rect(336,-420,39,840,0,0xffab8365);a.rect(334,-12,93,24,0,0xff6a8497);
        for(Block b:g.city.land){
            if(b.type==PARK)a.rect(b.x-32,b.z-32,64,64,4,0xff2c806f);
            for(Building p:b.buildings)a.rect(p.left(),p.top(),p.w,p.d,2,0xff394862);
        }
        for(int i=WEST;i<=EAST;i++)a.line(i*S,-400,i*S,400,12,0xff8994aa);
        for(int j=NORTH;j<=SOUTH;j++){
            a.line(-400,j*S,-240,j*S,12,0xff8994aa);
            a.line(-160,j*S,320,j*S,12,0xff8994aa);
            if(bridge(j))a.line(-244,j*S,-156,j*S,13,0xff8994aa);
        }
        return bmp;
    }
    private void hit(int id,float x,float y,float width,float height){
        bx[buttonCount]=x;by[buttonCount]=y;bw[buttonCount]=width;bh[buttonCount]=height;buttons[buttonCount++]=id;
    }
    private int find(float x,float y){
        for(int i=buttonCount-1;i>=0;i--)if(x>=bx[i]&&y>=by[i]&&x<=bx[i]+bw[i]&&y<=by[i]+bh[i])return buttons[i];
        return 0;
    }
    private boolean down(int id){for(int n:held)if(n==id)return true;return false;}
    private void release(){
        java.util.Arrays.fill(held,0);java.util.Arrays.fill(key,0);lookId=-1;stickDX=stickDY=0;g.input.clear();
    }
    private void refreshInput(){
        Input input=g.input;
        boolean r=down(RIGHT)||key[KeyEvent.KEYCODE_D]!=0||key[KeyEvent.KEYCODE_DPAD_RIGHT]!=0;
        boolean l=down(LEFT)||key[KeyEvent.KEYCODE_A]!=0||key[KeyEvent.KEYCODE_DPAD_LEFT]!=0;
        boolean f=down(GAS)||key[KeyEvent.KEYCODE_W]!=0||key[KeyEvent.KEYCODE_DPAD_UP]!=0;
        boolean b=down(BRAKE)||key[KeyEvent.KEYCODE_S]!=0||key[KeyEvent.KEYCODE_DPAD_DOWN]!=0;
        input.x=down(STICK)?stickDX:(r?1:0)-(l?1:0);
        input.y=down(STICK)?stickDY:(b?1:0)-(f?1:0);
        input.fire=down(FIRE)||key[KeyEvent.KEYCODE_F]!=0;input.gas=f;input.brake=b;
        input.drift=down(DRIFT)||key[KeyEvent.KEYCODE_SPACE]!=0;
        input.boost=down(NITRO)||key[KeyEvent.KEYCODE_SHIFT_LEFT]!=0||key[KeyEvent.KEYCODE_N]!=0;
    }
    boolean keyboard(int code,boolean press,int repeat){
        synchronized(g){
            if(code<0||code>=key.length)return false;
            if(code==KeyEvent.KEYCODE_VOLUME_UP||code==KeyEvent.KEYCODE_VOLUME_DOWN||code==KeyEvent.KEYCODE_BACK)return false;
            key[code]=press?1:0;surface.requestRender();
            if(press&&repeat==0){
                if(code==KeyEvent.KEYCODE_ESCAPE||code==KeyEvent.KEYCODE_P){g.back();release();return true;}
                if(code==KeyEvent.KEYCODE_ENTER){
                    if(g.screen==Screen.TITLE||g.screen==Screen.PAUSE)g.play();
                    else if(g.screen!=Screen.PLAY)g.back();
                }
                if(g.screen==Screen.PLAY){
                    if(code==KeyEvent.KEYCODE_E)g.input.interact=true;
                    if(code==KeyEvent.KEYCODE_SPACE)g.input.jump=true;
                    if(code==KeyEvent.KEYCODE_M)g.mode(Screen.MAP);
                    if(code==KeyEvent.KEYCODE_G)g.mode(Screen.SHOP);
                }
            }
            if(g.screen==Screen.PLAY)refreshInput();return true;
        }
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        synchronized(g){
            if(!ready||scale<=0||lastScreen!=g.screen)return true;
            int action=e.getActionMasked(),index=e.getActionIndex(),id=e.getPointerId(index);
            if(id<0||id>=MAX_TOUCH)return true;
            float x=e.getX(index)/scale-left,y=e.getY(index)/scale-top;
            if(action==MotionEvent.ACTION_CANCEL){release();return true;}
            if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_POINTER_DOWN){
                int tap=find(x,y);held[id]=tap;
                if(g.screen==Screen.PLAY){
                    if(tap==ENTER||tap==EXIT)g.input.interact=true;
                    if(tap==JUMP)g.input.jump=true;
                    if(tap==STICK){stickX=x;stickY=y;stickDX=stickDY=0;}
                    if(tap==0&&lookId<0){lookId=id;lookX=x;lookY=y;}
                    if(tap==FIRE)g.input.tapFire=true;
                    refreshInput();
                }
            }else if(action==MotionEvent.ACTION_MOVE){
                for(int i=0;i<e.getPointerCount();i++){
                    int j=e.getPointerId(i);if(j>=MAX_TOUCH)continue;
                    float dx=e.getX(i)/scale-left,dy=e.getY(i)/scale-top;
                    if(held[j]==STICK){
                        float n=Math.max(54,len(dx-stickX,dy-stickY));
                        stickDX=(dx-stickX)/n;stickDY=(dy-stickY)/n;
                    }else if(held[j]==LEFT||held[j]==RIGHT){
                        int k=find(dx,dy);if(k==LEFT||k==RIGHT)held[j]=k;
                    }else if(j==lookId){
                        g.look((dx-lookX)*.0062f,(dy-lookY)*.0037f);lookX=dx;lookY=dy;
                    }
                }
                if(g.screen==Screen.PLAY)refreshInput();
            }else if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_POINTER_UP){
                int tap=held[id];held[id]=0;
                if(lookId==id)lookId=-1;
                if(tap==STICK)stickDX=stickDY=0;
                if(tap!=0&&tap==find(x,y)){performClick();select(tap,x,y);}
                if(g.screen==Screen.PLAY)refreshInput();
            }
            invalidate();return true;
        }
    }
    @Override public boolean performClick(){super.performClick();return true;}
    private void select(int tap,float x,float y){
        if(tap==ENTER||tap==EXIT||tap==JUMP||tap==STICK||tap==FIRE||tap==GAS||tap==BRAKE
                ||tap==DRIFT||tap==LEFT||tap==RIGHT||tap==NITRO)return;
        g.audio.play(Game.CLICK);
        switch(tap){
            case PLAY,RESUME -> g.play();
            case PAUSE -> g.pause();
            case BACK -> g.back();
            case OPEN_MAP -> g.mode(Screen.MAP);
            case OPEN_JOBS -> g.mode(Screen.JOBS);
            case OPEN_ARCADE -> g.mode(Screen.ARCADE);
            case OPEN_SHOP -> {shopMessage="";g.mode(Screen.SHOP);}
            case OPTIONS -> g.mode(Screen.OPTIONS);
            case OPEN_HELP -> g.mode(Screen.HELP);
            case AUDIO -> {profile.music=!profile.music;profile.save();}
            case NEXT -> g.startJob(g.nextJob());
            case RETRY -> g.retry();
            case FREEROAM -> {
                if(g.screen==Screen.FAILED)g.respawn();
                g.startJob(-1);
            }
            case RESET_ROUTE -> {g.waypoint=false;g.updateRoute();}
            case MAP_AREA -> g.setWaypoint((x-mapX)/mapScale,(y-mapZ)/mapScale);
            case REPAIR -> {
                if(g.ride==null){
                    if(g.callCoupe()){
                        g.audio.play(Game.DOOR);g.mode(Screen.PLAY);g.message("Coupe delivered   /   Tap the door to enter",3);
                    }else shopMessage="Move to an open spot for delivery.";
                }
                else if(g.ride.hp>=(g.ride.model==Car.VAN?140:100))shopMessage="This ride is in good shape.";
                else if(profile.cash<150)shopMessage="You need $150.";
                else{profile.cash-=150;g.ride.hp=g.ride.model==Car.VAN?140:100;profile.save();shopMessage="Repaired.";g.audio.play(Game.COIN);}
            }
            default -> {
                if(tap>=ARCADE_START&&tap<ARCADE_START+4)g.arcade.begin(tap-ARCADE_START);
                else if(tap>=JOB&&tap<JOB+Contracts.ALL.length){
                    int n=tap-JOB;
                    if(n<=profile.completed)g.startJob(n);
                }else if(tap>=COLOR&&tap<COLOR+Profile.PAINT.length){
                    profile.paint=tap-COLOR;
                    int paint=Profile.PAINT[profile.paint];
                    g.starter.paint=paint;
                    if(g.driving()&&g.ride.model!=Car.COP&&g.ride.model!=Car.TAXI&&g.ride!=g.van)g.ride.paint=paint;
                    profile.save();shopMessage=Profile.NAMES[profile.paint]+" paint selected.";
                }else if(tap>=UPGRADE&&tap<UPGRADE+3){
                    int i=tap-UPGRADE;
                    if(profile.buy(i)){g.audio.play(Game.COIN);shopMessage="Upgrade installed.";}
                    else shopMessage=profile.tier(i)==3?"Already maxed out.":"Earn more cash to upgrade.";
                }else if(tap>=TOGGLE&&tap<TOGGLE+5){
                    switch(tap-TOGGLE){
                        case 0 -> profile.music=!profile.music;
                        case 1 -> profile.sound=!profile.sound;
                        case 2 -> profile.night=!profile.night;
                        case 3 -> profile.shake=!profile.shake;
                        case 4 -> profile.assisted=!profile.assisted;
                    }
                    profile.save();
                }
            }
        }
        if(g.screen!=lastScreen)release();
        surface.requestRender();
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        synchronized(g){
            a.c=canvas;buttonCount=0;
            scale=Math.min((getHeight()-insetTop-insetBottom)/600f,(getWidth()-insetLeft-insetRight)/996f);
            if(scale<=0)return;
            fullW=getWidth()/scale;fullH=getHeight()/scale;
            left=insetLeft/scale;top=insetTop/scale;w=(getWidth()-insetLeft-insetRight)/scale;
            h=(getHeight()-insetTop-insetBottom)/scale;
            canvas.save();canvas.scale(scale,scale);canvas.translate(left,top);
            if(lastScreen!=g.screen||lastDrive!=g.driving()){
                release();lastScreen=g.screen;lastDrive=g.driving();
                boolean active=g.screen==Screen.PLAY||g.screen==Screen.TITLE;
                surface.setRenderMode(active?GLSurfaceView.RENDERMODE_CONTINUOUSLY:GLSurfaceView.RENDERMODE_WHEN_DIRTY);
            }
            if(!ready){
                canvas.drawColor(INK);
                a.italic("PALM RUSH",w/2-159,h/2,56,LEMON,318);
                a.center("LOADING SOL BAY",w/2,h/2+51,16,WHITE,360);
            }else if(g.screen==Screen.TITLE)title();
            else if(g.screen==Screen.PLAY)play();
            else menu();
            canvas.restore();
        }
    }
    private void button(int id,int icon,String title,float x,float y,float width,float height,boolean accent){
        boolean active=down(id);
        int bg=accent?(active?ORANGE:LEMON):(active?0xff405172:0xeb293551);
        int fg=accent?INK:PAPER;
        a.slab(x,y+4,width,height,10,0x61050c21);a.slab(x,y,width,height,10,bg);
        if(icon!=0)a.icon(icon,x+36,y+height*.5f,28,fg);
        a.italic(title,x+(icon==0?24:62),y+height*.5f+8,22,fg,width-(icon==0?40:79));
        hit(id,x,y,width,height);
    }
    private void round(int id,int icon,float x,float y,float r,int col){
        a.disk(x,y,r,down(id)?0xeb54718e:0xd4121b35);
        a.circle(x,y,r-1,1.5f,0x4cffffff);a.icon(icon,x,y,r*1.08f,col);
        hit(id,x-r-5,y-r-5,r*2+10,r*2+10);
    }
    private void title(){
        a.gradient(-left,-top,w*.68f+left,fullH,0xfc09142e,0x00091727,true);
        a.gradient(-left,h*.63f,fullW,fullH*.38f,0x000c1630,0xb609122b,false);
        float x=Math.max(72-left*.5f,w*.046f),y=h*.5f-200;
        a.c.save();a.c.translate(x,y);
        a.slab(5,6,51,6,3,MINT);
        a.text("SOL  BAY",69,15,17,PAPER,Paint.Align.LEFT,a.heavy,true,0);
        a.slab(166,6,87,6,3,MINT);
        a.slab(257,6,12,6,3,MINT);
        a.slab(274,6,7,6,3,MINT);
        a.slab(-25,150,383,79,17,0xfff04259);
        a.slab(-46,186,87,9,4,0xffff6551);a.slab(-59,208,99,7,3,0xffff6551);
        a.word("PALM",0,127,124,1.09f,PAPER);
        a.word("RUSH",-18,226,134,1.08f,LEMON);
        a.poly(0xfffc4b63,-13,256,390,230,341,248,27,264);
        a.poly(MINT,89,269,315,252,278,264,143,274);
        a.c.restore();
        button(PLAY,GO,profile.completed>0?"CONTINUE":"HIT THE STREETS",x-10,y+319,317,68,true);
        round(AUDIO,profile.music?Art.AUDIO:MUTE,w-54,52,27,PAPER);
        a.icon(COMPASS,x+19,y+423,20,MINT);
        a.bold("FREE ROAM",x+40,y+430,17,PAPER,156);
        hit(FREEROAM,x-5,y+397,204,54);
        if(profile.completed>0)a.label(profile.completed+" / "+Contracts.ALL.length+" JOBS    •    $"+profile.cash,x+178,y+429,16,PAPER);
    }
    private void map(float cx,float cy,float radius,boolean mini){
        float zoom=mini?(g.driving()?.57f:.86f):radius/448;
        Canvas c=a.c;c.save();
        if(mini){
            a.disk(cx,cy,radius+5,0xe0111a32);
            clip.reset();clip.addCircle(cx,cy,radius,Path.Direction.CW);c.clipPath(clip);
        }else{
            c.clipRect(cx-radius,cy-radius,cx+radius,cy+radius);
            mapX=cx;mapZ=cy;mapScale=zoom;
        }
        c.translate(cx,cy);
        if(mini){c.rotate(-g.yaw*57.29578f);c.translate(-g.x()*zoom,-g.z()*zoom);}
        float size=448*zoom;
        c.drawColor(0xff155775);
        tmpRect.set(-size,-size,size,size);c.drawBitmap(map,null,tmpRect,mapPaint);
        if(!mini){
            for(int i=0;i<TAPES.length;i++)if((profile.tapes&(1<<i))==0)a.disk(TAPES[i][0]*zoom,TAPES[i][1]*zoom,2.61f,MINT);
            for(City.Ramp ramp:g.city.ramps){
                c.save();c.translate(ramp.x*zoom,ramp.z*zoom);c.rotate(ramp.a*57.29578f);
                a.icon(COMPASS,0,0,11,0xffff7c53);c.restore();
            }
        }
        if(g.destination){
            City.Route r=g.route;
            for(int i=1;i<r.count;i++){
                a.line(r.xs[i-1]*zoom,r.zs[i-1]*zoom,r.xs[i]*zoom,r.zs[i]*zoom,mini?5:3.8f,g.waypoint?MINT:LEMON);
            }
            a.disk(g.destinationX*zoom,g.destinationZ*zoom,mini?7:8,INK);
            a.disk(g.destinationX*zoom,g.destinationZ*zoom,mini?5:6,g.waypoint?MINT:LEMON);
        }
        if(mini){
            for(int i=0;i<g.cars.size();i++){
                Car car=g.cars.get(i);
                if(car.state==Car.RACER)a.disk(car.x*zoom,car.z*zoom,5,0xffed7aff);
                if(car.state==Car.CHASE)a.disk(car.x*zoom,car.z*zoom,4,sin(g.time*13)>0?RED:0xff4885ff);
            }
            for(int i=0;i<g.rivals.size();i++)a.disk(g.rivals.get(i).x*zoom,g.rivals.get(i).z*zoom,3.5f,RED);
            if(g.activeTape>=0)a.disk(TAPES[g.activeTape][0]*zoom,TAPES[g.activeTape][1]*zoom,4.2f,MINT);
        }
        c.translate(g.x()*zoom,g.z()*zoom);c.rotate((g.driving()?g.ride.a:g.yaw)*57.29578f);
        a.icon(COMPASS,0,0,27,INK);a.icon(COMPASS,0,0,20,WHITE);c.restore();
        if(mini){
            a.circle(cx,cy,radius,1.6f,0x9cffffff);
            a.disk(cx-sin(g.yaw)*radius,cy-cos(g.yaw)*radius,9,INK);
            a.center("N",cx-sin(g.yaw)*radius,cy-cos(g.yaw)*radius+4,11,PAPER,16);
            hit(OPEN_MAP,cx-radius,cy-radius,radius*2,radius*2);
        }
    }
    private static String seconds(float time){
        int v=Math.max(0,(int)Math.ceil(time));
        return (v/60)+":"+Contracts.number(v%60);
    }
    private void objectives(){
        boolean free=g.job<0;
        String sub=g.waypoint?"CUSTOM WAYPOINT":free?"FREE ROAM":
            Contracts.number(g.job+1)+"   /   "+Contracts.ALL[g.job].title().toUpperCase(Locale.ROOT);
        String title=g.waypoint?"Follow the route":free?City.district(g.x(),g.z()):g.step().text();
        if(g.arcade.active()&&!g.waypoint){
            sub="ARCADE   /   "+Arcade.NAMES[g.arcade.kind].toUpperCase(Locale.ROOT);
            title=g.arcade.objective();
        }
        int accent=g.waypoint?MINT:LEMON;
        a.slab(175,23,293,66,9,0xde101a33);a.slab(175,23,14,66,9,accent);
        a.bold(sub,200,47,14,accent,246);
        a.bold(title,197,74,21,WHITE,251);
        if(g.timer>0){
            a.slab(172,95,100,34,6,INK);a.italic(seconds(g.timer),192,120,23,g.timer<11?RED:LEMON,72);
        }else if(g.stars>0&&g.heatDelay<=0){
            a.slab(174,95,185,32,6,0xea121b35);
            a.label(g.helicopter.spotted?"SPOTTED":g.escape>.1f?"LOSING HEAT":"IN PURSUIT",189,116,16,g.escape>.1f&&!g.helicopter.spotted?MINT:RED);
            a.rect(286,106,57,8,4,0xff424861);a.rect(286,106,57*g.escape/(6+g.stars),8,4,MINT);
        }else if(g.destination&&g.destinationDist>=10&&g.route.length>g.destinationDist+16){
            a.slab(175,95,102,31,7,0xd4101931);
            a.icon(FLAG,194,110,17,accent);
            a.bold((int)g.route.length+" m",208,116,15,PAPER,56);
        }
    }
    private void guidance(){
        if(!g.driving()||!g.destination||g.arrest>.1f)return;
        g.directions();
        if(Math.abs(g.turnBy)<.76f||g.turnIn>113)return;
        float X=287,Y=146;
        int col=g.turnIn<35?LEMON:PAPER;
        String text=Math.abs(g.turnBy)>2.52f?"TURN BACK":g.turnBy<0?"LEFT":"RIGHT";
        a.slab(X,Y,167,39,6,0xe2131c38);
        a.icon(g.turnBy<0?LEFT:RIGHT,X+24,Y+19,22,col);
        a.bold(text,X+42,Y+25,16,col,87);
        if(!text.equals("TURN BACK"))a.right(g.turnIn<12?"NOW":(int)g.turnIn+" m",X+150,Y+25,16,WHITE);
    }
    private void vitals(){
        float x=w-272;
        round(PAUSE,PAUSE,w-47,49,28,WHITE);
        a.slab(x,21,185,48,8,GLASS);a.right("$"+profile.cash,w-106,53,25,MINT);
        a.rect(x+1,72,111,23,11,0xd4121c32);
        for(int i=0;i<5;i++)a.icon(STAR,x+14+21*i,83,19,i<g.stars?LEMON:0xff64708c);
        int maxHP=g.driving()&&g.ride.model==Car.VAN?140:100;
        float fraction=g.driving()?g.ride.hp/maxHP:g.health/100;
        a.rect(x+119,72,109,23,11,0xd4121c32);
        a.icon(g.driving()?CAR:HEART,x+135,83,17,WHITE);
        a.rect(x+149,80,69,6,3,0xff475675);
        a.rect(x+149,80,69*clamp(fraction,0,1),6,3,fraction<.29f?RED:MINT);
        if(g.arrest>.1f){
            a.rect(w/2-108,107,216,53,12,GLASS);
            a.center("BUSTED IN "+(int)Math.ceil(3-g.arrest),w/2,133,19,RED,192);
            a.rect(w/2-93,143,186*g.arrest/3,6,2,RED);
        }
    }
    private void waypoint(){
        if(!g.destination||g.destinationDist<6)return;
        float x=marker.x*fullW-left,y=marker.y*fullH-top;
        float turn=wrap(angle(g.destinationX-g.x(),g.destinationZ-g.z())-g.yaw);
        boolean out=!marker.visible||x<75||x>w-75||y>h-160||y<92;
        if(out){
            x=turn<0?59:w-59;y=h*.42f;
            a.disk(x,y,24,GLASS);a.icon(turn<0?LEFT:RIGHT,x,y,28,g.waypoint?MINT:LEMON);
        }else{
            float Y=Math.max(121,y-clamp(g.destinationDist*.22f,14,44));
            if(x<480&&Y<179)Y=197;
            a.rect(x-36,Y-18,72,27,10,0xdd13172d);
            a.center((int)g.destinationDist+" m",x,Y+2,15,WHITE,62);
        }
    }
    private void action(int id,int icon,String text,float x,float y,float radius,int col){
        boolean pressed=down(id);
        int fg=col==LEMON||col==MINT?INK:PAPER;
        a.disk(x,y+3,radius,0x4c081026);
        a.disk(x,y,radius,pressed?0xfffda736:col);
        a.circle(x,y,radius-1,pressed?3:1.9f,pressed?WHITE:0x96ffffff);
        a.icon(icon,x,y-(text.isEmpty()?0:6),radius*1.01f,pressed?INK:fg);
        if(!text.isEmpty())a.center(text,x,y+radius*.636f,12,pressed?INK:fg,radius*1.64f);
        hit(id,x-radius-4,y-radius-4,2*radius+8,2*radius+8);
    }
    private void controls(){
        final int faint=0x87101b33;
        if(!g.driving()){
            float x=down(STICK)?stickX:122,y=down(STICK)?stickY:h-121;
            a.disk(x,y,79,0x4412203c);a.circle(x,y,78,2,0x88ffffff);
            for(int n=0;n<4;n++){
                a.c.save();a.c.translate(x,y);a.c.rotate(90*n);a.poly(0xaaffffff,-7,-61,0,-69,7,-61);a.c.restore();
            }
            a.disk(x+stickDX*54,y+stickDY*54,34,0x76ffffff);
            a.circle(x+stickDX*54,y+stickDY*54,33,2,0xccffffff);
            hit(STICK,-left,h*.46f,w*.43f+left,h*.54f+top);
            boolean near=g.nearestCar(6.3f)!=null;
            action(FIRE,FIRE,"",w-92,h-101,59,faint);
            action(JUMP,JUMP,"",w-213,h-78,40,faint);
            action(ENTER,ENTER,near?"ENTER":"RIDE",w-163,h-208,47,near?LEMON:faint);
        }else{
            action(LEFT,LEFT,"",88,h-103,57,faint);
            action(RIGHT,RIGHT,"",221,h-103,57,faint);
            boolean pressed=down(GAS);
            float x=w-88,y=h-113;
            a.rect(x-49,y-82,98,164,39,pressed?LEMON:0xce3de6bd);
            a.rect(x-45,y-78,90,156,36,pressed?0x2fffffff:0x19ffffff);
            a.icon(GAS,x,y-11,53,INK);a.center("GAS",x,y+47,15,INK,75);
            hit(GAS,x-56,y-88,112,180);
            action(BRAKE,BRAKE,"REV",w-217,h-83,46,faint);
            action(DRIFT,DRIFT,"DRIFT",w-216,h-190,44,faint);
            action(NITRO,NITRO,"BOOST",w-83,h-253,40,g.juice>.08f?LEMON:faint);
            if(!g.arcade.active())action(EXIT,EXIT,"EXIT",74,h-234,37,faint);
            a.slab(w/2-100,h-89,200,74,14,0xc210162e);
            a.text(Integer.toString((int)(g.speed()*3.6f)),w/2+15,h-46,40,WHITE,Paint.Align.RIGHT,a.heavy,true,91);
            a.label(g.ride.headingSpeed()<-1?"REV":"KM/H",w/2+27,h-47,16,PAPER);
            a.icon(NITRO,w/2-68,h-31,17,MINT);
            for(int i=0;i<12;i++)a.slab(w/2-54+10.5f*i,h-36,11,10,3,i<g.juice*12?MINT:0x66ffffff);
        }
    }
    private void play(){
        a.gradient(-left,-top,fullW,137,0x57101c30,0x0008192c,false);
        if(g.hurt>0){
            int tint=((int)(190*g.hurt)<<24)|0xff1f35;
            a.gradient(-left,-top,fullW,140,tint,0x00ff3344,false);a.gradient(-left,h-140,fullW,140,0x00ff3344,tint,false);
        }
        map(94,96,69,true);objectives();vitals();waypoint();guidance();
        if(!g.driving()&&g.focus!=null&&target.visible&&(g.focus instanceof Actors.Person||g.gunTimer>-.36f)){
            float x=target.x*fullW-left,y=target.y*fullH-top;
            for(int i=0;i<4;i++)a.arc(x,y,17,15+i*90,60,2.3f,g.hitMark>0?RED:WHITE);
            a.disk(x,y,2,WHITE);
        }
        controls();
        if(g.arcade.warmup>0){
            float center=fullW/2-left;
            a.disk(center,h*.41f,62,GLASS);
            a.arc(center,h*.41f,62,-90,360*(g.arcade.warmup%1),5,LEMON);
            a.center(""+(int)Math.ceil(g.arcade.warmup),center,h*.41f+27,77,PAPER,96);
        }
        if(g.awardTime>0||g.noticeFor>0){
            boolean gain=g.awardTime>0;
            String message=gain?g.award:g.notice;
            float size=Math.min(w-562,Math.max(206,message.length()*9.1f+36));
            float y=h-(g.driving()?116:48);
            a.rect(w/2-size/2,y-20,size,34,16,0xda101830);
            a.center(message,w/2,y+3,16,gain?MINT:PAPER,size-26);
        }
    }
    private void menu(){
        a.c.drawColor(0xd6091025);
        a.gradient(-left,-top,fullW,fullH,0xef0c152e,0x00071425,true);
        float x=w*.5f-444,y=h*.5f-257;
        boolean result=g.screen==Screen.WON||g.screen==Screen.FAILED;
        if(result){result(x,y);return;}
        round(BACK,BACK,x+25,y+27,26,PAPER);
        String name=switch(g.screen){
            case MAP -> "CITY MAP";
            case JOBS -> "JOBS";
            case ARCADE -> "ARCADE";
            case SHOP -> "GARAGE";
            case OPTIONS -> "SETTINGS";
            case HELP -> "HOW TO PLAY";
            default -> "PAUSED";
        };
        a.italic(name,x+78,y+44,46,PAPER,519);
        a.right("$"+profile.cash,x+879,y+41,28,MINT);
        a.line(x,y+70,x+884,y+70,1.4f,0x45ffffff);
        y+=94;
        switch(g.screen){
            case MAP -> {
                map(x+210,y+210,210,false);hit(MAP_AREA,x,y,420,420);
                a.italic(City.district(g.x(),g.z()).toUpperCase(Locale.ROOT),x+468,y+42,32,LEMON,398);
                a.label("Tap a street to set a waypoint.",x+469,y+81,21,PAPER);
                a.label("Tap it again to return to the job route.",x+469,y+110,21,PAPER);
                int[] colors={PAPER,LEMON,MINT,0xffff7c53};
                String[] labels={"Your position","Current job","Mixtapes  •  "+Integer.bitCount(profile.tapes)+" / "+TAPES.length,"Stunt ramps"};
                for(int i=0;i<4;i++){
                    a.disk(x+482,y+158+i*37,6,colors[i]);a.label(labels[i],x+505,y+165+i*37,20,PAPER);
                }
                if(g.waypoint)button(RESET_ROUTE,CLOSE,"CLEAR WAYPOINT",x+464,y+296,372,52,false);
                button(RESUME,GO,"RESUME",x+456,y+358,372,57,true);
            }
            case PAUSE -> {
                button(RESUME,GO,"RESUME",x,y,373,55,true);
                button(OPEN_MAP,MAP,"CITY MAP",x,y+62,373,49,false);
                button(OPEN_JOBS,FLAG,"JOBS",x,y+119,373,49,false);
                button(OPEN_ARCADE,LIGHTNING,"ARCADE",x,y+176,373,49,false);
                button(OPEN_SHOP,WRENCH,"GARAGE",x,y+233,373,49,false);
                button(OPEN_HELP,INFO,"HOW TO PLAY",x,y+290,373,49,false);
                button(OPTIONS,GEAR,"SETTINGS",x,y+347,373,49,false);
                x+=420;
                a.rect(x,y,461,395,19,0xb915233e);
                a.bold("SOL BAY   /   "+City.district(g.x(),g.z()).toUpperCase(Locale.ROOT),x+25,y+40,17,MINT,409);
                a.italic(g.arcade.active()?Arcade.NAMES[g.arcade.kind].toUpperCase(Locale.ROOT):g.job<0?"FREE ROAM":Contracts.ALL[g.job].title().toUpperCase(Locale.ROOT),x+24,y+94,39,WHITE,404);
                a.label(g.arcade.active()?g.arcade.objective():g.job<0?"Find tapes, hit ramps or pick a job.":g.step().text(),x+25,y+133,21,PAPER);
                a.line(x+24,y+159,x+432,y+159,1,0x45ffffff);
                String[] stat={"Jobs completed","Mixtapes found","Getaways","Jumps landed","Top speed"};
                String[] value={profile.completed+" / "+Contracts.ALL.length,Integer.bitCount(profile.tapes)+" / "+TAPES.length,
                    ""+profile.escapes,""+profile.stunts,profile.record+" km/h"};
                for(int i=0;i<stat.length;i++){
                    a.label(stat[i],x+25,y+198+i*41,20,SOFT);a.right(value[i],x+430,y+198+i*41,20,WHITE);
                }
            }
            case JOBS -> {
                for(int i=0;i<Contracts.ALL.length;i++){
                    float X=x+i/6*450,Y=y+i%6*67;
                    boolean open=i<=profile.completed;
                    Contracts.Job job=Contracts.ALL[i];
                    a.slab(X,Y,430,58,9,down(JOB+i)?0xff485778:open?0xff293650:0xa91b2946);
                    if(!open)a.icon(LOCK,X+35,Y+29,21,SOFT);
                    else if(i<profile.completed)a.icon(CHECK,X+35,Y+29,24,MINT);
                    else a.center(Contracts.number(i+1),X+36,Y+36,20,LEMON,38);
                    a.bold(job.title(),X+65,Y+36,20,open?WHITE:SOFT,249);
                    a.right(profile.best[i]>0?(profile.best[i]/100f)+" s":"$"+job.pay(),X+404,Y+35,16,open?MINT:SOFT);
                    if(open)hit(JOB+i,X,Y,430,58);
                }
                button(FREEROAM,COMPASS,"FREE ROAM",x+450,y+335,430,58,true);
                a.label("Select an unlocked job to start it from the first objective.",x+6,y+424,17,SOFT);
            }
            case ARCADE -> {
                for(int i=0;i<4;i++){
                    float X=x+(i%2)*451,Y=y+(i/2)*201;
                    a.rect(X,Y,429,184,17,down(ARCADE_START+i)?0xff455479:0xe7263451);
                    int color=i==0?0xffd396ff:i==1?RED:i==2?LEMON:MINT;
                    int icon=i==0?FLAG:i==1?STAR:i==2?CAR:DRIFT;
                    a.disk(X+39,Y+38,23,color);a.icon(icon,X+39,Y+38,29,INK);
                    a.italic(Arcade.NAMES[i].toUpperCase(Locale.ROOT),X+80,Y+47,25,WHITE,238);
                    a.right("$"+Arcade.PAY[i],X+404,Y+46,19,MINT);
                    a.bold(Arcade.RULES[i],X+23,Y+89,18,PAPER,383);
                    a.text(Arcade.HELP[i],X+23,Y+117,16,SOFT,Paint.Align.LEFT,a.plain,false,381);
                    a.label(Arcade.record(profile,i),X+23,Y+161,16,color);
                    a.icon(GO,X+386,Y+154,27,color);
                    hit(ARCADE_START+i,X,Y,429,184);
                }
                a.label("Tap an event to start a fresh run. Your banked cash and upgrades carry over.",x+6,y+420,17,SOFT);
            }
            case SHOP -> shop(x,y);
            case OPTIONS -> {
                String[] labels={"Music","Sound effects","Night drive","Camera shake","Aim assist"};
                String[] desc={"Original synth soundtrack","Engines, sirens and action","Switch between sunset and night",
                        "Impacts, jumps and recoil","Lock onto nearby rivals"};
                boolean[] flags={profile.music,profile.sound,profile.night,profile.shake,profile.assisted};
                for(int i=0;i<5;i++){
                    float Y=y+i*82;
                    a.rect(x,Y,880,70,13,0xcf24324d);
                    a.bold(labels[i],x+25,Y+43,22,PAPER,238);
                    a.label(desc[i],x+287,Y+42,19,SOFT);
                    a.rect(x+776,Y+17,75,36,19,flags[i]?MINT:0xff4e5d7c);
                    a.disk(x+(flags[i]?832:795),Y+35,14,flags[i]?INK:PAPER);
                    hit(TOGGLE+i,x,Y,880,70);
                }
            }
            case HELP -> {
                int[] icons={PERSON,ENTER,GAS,DRIFT,FIRE,STAR,MAP,TAPE};
                String[] titles={"MOVE & LOOK","BORROW A RIDE","DRIVE","GO SIDEWAYS","TAKE AIM","LOSE THE HEAT","FIND YOUR WAY","TUNE YOUR RIDE"};
                String[][] copy={
                    {"Drag the left stick to run.","Swipe open space to turn the camera."},
                    {"Tap the door near a car to get in.","Stop to exit. Call a coupe from Garage."},
                    {"Hold GAS and steer with the arrows.","Hold REV to brake, then reverse."},
                    {"Turn with DRIFT to recharge boost.","Hold the bolt for a burst of speed."},
                    {"Face a rival and hold the crosshair.","You can also ram crates and rivals."},
                    {"Break sight and keep moving.","Stay clear until the mint bar fills."},
                    {"Tap the radar to place a waypoint.","Jobs and free roam are in the pause menu."},
                    {"Collect mint tapes and land jumps.","Spend cash in Garage to tune your rides."}
                };
                for(int i=0;i<8;i++){
                    float X=x+i/4*450,Y=y+i%4*104;
                    a.icon(icons[i],X+21,Y+23,30,LEMON);a.italic(titles[i],X+56,Y+30,21,WHITE,351);
                    for(int k=0;k<2;k++)a.text(copy[i][k],X+55,Y+57+23*k,17,SOFT,Paint.Align.LEFT,a.plain,false,365);
                }
            }
            default -> {}
        }
    }
    private void shop(float x,float y){
        String[] names={"Engine","Armor","Boost tank"};
        String[] desc={"More power and speed","Take less damage","Longer nitro bursts"};
        for(int i=0;i<3;i++){
            float Y=y+i*97;
            a.rect(x,Y,491,86,14,0xff263351);
            a.bold(names[i],x+19,Y+32,21,WHITE,234);a.label(desc[i],x+19,Y+63,17,SOFT);
            for(int n=0;n<3;n++)a.slab(x+217+29*n,Y+26,29,34,8,profile.tier(i)>n?MINT:0xff53617d);
            button(UPGRADE+i,0,profile.tier(i)==3?"MAX":"$"+profile.cost(i),x+332,Y+15,138,55,profile.cash>=profile.cost(i)&&profile.tier(i)<3);
        }
        button(REPAIR,g.driving()?WRENCH:CAR,g.driving()?"REPAIR RIDE    $150":"CALL COUPE",x,y+308,350,58,false);
        x+=529;
        a.bold("PAINT",x,y+28,21,MINT,300);
        a.label("Your coupe and eligible rides",x,y+56,19,SOFT);
        for(int i=0;i<Profile.PAINT.length;i++){
            float X=x+33+(i%4)*79,Y=y+113+i/4*79;
            a.disk(X,Y,29,0xff000000|Profile.PAINT[i]);a.circle(X,Y,29,1.7f,EDGE);
            if(i==profile.paint){a.circle(X,Y,35,3,WHITE);a.icon(CHECK,X,Y,22,i==6?WHITE:INK);}
            hit(COLOR+i,X-35,Y-35,70,70);
        }
        a.bold(Profile.NAMES[profile.paint],x,y+266,21,PAPER,317);
        button(RESUME,GO,"RESUME",x,y+308,347,58,true);
        a.label(shopMessage.isEmpty()?"Upgrades stay with you when you switch vehicles.":shopMessage,x-529,y+410,21,MINT);
    }
    private void result(float x,float y){
        boolean won=g.screen==Screen.WON;
        boolean finalJob=won&&g.job==Contracts.ALL.length-1;
        if(g.arcade.active()){
            a.italic(Arcade.NAMES[g.arcade.kind].toUpperCase(Locale.ROOT),x+8,y+55,32,MINT,820);
            a.italic(won?"EVENT WON":g.reason.toUpperCase(Locale.ROOT),x,y+160,78,won?LEMON:RED,870);
            a.bold(g.arcade.result()+(g.newBest?"   /   NEW BEST":""),x+12,y+229,33,WHITE,760);
            a.italic(won?"+$"+g.paid:Arcade.RULES[g.arcade.kind],x+13,y+298,35,won?MINT:SOFT,765);
            button(RETRY,GO,won?"RUN AGAIN":"RETRY",x,y+401,272,70,true);
            button(OPEN_ARCADE,LIGHTNING,"ARCADE",x+287,y+401,257,70,false);
            button(FREEROAM,COMPASS,"FREE ROAM",x+562,y+401,296,70,false);
            return;
        }
        a.slab(x+3,y+33,65,7,4,won?MINT:RED);
        a.bold(won?"SOL BAY   /   JOB "+Contracts.number(g.job+1):"SOL BAY   /   TRY AGAIN",x+82,y+44,19,WHITE,611);
        a.italic(won?finalJob?"CITY LEGEND":"JOB COMPLETE":g.reason.toUpperCase(Locale.ROOT),x,y+151,83,won?LEMON:RED,880);
        String jobTitle=g.job<0?"Free roam":Contracts.ALL[g.job].title();
        a.bold(jobTitle,x+12,y+218,33,WHITE,770);
        if(won){
            a.italic("+$"+g.paid,x+12,y+278,42,MINT,315);
            if(Contracts.ALL[g.job].seconds()>0)a.bold(g.currentLap/100f+" s"+(g.newBest?"   /   NEW BEST":""),x+274,y+274,22,MINT,502);
            a.label(finalJob?"All jobs cleared. Replay any job or keep exploring Sol Bay.":
                "Cash banked. Tune your car in the pause menu.",x+14,y+329,22,PAPER);
        }else a.label("Banked cash and upgrades are safe.",x+12,y+276,22,SOFT);
        button(won?NEXT:RETRY,GO,won?(g.nextJob()<0?"FREE ROAM":"NEXT JOB"):"RETRY",x,y+401,321,70,true);
        if(!won||g.nextJob()>=0)button(FREEROAM,COMPASS,"FREE ROAM",x+341,y+401,313,70,false);
        else button(OPEN_JOBS,FLAG,"REPLAY JOBS",x+341,y+401,313,70,false);
    }
}
