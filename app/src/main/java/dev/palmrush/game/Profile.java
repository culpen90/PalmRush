package dev.palmrush.game;

/** Only banked progress is persisted. Road traffic and encounters are rebuilt on launch. */
final class Profile {
    static final int[] PAINT={0xff472d,0x00d7c6,0xffc02d,0xa471ff,0x2592ff,0xf5f1da,0x242038,0xff488c};
    static final String[] NAMES={"Vermilion","Lagoon","Saffron","Iris","Cobalt","Porcelain","Carbon","Guava"};
    int cash=250,completed,engine,armor,tank,paint,tapes,wins,escapes,record,stunts;
    final int[] best=new int[Contracts.ALL.length],arcade=new int[Arcade.NAMES.length];
    boolean music=true,sound=true,night=false,shake=true,assisted=true;
    int revision;
    void save(){revision++;}
    int tier(int i){return i==0?engine:i==1?armor:tank;}
    int cost(int i){return (tier(i)+1)*600;}
    boolean buy(int i) {
        int price=cost(i);
        if(tier(i)>=3||cash<price)return false;
        cash-=price;
        if(i==0)engine++;else if(i==1)armor++;else tank++;
        save();return true;
    }
}
