#version 300 es
precision highp float;
in vec3 ray;
out vec4 frag;
uniform float time,night;
float hash(vec2 a){return fract(sin(dot(a,vec2(127.1,311.7)))*43758.5453);}
float noise(vec2 p){
    vec2 i=floor(p),f=fract(p);
    f=f*f*(3.-2.*f);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1)),f.x),f.y);
}
void main(){
    vec3 r=normalize(ray);
    float h=max(r.y,0.);
    vec3 sunset=mix(vec3(1.,.568,.49),vec3(1.,.773,.624),smoothstep(.0,.16,h));
    sunset=mix(sunset,vec3(.27,.76,.93),smoothstep(.09,.395,h));
    sunset=mix(sunset,vec3(.06,.34,.69),smoothstep(.34,.99,h));
    vec3 sky=mix(sunset,mix(vec3(.38,.23,.49),vec3(.032,.061,.18),smoothstep(-.04,.54,h)),night);
    float sun=length(r-normalize(vec3(.5,.245,-.94)));
    sky+=vec3(1.,.62,.21)*exp(-sun*6.)*.61*(1.-night);
    sky=mix(sky,mix(vec3(1.,1.,.846),vec3(.86,.98,1.),night),1.-smoothstep(.093,.096,sun));
    if(h>.022){
        vec2 p=(r.xz/h+vec2(time*.019,0.))*vec2(.87,2.9);
        float n=.61*noise(p)+.24*noise(p*2.2)+.15*noise(p*4.);
        float t=smoothstep(.565,.599,n)*smoothstep(.05,.25,h);
        sky=mix(sky,mix(vec3(1.,.939,.875),vec3(.21,.21,.42),night),t*.73);
        sky+=step(.998,hash(floor(r.xy*450.)))*night*.6;
    }
    frag=vec4(sky,1.);
}
