package dev.palmrush.game;

import static dev.palmrush.game.Maths.*;
import static dev.palmrush.game.Actors.Car;
import static dev.palmrush.game.Game.*;

/** Short repeatable activities. Each owns a start grid, a win condition and an independent record. */
final class Arcade {
    static final int DUEL=0, HEAT=1, CAB=2, STUNT=3;
    static final String[] NAMES={"Coast duel","Five alarm","Cab rush","Stunt show"};
    static final String[] RULES={"Beat Ace through seven gates.","Survive 60 seconds at five stars.",
            "Deliver three fares in 90 seconds.","Score 650 in 75 seconds."};
    static final String[] HELP={"Boost on the straights. Brake before turns.","Keep moving. Distance earns extra cash.",
            "Follow the gold route. Keep the cab intact.","Drift, jump and thread past traffic at speed."};
    static final int[] PAY={1750,2000,1350,1400};
    private static final int[][] COURSE={{320,80},{320,-160},{160,-160},{0,-160},{0,80},{0,240},{320,240}};
    private static final int[][] STOPS={{160,160},{80,80},{160,-80},{0,-160},{-160,-80},{160,-320},{240,0},{0,240},{320,-160},{-240,80}};
    final Game g;
    int kind=-1,index,score,opponentGate,lastGate,stopId;
    float warmup,elapsed,oppSpeed,driftPoints,meters,nearTimer;
    Car rival;
    Arcade(Game g){this.g=g;}
    boolean active(){return kind>=0;}
    boolean routed(){return kind==DUEL||kind==CAB;}
    int[] goal(){return kind==DUEL?COURSE[Math.min(index,COURSE.length-1)]:STOPS[stopId];}
    int[] afterGate(){return kind==DUEL&&index+1<COURSE.length?COURSE[index+1]:null;}
    String objective(){
        return switch(kind){
            case DUEL -> "Gate "+(index+1)+" / "+COURSE.length+(leading()?"    •    1st":"    •    2nd");
            case HEAT -> "Stay ahead   •   "+(int)meters+" m";
            case CAB -> "Drop off fare "+(index+1)+" / 3";
            case STUNT -> score+" / 650 pts";
            default -> "";
        };
    }
    boolean leading(){
        if(index!=opponentGate)return index>opponentGate;
        int[] gate=goal();
        return g.ride!=null&&g.ride.distance(gate[0],gate[1])<=rival.distance(gate[0],gate[1]);
    }
    String result(){
        if(kind==HEAT)return (int)meters+" m";
        if(kind==STUNT)return score+" pts";
        return Math.round(elapsed*100)/100f+" s";
    }
    static String record(Profile p,int i){
        if(p.arcade[i]==0)return "No record yet";
        return "Best   "+(i==HEAT?p.arcade[i]+" m":i==STUNT?p.arcade[i]+" pts":(p.arcade[i]/100f)+" s");
    }
    void reset(){
        if(rival!=null)g.cars.remove(rival);
        rival=null;kind=-1;warmup=0;g.timer=0;
    }
    void begin(int mode){
        if(mode<0||mode>=NAMES.length)return;
        g.respawn();g.job=-1;kind=mode;
        index=score=opponentGate=0;elapsed=meters=oppSpeed=driftPoints=nearTimer=0;
        g.noticeFor=0;g.newBest=false;g.paid=0;g.yaw=0;
        g.cars.remove(g.starter);
        float x=kind==CAB?162:324,z=kind==CAB?318:240;
        g.ride=new Car(x,z,0,kind==CAB?Car.TAXI:Car.SPORT,Profile.PAINT[g.profile.paint],Car.PLAYER);
        g.ride.owned=true;g.starter=g.ride;g.cars.add(g.ride);
        for(int i=g.cars.size()-1;i>=0;i--){
            Car car=g.cars.get(i);
            if(car!=g.ride&&car.distance(x,z)<26)g.cars.remove(i);
        }
        if(kind==DUEL){
            rival=new Car(319.3f,z,0,Car.BUGGY,0xc644ff,Car.RACER);
            g.cars.add(rival);
        }
        if(kind==CAB){stopId=0;lastGate=-1;}
        g.timer=switch(kind){case CAB -> 90;case HEAT -> 60;case STUNT -> 75;default -> 0;};
        warmup=3;g.mode(Screen.PLAY);g.updateRoute();g.audio.play(TICK);
    }
    boolean countingDown(float dt){
        if(warmup<=0)return false;
        float before=warmup;warmup-=dt;
        if(warmup<=0){
            g.audio.play(START);
            if(kind==HEAT)g.crime(5,true);
            g.message(RULES[kind],2.9f);
        }else if((int)Math.ceil(warmup)!=(int)Math.ceil(before))g.audio.play(TICK);
        return true;
    }
    private void opponent(float dt){
        if(opponentGate>=COURSE.length)return;
        int[] target=COURSE[opponentGate];
        float x=target[0],z=target[1],distance=rival.distance(x,z);
        if(distance<4.6f){
            opponentGate++;
            if(opponentGate>=COURSE.length){g.fail("Ace finished first");return;}
            target=COURSE[opponentGate];x=target[0];z=target[1];distance=rival.distance(x,z);
        }
        float corner=opponentGate==1||opponentGate==3||opponentGate==5?1:0;
        float a=angle(x-rival.x,z-rival.z);
        float targetSpeed=(corner>0&&distance<28?13:25.5f)+g.profile.engine;
        if(Math.abs(wrap(a-rival.a))>.68f)targetSpeed=9;
        oppSpeed=approach(oppSpeed,targetSpeed,(oppSpeed<targetSpeed?10:14)*dt);
        rival.a=wrap(rival.a+clamp(wrap(a-rival.a),-dt*3.2f,dt*3.2f));
        rival.velocity(oppSpeed);rival.x+=rival.vx*dt;rival.z+=rival.vz*dt;
    }
    private void nextStop(){
        int previous=stopId;
        for(int i=0;i<100;i++){
            int n=g.rng.nextInt(STOPS.length);
            float distance=g.ride.distance(STOPS[n][0],STOPS[n][1]);
            if(n!=previous&&n!=lastGate&&distance>=125&&distance<=359){stopId=n;break;}
        }
        if(previous==stopId)stopId=previous==0?1:0;
        lastGate=previous;
    }
    void update(float dt){
        if(!active())return;
        elapsed+=dt;meters+=g.speed()*dt;
        if(kind!=DUEL)g.timer=Math.max(0,g.timer-dt);
        if(kind==HEAT){
            g.heatDelay=2; // Patrols keep coming for the entire survival round.
            if(g.timer<=0)win();
        }else if(kind==STUNT){
            nearTimer-=dt;
            if(g.ride.sliding&&Math.abs(g.ride.steer)>.45f){
                driftPoints+=g.speed()*dt*4;
                score+=(int)driftPoints;driftPoints-=(int)driftPoints;
            }
            if(nearTimer<=0&&g.speed()>18){
                for(int i=0;i<g.cars.size();i++){
                    Car c=g.cars.get(i);
                    if(c.state!=Car.TRAFFIC)continue;
                    float d=c.distance(g.ride);
                    if(d>2.21f&&d<3.5f&&g.ride.hitTimer<=0){
                        score+=85;nearTimer=1.55f;g.message("Close call   +85",1.5f);g.audio.play(TICK);break;
                    }
                }
            }
            if(g.timer<=0){if(score>=650)win();else g.fail("Missed the target");}
        }else{
            int[] pt=goal();
            if(g.ride.distance(pt[0],pt[1])<11.6f){
                index++;g.waypoint=false;g.audio.play(TICK);
                if(index>=(kind==DUEL?COURSE.length:3)){win();return;}
                if(kind==CAB){nextStop();g.message("Fare delivered   /   Next rider on board",2);}
            }
            if(kind==DUEL)opponent(dt);
            else if(g.timer<=0)g.fail("Time ran out");
        }
    }
    private void win(){
        int result=switch(kind){case HEAT -> (int)meters;case STUNT -> score;default -> Math.round(elapsed*100);};
        int best=g.profile.arcade[kind];
        g.newBest=best==0||((kind==DUEL||kind==CAB)?result<best:result>best);
        if(g.newBest)g.profile.arcade[kind]=result;
        g.paid=PAY[kind]+(kind==HEAT?result/5:kind==STUNT?result/2:(int)g.timer*10);
        g.profile.cash+=g.paid;g.profile.save();
        g.ride.velocity(0);g.clearHeat(false);g.mode(Screen.WON);g.audio.play(SUCCESS);
    }
}
