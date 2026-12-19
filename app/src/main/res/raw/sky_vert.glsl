#version 300 es
precision highp float;
uniform mat4 inverseVP;
uniform vec3 eye;
out vec3 ray;
void main(){
    vec2 pos=vec2(gl_VertexID==1?3.:-1.,gl_VertexID==2?3.:-1.);
    vec4 p=inverseVP*vec4(pos,1.,1.);
    ray=p.xyz/p.w-eye;
    gl_Position=vec4(pos,1.,1.);
}
