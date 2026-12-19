package dev.palmrush.game;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Process;
import android.util.Log;
import java.util.concurrent.ConcurrentLinkedQueue;
import static dev.palmrush.game.Game.*;
import static dev.palmrush.game.Maths.*;

/** Original sequenced synth soundtrack, motor, tires, patrols and short one-shot voices. */
final class Synth implements Runnable,Game.Sound {
    private static final int RATE=24000,STEP=3000;
    private static final float[] WAVE=new float[4096];
    private static final float[] NOTES=new float[104];
    private static final int[] BASS={40,36,43,38,40,36,43,45};
    private static final int[] CHORD={0,7,12,7,15,14,7,12,0,7,12,19,14,12,7,12};
    private static final int[] LEAD={76,0,79,0,83,0,81,79,78,0,74,0,0,76,0,0,
            72,0,76,0,79,0,83,0,81,0,79,78,76,0,0,0};
    static {
        for(int i=0;i<WAVE.length;i++)WAVE[i]=sin(TAU*i/WAVE.length);
        for(int i=0;i<NOTES.length;i++)NOTES[i]=(float)(440*Math.pow(2,(i-69)/12.0));
    }
    private final ConcurrentLinkedQueue<Integer> queue=new ConcurrentLinkedQueue<>();
    private final Voice[] voices=new Voice[12];
    private volatile boolean running,music,sound;
    private volatile float motor,police,skid,gain,rotors;
    private Thread thread;
    private int sample,seed=194,head;
    private float rpm,phase,lfo,sirenPhase,amp;
    private static float wave(float cycles){return WAVE[(int)(cycles*4096)&4095];}
    private static final class Voice {
        int id;
        int age=99999;
        float length;
        void start(int type){
            age=0;id=type;
            length=switch(id){
                case START,SUCCESS -> 1.02f;
                case FAIL,BOOM,BOOST -> .76f;
                case JUMP,COIN,ALERT -> .37f;
                case CRASH,SLAM,DOOR -> .26f;
                default -> .14f;
            };
        }
        float value(float noise){
            if(age>=length*RATE)return 0;
            float t=age++/(float)RATE,q=t/length,env=(1-q)*(1-q);
            float note=switch(id){
                case CLICK -> wave(860*t)*.14f;
                case TICK -> wave(999*t)*.19f;
                case START,SUCCESS -> {
                    int k=(int)(q*6);
                    int n=switch(k){case 0->64;case 1->67;case 2->71;case 3->76;case 4->79;default->83;};
                    yield wave(t*NOTES[n])*.22f*(1-q*.45f)/Math.max(.1f,env);
                }
                case COIN -> wave(t*(q<.3f?880:1320))*.27f;
                case FAIL -> wave(244*t-94*t*t)*.32f;
                case JUMP -> wave(125*t+361*t*t)*.21f;
                case ALERT -> wave(426*t+216*t*t)*.25f;
                case SHOT,HIT -> (noise*.43f+wave(173*t-551*t*t)*.44f)*(id==HIT?.36f:1);
                case BOOST -> noise*.21f+wave(103*t+122*t*t)*.18f;
                case DOOR -> wave(98*t)*.29f+noise*.22f;
                case BOOM,SLAM,CRASH -> noise*.36f+wave(76*t-51*t*t)*.47f;
                default -> 0;
            };
            return note*env;
        }
    }
    Synth(){for(int i=0;i<voices.length;i++)voices[i]=new Voice();}
    @Override public void play(int id){if(sound&&running)queue.offer(id);}
    void update(Game g){
        music=g.profile.music;sound=g.profile.sound;
        boolean active=g.screen==Screen.PLAY;
        gain=active||g.screen==Screen.TITLE?.84f:.35f;
        motor=active&&g.driving()&&sound?42+g.speed()*2.54f+(g.input.gas?21:0):0;
        police=active&&sound?g.siren:0;
        rotors=active&&sound?g.helicopter.light:0;
        skid=active&&sound&&g.driving()&&g.ride.sliding?.092f:0;
    }
    synchronized void start(){
        if(running)return;
        running=true;thread=new Thread(this,"Palm Rush audio");thread.start();
    }
    synchronized void stop(){
        running=false;queue.clear();
        if(thread!=null)try{thread.join(600);}catch(InterruptedException e){Thread.currentThread().interrupt();}
        thread=null;
    }
    private float score(float noise){
        int step=sample/STEP,bar=(step/16)%8,s=step%16;
        float t=(sample%STEP)/(float)RATE;
        float beat=t+(s%4)*.125f;
        int root=BASS[bar];
        float bass=NOTES[root-12]*(s%8==6?2:1);
        float punch=Math.max(0,1-beat*5.1f);
        float kick=wave(106*beat-166*beat*beat)*punch*.18f;
        float snare=(s%8==4?noise*.093f:0)*(1-t*8);
        float hat=(s%2==0?.045f:.017f)*noise*Math.max(0,1-25*t);
        float sub=wave(beat*bass)*.087f+wave(beat*bass*2)*.037f;
        int offset=CHORD[s];if(offset==15&&(bar==1||bar==2||bar==5||bar==6))offset=16;
        float note=NOTES[root+offset+12];
        float arp=(wave(t*note)+.3f*wave(t*note*2.01f))*(1-t*8)*.046f;
        int lead=LEAD[(step/2)%32];
        float l=t+(s%2)*.125f;
        float top=lead==0||step<32?0:(wave(l*NOTES[lead])+wave(l*NOTES[lead]*1.006f))*.039f*(1-4*l);
        sub*=Math.min(1,beat*91)*Math.min(1,(.5f-beat)*36);
        return kick+snare+hat+sub+arp+top;
    }
    void mixAudio(short[] buffer){
        Integer id;
        while((id=queue.poll())!=null)voices[head++%voices.length].start(id);
        float m=motor,p=police,k=skid,rotor=rotors,vol=music?gain:0;
        for(int i=0;i<buffer.length;i++){
            seed=seed*1664525+1013904223;
            float noise=seed*(1f/2147483648f);
            amp+=(vol-amp)*.003f;
            float value=amp>0.001f?score(noise)*amp:0;
            sample=(sample+1)%(STEP*256);
            if(m>0){
                rpm+=(m-rpm)*.003f;phase=(phase+rpm/RATE)%1;
                value+=.085f*wave(phase)+.04f*wave(phase*2)+.026f*wave(phase*4+noise*.08f)+noise*k;
            }
            if(rotor>0){
                float throb=wave(sample*.000625f);
                value+=rotor*.062f*throb*throb*(wave(sample*.0025f)+.48f*noise);
            }
            if(p>0){
                lfo=(lfo+.000063f)%1;
                sirenPhase=(sirenPhase+(696+wave(lfo)*202)/RATE)%1;
                value+=wave(sirenPhase)*.078f*p;
            }
            for(Voice v:voices)value+=v.value(noise);
            buffer[i]=(short)(clamp(value,-.98f,.98f)*27500);
        }
    }
    @Override public void run(){
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
        AudioTrack track=null;
        try{
            int size=AudioTrack.getMinBufferSize(RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);
            track=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setBufferSizeInBytes(Math.max(3072,size)).setTransferMode(AudioTrack.MODE_STREAM).build();
            short[] data=new short[512];
            track.play();
            while(running&&Thread.currentThread()==thread){
                mixAudio(data);if(track.write(data,0,data.length)<0)break;
            }
        }catch(RuntimeException e){Log.w("PalmRush","Audio disabled",e);}
        finally{if(track!=null)track.release();}
    }
}
