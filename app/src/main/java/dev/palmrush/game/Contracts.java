package dev.palmrush.game;

import static dev.palmrush.game.City.*;

/** An ordered campaign. Completing it leaves the contracts available as replayable arcade runs. */
final class Contracts {
    enum Task { RIDE, DRIVE, FOOT, ESCAPE, FIGHT, RACE, SMASH, VAN, AIR, PICKUP }
    record Step(Task task,String text,float x,float z,int param) {}
    record Job(String title,String client,String hook,int pay,int seconds,Step[] steps) {}
    static Step car(String text) {return new Step(Task.RIDE,text,SPAWN_X,SPAWN_Z-4,0);}
    static Step go(String text,int x,int z){return new Step(Task.DRIVE,text,x,z,0);}
    static Step run(String text,int x,int z){return new Step(Task.RACE,text,x,z,0);}
    static Step foot(String text,int x,int z,int heat){return new Step(Task.FOOT,text,x,z,heat);}
    static Step lose(){return new Step(Task.ESCAPE,"Lose the patrols",0,0,0);}
    static Step fight(String text,int x,int z,int count){return new Step(Task.FIGHT,text,x,z,count);}
    static Step smash(int x,int z){return new Step(Task.SMASH,"Wreck the red crates",x,z,3);}
    static Job job(String name,String client,String hook,int pay,int limit,Step... steps){
        return new Job(name,client,hook,pay,limit,steps);
    }
    static final Job[] ALL={
        job("First gear","Juno","Grab a ride. My buyer is waiting up the coast.",650,0,
            car("Get in the coupe"),go("Cruise to Vega Pier",324,9),
            go("Deliver the ride",324,-156)),
        job("Bag drop","Pax","The bag is hot. Take it north and shake the tail.",950,0,
            foot("Collect the bag on foot",311,-186,1),
            go("Drive to North Beach",320,-323),lose()),
        job("Skyline dash","Juno","Beat the clock from North Beach to the Glass Heights.",1350,52,
            go("Line up at North Beach",320,-320),
            run("Race west",245,-320),run("Cut through the towers",85,-320),
            run("Turn south",80,-162),run("Sprint to the finish",80,3)),
        job("Fragile freight","Pax","A dock crew is moving stolen amps. Smash their shipment.",1450,0,
            go("Cross to West Docks",-316,80),smash(-320,112),
            go("Back to Old Port",-80,80)),
        job("Vanishing act","Nika","Find the gold van and bring it back in one piece.",1800,0,
            new Step(Task.VAN,"Take the gold van",-86,202,0),
            new Step(Task.PICKUP,"Deliver the van",0,320,2),lose()),
        job("Take back the park","Juno","The Chrome crew took Laguna. Clear them out and grab my case.",1900,0,
            go("Meet at Laguna Park",119,156),fight("Take down the crew",120,120,4),
            foot("Recover the case",120,116,0),go("Reach Palm Drive",320,160)),
        job("Air mail","Nika","Line up with the striped launch. Hit it fast and land on your wheels.",2150,0,
            go("Head to the launch",324,110),
            new Step(Task.AIR,"Jump the striped ramp",324,57,0),
            go("Race up the seafront",320,-240)),
        job("After hours","Pax","One pick-up, two drops. Beat the patrols through the old town.",2600,0,
            foot("Grab the chip on foot",310,-230,3),go("First drop",160,-80),
            go("Second drop",-240,-80),lose()),
        job("Breakwater","Juno","Wreck their stock and get our gear back from the docks.",2900,0,
            go("Drive to the shipyard",-400,165),smash(-400,210),
            fight("Clear the dock crew",-400,242,5),foot("Get the gear",-390,247,2),lose()),
        job("Island circuit","Nika","Fast corners, two bridges and one shot at the record.",3400,105,
            go("Start the circuit",-320,320),run("Waterfront straight",-80,320),run("Hard left",160,320),
            run("Through Laguna",160,80),run("Blast north",160,-320),run("Turn west",0,-320),
            run("Cross the channel",-320,-320),run("South to Ironworks",-320,-80),
            run("Finish at the docks",-320,320)),
        job("Last light","Pax","Hit the vault, collect the stones and outrun the whole city.",5000,0,
            go("Drive to Glass Heights",80,-160),fight("Drop the vault guards",92,-158,6),
            foot("Take the diamonds",89,-170,5),go("Reach Vega Pier",320,0),
            lose(),go("Finish at the garage",320,240))
    };
    static String number(int v){return v<10?"0"+v:Integer.toString(v);}
}
