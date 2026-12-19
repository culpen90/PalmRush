package dev.palmrush.game;

import java.util.Random;
import static dev.palmrush.game.Maths.*;
import static dev.palmrush.game.City.*;
import static dev.palmrush.game.Mesh.*;

/** Street furniture and architecture assembled in neighbourhood-sized static batches. */
final class Architecture {
    static final int[] PLASTER={0xffd3a5,0xffedcc,0xf1a194,0xa7e0db,0xffe1b3,
            0xf8ba86,0xe3c4ed,0xf1eee2,0x91c7d4,0xf8a2af};
    static final int[] TRIM={0x00b7ad,0xd1445f,0xf97739,0x596caa,0x2d586c,0xb74169,0x338493};
    static final int[] PANE={0x417393,0x496087,0x4f7f97,0x466b82,0x3f8292,0x485c83};
    static final int[] CANOPY={0x00ccba,0xff6549,0xfbd05b,0xf36494};
    static final int PAVEMENT=0xe0cec2,ASPHALT=0x54546a,WHITE=0xfff2cd,DARK=0x24304b;
    static final String[] SIGNS={
        "SOL MARKET","PINK MOTEL","GAS • 24H","PALM CLUB","NOVA","PIT STOP","AQUA","SHORE",
        "DRIFT","SUPPLY CO.","JADE","PIER 88","MARINA","BEAT FM","AZURE","SAND BAR",
        "LUNA","ARCADE","SODA POP","HIGH TIDE","CINEMA","TURBO","COFFEE","VINYL",
        "VEGA PIER","RUSH","PATROL","SUNSET","AUTO","WEST DOCKS","SOL BAY","TAXI",
        "NORTH BEACH","GLASS HEIGHTS","OLD PORT","LAGUNA","PALM DRIVE","IRONWORKS","NIKA","PASSAGE",
        "RUSH 01","WAVE","VOLT","BOLT","PAX","PIZZA","HOTEL","ALOHA"
    };
    static final int[] SIGN_COLORS={0x126578,0xe13b69,0xe95d2e,0x8a387b,0x154066,0x16766d,0x293168,0x168795};
    static void ground(Mesh m,City city){
        m.flat(0,-1.0f,0,4500,4500,0x19b6c6,SEA);
        m.flat(-323,-.068f,0,194,840,PAVEMENT,MATTE);
        m.flat(81,-.068f,0,510,840,PAVEMENT,MATTE);
        m.flat(355,-.078f,0,40,840,0xffdd93,SAND);
        m.flat(381,-.065f,0,92,24,0xbd855e,MATTE);
        for(int j:BRIDGES)m.flat(-200,-.06f,j*S,54,22,PAVEMENT,MATTE);
        for(int i=WEST;i<=EAST;i++){
            for(int j=NORTH;j<=SOUTH;j++){
                float x=i*S,z=j*S;
                m.flat(x,-.018f,z,16,16,ASPHALT,ROAD);
                if(j<SOUTH)road(m,x,z+40,0);
                if(i<EAST&&(i!=-3||bridge(j))) road(m,x+40,z,HALF);
            }
        }
        m.origin(0,0,0,0);
        for(int j:BRIDGES) {
            for(int side=-1;side<=1;side+=2){
                float z=j*S+10.6f*side;
                m.box(-200,.32f,z,55,.76f,.55f,0xe9d3c3);
                m.box(-200,.94f,z,55,.16f,.22f,0x267d90);
                for(int i=-224;i<=-176;i+=8)m.box(i,.61f,z,.29f,.78f,.36f,WHITE);
                if(j==-1||j==4){
                    m.box(-201,11,z,2.3f,24,1.3f,0xe75c46);
                    for(int i=-24;i<=24;i+=6)if(i!=0)m.pole(-201,21,z,-201+i,.83f,z,.114f,WHITE);
                }
            }
            if(j==-1||j==4)m.box(-201,20,j*S,2,1,22.3f,0xe75c46);
        }
        for(Ramp r:city.ramps){
            m.origin(r.x,0,r.z,r.a);
            m.quad(-2.9f,0,5,2.9f,0,5,2.9f,2.3f,-5,-2.9f,2.3f,-5,DARK,MATTE);
            for(int side=-1;side<=1;side+=2){
                float x=side*2.9f;
                m.tri(x,0,5,x,2.3f,-5,x,0,-5,0xeb5248,MATTE);
                m.pole(x,0,5,x,2.35f,-5,.12f,0xffb832);
            }
            for(int i=0;i<4;i++){
                float z=3.95f-2.43f*i,y=.23f*(5-z)+.04f;
                for(int side=-1;side<=1;side+=2){
                    m.quad(0,y,z,2.64f*side,y-.23f,z+1,side*2.64f,y+.02f,z-.1f,0,y+.25f,z-1.1f,0xffc725,LIGHT);
                }
            }
        }
        m.origin(0,0,0,0);
    }
    private static void road(Mesh m,float x,float z,float a){
        m.origin(x,0,z,a);
        m.flat(0,-.018f,0,16,64,ASPHALT,ROAD);
        for(int side=-1;side<=1;side+=2){
            m.flat(side*.16f,.001f,0,.13f,54,0xffbb4e,MATTE);
            m.flat(side*7.58f,.002f,0,.14f,62,WHITE,MATTE);
            for(int i=-22;i<25;i+=8)m.flat(side*5.44f,.002f,i,.135f,3.5f,0xcfcbc2,MATTE);
            for(int i=-7;i<=7;i+=2)m.flat(i,.002f,side*30,.96f,3,0xeee4d6,MATTE);
            m.flat(3.75f*side,.002f,-side*27.55f,7.1f,.33f,WHITE,MATTE);
            for(int i=-27;i<28;i+=10)m.flat(side*8.13f,.001f,i,.29f,4,0xeb6957,MATTE);
        }
        m.origin(0,0,0,0);
    }
    static void block(Mesh m,Block b,boolean far){
        float x=b.x,z=b.z;
        Random r=new Random((long)(x+500)*6381+(long)z);
        m.origin(0,0,0,0);
        m.box(x,-.063f,z,63.66f,.12f,63.66f,PAVEMENT);
        if(!far){
            m.flat(x,0,z,56,56,b.type==PARK?0x8dbe62:b.type==FACTORY?0xa79da2:0xc9b7b2,
                    b.type==PARK?GRASS:MATTE);
            for(int side=-1;side<=1;side+=2){
                m.flat(x+side*31.57f,.011f,z,.44f,63.25f,0xfbe8d3,MATTE);
                m.flat(x,.011f,z+side*31.57f,63.25f,.44f,0xfbe8d3,MATTE);
                for(int i=-26;i<=26;i+=4){
                    m.flat(x+side*29.7f,.014f,z+i,3.25f,.044f,0xb9a9ad,MATTE);
                    m.flat(x+i,.014f,z+side*29.7f,.044f,3.25f,0xb9a9ad,MATTE);
                }
            }
        }
        for(Building p:b.buildings)if(p.type>=0)building(m,p,far);
        m.origin(0,0,0,0);
        if(far)return;
        if(b.type==PARK){
            m.flat(x,.014f,z,56,5,0xf4d8a4,MATTE);m.flat(x,.014f,z,5,56,0xf4d8a4,MATTE);
            m.flat(x,.016f,z,17,17,0xe6c795,MATTE);
            for(int i=-1;i<=1;i+=2)for(int j=-1;j<=1;j+=2){
                for(int k=0;k<4;k++)tree(m,x+i*(10+r.nextInt(14)),z+j*(10+r.nextInt(14)),r);
                bench(m,x+i*6,z+j*9);
            }
        } else if(b.type==FACTORY){
            for(int a=0;a<3;a++)for(int j=0;j<=a;j++){
                m.box(x+9+a*4,1.4f+j*2.8f,z+16,3.85f,2.74f,13,TRIM[(a+j)%5]);
                for(int c=-5;c<6;c++)m.box(x+11+a*4,1.4f+j*2.8f,z+16+c,.14f,2.6f,.15f,DARK);
            }
        } else if(b.type==HOTEL||b.type==CLUB){
            m.flat(x+15,.012f,z+8,17,26,0xfbe6d7,MATTE);
            m.flat(x+15,.02f,z+8,14,23,0x25ced2,GLASS);
            for(int j=0;j<3;j++)umbrella(m,x+25,z+j*6,r);
        }
        for(int i=-1;i<=1;i+=2){
            lamp(m,x+30*i,z-21*i,i);
            if(b.type!=FACTORY){
                palm(m,x+28*i,z+12*i,7+r.nextFloat()*5,r);
                if(b.i==3 || r.nextBoolean())palm(m,x+28*i,z-11*i,8+r.nextFloat()*4,r);
                if(r.nextBoolean()) tree(m,x+13*i,z+28*i,r);
            }
            m.box(x+28*i,.65f,z+21*i,.81f,1.32f,.78f,0x237d79);
            m.box(x+28*i,1.35f,z+21*i,.91f,.16f,.91f,DARK);
        }
        signal(m,x+30.6f,z+30.6f,b.i+b.j);
        if(b.i==3||b.type==TOWER)signal(m,x-30.6f,z-30.6f,b.i+b.j+1);
    }
    private static void building(Mesh m,Building p,boolean far){
        int k=p.seed;
        float x=p.x,z=p.z,h=p.h,w=p.w,d=p.d;
        boolean tower=p.type==TOWER,industrial=p.type==FACTORY,garage=p.type==DEPOT;
        int color=industrial?0x838294:tower?0xbdcadc:garage?0x2d536f:PLASTER[k%PLASTER.length];
        int trim=garage?0xff5a39:TRIM[(k/3)%TRIM.length];
        int glass=PANE[k%PANE.length];
        m.origin(0,0,0,0);
        m.box(x,h*.5f,z,w,h,d,color);
        m.box(x,h,z,w+.6f,.6f,d+.6f,tower?0xbad5dc:trim);
        if(h>13) {
            m.box(x,h+1.6f,z,w*.57f,3.1f,d*.52f,tower?glass:color);
            if(h>64) {
                m.box(x,h+5,z,w*.36f,6,d*.34f,glass);
                m.pole(x,h,z,x,h+17,z,.32f,0x54516a);
                m.box(x,h+17,z,.8f,.8f,.8f,0xff443a,LIGHT);
            }
        }
        for(int side=0;side<4;side++){
            float a=side*HALF,W=side%2==0?w:d,D=side%2==0?d:w;
            m.origin(x-sin(a)*D/2,0,z+cos(a)*D/2,a);
            float half=W*.5f-(tower?.64f:1.2f);
            if(h>7.6f){
                float top=h-.87f,bottom=industrial?4:4.6f;
                float u=Math.max(2,Math.round(half/(tower?1.3f:1.665f))),v=Math.max(1,Math.round((top-bottom)/3.4f));
                m.uv(-half,bottom,.035f,half,bottom,.035f,half,top,.035f,-half,top,.035f,
                    glass,WINDOWS,0,0,u,v);
            }
            if(far) continue;
            m.box(0,2,.08f,W-.56f,3.82f,.22f,industrial?0x576177:0x243850);
            for(int col=0;col<(int)(W*.26f);col++){
                float dw=(W-1)/(int)(W*.26f),xx=(col+.5f)*dw-W*.5f+.5f;
                m.box(xx,1.85f,.21f,dw-.22f,3.27f,.11f,(col+k)%4==1?0x537385:0x34647b,GLASS);
                m.box(xx-dw/2,1.93f,.28f,.18f,3.75f,.22f,color);
            }
            m.box(0,4.04f,.57f,W+.28f,.42f,1.56f,trim);
            if(tower){
                for(int i=-1;i<=1;i+=2)m.box(i*(W/2-1),h/2,.34f,.67f,h,1,0xdbe0de);
                for(int n=5;n<h;n+=12)m.box(0,n,.12f,W+.6f,.48f,.75f,0xd1e0de);
            }else if(p.type==HOTEL||p.type==FLATS){
                for(int n=5;n<h;n+=4){
                    m.box(0,n,.38f,W-1,.34f,1.55f,color);
                    m.box(0,n+.6f,1,W-1,.78f,.12f,trim);
                }
            }else if(!industrial&&!garage){
                for(int t=0;t<(int)W-1;t++){
                    float l=t-W*.5f+.5f;
                    int c=t%2==0?trim:0xfff1d6;
                    m.quad(l,2.99f,1.6f,l+1,2.99f,1.6f,l+1,3.92f,.21f,l,3.92f,.21f,c,MATTE);
                    m.box(l+.5f,2.87f,1.6f,1,.29f,.08f,c);
                }
            }
            if(garage||industrial){
                m.box(0,1.92f,.36f,W*.51f,3.8f,.2f,0x272946);
                for(int n=1;n<12;n++)m.box(0,n*.3f,.5f,W*.51f,.245f,.09f,0x879299);
            }
            int sign=garage?28:industrial?9:p.type==HOTEL?1:p.type==CLUB?3:(k+side)%24;
            if(!tower || side%2==0){
                float size=Math.min(W*.79f,garage?14:tower?13:9.6f);
                float y=tower?6.4f:5.35f;
                m.box(0,y,.78f,size+.3f,size/4+.24f,.52f,DARK);
                m.label(0,y,1.062f,size,size/4,sign);
                m.box(0,y-size/8-.08f,1.074f,size,.1f,.14f,0xffcf66,LIGHT);
            }
        }
        m.origin(0,0,0,0);
    }
    static void shore(Mesh m,int row){
        Random r=new Random(row+774);
        m.origin(0,0,0,0);
        float z=row*80;
        m.flat(333,.003f,z+40,5.8f,80,0xe98677,MATTE);
        for(int k=0;k<4;k++){
            float p=z+10+20*k;
            palm(m,331.4f,p,8+r.nextFloat()*5,r);
            if(k%2==0){lamp(m,329.1f,p+5,1);bench(m,334,p+8);}
            if(Math.abs(p)>25){
                umbrella(m,349+r.nextFloat()*13,p,r);
                if(k==0||k==3)palm(m,342,p-5,6+r.nextFloat()*3,r);
                m.flat(359,.02f,p+1,1.8f,3,CANOPY[k],MATTE);
            }
        }
        if(row%2==0){
            float p=z+43;
            for(int dx=-1;dx<=1;dx+=2)for(int dz=-1;dz<=1;dz+=2)
                m.box(355+dx*2,1,p+dz*2,.24f,2,.24f,WHITE);
            m.box(355,2,p,6,.25f,6,0xd38c6a);
            m.box(355,3.5f,p,4.8f,3,4.8f,CANOPY[(row+8)%4]);
            m.box(355,4,p,4.86f,1.25f,4.86f,0x256279,GLASS);
            m.box(355,5.1f,p,6,.36f,6,WHITE);
            m.pole(355,5,p,355,8,p,.052f,WHITE);
            m.tri(355,8,p,355,6.6f,p,357,7.8f,p,0xff564c,MATTE);
        }
    }
    static void palm(Mesh m,float x,float z,float h,Random r){
        float lean=r.nextFloat()*1.8f-.9f;
        m.tube(x,0,z,x+lean,h*.52f,z,.29f,.19f,6,0x775047,MATTE);
        m.tube(x+lean,h*.52f,z,x+lean*.7f,h,z,.19f,.26f,6,0xab734b,MATTE);
        x+=lean*.7f;
        float tilt=r.nextFloat()*PI;
        for(int j=0;j<11;j++){
            float a=tilt+j*2.39996f,length=3.3f+r.nextFloat()*1.9f;
            int color=j<6?0x167661:j<9?0x44a958:0x75be55;
            float up=j<6?-.5f:j<9?.71f:1.8f;
            float co=cos(a),si=sin(a);
            for(int i=0;i<5;i++){
                float t=i*.2f,v=t+.2f;
                float f=t*length,l=v*length;
                float top=h+sin(t*PI)*1.22f+up*t,end=h+sin(v*PI)*1.22f+up*v;
                float w=.12f+.55f*sin(t*PI),w2=i==4?.01f:.12f+.48f*sin(v*PI);
                for(int side=-1;side<=1;side+=2){
                    float dx=co*side,dz=-si*side;
                    m.quad(x+si*f,top,z+co*f,x+si*l,end,z+co*l,
                        x+si*l+dx*w2,end-.24f,z+co*l+dz*w2,
                        x+si*(f+.23f)+dx*w,top-.26f,z+co*(f+.23f)+dz*w,color,MATTE);
                }
            }
        }
    }
    static void tree(Mesh m,float x,float z,Random r){
        float h=3+r.nextFloat()*2;
        m.pole(x,0,z,x,h,z,.24f,0x775449);
        int c=r.nextBoolean()?0x489c68:0x70af56;
        m.tube(x,h-1,z,x,h+1,z,1.14f,2.45f,7,c,MATTE);
        m.tube(x,h+1,z,x,h+3.1f,z,2.45f,.91f,7,c,MATTE);
    }
    static void umbrella(Mesh m,float x,float z,Random r){
        m.pole(x,0,z,x,2.5f,z,.065f,WHITE);
        int color=CANOPY[r.nextInt(4)];
        for(int i=0;i<10;i++){
            float a=TAU*i/10,b=TAU*(i+1)/10;
            m.tri(x,2.72f,z,x+sin(a)*2,1.94f,z+cos(a)*2,x+sin(b)*2,1.94f,z+cos(b)*2,i%2==0?color:WHITE,MATTE);
        }
    }
    static void lamp(Mesh m,float x,float z,int side){
        m.tube(x,0,z,x,7,z,.145f,.093f,6,DARK,MATTE);
        m.pole(x,6.97f,z,x+2*side,7.6f,z,.087f,DARK);
        m.box(x+2*side,7.6f,z,1.46f,.23f,.52f,DARK);
        m.box(x+2*side,7.46f,z,1.33f,.09f,.48f,0xffec9c,LIGHT);
    }
    static void signal(Mesh m,float x,float z,int offset){
        m.pole(x,0,z,x,4.3f,z,.09f,DARK);
        m.box(x,4,z,.57f,1.48f,.59f,0x303043);
        for(int i=0;i<3;i++)m.box(x,4.42f-.42f*i,z,.36f,.33f,.61f,
                i==(offset%2==0?0:2)?(i==0?0xff4436:0x29ffd2):0x182031,LIGHT);
        m.box(x,3.04f,z,3.12f,.64f,.17f,0x196378);
        m.label(x,3.04f,z+.104f,2.6f,.6f,32+Math.abs(offset)%6);
    }
    static void bench(Mesh m,float x,float z){
        m.box(x,.5f,z,.71f,.13f,2.45f,0xbb785d);m.box(x+.33f,.87f,z,.11f,.69f,2.45f,0xe79560);
        for(int i=-1;i<=1;i+=2)m.box(x,.22f,z+.89f*i,.55f,.49f,.17f,DARK);
    }
    static void pier(Mesh m){
        m.origin(0,0,0,0);
        for(int side=-1;side<=1;side+=2) {
            for(int n=0;n<10;n++){
                m.box(337+n*9,1,side*11,.35f,2,.35f,WHITE);
                m.box(337+n*9,2,side*11,.5f,.35f,.5f,0xffc65b,LIGHT);
            }
            m.box(381,.78f,side*11,89,.2f,.24f,WHITE);
            m.box(340,4,side*9.5f,.87f,8,.87f,0x1c9790);
            m.pole(389+side*5,0,-8,389,21,-7,.65f,0xe35253);
            m.pole(389+side*5,0,8,389,21,7,.65f,0xe35253);
        }
        m.origin(340,0,0,HALF);
        m.box(0,8.6f,0,21,3,.81f,DARK);
        m.label(0,8.6f,.44f,16,3,24);
        m.origin(0,0,0,0);
        for(int i=0;i<32;i++){
            float a=i*TAU/32,b=(i+1)*TAU/32;
            for(int j=-1;j<=1;j+=2){
                float x=389+j*1.36f;
                m.pole(x,21+cos(a)*18,sin(a)*18,x,21+cos(b)*18,sin(b)*18,.26f,WHITE);
                if(i%2==0)m.pole(x,21,0,x,21+cos(a)*18,sin(a)*18,.09f,WHITE);
            }
            if(i%2==0)m.box(389,20.7f+cos(a)*18,sin(a)*18,3.4f,2.25f,2.9f,CANOPY[i/2%4]);
        }
        m.tube(386.5f,21,0,391.5f,21,0,3,3,12,0xf05061,MATTE);
    }
    static void skyline(Mesh m){
        Random r=new Random(929);
        for(int i=0;i<90;i++) {
            float a=TAU*i/90,d=800+r.nextInt(270),x=sin(a)*d,z=cos(a)*d;
            float h=70+r.nextInt(213);
            if(x>0)h*=.38f;
            m.tube(x,-6,z,x+30,h,z,126+r.nextInt(128),r.nextInt(53),7,0x857ea2,MATTE);
        }
        for(int i=0;i<52;i++){
            float x=433+r.nextInt(221),z=r.nextFloat()*1050-520;
            m.frustum(x,-1,z,12,39,x,1,z,14,44,WHITE,MATTE);
            m.pole(x,1,z,x,24,z,.17f,WHITE);
            m.tri(x,23,z,x,3,z+1,x,3,z+14,CANOPY[i%4],MATTE);
        }
    }
}
