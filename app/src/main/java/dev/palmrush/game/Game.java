package dev.palmrush.game;

import static dev.palmrush.game.Maths.*;
import static dev.palmrush.game.Actors.*;
import static dev.palmrush.game.Actors.Car.*;
import static dev.palmrush.game.Actors.Effect.*;
import static dev.palmrush.game.City.*;
import static dev.palmrush.game.Contracts.*;
import static dev.palmrush.game.Contracts.Task.*;

import java.util.ArrayList;
import java.util.Random;

/** Fixed-step game rules. This class and the world simulation are independent of Android and GL. */
final class Game {
    enum Screen { TITLE, PLAY, PAUSE, MAP, JOBS, SHOP, OPTIONS, HELP, ARCADE, WON, FAILED }
    static final int CLICK=0, START=1, DOOR=2, CRASH=3, SHOT=4, BOOM=5, COIN=6, ALERT=7,
        SUCCESS=8, FAIL=9, BOOST=10, JUMP=11, TICK=12, HIT=13, SLAM=14;
    interface Sound {void play(int id);}
    Sound audio=id->{};
    final City city=new City();
    final Profile profile;
    final Random rng=new Random(46671);
    final Streets streets=new Streets(this);
    final Arcade arcade=new Arcade(this);
    final AirPatrol helicopter=new AirPatrol();
    final Person player=new Person(SPAWN_X,SPAWN_Z,0,0);
    final Input input=new Input();
    final ArrayList<Car> cars=new ArrayList<>();
    final ArrayList<Person> crowd=new ArrayList<>(),rivals=new ArrayList<>();
    final ArrayList<Body> crates=new ArrayList<>();
    final Effect[] effects=new Effect[320];
    final Route route=new Route();
    Screen screen=Screen.TITLE;
    Car ride,starter,van,getaway;
    Body focus;
    int job=-1,stage,stars,effectHead,paid,currentLap,activeTape=-1;
    float time,clock,yaw,pitch,manualLook,shake,hurt,cooldown,invulnerable,health=100,juice=1,
        noticeFor,heatDelay,escape,crimes,arrest,siren,gunTimer,hitMark,checkpointTime,
        timer,jobTime,destinationX,destinationZ,destinationDist,wayX,wayZ,awardTime,
        closestTape,rampTime,damageTimer;
    String notice="",reason="",award="";
    boolean destination,waypoint,newBest;
    Game(Profile profile) {
        this.profile=profile;
        for(int i=0;i<effects.length;i++)effects[i]=new Effect();
        streets.populate();
    }
    float x(){return ride==null?player.x:ride.x;}
    float z(){return ride==null?player.z:ride.z;}
    float height(){return ride==null?player.y:ride.y;}
    float speed(){return ride==null?player.speed():ride.speed();}
    boolean driving(){return ride!=null;}
    Step step(){return job<0?null:ALL[job].steps()[stage];}
    Task task(){return job<0?null:step().task();}
    int nextJob(){return profile.completed>=ALL.length?-1:profile.completed;}
    float random(float low,float high){return mix(low,high,rng.nextFloat());}
    void message(String s,float secs){notice=s;noticeFor=secs;}
    void mode(Screen s){
        if((s==Screen.ARCADE||s==Screen.JOBS)&&(screen==Screen.WON||screen==Screen.FAILED)){
            // Leaving results ends this run. Back from a selector must never repay the finish.
            if(screen==Screen.FAILED)respawn();
            clearMission();job=-1;updateRoute();
        }
        screen=s;input.clear();manualLook=0;
        if(ride!=null){ride.nitro=false;ride.sliding=false;}
    }
    void play(){
        if(screen==Screen.TITLE) {
            startJob(nextJob());audio.play(START);
        } else mode(Screen.PLAY);
    }
    void pause(){ if(screen==Screen.PLAY)mode(Screen.PAUSE); }
    void back(){
        switch(screen){
            case PLAY -> pause();
            case PAUSE -> mode(Screen.PLAY);
            case MAP,JOBS,SHOP,OPTIONS,HELP,ARCADE -> mode(Screen.PAUSE);
            case WON -> {if(arcade.active())mode(Screen.ARCADE);else startJob(nextJob());}
            case FAILED -> retry();
            default -> { }
        }
    }
    void startJob(int index) {
        if(index<-1||index>=ALL.length||index>profile.completed)return;
        clearMission();
        job=index;stage=0;timer=jobTime=0;paid=0;newBest=false;
        mode(Screen.PLAY);
        if(job>=0) {
            setupStep();
            if(task()==RIDE&&ride!=null) advance();
            message(ALL[index].client()+"   /   "+ALL[index].hook(),4);
        } else message("Free roam   /   Find tapes, land jumps or start a job",4);
        updateRoute();
    }
    void clearMission(){
        arcade.reset();
        waypoint=false;rivals.clear();crates.clear();focus=null;
        if(van!=null&&van!=ride) cars.remove(van);
        if(getaway!=null&&!getaway.owned)cars.remove(getaway);
        getaway=van=null;timer=0;
    }
    void setupStep(){
        Step s=step();
        switch(task()){
            case FOOT -> {
                if(s.param()>0)stageGetaway(s);
            }
            case FIGHT -> {
                for(int i=0;i<s.param();i++){
                    float a=i*TAU/s.param();
                    float px=s.x()+sin(a)*7,pz=s.z()+cos(a)*7;
                    if(!city.free(px,pz,.5f)){px=s.x()-4;pz=s.z()+i-2;}
                    Person m=new Person(px,pz,7,i&3);
                    m.life=70;m.rival=true;m.wait=1+i*.23f;rivals.add(m);
                }
            }
            case SMASH -> {
                for(int i=0;i<s.param();i++)crates.add(new Body(s.x()+3,s.z()+(i-1)*7,0));
            }
            case VAN -> {
                van=new Car(s.x(),s.z(),PI,Car.VAN,0xffbf21,IDLE);
                cars.add(van);
            }
            case RACE -> { if(timer==0)timer=ALL[job].seconds(); }
            case AIR -> rampTime=0;
            default -> {}
        }
    }
    private void stageGetaway(Step s){
        boolean vertical=fromRoad(s.x())<fromRoad(s.z());
        float x=s.x(),z=s.z(),a=0;
        if(vertical)x=road(x)*S+(x<road(x)*S?-5.8f:5.8f);
        else{z=road(z)*S+(z<road(z)*S?-5.8f:5.8f);a=HALF;}
        if(stage+1<ALL[job].steps().length){
            Step next=ALL[job].steps()[stage+1];
            if(next.task()==DRIVE&&((vertical&&next.z()>z)||(!vertical&&next.x()<x)))a+=PI;
        }
        for(int offset:new int[]{0,-2,2,-4,4}){
            float px=x+(vertical?0:offset),pz=z+(vertical?offset:0);
            if(!streets.carAt(px,pz,null)&&city.free(px,pz,1.7f)){
                getaway=new Car(px,pz,a,BUGGY,0xf85284,IDLE);cars.add(getaway);break;
            }
        }
    }
    boolean callCoupe(){
        if(ride!=null)return false;
        for(int i=0;i<12;i++){
            float a=yaw+(i%2==0?1:-1)*((i+1)/2)*TAU/12;
            float px=x()+sin(a)*4.25f,pz=z()-cos(a)*4.25f;
            if(!city.free(px,pz,2.2f)||streets.carAt(px,pz,starter)||city.ramp(px,pz)!=null||
                    city.trace(x(),z(),px,pz,.2f)<1)continue;
            if(starter!=van)cars.remove(starter);
            Car body=new Car(px,pz,yaw,SPORT,Profile.PAINT[profile.paint],IDLE);
            body.owned=true;
            if(starter.state!=WRECK)body.hp=Math.min(100,starter.hp);
            starter=body;cars.add(body);updateRoute();return true;
        }
        return false;
    }
    void advance(){
        Step old=step();
        if(old.task()==FOOT||old.task()==PICKUP) {
            if(old.param()>0) {
                crime(old.param(),true);
                if(old.task()==FOOT&&getaway!=null&&getaway.state==IDLE){
                    streets.policeIn=Math.max(streets.policeIn,1.9f);
                    message("Grab the pink getaway car",3);
                }
            }
        }
        if(stage+1<ALL[job].steps().length){
            stage++;
            audio.play(TICK);checkpointTime=.8f;
            setupStep();
            if(task()==ESCAPE && stars==0) advance();
        }else{
            Job j=ALL[job];
            paid=j.pay();
            if(j.seconds()>0){
                currentLap=Math.round((j.seconds()-timer)*100);
                newBest=profile.best[job]<=0||profile.best[job]>currentLap;
                if(newBest)profile.best[job]=Math.max(1,currentLap);
                paid+=(int)timer*10;
            }
            profile.completed=Math.max(profile.completed,job+1);
            profile.wins++;profile.cash+=paid;profile.save();timer=0;
            // Finish on the delivery marker, ready for the next job, even after a high-speed finish.
            if(ride!=null){ride.velocity(0);ride.steer=ride.roll=ride.tilt=0;}
            if(stars>0)clearHeat(false);
            mode(Screen.WON);audio.play(SUCCESS);
        }
    }
    void retry(){
        if(arcade.active()){arcade.begin(arcade.kind);return;}
        int id=job;
        respawn();
        startJob(id);
    }
    void respawn(){
        clearMission();clearHeat(false);
        cars.clear();crowd.clear();ride=null;
        player.x=SPAWN_X;player.z=SPAWN_Z;player.y=player.a=player.vx=player.vz=player.vy=0;
        manualLook=pitch=yaw=hurt=shake=0;health=100;juice=1;invulnerable=2;
        gunTimer=hitMark=rampTime=awardTime=0;
        for(Effect e:effects)e.duration=0;
        streets.populate();
    }
    void fail(String why){
        if(screen!=Screen.PLAY)return;
        reason=why;mode(Screen.FAILED);audio.play(FAIL);
    }
    void updateJob(float dt){
        if(job<0)return;
        jobTime+=dt;
        if(timer>0) {
            timer-=dt;
            if(timer<=0){fail("Time ran out");return;}
        }
        if(van!=null&&van.state==WRECK){fail("The van was destroyed");return;}
        Step s=step();
        float distance=dist(x(),z(),s.x(),s.z());
        boolean done=switch(task()){
            case RIDE -> driving();
            case DRIVE,RACE -> driving()&&distance<10.5f;
            case PICKUP -> ride==van&&distance<10;
            case FOOT -> !driving()&&distance<4.6f;
            case ESCAPE -> stars==0;
            case FIGHT -> rivals.isEmpty();
            case VAN -> ride==van;
            case SMASH -> crates.isEmpty();
            case AIR -> rampTime>0&&driving()&&ride.y<=.01f;
        };
        if(done)advance();
        else if(noticeFor<=0){
            if(task()==FOOT&&driving()&&distance<12)message("Stop and tap the door to get out",2);
            if(task()==FIGHT&&distance<36) message(driving()?"Ram the crew or get out and fire":"Hold fire to target the crew",2.6f);
            if(task()==SMASH&&distance<32)message("Drive through the red crates",2);
            if(task()==AIR&&distance<27&&rampTime<=0)message("Hit the stripes at 45 km/h or faster",2);
            if(task()==PICKUP&&ride!=van)message("Get back in the gold van",2);
        }
    }
    void updateRoute() {
        destination=waypoint || arcade.routed() || (job>=0&&task()!=ESCAPE);
        if(!destination){route.count=0;return;}
        if(waypoint){destinationX=wayX;destinationZ=wayZ;}
        else if(arcade.routed()){destinationX=arcade.goal()[0];destinationZ=arcade.goal()[1];}
        else {
            destinationX=step().x();destinationZ=step().z();
            Body target=null;
            if(task()==RIDE)target=starter.state!=WRECK?starter:nearestCar(10000);
            if(task()==Task.VAN||(task()==PICKUP&&ride!=van))target=van;
            if(task()==SMASH&&!crates.isEmpty())target=crates.get(0);
            if(task()==FIGHT&&!rivals.isEmpty())target=rivals.get(0);
            if(target!=null){destinationX=target.x;destinationZ=target.z;}
        }
        destinationDist=dist(x(),z(),destinationX,destinationZ);
        if(waypoint&&destinationDist<8){waypoint=false;message("Waypoint reached",2);audio.play(TICK);updateRoute();return;}
        if(destinationDist<45&&city.trace(x(),z(),destinationX,destinationZ,0)==1){
            route.count=0;route.length=0;route.point(x(),z());route.point(destinationX,destinationZ);
        } else route.build(x(),z(),destinationX,destinationZ);
    }
    /** Signed turn on the next real corner. Ignore the short connectors from the curb. */
    float turnIn,turnBy;
    void directions(){
        turnIn=turnBy=0;
        if(!destination||ride==null)return;
        float current=ride.a;
        for(int i=1;i<route.count;i++){
            float dx=route.xs[i]-route.xs[i-1],dz=route.zs[i]-route.zs[i-1];
            float length=len(dx,dz);
            if(length<11)continue;
            float heading=angle(dx,dz);
            float change=wrap(heading-current);
            if(Math.abs(change)>.76f){turnBy=change;return;}
            current=heading;
            turnIn+=length;
        }
        if(waypoint)return;
        int[] gate=arcade.afterGate();
        if(gate!=null){
            turnBy=wrap(angle(gate[0]-destinationX,gate[1]-destinationZ)-current);
        }else if(job>=0&&stage+1<ALL[job].steps().length){
            Step next=ALL[job].steps()[stage+1];
            if(next.task()==RACE||next.task()==DRIVE){
                float dx=next.x()-destinationX,dz=next.z()-destinationZ;
                if(Math.min(Math.abs(dx),Math.abs(dz))<15)turnBy=wrap(angle(dx,dz)-current);
            }
        }
    }
    void setWaypoint(float px,float pz){
        if(waypoint&&dist(wayX,wayZ,px,pz)<24){waypoint=false;updateRoute();return;}
        wayX=clamp(px,WEST*S,EAST*S);wayZ=clamp(pz,NORTH*S,SOUTH*S);
        if(fromRoad(wayX)<fromRoad(wayZ))wayX=road(wayX)*S;
        else wayZ=road(wayZ)*S;
        if(water(wayX,wayZ))wayX=road(wayX)*S;
        waypoint=true;updateRoute();audio.play(TICK);
    }
    void crime(int heat,boolean set){
        int old=stars;
        crimes+=.4f;
        if(set)stars=Math.max(stars,heat);
        else if(stars==0||crimes>=1){stars=Math.min(5,stars+heat);crimes=0;}
        heatDelay=4.5f;escape=0;
        if(stars>old){audio.play(ALERT);message(stars==5?"City lockdown":"Patrols alerted",2);}
    }
    void clearHeat(boolean reward){
        for(int i=cars.size()-1;i>=0;i--)if(cars.get(i).state==CHASE)cars.remove(i);
        if(reward&&stars>0){
            profile.escapes++;bonus("Clean getaway",stars*125);audio.play(COIN);
        }
        crimes=escape=heatDelay=arrest=siren=0;stars=0;helicopter.clear();
    }
    void bonus(String name,int value){
        profile.cash+=value;profile.save();
        award=name+"   +$"+value;awardTime=2;
    }
    void tick(float dt){
        if(screen==Screen.TITLE){clock+=dt;return;}
        if(screen!=Screen.PLAY)return;
        clock+=dt;
        if(arcade.countingDown(dt))return;
        time+=dt;
        noticeFor-=dt;awardTime-=dt;health=Math.min(100,health+(damageTimer<=0?dt*4:0));
        damageTimer-=dt;hurt=approach(hurt,0,dt*2);shake=approach(shake,0,dt*1.8f);
        cooldown-=dt;invulnerable-=dt;manualLook-=dt;hitMark-=dt;gunTimer-=dt;checkpointTime-=dt;
        if(input.interact&&!arcade.active())interact();
        if(ride==null)walk(dt);else streets.drive(dt);
        input.jump=input.interact=false;
        if(screen!=Screen.PLAY)return;
        helicopter.update(this,dt);
        streets.update(dt);
        if(screen!=Screen.PLAY)return;
        combat(dt);
        collect();
        if(screen!=Screen.PLAY)return;
        if(arcade.active())arcade.update(dt);else updateJob(dt);
        if(screen==Screen.PLAY)updateRoute();
        updateEffects(dt);
    }
    void look(float dx,float dy){
        yaw=wrap(yaw+dx);pitch=clamp(pitch+dy,-.18f,.54f);manualLook=1.55f;
    }
    Car nearestCar(float distance){
        Car best=null;
        for(int i=0;i<cars.size();i++){
            Car c=cars.get(i);
            if(c==ride||c.state==WRECK||c.inFlight||c.speed()>19)continue;
            float d=c.distance(x(),z());
            if(d<distance && (d>10||city.trace(x(),z(),c.x,c.z,.05f)==1)){distance=d;best=c;}
        }
        return best;
    }
    void interact(){
        if(cooldown>0)return;
        if(ride==null){
            Car c=nearestCar(6.3f);
            if(task()==Task.VAN&&van.distance(player)<6.3f)c=van;
            if(getaway!=null&&!getaway.owned&&getaway.state==IDLE&&getaway.distance(player)<6.3f)c=getaway;
            if(c==null){message("Move closer to a car",1.5f);return;}
            if(c.state==TRAFFIC||c==van)crime(c==van?2:1,true);
            if(c.model==COP)crime(3,true);
            arrest=0;ride=c;c.owned=true;c.state=PLAYER;c.speed=c.headingSpeed();c.age=0;
            yaw=c.a;pitch=manualLook=0;player.y=0;focus=null;
            message(Car.NAMES[c.model]+"   /   Hold the pedal to accelerate",2.6f);
        }else{
            if(ride.speed()>10||ride.inFlight){message("Slow down to get out",1.4f);return;}
            float dx=cos(ride.a),dz=sin(ride.a);
            float px=0,pz=0;
            boolean found=false;
            for(int i:new int[]{-1,1,-2,2}){
                px=ride.x+(Math.abs(i)==1?dx*1.95f*i:dz*1.64f*i);
                pz=ride.z+(Math.abs(i)==1?dz*1.95f*i:-dx*1.64f*i);
                if(city.free(px,pz,.55f)&&!streets.carAt(px,pz,ride)){found=true;break;}
            }
            if(!found){message("No space to get out here",1.4f);return;}
            player.x=px;player.z=pz;player.a=ride.a;player.y=player.vx=player.vz=player.vy=0;
            ride.velocity(0);ride.state=IDLE;ride.braking=ride.sliding=ride.nitro=false;
            ride.roll=ride.tilt=0;ride=null;invulnerable=1;
        }
        audio.play(DOOR);cooldown=.38f;input.clear();
    }
    void walk(float dt){
        float power=clamp(len(input.x,input.y),0,1);
        float a=yaw+angle(input.x,input.y);
        float speed=power*7.4f;
        if(power>.1f && gunTimer<0)player.a=turn(player.a,a,dt*15);
        player.vx=approach(player.vx,sin(a)*speed,dt*37);
        player.vz=approach(player.vz,-cos(a)*speed,dt*37);
        float surface=city.surface(x(),z());
        if(input.jump&&player.y<=surface+.035f){player.vy=6.5f;audio.play(JUMP);}
        player.vy-=dt*17;player.y=Math.max(surface,player.y+player.vy*dt);
        if(player.y==surface)player.vy=0;
        streets.move(player,.38f,dt);
        if(water(player.x,player.z)){fail("Overboard");return;}
        player.stride+=dt*player.speed()*2.18f;
        juice=Math.min(1,juice+dt*.07f);
    }
    void collect(){
        activeTape=-1;closestTape=56;
        for(int i=0;i<TAPES.length;i++){
            if((profile.tapes&(1<<i))!=0)continue;
            float d=dist(x(),z(),TAPES[i][0],TAPES[i][1]);
            if(d<3.2f){
                audio.play(COIN);profile.tapes|=1<<i;
                int n=Integer.bitCount(profile.tapes);
                bonus("Mixtape "+n+" / "+TAPES.length,n==TAPES.length?3000:250);
                burst(x(),1.7f,z(),0x3ffad2,22,SPARK);
            }else if(d<closestTape){activeTape=i;closestTape=d;}
        }
    }
    void damage(float amount){
        if(invulnerable>0)return;
        hurt=.65f;shake=Math.max(shake,.25f);damageTimer=6;
        if(ride!=null) {
            ride.hp-=amount/(1+.25f*profile.armor);
            if(ride.hp<=0)wreck(ride);
        }else{
            health-=amount/(1+.14f*profile.armor);
            if(health<=0)fail("Knocked out");
        }
    }
    void wreck(Car c){
        if(c.state==WRECK)return;
        c.state=WRECK;c.age=0;c.velocity(0);c.nitro=c.sliding=false;
        burst(c.x,1,c.z,0xff8924,38,FLAME);burst(c.x,1,c.z,0xffce57,25,SPARK);
        audio.play(BOOM);shake=.8f;
        if(c==ride)fail("Car totaled");
        else if(c==van)fail("The van was destroyed");
        else if(c.distance(x(),z())<4)damage(28);
    }
    private Body aim(){
        Body selected=null;
        float value=46;
        for(int group=0;group<3;group++){
            ArrayList<? extends Body> pool=group==0?rivals:group==1?crates:cars;
            for(int i=0;i<pool.size();i++){
                Body b=pool.get(i);
                if(b==ride||b instanceof Car car && car.state==WRECK)continue;
                float d=b.distance(x(),z());
                if(d>45)continue;
                float delta=Math.abs(wrap(angle(b.x-x(),b.z-z())-yaw));
                boolean priority=group<2||b instanceof Car car&&car.state==CHASE;
                float cone=profile.assisted&&priority?2.4f:.42f;
                if(delta>cone)continue;
                float cost=d*.5f+delta*9+(priority?0:20);
                if(cost<value&&city.trace(x(),z(),b.x,b.z,0)==1){selected=b;value=cost;}
            }
        }
        return selected;
    }
    private void combat(float dt){
        focus=driving()?null:aim();
        if(!driving()&&(input.fire||input.tapFire)&&gunTimer<=0){
            gunTimer=.19f;shake=Math.max(shake,.095f);
            float a=focus!=null?angle(focus.x-x(),focus.z-z()):yaw;
            player.a=a;
            float tx=x()+sin(a)*54,tz=z()-cos(a)*54;
            if(focus!=null){tx=focus.x;tz=focus.z;hitMark=.12f;}
            float f=city.trace(x(),z(),tx,tz,0);
            tx=mix(x(),tx,f);tz=mix(z(),tz,f);
            beam(x()+sin(a)*.85f,player.y+1.37f,z()-cos(a)*.85f,tx,1,tz,0xffed8b);
            burst(tx,1,tz,0xffcf70,6,SPARK);audio.play(SHOT);
            if(focus instanceof Person p){p.life-=36;p.hit=.16f;}
            else if(focus instanceof Car c){
                c.hp-=21;
                if(c.hitTimer<=0){crime(1,false);c.hitTimer=.55f;}
                if(c.hp<=0)wreck(c);
            }else if(focus!=null)breakCrate(focus);
            else if(stars==0&&rivals.isEmpty()&&crates.isEmpty())crime(1,false);
        }
        input.tapFire=false;
        for(int i=crates.size()-1;i>=0;i--){
            Body c=crates.get(i);
            if(driving()&&c.distance(x(),z())<3.15f&&speed()>2)breakCrate(c);
        }
        for(int i=rivals.size()-1;i>=0;i--){
            Person p=rivals.get(i);p.hit-=dt;p.wait-=dt;p.aim-=dt;
            float d=p.distance(x(),z());
            if(driving()&&d<2.65f&&speed()>3)p.life=0;
            if(p.life<=0){
                burst(p.x,1,p.z,0xff6853,12,SPARK);rivals.remove(i);bonus("Crew down",75);continue;
            }
            if(d<47){
                p.a=angle(x()-p.x,z()-p.z);
                float pace=d>12?2.5f:0;
                p.vx=sin(p.a)*pace;p.vz=-cos(p.a)*pace;
                p.stride+=pace*dt*2.4f;
                float px=p.x,pz=p.z;streets.move(p,.46f,dt);
                if(water(p.x,p.z)){p.x=px;p.z=pz;}
                if(d<28 && p.wait<=0&&city.trace(p.x,p.z,x(),z(),0)==1){
                    p.wait=random(1.65f,3.3f);p.aim=.2f;
                    beam(p.x,1.3f,p.z,x(),height()+1,z(),0xff5346);
                    if(rng.nextFloat()>.24f)damage(6);
                    audio.play(HIT);
                }
            }
        }
    }
    private void breakCrate(Body c){
        burst(c.x,.8f,c.z,0xff6535,23,SPARK);crates.remove(c);
        audio.play(SLAM);bonus("Freight",60);shake=.23f;
    }
    Effect fx(int type,float px,float py,float pz,int color,float size,float duration){
        Effect e=effects[effectHead++%effects.length];
        e.set(type,px,py,pz,color,size,duration);return e;
    }
    void burst(float px,float py,float pz,int color,int count,int type) {
        for(int i=0;i<count;i++){
            Effect e=fx(type,px,py,pz,color,random(.04f,type==FLAME?.7f:.17f),random(.26f,.7f));
            e.vx=random(-6,6);e.vy=random(1,8);e.vz=random(-6,6);
        }
    }
    void beam(float px,float py,float pz,float tx,float ty,float tz,int color){
        Effect e=fx(BEAM,px,py,pz,color,.04f,.085f);
        e.ex=tx;e.ey=ty;e.ez=tz;
    }
    void updateEffects(float dt) {
        for(Effect e:effects){
            if(e.age>=e.duration)continue;
            e.age+=dt;e.x+=e.vx*dt;e.z+=e.vz*dt;e.y+=e.vy*dt;
            if(e.type==SPARK||e.type==FLAME)e.vy-=dt*13;
        }
    }
}
