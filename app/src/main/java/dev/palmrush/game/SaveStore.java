package dev.palmrush.game;

import android.content.Context;
import android.content.SharedPreferences;

final class SaveStore {
    private final SharedPreferences prefs;
    SaveStore(Context app){prefs=app.getSharedPreferences("palm-rush",Context.MODE_PRIVATE);}
    Profile load(){
        Profile p=new Profile();
        p.cash=Math.max(0,prefs.getInt("cash",p.cash));
        p.completed=Math.min(Contracts.ALL.length,Math.max(0,prefs.getInt("done",0)));
        p.tapes=prefs.getInt("tapes",0);
        p.engine=tier("engine");p.armor=tier("armor");p.tank=tier("tank");
        p.paint=Math.max(0,Math.min(Profile.PAINT.length-1,prefs.getInt("paint",0)));
        p.escapes=prefs.getInt("escapes",0);p.wins=prefs.getInt("wins",0);
        p.stunts=prefs.getInt("stunts",0);p.record=prefs.getInt("record",0);
        p.music=prefs.getBoolean("music",true);p.sound=prefs.getBoolean("sound",true);
        p.night=prefs.getBoolean("night",false);p.shake=prefs.getBoolean("shake",true);
        p.assisted=prefs.getBoolean("aim",true);
        for(int i=0;i<p.best.length;i++)p.best[i]=prefs.getInt("best"+i,0);
        for(int i=0;i<p.arcade.length;i++)p.arcade[i]=prefs.getInt("arcade"+i,0);
        return p;
    }
    int tier(String name){return Math.max(0,Math.min(3,prefs.getInt(name,0)));}
    void save(Profile p){
        SharedPreferences.Editor e=prefs.edit().putInt("cash",p.cash).putInt("done",p.completed)
            .putInt("tapes",p.tapes).putInt("engine",p.engine).putInt("armor",p.armor).putInt("tank",p.tank)
            .putInt("wins",p.wins).putInt("paint",p.paint).putInt("stunts",p.stunts)
            .putInt("record",p.record).putInt("escapes",p.escapes).putBoolean("music",p.music)
            .putBoolean("sound",p.sound).putBoolean("night",p.night).putBoolean("shake",p.shake)
            .putBoolean("aim",p.assisted);
        for(int i=0;i<p.best.length;i++)e.putInt("best"+i,p.best[i]);
        for(int i=0;i<p.arcade.length;i++)e.putInt("arcade"+i,p.arcade[i]);
        e.apply();
    }
}
