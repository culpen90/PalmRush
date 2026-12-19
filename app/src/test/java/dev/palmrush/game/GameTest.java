package dev.palmrush.game;

import org.junit.Test;
import static org.junit.Assert.*;
import static dev.palmrush.game.Game.*;
import static dev.palmrush.game.Actors.*;
import static dev.palmrush.game.Actors.Car.*;
import static dev.palmrush.game.City.*;
import static dev.palmrush.game.Contracts.*;
import static dev.palmrush.game.Maths.*;

public class GameTest {
    private static final float DT=1f/60;
    private static void frames(Game g,int count){
        for(int i=0;i<count;i++)g.tick(DT);
    }
    private static Game free(){
        Game g=new Game(new Profile());
        g.startJob(-1);return g;
    }
    private static Game drive(){
        Game g=free();g.input.interact=true;g.tick(DT);assertTrue(g.driving());return g;
    }
    @Test public void titleAndPauseAreSafe(){
        Game g=new Game(new Profile());
        frames(g,120);assertEquals(0,g.time,.001);
        g.play();g.input.y=-1;frames(g,24);g.pause();
        float z=g.z(),time=g.time;
        frames(g,120);assertEquals(time,g.time,0);assertEquals(z,g.z(),0);assertEquals(0,g.input.y,0);
        g.back();g.tick(DT);assertTrue(g.time>time);
    }
    @Test public void openingRunWithNoSteering(){
        Game g=new Game(new Profile());g.play();g.input.interact=true;g.tick(DT);
        assertSame(g.starter,g.ride);
        g.input.gas=true;
        frames(g,900);
        assertEquals(Screen.WON,g.screen);assertTrue(g.profile.stunts>0);
        assertEquals(1,g.profile.completed);assertTrue(g.profile.cash>=900);
        assertEquals(0,g.speed(),0);assertEquals(0,g.stars);
        g.back();assertEquals(1,g.job);assertEquals(Task.FOOT,g.task());
    }
    @Test public void canStealStopAndLeave(){
        Game g=free();
        Car car=new Car(g.x()+1.6f,g.z(),0,TAXI,0,TRAFFIC);
        g.cars.add(car);g.input.interact=true;frames(g,1);
        assertSame(car,g.ride);assertTrue(g.stars>0);assertEquals(PLAYER,car.state);
        g.input.gas=true;frames(g,90);g.input.interact=true;frames(g,1);assertTrue(g.driving());
        car.velocity(0);g.input.clear();g.interact();assertFalse(g.driving());assertEquals(IDLE,car.state);
        assertTrue(g.city.free(g.x(),g.z(),.36f));assertTrue(car.distance(g.player)>1.45f);
    }
    @Test public void footAndCameraAreIndependentOfWorldAxes(){
        Game g=free();g.yaw=HALF;g.input.y=-1;g.input.jump=true;frames(g,24);
        assertTrue(g.x()>SPAWN_X+1);assertTrue(g.height()>.75f);assertEquals(SPAWN_Z,g.z(),.1f);
        frames(g,52);assertEquals(0,g.height(),.001);
    }
    @Test public void boostBrakeReverseAndDrift(){
        Game g=drive();g.input.gas=true;g.input.boost=true;frames(g,70);
        assertTrue(g.juice<.8f);assertTrue(g.speed()>22);
        g.input.boost=false;g.input.drift=true;g.input.x=1;frames(g,18);
        assertTrue(g.ride.a>.21f);assertTrue(g.ride.sliding);
        g.input.clear();g.ride.x=320;g.ride.z=120;g.ride.a=0;
        g.ride.velocity(12);g.input.brake=true;frames(g,69);
        assertTrue(g.ride.headingSpeed()<0);assertTrue(g.ride.headingSpeed()>=-12.1f);
    }
    @Test public void healthArmorRepairAndBank(){
        Game g=drive();g.damage(20);assertEquals(80,g.ride.hp,.01f);
        assertFalse(g.profile.buy(1));assertEquals(250,g.profile.cash);
        g.profile.cash=10000;
        for(int i=0;i<3;i++)assertTrue(g.profile.buy(1));
        assertFalse(g.profile.buy(1));assertEquals(6400,g.profile.cash);
        g.damage(20);assertTrue(g.ride.hp>60);
        g.damage(1000);assertEquals(Screen.FAILED,g.screen);
        g.retry();assertEquals(Screen.PLAY,g.screen);assertEquals(6400,g.profile.cash);
        assertEquals(3,g.profile.armor);assertEquals(100,g.health,0);
    }
    @Test public void copsArrestAStoppedDriverAndCanBeEvaded(){
        Game g=drive();g.crime(2,true);
        Car cop=new Car(g.x(),g.z()+4.64f,0,COP,0xffffff,CHASE);
        g.cars.add(cop);frames(g,220);
        assertEquals(Screen.FAILED,g.screen);assertEquals("Busted",g.reason);
        g.retry();g.crime(2,true);g.streets.policeIn=99;frames(g,840);
        assertEquals(0,g.stars);assertEquals(1,g.profile.escapes);assertTrue(g.profile.cash>250);
    }
    @Test public void gangsCanBeFoughtAndDoNotShootThroughBuildings(){
        Game g=free();
        g.player.x=120;g.player.z=146;g.yaw=0;
        Person enemy=new Person(120,137,7,2);g.rivals.add(enemy);
        g.input.fire=true;frames(g,29);assertTrue(g.rivals.isEmpty());
        Building b=g.city.land.get(0).buildings.get(0);
        assertTrue(g.city.trace(b.left()-2,b.z,b.right()+2,b.z,0)<1);
        assertEquals(1,g.city.trace(b.left()-2,b.top()-1,b.right()+2,b.top()-1,0),0);
    }
    @Test public void collectiblesReachableAndPayOnce(){
        Game g=free();
        for(int[] t:TAPES){
            assertTrue("tape in a wall or ocean",g.city.free(t[0],t[1],.4f));
            g.player.x=t[0];g.player.z=t[1];g.collect();
            int cash=g.profile.cash;g.collect();assertEquals(cash,g.profile.cash);
        }
        assertEquals(TAPES.length,Integer.bitCount(g.profile.tapes));
        assertEquals(250+23*250+3000,g.profile.cash);
    }
    @Test public void roadGraphRoutesStayOnLandAndOutsideBuildings(){
        City city=new City();City.Route r=new City.Route();
        for(int i=WEST;i<=EAST;i++)for(int j=NORTH;j<=SOUTH;j++)
            for(int k=WEST;k<=EAST;k++)for(int l=NORTH;l<=SOUTH;l++){
                r.build(i*S,j*S,k*S,l*S);
                assertEquals(k*S,r.xs[r.count-1],0);assertEquals(l*S,r.zs[r.count-1],0);
                for(int n=1;n<r.count;n++)for(int t=0;t<=100;t++){
                    float x=mix(r.xs[n-1],r.xs[n],t/100f),z=mix(r.zs[n-1],r.zs[n],t/100f);
                    assertTrue(city.free(x,z,1.5f));
                }
            }
    }
    @Test public void mapSnapsToStreetAndToggleRestoresJob(){
        Game g=new Game(new Profile());g.play();
        g.setWaypoint(-200,0);assertTrue(g.waypoint);assertFalse(water(g.wayX,g.wayZ));
        g.setWaypoint(g.wayX,g.wayZ);assertFalse(g.waypoint);
        assertEquals(g.starter.x,g.destinationX,0);
    }
    @Test public void jobLocksAndReplayDontOverwriteProgress(){
        Game g=free();g.startJob(4);assertEquals(-1,g.job);
        g.profile.completed=8;g.startJob(2);
        assertEquals(2,g.job);assertEquals(8,g.profile.completed);
        g.timer=.02f;frames(g,3);assertEquals(Screen.FAILED,g.screen);
        g.retry();assertEquals(2,g.job);assertEquals(0,g.stage);assertEquals(8,g.profile.completed);
    }
    // Check every script transition with fixtures at the objectives. Driving and combat
    // are exercised separately, so this test does not depend on stochastic traffic.
    @Test public void allJobsProgressToFreeRoam(){
        Game g=new Game(new Profile());g.play();
        for(int n=0;n<ALL.length;n++){
            assertEquals(n,g.job);
            int count=0;
            while(g.screen==Screen.PLAY&&count++<16){
                Step step=g.step();
                assertTrue("blocked "+step.text(),g.city.free(step.x(),step.z(),.43f));
                switch(step.task()){
                    case RIDE -> g.interact();
                    case FOOT -> {g.ride=null;g.player.x=step.x();g.player.z=step.z();}
                    case ESCAPE -> g.clearHeat(true);
                    case VAN -> {g.ride=null;g.player.x=g.van.x+1.9f;g.player.z=g.van.z;g.cooldown=0;g.interact();assertSame(g.van,g.ride);}
                    case SMASH -> {assertEquals(3,g.crates.size());g.crates.clear();}
                    case FIGHT -> {assertEquals(step.param(),g.rivals.size());g.rivals.clear();}
                    case AIR -> {g.ride=g.starter;g.rampTime=1;}
                    default -> {if(g.ride==null)g.ride=g.starter;g.ride.x=step.x();g.ride.z=step.z();}
                }
                g.updateJob(DT);
            }
            assertEquals(ALL[n].title(),Screen.WON,g.screen);assertEquals(n+1,g.profile.completed);
            assertTrue(g.paid>=ALL[n].pay());g.back();
        }
        assertEquals(ALL.length,g.profile.wins);assertEquals(-1,g.job);assertEquals(Screen.PLAY,g.screen);
    }
}
