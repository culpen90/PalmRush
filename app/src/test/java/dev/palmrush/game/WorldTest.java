package dev.palmrush.game;

import org.junit.Test;
import static org.junit.Assert.*;
import static dev.palmrush.game.Game.*;
import static dev.palmrush.game.Actors.*;
import static dev.palmrush.game.City.*;
import static dev.palmrush.game.Maths.*;

public class WorldTest {
    private static final float DT=1f/60;
    private static void frames(Game g,int count){for(int i=0;i<count;i++)g.tick(DT);}
    @Test public void pickupHasAGetawayAndEscapesNorth(){
        Game g=new Game(new Profile());
        g.play();g.input.interact=true;g.tick(DT);g.input.gas=true;frames(g,850);
        assertEquals(Screen.WON,g.screen);g.back();
        assertNotNull(g.getaway);
        g.input.interact=true;g.tick(DT);
        assertFalse(g.driving());assertEquals(Contracts.Task.FOOT,g.task());
        for(int i=0;i<600;i++){
            float dx=311-g.x(),dz=-186-g.z();
            if(len(dx,dz)<.95f)break;
            g.input.x=dx/len(dx,dz);g.input.y=dz/len(dx,dz);g.tick(DT);
        }
        assertEquals(Contracts.Task.DRIVE,g.task());
        g.input.interact=true;g.tick(DT);
        assertSame(g.getaway,g.ride);assertEquals(0,g.arrest,0);
        g.input.gas=true;
        for(int i=0;i<715&&g.screen==Screen.PLAY;i++)g.tick(DT);
        assertTrue("North Beach should be reachable",g.screen==Screen.WON||g.task()==Contracts.Task.ESCAPE);
    }
    @Test public void deliveryMovesTheCoupeWithoutCloningOrRepairingIt(){
        Game g=new Game(new Profile());g.startJob(-1);
        g.starter.hp=47;g.player.x=120;g.player.z=120;g.yaw=HALF;
        int count=g.cars.size();assertTrue(g.callCoupe());
        assertEquals(count,g.cars.size());assertEquals(47,g.starter.hp,0);
        assertTrue(g.starter.distance(g.player)<6);assertTrue(g.city.free(g.starter.x,g.starter.z,1.4f));
        g.input.interact=true;g.tick(DT);assertTrue(g.driving());assertFalse(g.callCoupe());
    }
    @Test public void bridgeRailsCatchSidewaysHits(){
        Game g=new Game(new Profile());
        for(int j:BRIDGES)for(int sign=-1;sign<=1;sign+=2){
            Body car=new Body(-200,j*S+sign*8,0);
            car.vz=sign*34;
            float v=g.streets.move(car,1.4f,.1f);
            assertTrue(v>=33);assertFalse(water(car.x,car.z));assertTrue(car.vz*sign<0);
        }
    }
    @Test public void lowSpeedRampFollowsTheActualWedge(){
        Game g=new Game(new Profile());g.startJob(-1);g.interact();
        Car car=g.ride;
        car.x=324;car.z=61.8f;car.velocity(7);
        for(int i=0;i<55;i++){
            g.streets.drive(DT);car.velocity(7);
        }
        assertTrue(car.y>1.1f);assertEquals(g.city.surface(car.x,car.z),car.y,.09);
        assertFalse(car.inFlight);assertEquals(0,g.profile.stunts);
    }
    @Test public void turnSignalsMatchTheNextGate(){
        Game g=new Game(new Profile());g.arcade.begin(Arcade.DUEL);
        g.arcade.index=1;g.ride.x=320;g.ride.z=-80;g.updateRoute();g.directions();
        assertEquals(-HALF,g.turnBy,.01);assertEquals(80,g.turnIn,.01f);
        g.setWaypoint(320,-320);g.directions();assertEquals(0,g.turnBy,.01);
    }
    @Test public void helicopterTracksOnlyAtHighHeat(){
        Game g=new Game(new Profile());g.startJob(-1);g.crime(2,true);frames(g,10);
        assertEquals(0,g.helicopter.age,0);g.crime(4,true);frames(g,54);
        assertTrue(g.helicopter.age>.85f);assertTrue(g.helicopter.y>8);
        g.clearHeat(true);assertEquals(0,g.helicopter.age,0);
    }
    @Test public void musicGeneratesSamplesAndCanBeSilenced(){
        Synth synth=new Synth();Game g=new Game(new Profile());synth.update(g);
        short[] data=new short[24000];synth.mixAudio(data);
        double power=0;for(short n:data)power+=(double)n*n;
        assertTrue(Math.sqrt(power/data.length)>400);
        g.profile.music=false;g.profile.sound=false;synth.update(g);synth.mixAudio(data);
        for(int i=data.length/2;i<data.length;i++)assertEquals(0,data[i]);
    }
    @Test public void prolongedTrafficAndChaseRemainFinite(){
        Game g=new Game(new Profile());g.startJob(-1);g.interact();
        for(int i=0;i<7200;i++){
            if(g.screen==Screen.FAILED){g.retry();g.interact();}
            if(i%1234==0)g.crime(4,true);
            g.input.gas=true;g.input.x=sin(i*.013f);
            g.input.drift=i%278>239;g.input.boost=i%372<49;
            g.tick(DT);
            assertTrue(Float.isFinite(g.x())&&Float.isFinite(g.z())&&Float.isFinite(g.height()));
            assertTrue(g.juice>=0&&g.juice<=1);
            assertTrue(g.cars.size()<200);
        }
    }
}
