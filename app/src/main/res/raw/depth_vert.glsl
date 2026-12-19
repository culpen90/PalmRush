#version 300 es
layout(location=0) in vec3 pos;
layout(location=2) in vec4 attr;
uniform mat4 sunMatrix,model;
void main(){
    gl_Position=attr.y==14.?vec4(0.,0.,2.,1.):sunMatrix*model*vec4(pos,1.);
}
