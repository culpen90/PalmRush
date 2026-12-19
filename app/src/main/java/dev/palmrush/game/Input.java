package dev.palmrush.game;

/** Continuous controls plus one-shot edges. All changes are serialized with simulation ticks. */
final class Input {
    float x,y;
    boolean gas,brake,drift,boost,fire,tapFire,jump,interact;
    void clear(){x=y=0;gas=brake=drift=boost=fire=tapFire=jump=interact=false;}
}
