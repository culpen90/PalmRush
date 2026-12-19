#version 300 es
precision highp float;
precision highp sampler2DShadow;
in vec3 vWorld,vNormal,base,shadowCoord;
in vec2 uv;
flat in int mat;
uniform sampler2D labels;
uniform sampler2DShadow depthMap;
uniform vec3 eye;
uniform vec4 headlights;
uniform vec3 patrol;
uniform float time,night,shadows;
out vec4 frag;
const vec3 SUN=vec3(.437,.729,-.526);
float hash(vec2 p){
    vec3 p3=fract(vec3(p.xyx)*.1031);
    p3+=dot(p3,p3.yzx+33.33);
    return fract((p3.x+p3.y)*p3.z);
}
float visibility(float nl){
    vec3 c=shadowCoord;
    float d=max(abs(c.x-.5),abs(c.y-.5));
    if(shadows<.5||d>=.497||c.z>1.)return 1.;
    c.z-=.00036+.00105*(1.-nl);
    vec2 stepUV=vec2(.00036,.00036);
    float shade=(texture(depthMap,c+vec3(stepUV,0.))+
                 texture(depthMap,c-vec3(stepUV,0.))+
                 texture(depthMap,c+vec3(-stepUV.x,stepUV.y,0.))+
                 texture(depthMap,c+vec3(stepUV.x,-stepUV.y,0.)))*.25;
    return mix(shade,1.,smoothstep(.39,.49,d));
}
void main(){
    vec3 V=eye-vWorld;
    float d=length(V);
    V/=max(d,.001);
    vec3 N=normalize(vNormal);
    if(dot(N,V)<0.)N=-N;
    float nl=max(dot(N,SUN),0.);
    float spec=clamp(dot(N,normalize(SUN+V)),0.,1.);
    float vis=visibility(nl);
    vec3 c=base;
    float shine=0.;
    bool emissive=mat==3||mat==7||mat==8;
    if(mat==8){frag=vec4(base,.062);return;}
    if(mat==15){frag=vec4(base,.42*(1.-smoothstep(.17,.5,length(uv-.5))));return;}
    if(mat==14){
        float a=length(uv-.5)*2.;
        if(a>1.)discard;
        frag=vec4(.045,.026,.095,.71*(1.-smoothstep(.28,1.,a)));return;
    }
    if(mat==7)c=texture(labels,uv).rgb;
    if(mat==6){
        vec2 room=floor(uv);
        vec2 p=fract(uv);
        float seed=hash(room+floor(vWorld.yy*.0001));
        float edge=step(.046,p.x)*step(.04,p.y)*step(p.y,.92);
        vec3 wall=mix(base*.74,vec3(.86,.83,.88),.65);
        c=mix(wall,c*(.78+.39*seed),edge);
        c+=vec3(.091,.123,.15)*step(.72,p.y);
        if(seed>.62&&edge>.5&&night>.1){c=mix(c,vec3(1.,.78,.46),.94);emissive=true;}
        shine=edge*.48;
    }
    if(mat==1||mat==2)shine=mat==1?.57:.94;
    if(mat==4||mat==10||mat==11){
        vec2 p=vWorld.xz;
        float grain=hash(floor(p*19.));
        float noise=hash(floor(p*1.7));
        c*=.96+.08*grain+.024*noise;
        if(mat==4){
            vec2 street=abs(fract(p/80.+.5)-.5)*80.;
            float across=min(street.x,street.y);
            c*=1.-.09*smoothstep(6.6,8.,across);
            c+=vec3(.019,.017,.019)*sin(across*2.8);
        }
    }
    if(mat==5){
        vec2 p=vWorld.xz;
        float waves=sin(p.x*.58+p.y*1.29+time*1.93)+sin(p.y*2.52-time*2.1+sin(p.x*.52))*1.4;
        c=mix(vec3(.019,.73,.72),vec3(.11,.41,.68),smoothstep(25.,250.,d));
        c+=.041*waves+smoothstep(2.25,2.4,waves)*vec3(.43,.35,.32);
        c*=mix(vec3(1.),vec3(.17,.26,.43),night);
        emissive=true;
    }
    if(!emissive){
        vec3 ambient=mix(vec3(.67,.69,.83),vec3(.32,.34,.58),night);
        vec3 sun=mix(vec3(.56,.48,.33),vec3(.16,.23,.34),night);
        vec3 lit=ambient+sun*vis*nl+vec3(.045,.017,.015)*max(-N.y,0.);
        c*=lit;
        if(shine>0.){
            vec3 R=reflect(-V,N);
            float fresnel=pow(max(0.,1.-abs(dot(V,N))),3.);
            vec3 env=mix(vec3(.13,.16,.27),vec3(1.,.74,.52),smoothstep(-.07,.06,R.y));
            env=mix(env,vec3(.19,.7,.96),smoothstep(.03,.47,R.y));
            env=mix(env,vec3(.27,.21,.53),night);
            float band=smoothstep(.13,.15,R.y)*(1.-smoothstep(.15,.26,R.y));
            c=mix(c,env,shine*(.26+.46*fresnel));
        if(mat==1) {
            c+=base*.17+vec3(.08,.04,.02)*max(0.,N.y);
            c+=vec3(.28,.23,.18)*smoothstep(.78,1.,abs(dot(V,N)))*vis;
        }
            c+=shine*(vec3(.86,.86,.97)*(.18*band+.9*pow(spec,74.)*vis)+fresnel*.25);
        }
        if(night>.2){
            vec2 q=abs(fract((vWorld.xz+40.)/80.)-.5)*80.;
            float pool=1.-smoothstep(.0,11.,length(q-vec2(8.,19.)));
            c+=pool*vec3(.32,.175,.069)*max(0.,N.y);
            if(headlights.z!=0.||headlights.w!=0.){
                vec2 rel=vWorld.xz-headlights.xy;
                float longitudinal=dot(rel,headlights.zw);
                float lateral=abs(dot(rel,vec2(-headlights.w,headlights.z)));
                float reach=1.-smoothstep(5.,28.,longitudinal);
                float cone=(1.-smoothstep(.04,.36,abs(lateral-.76)/max(.1,longitudinal)))*reach;
                c+=vec3(.47,.42,.285)*cone*smoothstep(1.37,4.,longitudinal)*(1.-smoothstep(1.,3.3,vWorld.y));
                c+=vec3(.29,.018,.036)*(1.-smoothstep(0.,2.56,length(vec2(lateral-.71,longitudinal+2.2))))*(1.-smoothstep(0.,1.,vWorld.y));
            }
            float pulse=sin(time*22.)*.5+.5;
            c+=mix(vec3(.36,.024,.068),vec3(.024,.103,.51),pulse)
                *(1.-smoothstep(0.,9.,length(patrol.xy-vWorld.xz)))*patrol.z;
        }
    }else if(mat!=5)c*=1.075;
    float haze=1.-exp(-d*.00208);
    if(mat==5)haze*=.62;
    vec3 fog=mix(vec3(.96,.754,.719),vec3(.173,.176,.355),night);
    c=mix(c,fog,haze);
    frag=vec4(c,1.);
}
