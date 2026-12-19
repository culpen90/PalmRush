package dev.palmrush.game;

import static dev.palmrush.game.Actors.*;
import static dev.palmrush.game.Actors.Car.*;
import static dev.palmrush.game.Actors.Effect.*;
import static dev.palmrush.game.Maths.*;
import static dev.palmrush.game.Mesh.*;

final class Models {
    static final int INK=0x17182b, BLACK=0x0e1220, RIM=0xcacece, WHITE=0xfff4dc,
            WINDOW=0x274766, RED=0xff3229, TINT=0x99bcd4;
    static void car(Mesh m,int type,boolean detail){
        boolean sport=type==SPORT||type==BUGGY,van=type==VAN,cop=type==COP,taxi=type==TAXI;
        int c=cop?0xf2f4f0:taxi?0xffb41f:0xffffff,mat=cop||taxi?PAINT:LIVERY;
        float L=van?2.47f:2.19f,w=sport?1.035f:1,h=van?1.19f:sport?.9f:1.03f;
        float back=sport?1.66f:1.49f,top=van?2.29f:sport?1.39f:1.61f;
        m.box(0,.33f,0,1.91f,.35f,L*2-.22f,INK);
        m.frustum(0,.26f,0,w*1.91f,L*2-.17f,0,.67f,0,w*2,L*2,c,mat);
        m.frustum(0,.67f,0,w*2,L*2,0,h,.045f,w*1.86f,L*2-.16f,c,mat);
        if(van){
            m.frustum(0,h,.21f,1.93f,4.38f,0,top,.49f,1.82f,3.78f,c,mat);
            m.quad(.84f,h,-2,-.84f,h,-2,-.8f,top-.09f,-1.46f,.8f,top-.09f,-1.46f,WINDOW,GLASS);
            for(int s=-1;s<=1;s+=2){
                m.box(.957f*s,1.63f,-.79f,.023f,.83f,.94f,WINDOW,GLASS);
                m.box(.96f*s,1.48f,.91f,.03f,.47f,2.72f,WHITE);
                m.box(.471f*s,1.67f,2.435f,.83f,.73f,.042f,WINDOW,GLASS);
                m.box(.83f*s,1.08f,L+.02f,.26f,.68f,.05f,RED,BRAKE);
            }
            m.box(0,1.54f,2.445f,.055f,1.35f,.06f,INK);
        }else{
            float front=-1.24f,roofFront=sport?-.39f:-.57f,roofBack=sport?.82f:.9f;
            m.frustum(0,h-.04f,(front+back)*.5f,1.87f,back-front,0,top,(roofBack+roofFront)*.5f,1.51f,roofBack-roofFront,WINDOW,GLASS);
            m.frustum(0,top-.042f,(roofBack+roofFront)*.5f,1.59f,roofBack-roofFront+.11f,
                0,top+.026f,(roofBack+roofFront)*.5f,1.52f,roofBack-roofFront,c,mat);
            for(int s=-1;s<=1;s+=2){
                m.pole(s*.917f,h,front,s*.741f,top,roofFront,.045f,INK);
                m.tube(s*.92f,h,back-.04f,s*.726f,top,roofBack-.02f,sport?.134f:.089f,.067f,6,c,mat);
                m.pole(s*.913f,h,.34f,s*.765f,top,.36f,.05f,INK);
                m.box(s*.951f,h-.01f,.08f,.066f,.06f,2.78f,INK);
            }
        }
        if(cop||taxi){
            m.box(0,top+.094f,0,1.46f,.09f,.38f,INK);
            if(cop){
                m.box(-.36f,top+.2f,0,.69f,.16f,.33f,0xff193d,FLASH);
                m.box(.36f,top+.2f,0,.69f,.16f,.33f,0x218bff,FLASH);
                m.box(0,h+.031f,-1.69f,1.74f,.061f,.75f,INK);
                m.label(0,h-.143f,L+.012f,.94f,.22f,26);
            }else{
                m.box(0,top+.22f,0,.82f,.3f,.27f,0xffd251,LIGHT);
                m.label(0,top+.22f,.143f,.75f,.22f,31);
            }
        }
        m.box(0,.485f,-L,1.3f,.27f,.034f,BLACK);
        m.box(0,.215f,-L+.006f,2.01f,.097f,.14f,INK);
        m.box(0,.24f,L-.01f,1.99f,.12f,.13f,INK);
        m.box(0,.513f,L+.03f,1.79f,.17f,.072f,INK);
        if(!van){
            m.box(0,h-.18f,L-.006f,1.91f,.25f,.07f,BLACK);
            if(sport)m.box(0,h-.172f,L+.043f,1.78f,.037f,.03f,RED,BRAKE);
        }
        for(int s=-1;s<=1;s+=2){
            float X=s*.69f;
            m.box(X,.728f,-L-.003f,.54f,.19f,.06f,0x152234);
            m.box(X,.741f,-L-.04f,.49f,.112f,.034f,0xfff3b3,LIGHT);
            if(!van) {
                m.box(s*.722f,h-.166f,L+.047f,.439f,.128f,.05f,RED,BRAKE);
                if(sport)for(int i=0;i<3;i++)m.box(s*(.56f+.13f*i),h-.165f,L+.08f,.052f,.14f,.029f,0xff9185,BRAKE);
            }
            m.box(1.019f*s,.286f,.02f,.087f,.15f,2.18f,INK);
            m.box(1.054f*s,h+.08f,-.903f,.267f,.148f,.24f,c,mat);
            m.box(1.077f*s,h+.08f,-.774f,.214f,.09f,.028f,TINT,GLASS);
            if(cop)m.box(1.009f*s,.639f,0,.036f,.54f,2.05f,INK);
            if(taxi)m.box(1.009f*s,.65f,0,.036f,.15f,2.17f,INK);
            if(detail) {
                m.box(s*1.005f,h-.116f,.139f,.048f,.044f,.23f,INK);
                m.tube(X,.306f,L-.08f,X,.306f,L+.114f,.124f,.124f,10,RIM,PAINT);
                m.tube(X,.306f,L+.107f,X,.306f,L+.128f,.089f,.089f,10,BLACK,MATTE);
            }
            for(int t=-1;t<=1;t+=2){
                float z=(van?1.59f:1.39f)*t;
                int n=detail?14:8;
                m.tube(.81f*s,.408f,z,1.071f*s,.408f,z,.419f,.419f,n,BLACK,MATTE);
                m.tube(1.07f*s,.408f,z,1.09f*s,.408f,z,.294f,.293f,n,0x9298a3,PAINT);
                if(detail){
                    m.tube(1.084f*s,.408f,z,1.096f*s,.408f,z,.243f,.243f,n,0x293048,MATTE);
                    for(int i=0;i<5;i++){
                        float a=i*TAU/5;
                        m.tube(1.11f*s,.408f,z,1.11f*s,.408f+cos(a)*.243f,z+sin(a)*.243f,.048f,.027f,4,RIM,PAINT);
                    }
                }
            }
        }
        if(sport){
            for(int s=-1;s<=1;s+=2){
                m.box(.668f*s,1.05f,1.939f,.082f,.36f,.169f,INK);
                m.box(s*.995f,1.189f,1.963f,.072f,.189f,.46f,INK);
                m.box(.22f*s,h+.006f,-1.666f,.26f,.016f,.69f,INK);
                m.box(.22f*s,top+.033f,.216f,.26f,.017f,1.19f,INK);
                m.box(.22f*s,h+.009f,1.86f,.26f,.022f,.51f,INK);
            }
            m.box(0,1.179f,1.958f,2.035f,.076f,.36f,INK);
            m.box(0,1.183f,2.144f,1.89f,.044f,.019f,c,mat);
            if(type==BUGGY)for(int i=0;i<4;i++)m.box(-.57f+.38f*i,top+.14f,-.21f,.28f,.24f,.23f,WHITE,LIGHT);
        }
        m.box(0,.505f,L+.072f,.5f,.184f,.033f,0xfff0bd);
        if(detail)m.label(0,.51f,L+.093f,.47f,.142f,40);
    }
    static final int[] SHIRTS={0xfa4d35,0x007e89,0xeeba38,0x4778cf,0xf47183,0xf3e9d3,0x6446a9,0x372846};
    static final int[] SKIN={0xaa6038,0x794636,0xd79060,0x9d5d43,0xeaa077,0x734539,0xffbc80,0xbd7449};
    static void person(Mesh m,Person p,boolean gun,boolean detail){
        m.origin(p.x,p.y,p.z,p.a);
        boolean hero=p.style==0;
        float stride=clamp(p.speed()/5,0,1),phase=sin(p.stride)*stride;
        float bob=Math.abs(phase)*.083f;
        int jacket=p.hit>0?0xff573b:SHIRTS[p.style],pants=hero?0x22273b:0x28324a,skin=SKIN[p.style];
        if(p.y>.01f){phase=.82f;bob=0;}
        float hip=.834f+bob,shoulder=1.428f+bob;
        m.frustum(0,hip,0,.44f,.31f,0,shoulder+.016f,-.074f,.563f,.322f,jacket,MATTE);
        m.box(0,hip+.021f,0,.461f,.09f,.343f,hero?0xffc755:INK);
        m.box(0,shoulder+.06f,-.067f,.177f,.21f,.181f,skin);
        m.frustum(0,shoulder+.08f,-.095f,.27f,.28f,0,shoulder+.405f,-.093f,.32f,.33f,skin,MATTE);
        m.box(0,shoulder+.396f,-.083f,.355f,.174f,.371f,INK);
        m.box(0,shoulder+.298f,.047f,.347f,.218f,.132f,INK);
        if(hero){
            m.box(0,shoulder+.494f,-.05f,.293f,.097f,.277f,INK);
            m.box(0,shoulder+.36f,-.101f,.36f,.058f,.363f,0x078a91);
            m.box(0,shoulder-.076f,.087f,.399f,.151f,.14f,0xb12c3e);
            m.box(0,shoulder-.116f,.143f,.323f,.084f,.082f,0xff7947);
            // Lightning patch on the back of the jacket.
            m.tri(-.16f,hip+.206f,.16f,.02f,hip+.424f,.136f,.116f,hip+.424f,.136f,0xffe38a,LIGHT);
            m.tri(-.114f,hip+.072f,.19f,.018f,hip+.30f,.16f,.153f,hip+.30f,.16f,0xffe38a,LIGHT);
            m.box(0,hip+.29f,-.214f,.176f,.46f,.051f,WHITE);
        }
        if(p.rival){
            m.box(0,shoulder+.18f,-.131f,.342f,.15f,.321f,0x992944);
            m.box(0,shoulder+.43f,-.147f,.417f,.11f,.49f,0x7333b2);
        }
        if(detail)m.box(0,shoulder+.283f,-.265f,.336f,.083f,.041f,INK);
        for(int s=-1;s<=1;s+=2){
            float swing=phase*s,kneeZ=-swing*.228f-.1f,
                footZ=-swing*.407f,lift=Math.max(0,cos(p.stride)*s)*stride*.33f;
            if(p.y>.01f)lift=s==1?.3f:.08f;
            float kneeY=.49f+lift*.41f;
            int sides=detail?7:4;
            m.tube(s*.114f,hip,0,s*.133f,kneeY,kneeZ,.132f,.098f,sides,pants,MATTE);
            m.tube(s*.133f,kneeY,kneeZ,s*.133f,.128f+lift,footZ,.103f,.084f,sides,pants,MATTE);
            m.box(s*.133f,.108f+lift,footZ-.041f,.214f,.163f,.326f,WHITE);
            if(detail)m.box(s*.133f,.057f+lift,footZ-.041f,.219f,.061f,.339f,hero?0xff5933:INK);
            float arm=swing*.289f;
            float elbow=gun?-.339f:arm+.022f,hand=gun?-.728f:arm*1.18f-.261f;
            float ey=shoulder-(gun?.184f:.26f),hy=shoulder-(gun?.034f:.48f-Math.abs(arm)*.73f);
            float hx=gun?.074f:s*.318f;
            m.tube(s*.244f,shoulder-.05f,-.079f,s*.343f,ey,elbow,.136f,.095f,sides,jacket,MATTE);
            m.tube(s*.343f,ey,elbow,hx,hy,hand,.102f,.072f,sides,hero?0xf5debe:skin,MATTE);
            m.box(hx,hy,hand,.142f,.157f,.158f,skin);
        }
        if(gun){
            m.box(.078f,shoulder+.073f,-.84f,.115f,.128f,.401f,BLACK);
            m.box(.078f,shoulder-.021f,-.72f,.099f,.233f,.103f,INK);
        }
    }
    static void animate(Mesh m,Game g){
        m.reset();
        boolean title=g.screen==Game.Screen.TITLE;
        for(int i=0;i<g.cars.size();i++){
            Car c=g.cars.get(i);
            if(c.distance(g.x(),g.z())>83)continue;
            m.origin(c.x,.039f,c.z,c.a);
            m.flat(0,0,0,2.83f,5.58f,0x302b45,SHADOW);
            if(c.nitro)for(int s=-1;s<=1;s+=2){
                float L=1.89f+.34f*sin(g.time*50);
                m.tube(s*.69f,.27f,2.22f,s*.69f,.26f,2.33f+L,.17f,.006f,7,0x1eacff,LIGHT);
                m.tube(s*.69f,.27f,2.2f,s*.69f,.26f,2.8f,.19f,.066f,7,0xc4ffff,LIGHT);
            }
        }
        if(!g.driving()&&!title){
            person(m,g.player,g.gunTimer>-.41f||g.input.fire,true);
            m.origin(g.x(),.048f,g.z(),0);
            m.flat(0,0,0,1.3f,1.2f,INK,SHADOW);
        }
        for(int i=0;i<g.crowd.size();i++){
            Person p=g.crowd.get(i);
            float d=p.distance(g.x(),g.z());if(d<76)person(m,p,false,d<19);
        }
        for(int i=0;i<g.rivals.size();i++){
            Person p=g.rivals.get(i);
            person(m,p,true,true);
            m.origin(p.x,2.52f+sin(g.time*3)*.1f,p.z,g.yaw);
            m.tri(-.263f,.19f,0,0,-.13f,0,.263f,.19f,0,0xff3661,LIGHT);
        }
        for(int i=0;i<g.crates.size();i++){
            Body b=g.crates.get(i);m.origin(b.x,0,b.z,b.a);
            m.box(0,.89f,0,1.81f,1.78f,1.81f,0xe7463b);
            for(int s=-1;s<=1;s+=2)m.box(s*.58f,.91f,0,.18f,1.86f,1.93f,0xffc447,LIGHT);
        }
        if(title)return;
        g.helicopter.draw(m,g.clock);
        for(int i=0;i<City.TAPES.length;i++){
            if((g.profile.tapes&(1<<i))!=0)continue;
            float x=City.TAPES[i][0],z=City.TAPES[i][1];
            if(dist(g.x(),g.z(),x,z)>99)continue;
            m.origin(x,1.38f+.22f*sin(g.time*3),z,g.time*2);
            m.box(0,0,0,1.34f,.89f,.21f,0x11fac4,LIGHT);
            m.box(0,.08f,0,1.14f,.5f,.257f,INK);
            for(int s=-1;s<=1;s+=2)m.tube(s*.31f,.082f,-.142f,s*.31f,.082f,.142f,.146f,.146f,8,WHITE,LIGHT);
            m.origin(x,0,z,0);m.ring(0,.065f,0,1.21f,.1f,18,0x23ffce,LIGHT);
        }
        if(g.destination){
            int c=g.waypoint?0x24ffe0:0xffc024;
            float dx=g.destinationX,dz=g.destinationZ;
            boolean onCar=g.task()==Contracts.Task.RIDE||g.task()==Contracts.Task.VAN;
            float size=onCar?2.73f:g.task()==Contracts.Task.FOOT?3:5.51f;
            m.origin(dx,0,dz,g.yaw);
            m.ring(0,.06f,0,size,.21f,36,c,LIGHT);
            m.ring(0,.055f,0,size+.27f,.063f,36,WHITE,LIGHT);
            if(g.destinationDist>3){
                float y=2.69f+.18f*sin(g.time*4);
                float k=clamp(g.destinationDist*.039f,.73f,2.4f);
                for(int s=-1;s<=1;s+=2)m.quad(0,y,0,s*k*.8f,y+.56f*k,0,s*k*.8f,y+.96f*k,0,0,y+.43f*k,0,c,LIGHT);
            }
            if(!g.waypoint&&g.task()==Contracts.Task.FOOT){
                m.origin(dx,.93f+.13f*sin(g.clock*3),dz,g.clock*1.37f);
                m.box(0,0,0,1.12f,.72f,.41f,0x282344);
                m.box(0,.04f,0,1.16f,.11f,.44f,0xffc844,LIGHT);
                m.box(0,.487f,0,.49f,.066f,.15f,INK);
                for(int s=-1;s<=1;s+=2){
                    m.box(.21f*s,.401f,0,.07f,.148f,.13f,INK);
                    m.box(.37f*s,0,0,.087f,.74f,.447f,0x9a7960);
                }
                m.origin(dx,0,dz,g.yaw);
            }
            if(!onCar){
                for(int i=0;i<10;i++){
                    float t=i*TAU/10+g.time*.36f;
                    m.box(sin(t)*size,.47f,cos(t)*size,.082f,.88f,.082f,c,LIGHT);
                }
            }
        }
        for(Effect e:g.effects){
            if(e.age>=e.duration)continue;
            float q=e.age/e.duration,s=e.size*(1-q);
            m.origin(e.x,e.y,e.z,e.a);
            switch(e.type){
                case BEAM -> m.tube(0,0,0,e.ex-e.x,e.ey-e.y,e.ez-e.z,s,s,4,e.color,LIGHT);
                case TRACK -> m.flat(0,0,0,e.size,1.16f,e.color,MATTE);
                case SMOKE -> m.box(0,0,0,s,s,s,e.color,MATTE);
                default -> m.box(0,0,0,s,s,s,e.color,LIGHT);
            }
        }
    }
}
