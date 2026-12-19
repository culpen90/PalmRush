package dev.palmrush.game;

/** Coordinates are metres. Heading zero looks north (-Z), positive turns go right. */
final class Maths {
    static final float PI = (float)Math.PI, TAU = PI * 2, HALF = PI * .5f;
    static float sin(float v) { return (float)Math.sin(v); }
    static float cos(float v) { return (float)Math.cos(v); }
    static float sq(float x) { return x*x; }
    static float len(float x,float z) { return (float)Math.sqrt(x*x+z*z); }
    static float dist(float x,float z,float a,float b) { return len(x-a,z-b); }
    static float clamp(float v,float min,float max) { return Math.max(min,Math.min(v,max)); }
    static float mix(float a,float b,float t) { return a+t*(b-a); }
    static float approach(float a,float b,float n) { return a+clamp(b-a,-n,n); }
    static float angle(float x,float z) { return (float)Math.atan2(x,-z); }
    static float wrap(float a) {
        a %= TAU;
        return a>PI ? a-TAU : a < -PI ? a+TAU : a;
    }
    static float turn(float a,float b,float amount) { return wrap(a+wrap(b-a)*amount); }
}
