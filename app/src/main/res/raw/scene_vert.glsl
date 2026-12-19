#version 300 es
precision highp float;
layout(location=0) in vec3 pos;
layout(location=1) in vec3 normal;
layout(location=2) in vec4 attr;
uniform mat4 viewProj, model, sunMatrix;
uniform vec3 paint;
uniform float time,brake;
out vec3 vWorld,vNormal,base,shadowCoord;
out vec2 uv;
flat out int mat;
void main(){
    uint rgb=uint(attr.x+0.01);
    int m=int(attr.y);
    base=vec3(rgb>>16u,(rgb>>8u)&255u,rgb&255u)/255.;
    if(m==9){base=paint;m=1;}
    if(m==12){base=mix(base*.8,vec3(1.,.39,.23),brake);m=3;}
    if(m==13){
        base*=.47+.82*step(0.,sin(time*22.)*(base.r-base.b));m=3;
    }
    vec4 world=model*vec4(pos,1.);
    vWorld=world.xyz;
    vNormal=mat3(model)*normal;
    uv=attr.zw;mat=m;
    shadowCoord=(sunMatrix*world).xyz*.5+.5;
    gl_Position=viewProj*world;
}
