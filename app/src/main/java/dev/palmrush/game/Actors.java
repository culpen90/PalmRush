package dev.palmrush.game;

import static dev.palmrush.game.Maths.*;

final class Actors {
    static class Body {
        float x,z,y,a,vx,vz,vy;
        Body(float x,float z,float a){this.x=x;this.z=z;this.a=a;}
        float distance(float px,float pz){return dist(x,z,px,pz);}
        float distance(Body other){return distance(other.x,other.z);}
        float speed(){return len(vx,vz);}
    }
    static final class Car extends Body {
        static final int SPORT=0,SEDAN=1,TAXI=2,VAN=3,COP=4,BUGGY=5;
        static final int IDLE=0,TRAFFIC=1,CHASE=2,PLAYER=3,WRECK=4,RACER=5;
        static final String[] NAMES={"Viper GT","Marlin","Yellow cab","Hauler","Interceptor","Rally RS"};
        static final float[] MAX={39,32,32,27,36,35}, POWER={14,11,11,9,14,13};
        final int model;
        int paint,state,dir;
        boolean owned,sliding,nitro,braking,inFlight,stunt;
        float hp=100,speed,steer,cruise,nextX,nextZ,hitTimer,age,air,
                travel,tilt,roll,trail,drift,stuck;
        final City.Route navigation=new City.Route();
        Car(float x,float z,float a,int model,int color,int state) {
            super(x,z,a);this.model=model;paint=color;this.state=state;dir=Math.round(a/HALF)&3;
            cruise=10+Math.abs((int)x%7);hp=model==VAN?140:100;
        }
        void velocity(float speed) {
            this.speed=speed;vx=sin(a)*speed;vz=-cos(a)*speed;
        }
        float headingSpeed(){return vx*sin(a)-vz*cos(a);}
        float halfLength(){return model==VAN?2.44f:2.07f;}
    }
    static final class Person extends Body {
        final int style;
        float stride,life=100,wait,panic,hit,aim,homeX,homeZ;
        int dir;
        boolean rival;
        Person(float x,float z,int style,int dir){
            super(x,z,dir*HALF);this.style=style;this.dir=dir;
            homeX=x;homeZ=z;
        }
    }
    static final class Effect extends Body {
        static final int SPARK=0,SMOKE=1,BEAM=2,TRACK=3,FLAME=4,BURST=5,SPLASH=6;
        int type,color;
        float age,duration,size,ex,ey,ez;
        Effect(){super(0,0,0);}
        void set(int t,float x,float y,float z,int color,float size,float duration){
            this.type=t;this.x=x;this.y=y;this.z=z;this.color=color;this.size=size;this.duration=duration;
            vx=vy=vz=a=age=0;
        }
    }
}
