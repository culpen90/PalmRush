#version 300 es
precision highp float;
uniform sampler2D frame;
uniform vec2 pixel;
uniform float night,boost;
in vec2 uv;
out vec4 frag;
float intensity(vec3 c){return dot(c,vec3(.25,.58,.17));}
vec3 glare(vec2 p){
    vec3 c=texture(frame,p).rgb;
    return c*smoothstep(.72,.99,max(max(c.r,c.g),c.b));
}
void main(){
    vec3 c=texture(frame,uv).rgb;
    float nw=intensity(texture(frame,uv-pixel*.78).rgb);
    float se=intensity(texture(frame,uv+pixel*.78).rgb);
    float sw=intensity(texture(frame,uv+vec2(-.78,.78)*pixel).rgb);
    float ne=intensity(texture(frame,uv+vec2(.78,-.78)*pixel).rgb);
    float mid=intensity(c);
    float hi=max(mid,max(max(nw,ne),max(sw,se)));
    float lo=min(mid,min(min(nw,ne),min(sw,se)));
    if(hi-lo>max(.052,hi*.109)){
        vec2 edge=vec2(sw+se-nw-ne,nw+sw-ne-se);
        edge=clamp(edge/(min(abs(edge.x),abs(edge.y))+.067),vec2(-5.),vec2(5.))*pixel;
        vec3 a=(texture(frame,uv+edge*.18).rgb+texture(frame,uv-edge*.18).rgb)*.5;
        vec3 b=a*.5+.25*(texture(frame,uv+edge*.44).rgb+texture(frame,uv-edge*.44).rgb);
        float q=intensity(b);
        c=mix(c,q<lo||q>hi?a:b,.86);
    }
    vec2 p=uv-.5;
    if(night>.5){
        vec3 bloom=(glare(uv+pixel*vec2(3.,0.))+glare(uv+pixel*vec2(-3.,0.))+
            glare(uv+pixel*vec2(0.,3.))+glare(uv-pixel*vec2(0.,3.)))*.25;
        c+=bloom*.19;
    }
    if(boost>.01){
        vec3 streak=(texture(frame,uv-p*.025).rgb+texture(frame,uv-p*.063).rgb)*.5;
        c=mix(c,streak,smoothstep(.21,.64,length(p))*.45*boost);
    }
    c=mix(vec3(intensity(c)),c,1.12);
    c=clamp((c-.47)*1.055+.478,0.,1.);
    c*=1.-dot(p,p)*.25;
    frag=vec4(c,1.);
}
