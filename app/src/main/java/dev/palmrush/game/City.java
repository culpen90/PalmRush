package dev.palmrush.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import static dev.palmrush.game.Maths.*;

/** Deterministic geography shared by navigation, collisions, the map and the mesh builder. */
final class City {
    static final int S=80, WEST=-5, EAST=4, NORTH=-5, SOUTH=5;
    static final int STORE=0, FLATS=1, HOTEL=2, TOWER=3, FACTORY=4, PARK=5, CLUB=6, DEPOT=7;
    static final float SPAWN_X=325.6f, SPAWN_Z=205;
    static final int[] BRIDGES={-4,-1,1,4};
    static final int[][] TAPES={
        {325,120},{356,298},{408,1},{288,-120},{320,-358},{195,-400},
        {40,-242},{50,283},{-35,397},{-86,48},{-120,-364},{-198,-80},
        {-278,120},{-405,363},{-325,-273},{-409,-116},{-202,320},{120,0},
        {235,355},{280,160},{35,80},{-44,-160},{-400,-400},{360,-205}
    };
    static final class Building {
        final float x,z,w,d,h;
        final int type,seed;
        Building(float x,float z,float w,float d,float h,int type,int seed){
            this.x=x;this.z=z;this.w=w;this.d=d;this.h=h;this.type=type;this.seed=seed;
        }
        float left(){return x-w/2;} float right(){return x+w/2;}
        float top(){return z-d/2;} float bottom(){return z+d/2;}
    }
    static final class Block {
        final int i,j;
        final float x,z;
        final List<Building> buildings=new ArrayList<>();
        final int type;
        Block(int i,int j,int type){
            this.i=i;this.j=j;this.type=type;
            x=(i+.5f)*S;z=(j+.5f)*S;
        }
        void add(float dx,float dz,float w,float d,float h,int style,Random r) {
            buildings.add(new Building(x+dx,z+dz,w,d,h,style,r.nextInt(99999)));
        }
    }
    static final class Ramp {
        final float x,z,a;
        Ramp(float x,float z,int dir) {this.x=x;this.z=z;this.a=dir*HALF;}
        float along(float px,float pz) {return (px-x)*sin(a)-(pz-z)*cos(a);}
        float height(float px,float pz){return .23f*(along(px,pz)+5);}
        boolean on(float px,float pz) {
            return Math.abs(along(px,pz))<=5 && Math.abs((px-x)*cos(a)+(pz-z)*sin(a))<=2.85f;
        }
    }
    final Ramp[] ramps={
        new Ramp(324,57,0),new Ramp(275,-324,3),new Ramp(84,-118,0),
        new Ramp(-84,134,2),new Ramp(38,324,1),new Ramp(-316,195,0),
        new Ramp(-395,-273,0),new Ramp(-280,-76,1),new Ramp(235,285,2),
        new Ramp(164,43,0),new Ramp(116,156,3),new Ramp(-124,-236,1)
    };
    final Block[][] blocks=new Block[EAST-WEST][SOUTH-NORTH];
    final List<Block> land=new ArrayList<>();
    final Block beach=new Block(EAST,0,PARK);
    City() {
        for(int row=NORTH;row<SOUTH;row++)if(row%2==0)
            beach.buildings.add(new Building(355,row*80+43,5,5,5.1f,-1,0));
        Random r=new Random(9827);
        for(int i=WEST;i<EAST;i++) for(int j=NORTH;j<SOUTH;j++){
            if(i==-3) continue;
            int type;
            if((i==1 && j==1)||(i==-1 && j==-3)||(i==-4 && j==1)||(i==3 && j==-2)
                    || (i==0 && j==3)) type=PARK;
            else if((i==3&&j==2)||(i==-5&&j==1)||(i==0&&j==-2)||(i==2&&j==-4)) type=DEPOT;
            else if(i<=-4) type=FACTORY;
            else if(i==3) type=(j==0 || j==3)?CLUB:HOTEL;
            else if(i>=-1&&i<=2&&j<1&&j>=-4) type=TOWER;
            else type=r.nextFloat()<.52f?FLATS:STORE;
            Block b=new Block(i,j,type);
            blocks[i-WEST][j-NORTH]=b;land.add(b);
            switch(type){
                case FACTORY -> {
                    b.add(0,-12,51,26,9+r.nextInt(6),type,r);
                    if((i+j)%2==0) b.add(-14,16,24,18,6,STORE,r);
                    // The three shipping containers are modelled separately in the dock mesh.
                    b.buildings.add(new Building(b.x+13,b.z+16,12,13,8.4f,-1,0));
                }
                case TOWER -> {
                    float h=30+r.nextInt(59);
                    if(i==1 && j==-3) h=129;
                    b.add(0,-5,35+r.nextInt(13),35+r.nextInt(9),h,type,r);
                    if(r.nextBoolean()) b.add(0,21,46,10,6,STORE,r);
                }
                case HOTEL,CLUB -> {
                    b.add(-11,0,29,52,type==CLUB?10:17+r.nextInt(16),type,r);
                    b.add(16,-17,18,18,6,STORE,r);
                }
                case FLATS, STORE -> {
                    for(int a=-1;a<=1;a+=2) for(int c=-1;c<=1;c+=2){
                        b.add(15*a,15*c,21+r.nextInt(4),21+r.nextInt(4),
                            type==FLATS?10+r.nextInt(17):5+r.nextInt(6),type,r);
                    }
                }
                case DEPOT -> {
                    b.add(-11,0,27,44,8,DEPOT,r);
                    b.add(16,-17,19,17,5,STORE,r);
                }
                default -> { }
            }
        }
    }
    Ramp ramp(float x,float z) {
        for(Ramp r:ramps)if(Math.abs(r.x-x)<6&&Math.abs(r.z-z)<6&&r.on(x,z))return r;
        return null;
    }
    float surface(float x,float z){
        Ramp r=ramp(x,z);
        return r==null?0:r.height(x,z);
    }
    static boolean bridge(int j) {for(int row:BRIDGES) if(j==row)return true;return false;}
    static int block(float p) {return (int)Math.floor(p/S);}
    static int road(float p) {return Math.round(p/S);}
    static float fromRoad(float p) {return Math.abs(p-road(p)*S);}
    static boolean water(float x,float z) {
        return x < -420 || z < -420 || z>420 || (x>375 && (x>427 || Math.abs(z)>12))
            || (x > -226 && x < -174 && (!bridge(road(z))||fromRoad(z)>11));
    }
    static boolean driveable(int i,int j,int d) {
        if(i<WEST || i>EAST || j<NORTH || j>SOUTH) return false;
        return switch(d&3) {
            case 0 -> j>NORTH;
            case 1 -> i<EAST && (i!=-3 || bridge(j));
            case 2 -> j<SOUTH;
            default -> i>WEST && (i!=-2 || bridge(j));
        };
    }
    static String district(float x,float z) {
        if(x<-200) return z<0?"Ironworks":"West Docks";
        if(x>269) return z<-206?"North Beach":z>112?"Palm Drive":"Vega Pier";
        if(z>220) return "Sunset Keys";
        if(x<-60) return "Old Port";
        if(z<52) return "Glass Heights";
        return "Laguna";
    }
    Block at(int i,int j) {
        if(i==EAST)return beach;
        if(i<WEST||j<NORTH||i>=EAST||j>=SOUTH)return null;
        return blocks[i-WEST][j-NORTH];
    }
    // Return the first fraction along a segment that enters a solid building.
    float trace(float x,float z,float tx,float tz,float pad) {
        float dx=tx-x,dz=tz-z,hit=1f;
        if(Math.abs(dx)<.0001f)dx=.0001f;
        if(Math.abs(dz)<.0001f)dz=.0001f;
        for(int i=block(Math.min(x,tx));i<=block(Math.max(x,tx));i++)
            for(int j=block(Math.min(z,tz));j<=block(Math.max(z,tz));j++){
                Block b=at(i,j);
                if(b==null) continue;
                for(int k=0;k<b.buildings.size();k++){
                    Building p=b.buildings.get(k);
                    float xa=(p.left()-pad-x)/dx,xb=(p.right()+pad-x)/dx;
                    float za=(p.top()-pad-z)/dz,zb=(p.bottom()+pad-z)/dz;
                    float start=Math.max(Math.min(xa,xb),Math.min(za,zb));
                    float end=Math.min(Math.max(xa,xb),Math.max(za,zb));
                    if(end>=0&&start<=end)hit=Math.min(hit,Math.max(0,start));
                }
            }
        return hit;
    }
    boolean free(float x,float z,float radius) {
        return !water(x,z)&&trace(x,z,x,z,radius)==1;
    }
    // Shortest rectilinear route, choosing the best bridge before crossing the channel.
    static final class Route {
        final float[] xs=new float[12], zs=new float[12];
        int count;
        float length;
        void point(float x,float z) {
            if(count>0){
                float d=dist(xs[count-1],zs[count-1],x,z);
                if(d<.1f) return;
                length+=d;
            }
            xs[count]=x;zs[count++]=z;
        }
        void build(float x,float z,float tx,float tz){
            count=0;length=0;
            point(x,z);
            float sx=clamp(road(x),WEST,EAST)*S,sz=clamp(road(z),NORTH,SOUTH)*S;
            float ex=clamp(road(tx),WEST,EAST)*S,ez=clamp(road(tz),NORTH,SOUTH)*S;
            boolean vertical=Math.abs(x-sx)<Math.abs(z-sz);
            boolean endVertical=Math.abs(tx-ex)<Math.abs(tz-ez);
            if(x>-226&&x<-174)vertical=false;
            if(tx>-226&&tx<-174)endVertical=false;
            if(vertical) point(sx,z);else point(x,sz);
            if(vertical&&endVertical&&sx==ex) point(ex,tz);
            else if(!vertical&&!endVertical&&sz==ez&&(bridge(road(sz))||(x<-200)==(tx<-200)))point(tx,ez);
            else if((x<-200)!=(tx<-200)){
                float best=Float.MAX_VALUE, crossing=0;
                for(int row:BRIDGES){
                    float cost=Math.abs(z-row*S)+Math.abs(tz-row*S)+.02f*Math.abs(z-row*S);
                    if(cost<best){best=cost;crossing=row*S;}
                }
                if(!vertical&&sz!=crossing) point(sx,sz);
                if(vertical||sz!=crossing) point(sx,crossing);
                if(endVertical||ez!=crossing) point(ex,crossing);
                if(!endVertical) point(ex,ez);
            } else if(vertical && !endVertical)point(sx,ez);
            else if(!vertical && endVertical)point(ex,sz);
            else if(vertical){
                float cross=clamp(road(z+clamp(tz-z,-40,40)),NORTH,SOUTH)*S;
                point(sx,cross); point(ex,cross);
            } else {
                float cross=clamp(road(x+clamp(tx-x,-40,40)),WEST,EAST)*S;
                point(cross,sz); point(cross,ez);
            }
            if(endVertical) point(ex,tz);else point(tx,ez);
            point(tx,tz);
        }
    }
}
