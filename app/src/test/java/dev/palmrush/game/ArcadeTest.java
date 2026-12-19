package dev.palmrush.game;

import org.junit.Test;
import static org.junit.Assert.*;
import static dev.palmrush.game.Game.Screen;
import static dev.palmrush.game.Actors.Car;
import static dev.palmrush.game.Maths.*;

public class ArcadeTest {
    private static final float DT=1f/60;
    private static Game start(int event){
        Game g=new Game(new Profile());g.rng.setSeed(13);
        g.arcade.begin(event);return g;
    }
    private static void frames(Game g,int n){for(int i=0;i<n;i++)g.tick(DT);}
    /** Steering controller drives the same game tick as touch. No teleports or skipped gates. */
    private static void steer(Game g,float x,float z,boolean corner){
        Car car=g.ride;
        float dx=x-g.x(),dz=z-g.z(),d=len(dx,dz),delta=wrap(angle(dx,dz)-car.a);
        float speed=corner?clamp(.56f*d+6,13,42):42;
        if(Math.abs(delta)>.55f)speed=14;
        if(Math.abs(delta)>1.3f)speed=8;
        g.input.x=clamp(delta*2.6f-car.steer*.36f,-1,1);
        g.input.brake=car.speed()>speed+1.7f;
        g.input.gas=car.speed()<speed;
        g.input.boost=car.speed()<speed-4&&Math.abs(delta)<.15f&&d>85&&car.speed()>10;
    }
    @Test public void countdownAndPauseFreezeSimulation(){
        Game g=start(Arcade.CAB);
        g.input.gas=true;float z=g.z();frames(g,154);assertEquals(z,g.z(),.01);
        assertEquals(90,g.timer,0);assertEquals(Car.TAXI,g.ride.model);
        float warmup=g.arcade.warmup;g.pause();frames(g,30);assertEquals(warmup,g.arcade.warmup,0);
        g.back();g.input.gas=true;frames(g,130);
        assertTrue(g.z()<z);assertTrue(g.timer<90);
    }
    @Test public void canBeatAceAndBankExactlyOneWin(){
        Game g=start(Arcade.DUEL);
        for(int i=0;i<4800&&g.screen==Screen.PLAY;i++){
            int k=g.arcade.index;
            steer(g,g.destinationX,g.destinationZ,k==1||k==3||k==5);
            g.tick(DT);
        }
        assertEquals(Screen.WON,g.screen);assertEquals(7,g.arcade.index);
        assertTrue(g.newBest);assertTrue(g.profile.arcade[0]>0);
        int bank=g.profile.cash;assertTrue(bank>=Arcade.PAY[0]);
        g.back();assertEquals(Screen.ARCADE,g.screen);g.back();g.back();frames(g,10);
        assertEquals(Screen.PLAY,g.screen);assertFalse(g.arcade.active());
        assertEquals(bank,g.profile.cash);
    }
    @Test public void rivalFinishesAndRetryResetsBothVehicles(){
        Game g=start(Arcade.DUEL);frames(g,4400);
        assertEquals(Screen.FAILED,g.screen);assertEquals("Ace finished first",g.reason);
        g.retry();assertEquals(Screen.PLAY,g.screen);assertEquals(0,g.arcade.opponentGate);assertEquals(0,g.arcade.index);
        assertTrue(g.arcade.warmup>0);assertEquals(0,g.profile.arcade[0]);
    }
    @Test public void stationaryFiveAlarmIsBusted(){
        Game g=start(Arcade.HEAT);frames(g,185);assertEquals(5,g.stars);
        frames(g,1320);assertEquals(Screen.FAILED,g.screen);assertEquals("Busted",g.reason);
        g.mode(Screen.ARCADE);g.back();g.back();frames(g,10);
        assertEquals(Screen.PLAY,g.screen);assertEquals(0,g.stars);assertFalse(g.arcade.active());
    }
    @Test public void threeTaxiStopsFinishAndPay(){
        Game g=start(Arcade.CAB);frames(g,190);
        for(int i=0;i<3;i++){
            int[] next=g.arcade.goal();
            g.ride.x=next[0];g.ride.z=next[1];g.tick(DT);assertEquals(i+1,g.arcade.index);
        }
        assertEquals(Screen.WON,g.screen);assertTrue(g.paid>=Arcade.PAY[2]);
    }
    @Test public void stuntsRequireScoreAndSurvivalRewardsDistance(){
        Game g=start(Arcade.STUNT);frames(g,200);g.timer=.001f;frames(g,3);assertEquals(Screen.FAILED,g.screen);
        g.retry();frames(g,200);g.timer=.001f;g.arcade.score=700;g.tick(DT);
        assertEquals(Screen.WON,g.screen);assertEquals(700,g.profile.arcade[3]);
        g.arcade.begin(Arcade.HEAT);frames(g,190);
        g.timer=.001f;g.arcade.meters=190;g.tick(DT);
        assertEquals(Screen.WON,g.screen);assertEquals(190,g.profile.arcade[1]);assertEquals(0,g.stars);
    }
    @Test public void backFromCampaignResultsDoesntRepay(){
        Game g=new Game(new Profile());g.play();g.input.interact=true;frames(g,2);g.input.gas=true;frames(g,820);
        assertEquals(Screen.WON,g.screen);
        int bank=g.profile.cash;g.mode(Screen.JOBS);g.back();g.back();frames(g,10);
        assertEquals(Screen.PLAY,g.screen);assertEquals(bank,g.profile.cash);
        assertEquals(-1,g.job);
    }
}
