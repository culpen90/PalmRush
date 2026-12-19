package dev.palmrush.game;

import static dev.palmrush.game.Maths.*;
import static dev.palmrush.game.Actors.*;
import static dev.palmrush.game.Actors.Car.*;
import static dev.palmrush.game.Actors.Effect.*;
import static dev.palmrush.game.City.*;
import static dev.palmrush.game.Game.*;

/** Arcade vehicle physics, moving traffic, pedestrians and patrol directors. */
final class Streets {
    static final int[] COLORS={0xff5842,0x3da4ca,0xffc331,0xeee6d8,0x294075,
        0x70d1bf,0xe44975,0xa486dc,0xffefe1,0x485175};
    final Game g;
    float spawnIn,policeIn;
    Streets(Game game){g=game;}
    int random(int count){return g.rng.nextInt(count);}
    void populate(){
        g.starter=new Car(SPAWN_X,SPAWN_Z-4.45f,0,SPORT,Profile.PAINT[g.profile.paint],IDLE);
        g.starter.owned=true;g.cars.add(g.starter);
        for(int i=WEST;i<=EAST;i++)for(int j=NORTH;j<SOUTH;j++){
            int dir=random(2)*2;
            float x=i*S+cos(dir*HALF)*6.48f,z=j*S+g.random(23,54);
            if(dist(x,z,SPAWN_X,SPAWN_Z)<40 || dist(x,z,-86,202)<11)continue;
            // Leave the first straight open for getting to grips with the pedals.
            if(x>320&&z<SPAWN_Z&&z>-200)x=313.52f;
            if(dist(x,z,314,-186)<10||dist(x,z,314,-230)<10)continue;
            g.cars.add(new Car(x,z,dir*HALF,random(5)==0?BUGGY:random(4),COLORS[random(COLORS.length)],IDLE));
        }
        for(int n=0;n<46;n++) traffic();
        for(int n=0;n<55;n++) pedestrian();
        spawnIn=policeIn=0;
    }
    boolean carAt(float px,float pz,Car except){
        for(int n=0;n<g.cars.size();n++){
            Car c=g.cars.get(n);if(c!=except&&c.distance(px,pz)<2.5f)return true;
        }
        return false;
    }
    // A body slides tangentially on walls. Return the incoming normal speed for damage.
    float move(Body b,float radius,float dt) {
        float ox=b.x,oz=b.z;
        b.x+=b.vx*dt;b.z+=b.vz*dt;
        float impact=0;
        // A sliding impact on the bridge barrier should keep the vehicle on the deck.
        if(b.x>-226&&b.x<-174&&bridge(road(oz))&&fromRoad(oz)<=11&&b.y<1){
            float center=S*road(oz),limit=10.5f-radius;
            if(Math.abs(b.z-center)>limit){
                b.z=center+clamp(b.z-center,-limit,limit);
                impact=Math.abs(b.vz);b.vz*=-.22f;
            }
        }
        Block block=g.city.at(block(b.x),block(b.z));
        if(block!=null){
            for(int i=0;i<block.buildings.size();i++){
                Building p=block.buildings.get(i);
                float lx=p.left()-radius,rx=p.right()+radius,tz=p.top()-radius,bz=p.bottom()+radius;
                if(b.x<=lx||b.x>=rx||b.z<=tz||b.z>=bz)continue;
                if(ox<=lx||ox>=rx || (oz>tz&&oz<bz&&Math.min(b.x-lx,rx-b.x)<Math.min(b.z-tz,bz-b.z))){
                    b.x=ox<p.x?lx:rx;impact=Math.max(impact,Math.abs(b.vx));b.vx*=-.21f;
                }else{
                    b.z=oz<p.z?tz:bz;impact=Math.max(impact,Math.abs(b.vz));b.vz*=-.21f;
                }
            }
        }
        if(b instanceof Person && b.y<.75f) {
            for(int i=0;i<g.cars.size();i++){
                Car c=g.cars.get(i);
                if(c.speed()>4||c.distance(b)>3.4f)continue;
                float t=clamp((b.x-c.x)*sin(c.a)-(b.z-c.z)*cos(c.a),-1.12f,1.12f);
                float dx=b.x-c.x-t*sin(c.a),dz=b.z-c.z+t*cos(c.a),d=len(dx,dz);
                if(d<1.29f&&d>.001f){
                    float px=b.x+dx*(1.29f/d-1),pz=b.z+dz*(1.29f/d-1);
                    if(g.city.free(px,pz,radius*.98f)){b.x=px;b.z=pz;}
                }
            }
        }
        return impact;
    }
    void drive(float dt){
        Car car=g.ride;
        Input input=g.input;
        float v=car.headingSpeed(),abs=Math.abs(v);
        boolean ground=!car.inFlight;
        car.steer=approach(car.steer,input.x,dt*(Math.abs(input.x)<.05f?6:4.8f));
        car.sliding=ground&&input.drift&&abs>6;
        boolean boost=input.boost&&g.juice>.003f&&v>=-1&&!input.brake;
        if(boost&&!car.nitro&&g.juice>.1f)g.audio.play(BOOST);
        car.nitro=boost;
        g.juice=clamp(g.juice+dt*(boost?-.32f/(1+.32f*g.profile.tank):
            input.boost?0:car.sliding?.22f:.061f),0,1);
        car.braking=input.brake||input.drift;
        float limit=MAX[car.model]*(1+.08f*g.profile.engine);
        float acceleration=POWER[car.model]*(1+.12f*g.profile.engine);
        float grip=car.sliding?2.8f:9;
        float throttle=input.brake?v>0?-26:-9:input.gas||boost?v<-1?23:acceleration:0;
        if(ground){
            if(boost)throttle+=18;
            v+=throttle*dt;
            v=approach(v,0,dt*(input.drift?9:throttle==0?5.4f:1.5f));
            float max=limit*(boost?1.42f:1);
            if(v>max)v=approach(Math.max(max,car.headingSpeed()),max,dt*26);
            if(v<-12)v=-12;
            if(car.x>340&&Math.abs(car.z)>12)v=approach(v,0,dt*6);
            float rate=mix(2.15f,1.16f,clamp(abs/40,0,1))*(car.sliding?1.55f:1);
            float sideways=(car.vx*cos(car.a)+car.vz*sin(car.a))*(1-grip*dt);
            float yawStep=car.steer*rate*clamp(v/4.6f,-1,1)*dt;
            car.a=wrap(car.a+yawStep);
            sideways-=yawStep*v;
            car.vx=sin(car.a)*v+cos(car.a)*sideways;
            car.vz=-cos(car.a)*v+sin(car.a)*sideways;
            car.roll=mix(car.roll,-.065f*car.steer*clamp(v/12,-1,1),dt*9);
            car.tilt=mix(car.tilt,clamp(throttle*.0025f,-.063f,.05f),dt*6);
            Ramp ramp=g.city.ramp(car.x,car.z);
            if(ramp!=null){
                float level=ramp.height(car.x,car.z);
                car.y=approach(car.y,level,dt*14);
                float alignment=cos(car.a-ramp.a);
                car.tilt=approach(car.tilt,.225f*alignment,dt*2.8f);
                car.roll=approach(car.roll,-.225f*sin(ramp.a-car.a),dt*2.8f);
                if(v>=12.4f&&alignment>.73f&&ramp.along(car.x,car.z)>=3.7f){
                    car.inFlight=car.stunt=true;
                    car.vy=7+abs*.18f;car.tilt=.27f;car.air=0;
                    if(ramp==g.city.ramps[0])g.rampTime=4;
                    g.audio.play(JUMP);
                }
            }else if(car.y>.04f){
                car.inFlight=true;car.stunt=false;car.air=0;car.vy=0;
            }else car.y=0;
            if((car.sliding&&Math.abs(car.steer)>.35f)||input.brake&&v>12){
                car.drift+=dt;car.trail-=dt;
                if(car.trail<=0){
                    car.trail=.035f;
                    for(int side=-1;side<=1;side+=2){
                        float x=car.x-sin(car.a)*1.38f+cos(car.a)*side*.88f;
                        float z=car.z+cos(car.a)*1.38f+sin(car.a)*side*.88f;
                        Effect track=g.fx(TRACK,x,.035f,z,0x302d44,.18f,3);track.a=car.a;
                        Effect e=g.fx(SMOKE,x,.27f,z,0xc6bcc2,.46f,.54f);
                        e.vy=1;e.vx=g.random(-1,1);
                    }
                }
            }else{
                if(car.drift>.65f)g.bonus("Drift",(int)(car.drift*48));
                car.drift=0;
            }
        }else{
            car.air+=dt;car.vy-=dt*21;car.y+=dt*car.vy;
            car.tilt=approach(car.tilt,-.2f,dt*.52f);car.roll*=.94f;
            if(car.vy<0&&car.y<=g.city.surface(car.x,car.z)){
                car.inFlight=false;car.y=g.city.surface(car.x,car.z);car.vy=0;car.tilt=-.099f;
                if(car.air>.28f){g.shake=.44f;g.audio.play(SLAM);}
                if(car.stunt){
                    if(g.arcade.kind==Arcade.STUNT)g.arcade.score+=250;
                    g.profile.stunts++;g.bonus("Air time",(int)(car.air*135));
                    g.burst(car.x,.17f,car.z,0xffac4c,12,SPARK);car.stunt=false;
                }
            }
        }
        g.rampTime-=dt;
        float hit=move(car,1.48f,dt);
        car.speed=car.headingSpeed();
        if(hit>5)impact(car,hit);
        if(water(car.x,car.z)&&car.y<=0)g.fail("Overboard");
        if(g.manualLook<=0){
            g.yaw=turn(g.yaw,car.a,dt*(abs>1?6:3));
            g.pitch=approach(g.pitch,0,dt*.57f);
        }
        int km=(int)(car.speed()*3.6f);
        if(km>g.profile.record)g.profile.record=km;
    }
    void impact(Car c,float speed){
        if(c.hitTimer>0)return;
        c.hitTimer=.53f;
        g.shake=clamp(speed/28,.16f,.8f);g.audio.play(CRASH);
        g.burst(c.x+sin(c.a)*1.7f,.64f,c.z-cos(c.a)*1.7f,0xffc263,13,SPARK);
        if(c==g.ride&&speed>9)g.damage((speed-8)*.62f);
    }
    void traffic(){
        int i=(int)clamp(road(g.x())+random(7)-3,WEST,EAST);
        int j=(int)clamp(road(g.z())+random(7)-3,NORTH,SOUTH);
        int dir=random(4);
        if(!driveable(i,j,dir))return;
        float a=dir*HALF,d=g.random(11,69);
        float px=i*S+sin(a)*d+cos(a)*3.25f,pz=j*S-cos(a)*d+sin(a)*3.25f;
        if(dist(px,pz,g.x(),g.z())<34||carAt(px,pz,null))return;
        int type=random(5);if(type==COP)type=BUGGY;
        Car c=new Car(px,pz,a,type,COLORS[random(COLORS.length)],TRAFFIC);
        c.nextX=i*S+Math.round(sin(a))*S;c.nextZ=j*S-Math.round(cos(a))*S;
        c.velocity(c.cruise);g.cars.add(c);
    }
    void pedestrian(){
        int dir=random(4);
        float a=dir*HALF;
        int i=(int)clamp(road(g.x())+random(5)-2,WEST,EAST);
        int j=(int)clamp(road(g.z())+random(5)-2,NORTH,SOUTH);
        if(!driveable(i,j,dir))return;
        float d=g.random(7,76),offset=g.random(9.2f,11.1f)*(random(2)==0?1:-1);
        float px=i*S+sin(a)*d+cos(a)*offset,pz=j*S-cos(a)*d+sin(a)*offset;
        if(dist(px,pz,g.x(),g.z())<7||!g.city.free(px,pz,.6f))return;
        g.crowd.add(new Person(px,pz,1+random(6),dir));
    }
    void cruise(Car c,float dt){
        float da=c.dir*HALF;
        float remaining=(c.nextX-c.x)*sin(da)-(c.nextZ-c.z)*cos(da);
        if(remaining<2){
            int i=road(c.nextX),j=road(c.nextZ);
            int next=c.dir;
            if(!driveable(i,j,next)||random(10)<4){
                int turn=random(2)==1?1:-1;
                next=(c.dir+turn)&3;
                if(!driveable(i,j,next))next=(c.dir-turn)&3;
                if(!driveable(i,j,next))next=(c.dir+2)&3;
            }
            c.dir=next;da=next*HALF;
            c.nextX+=Math.round(sin(da))*S;c.nextZ-=Math.round(cos(da))*S;
        }
        float offset=(c.nextX-c.x)*cos(da)+(c.nextZ-c.z)*sin(da)+3.25f;
        c.a=turn(c.a,da+clamp(offset*.13f,-.51f,.51f),dt*7);
        float target=c.cruise;
        for(int i=0;i<g.cars.size();i++){
            Car b=g.cars.get(i);
            if(b==c||b.distance(c)>10)continue;
            float ahead=(b.x-c.x)*sin(c.a)-(b.z-c.z)*cos(c.a);
            float side=(b.x-c.x)*cos(c.a)+(b.z-c.z)*sin(c.a);
            if(ahead>1&&Math.abs(side)<1.94f){target=0;break;}
        }
        if(!g.driving()&&c.distance(g.player)<7)target=0;
        c.velocity(approach(c.speed,target,dt*(target==0?18:5)));
        if(c.speed<.5f)c.stuck+=dt;else c.stuck=0;
        c.braking=target==0;
        move(c,1.25f,dt);
    }
    void sendPatrol(){
        float a=g.driving()?g.ride.a:g.yaw;
        for(int i=0;i<16;i++){
            float side=i<6?(g.rng.nextBoolean()?-1:1):g.random(-1,1);
            float angle=a+((g.stars>=3&&i<2)?0:PI)+side*g.random(.15f,1.3f);
            float px=g.x()+sin(angle)*g.random(48,85),pz=g.z()-cos(angle)*g.random(48,85);
            if(fromRoad(px)<fromRoad(pz))px=road(px)*S+3.2f;
            else pz=road(pz)*S-3.2f;
            if(water(px,pz)||carAt(px,pz,null)||dist(px,pz,g.x(),g.z())<35)continue;
            Car c=new Car(px,pz,angle(g.x()-px,g.z()-pz),COP,0xf1f6fa,CHASE);
            c.velocity(12);g.cars.add(c);return;
        }
    }
    void chase(Car c,float dt){
        Body player=g.driving()?g.ride:g.player;
        float dist=player.distance(c),tx=player.x+player.vx*.41f,tz=player.z+player.vz*.41f;
        if(g.city.trace(c.x,c.z,tx,tz,1.8f)<1||((c.x<-200)!=(tx<-200)&&!bridge(road(c.z)))){
            City.Route route=c.navigation;
            route.build(c.x,c.z,tx,tz);
            for(int i=1;i<route.count;i++){
                if(dist(route.xs[i],route.zs[i],c.x,c.z)>7){
                    tx=route.xs[i];tz=route.zs[i];break;
                }
            }
        }
        float desired=angle(tx-c.x,tz-c.z);
        float delta=wrap(desired-c.a);
        c.a=wrap(c.a+clamp(delta,-dt*2.8f,dt*2.8f));
        float speed=(dist<9?10:19+g.stars*2.8f)*(1-.79f*clamp(Math.abs(delta)/1.3f,0,1));
        // Close the gap, then box in a stationary suspect rather than towing them down the road.
        if(dist<10&&player.speed()<6)speed=Math.min(speed,Math.max(0,(dist-(g.driving()?4.31f:2.3f))*2.1f));
        if(dist<6&&player.speed()<6)c.speed=Math.min(c.speed,speed);
        c.velocity(approach(c.speed,speed,dt*15));
        float x=c.x,z=c.z;
        if(move(c,1.37f,dt)>0)c.speed*=.45f;
        if(water(c.x,c.z)){c.x=x;c.z=z;c.stuck+=dt*2;}
        if(distantStall(dist,c,x,z,dt))c.stuck+=dt;else c.stuck=0;
    }
    private boolean distantStall(float distance,Car c,float x,float z,float dt){
        return distance>6&&c.distance(x,z)<dt*1.6f;
    }
    void collisions(Car other) {
        if(other==g.ride||other.state==RACER||other.y>1.4f||Math.abs(other.y-g.height())>1.45f)return;
        if(!g.driving()){
            float d=other.distance(g.player);
            if(d<1.68f&&other.speed()>5&&g.invulnerable<=0){
                g.damage(13);g.invulnerable=1;other.velocity(0);g.audio.play(CRASH);
            }
            return;
        }
        Car player=g.ride;
        if(other.distance(player)>5.2f)return;
        // Capsule approximation with two circles per car. Resolve the deepest contact once.
        float dx=0,dz=0,nearest=2.04f;
        for(int a=-1;a<=1;a+=2)for(int b=-1;b<=1;b+=2){
            float x=player.x+sin(player.a)*a-other.x-sin(other.a)*b;
            float z=player.z-cos(player.a)*a-other.z+cos(other.a)*b;
            float d=len(x,z);
            if(d<nearest&&d>.0001f){nearest=d;dx=x/d;dz=z/d;}
        }
        if(nearest>=2.04f)return;
        float coming=(other.vx-player.vx)*dx+(other.vz-player.vz)*dz;
        float push=(2.045f-nearest)*.5f;
        if(g.city.free(player.x+dx*push,player.z+dz*push,1.43f)){
            player.x+=dx*push;player.z+=dz*push;
        }
        if(g.city.free(other.x-dx*push,other.z-dz*push,1.25f)){
            other.x-=dx*push;other.z-=dz*push;
        }
        if(coming>0){
            player.vx+=dx*coming*.58f;player.vz+=dz*coming*.58f;
            other.vx-=dx*coming*.53f;other.vz-=dz*coming*.53f;
            if(coming>5&&player.hitTimer<=0){
                impact(player,coming);
                other.hp-=coming*1.33f;
                if(other.state!=WRECK){
                    if(other.state==CHASE&&coming>12||coming>20&&g.job!=0)g.crime(1,false);
                    if(other.hp<=0)g.wreck(other);
                    else if(other.state==TRAFFIC&&coming>12)other.state=IDLE;
                }
            }
        }
    }
    void update(float dt){
        spawnIn-=dt;policeIn-=dt;
        int traffic=0,patrols=0;
        float near=Float.MAX_VALUE;
        for(int i=g.cars.size()-1;i>=0;i--){
            Car c=g.cars.get(i);c.hitTimer-=dt;c.age+=dt;
            float d=c.distance(g.x(),g.z());
            if(c.state==IDLE&&c!=g.starter&&c!=g.getaway&&c!=g.van&&c.owned&&d>265&&c.age>45){
                g.cars.remove(i);continue;
            }
            if(c.state==TRAFFIC||c.state==CHASE){
                if(d>(c.state==TRAFFIC?242:165)||c.stuck>5||water(c.x,c.z)){
                    g.cars.remove(i);continue;
                }
                if(c.state==TRAFFIC){cruise(c,dt);traffic++;}
                else{
                    patrols++;chase(c,dt);
                    if(d<near && g.city.trace(c.x,c.z,g.x(),g.z(),0)==1)near=d;
                }
            }else if(c.state==IDLE&&c.speed()>.08f){
                c.vx*=1-3*dt;c.vz*=1-3*dt;move(c,1.37f,dt);
            }else if(c.state==WRECK&&c.age>9){g.cars.remove(i);continue;}
            if(d>90&&c.state!=PLAYER)continue;
            if(c.state!=PLAYER){
                Ramp r=g.city.ramp(c.x,c.z);
                c.y=approach(c.y,r==null?0:r.height(c.x,c.z),dt*10);
                c.tilt=approach(c.tilt,r==null?0:.225f*cos(r.a-c.a),dt*2.4f);
            }
            c.travel+=dt*c.headingSpeed();collisions(c);
            if(c.hp<34&&g.rng.nextFloat()<dt*13){
                Effect smoke=g.fx(SMOKE,c.x+sin(c.a),1.14f,c.z-cos(c.a),0x55475a,.7f,1.2f);
                smoke.vy=2;smoke.vx=g.random(-1,1);
            }
        }
        for(int i=g.crowd.size()-1;i>=0;i--){
            Person p=g.crowd.get(i);
            float d=p.distance(g.x(),g.z());
            if(d>174||water(p.x,p.z)){g.crowd.remove(i);continue;}
            p.wait-=dt;p.panic-=dt;
            if(d<13&&(g.input.fire||g.driving()&&g.speed()>7)){
                p.panic=1.7f;p.a=angle(p.x-g.x(),p.z-g.z());
                if(d<2&&g.driving()&&g.speed()>7){
                    g.crime(1,false);g.crowd.remove(i);g.audio.play(SLAM);continue;
                }
            }
            if(p.wait<=0&&p.panic<=0){
                if(fromRoad(p.x)<4||fromRoad(p.z)<4){
                    p.wait=g.random(4,10);
                    if(random(3)==0)p.dir=(p.dir+(random(2)==0?1:3))&3;
                }
                if(Math.abs(p.z)>406||p.x>332||p.x<-406)p.dir=(p.dir+2)&3;
            }
            if(p.panic<=0)p.a=turn(p.a,p.dir*HALF,dt*4);
            float speed=p.panic>0?5.8f:1.2f+p.style*.1f;
            p.vx=sin(p.a)*speed;p.vz=-cos(p.a)*speed;
            p.stride+=speed*dt*2.84f;
            if(move(p,.37f,dt)>.1f)p.dir=(p.dir+1)&3;
        }
        if(spawnIn<=0){
            if(traffic<32)for(int i=0;i<6;i++)traffic();
            if(g.crowd.size()<40)for(int i=0;i<8;i++)pedestrian();
            spawnIn=.47f;
        }
        if(g.stars>0){
            if(patrols<g.stars+1&&policeIn<=0&&g.escape<1.5f){
                sendPatrol();policeIn=1.65f;
            }
            g.siren=clamp(1-near/88,0,1);
            g.heatDelay-=dt;
            if(g.heatDelay<=0){
                if(near>31+g.stars*2||g.speed()>26&&near>19)g.escape+=dt;
                else g.escape=Math.max(0,g.escape-dt*1.5f);
                if(g.escape>6+g.stars)g.clearHeat(true);
            }
            boolean stationary=g.speed()<3.3f||(g.driving()&&!g.input.gas&&!g.input.brake&&g.speed()<13);
            if(near<(g.driving()?5.6f:4)&&stationary)g.arrest+=dt;
            else g.arrest=Math.max(0,g.arrest-dt*1.7f);
            if(g.arrest>3)g.fail("Busted");
        }
    }
}
