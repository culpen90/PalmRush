package dev.palmrush.game;

import static dev.palmrush.game.Maths.*;
import static dev.palmrush.game.Mesh.*;
import static dev.palmrush.game.City.*;

/** The helicopter follows the street line and sweeps for slow cars during high-heat pursuits. */
final class AirPatrol extends Actors.Body {
    float beamX,beamZ,age,light;
    boolean spotted;
    AirPatrol(){super(0,0,0);}
    void clear(){age=light=0;spotted=false;}
    void update(Game g,float dt){
        if(g.stars<3){clear();return;}
        float direction=g.driving()?g.ride.a:g.yaw;
        float dx=sin(direction),dz=-cos(direction);
        float side=sin(age*.43f);
        float targetX=g.x()+dx*64-dz*side*6;
        float targetZ=g.z()+dz*64+dx*side*6;
        if(fromRoad(targetX)<fromRoad(targetZ))targetX=mix(targetX,road(targetX)*S,.63f);
        else targetZ=mix(targetZ,road(targetZ)*S,.63f);
        if(age==0){
            x=targetX;z=targetZ;y=16;
            beamX=g.x()+dx*46;beamZ=g.z()+dz*46;
        }
        age+=dt;light=clamp(age*.6f,0,1);
        float distance=dist(x,z,targetX,targetZ);
        float blend=Math.min(dt*2.8f,dt*58/Math.max(distance,.01f));
        x=mix(x,targetX,blend);z=mix(z,targetZ,blend);
        float altitude=12.8f+1.63f*sin(age*1.3f);
        Block b=g.city.at(block(x),block(z));
        if(b!=null)for(Building p:b.buildings)
            if(x>p.left()-4&&x<p.right()+4&&z>p.top()-4&&z<p.bottom()+4)altitude=Math.max(altitude,p.h+5);
        y=approach(y,altitude,dt*(altitude>y?24:10));
        a=angle(g.x()-x,g.z()-z);
        float ahead=14+16*cos(age*1.17f),across=10*sin(age*1.58f);
        beamX=mix(beamX,g.x()+dx*ahead-dz*across,dt*3.7f);
        beamZ=mix(beamZ,g.z()+dz*ahead+dx*across,dt*3.7f);
        spotted=dist(beamX,beamZ,g.x(),g.z())<7&&g.speed()<17&&g.city.trace(x,z,g.x(),g.z(),0)==1;
        if(spotted)g.escape=Math.max(0,g.escape-dt*2);
    }
    void draw(Mesh m,float now){
        if(age==0)return;
        final int body=0x283451,white=0xf7e9cc;
        m.origin(x,y,z,a);
        m.frustum(0,-1,0,2.09f,5,0,.29f,0,2.6f,6.2f,white,PAINT);
        m.frustum(0,.3f,0,2.6f,6.2f,0,1.32f,.4f,2.22f,4.1f,0x264767,GLASS);
        m.box(0,1.43f,.4f,2.2f,.32f,4,body);
        m.box(0,1.78f,.44f,1.52f,.58f,2.67f,body);
        m.tube(0,0,2,0,.83f,9,.91f,.26f,8,body,MATTE);
        m.tri(0,.52f,8,0,3.18f,9,0,.87f,9.5f,0xdd3a4b,MATTE);
        m.box(0,.86f,7.6f,4,.12f,.73f,white);
        m.pole(0,1.9f,.23f,0,2.53f,.23f,.14f,body);
        m.box(0,-1,-2,.53f,.44f,.69f,0xfffac7,LIGHT);
        m.box(0,1.59f,-1.67f,1.53f,.21f,.44f,0xff294c,FLASH);
        m.box(0,.03f,0,2.69f,.31f,5.8f,body);
        for(int i=-1;i<=1;i+=2){
            m.pole(i*.76f,-.9f,-1.4f,i*1.34f,-1.69f,-1.4f,.09f,body);
            m.pole(i*.76f,-.9f,1.41f,i*1.34f,-1.69f,1.41f,.09f,body);
            m.pole(i*1.34f,-1.69f,-2.21f,i*1.34f,-1.69f,2.5f,.1f,body);
            m.box(i*1.34f,.48f,0,.12f,1.49f,.14f,body);
            m.box(i*1.32f,.32f,-1.5f,.15f,.19f,.69f,i==1?0xff3252:0x296aff,FLASH);
        }
        m.origin(x,y+2.5f,z,now*28);
        m.box(0,0,0,16,.074f,.31f,body);m.box(0,0,0,.31f,.072f,16,body);
    }
    void cone(Mesh m){
        if(age==0)return;
        m.origin(0,0,0,0);
        float x0=x+2*sin(a),z0=z-2*cos(a);
        for(int i=0;i<16;i++){
            float r=TAU*i/16,s=TAU*(i+1)/16;
            m.tri(beamX+7*sin(r),.09f,beamZ+7*cos(r),beamX+7*sin(s),.09f,beamZ+7*cos(s),
                    x0,y-1,z0,0xfaf7db,GLOW);
        }
        m.flat(beamX,.088f,beamZ,14,14,0xfff4ad,SPOT);
    }
}
