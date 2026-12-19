package dev.palmrush.game;

import java.util.Arrays;
import static dev.palmrush.game.Maths.*;

/**
 * Small immediate-mode modeller. Six vertices per quad keep generated city chunks
 * in one buffer and one draw. The renderer never allocates objects per triangle.
 */
final class Mesh {
    static final int STRIDE=10;
    static final int MATTE=0, PAINT=1, GLASS=2, LIGHT=3, ROAD=4, SEA=5,
            WINDOWS=6, LABEL=7, GLOW=8, LIVERY=9, GRASS=10, SAND=11, BRAKE=12, FLASH=13, SHADOW=14, SPOT=15;
    float[] data;
    int ptr;
    private float ox,oy,oz,cos=1,sin;
    private float nx,ny,nz;
    private final float[] px=new float[16],py=new float[16],pz=new float[16];
    Mesh(){this(8192);}
    Mesh(int vertices){data=new float[vertices*STRIDE];}
    void reset(){ptr=0;origin(0,0,0,0);}
    void origin(float x,float y,float z,float angle) {
        ox=x;oy=y;oz=z;sin=sin(angle);cos=cos(angle);
    }
    void ensure(int n){
        if(ptr+STRIDE*n>data.length)data=Arrays.copyOf(data,Math.max(ptr+STRIDE*n,data.length*3/2));
    }
    private void normal(float x,float y,float z){
        float inv=1/(float)Math.sqrt(Math.max(.0000001f,x*x+y*y+z*z));
        nx=(x*cos-z*sin)*inv;ny=y*inv;nz=(z*cos+x*sin)*inv;
    }
    private void vertex(float x,float y,float z,int color,int mat,float u,float v){
        data[ptr++]=ox+x*cos-z*sin;data[ptr++]=oy+y;data[ptr++]=oz+z*cos+x*sin;
        data[ptr++]=nx;data[ptr++]=ny;data[ptr++]=nz;
        data[ptr++]=color&0xffffff;data[ptr++]=mat;data[ptr++]=u;data[ptr++]=v;
    }
    void quad(float ax,float ay,float az,float bx,float by,float bz,float cx,float cy,float cz,
              float dx,float dy,float dz,int color,int mat){
        uv(ax,ay,az,bx,by,bz,cx,cy,cz,dx,dy,dz,color,mat,0,0,1,1);
    }
    // Corners from bottom left, counterclockwise when seen from the outside.
    void uv(float ax,float ay,float az,float bx,float by,float bz,float cx,float cy,float cz,
            float dx,float dy,float dz,int color,int mat,float u0,float v0,float u1,float v1){
        normal((by-ay)*(dz-az)-(bz-az)*(dy-ay),(bz-az)*(dx-ax)-(bx-ax)*(dz-az),
            (bx-ax)*(dy-ay)-(by-ay)*(dx-ax));
        ensure(6);
        vertex(ax,ay,az,color,mat,u0,v1);vertex(bx,by,bz,color,mat,u1,v1);vertex(cx,cy,cz,color,mat,u1,v0);
        vertex(cx,cy,cz,color,mat,u1,v0);vertex(dx,dy,dz,color,mat,u0,v0);vertex(ax,ay,az,color,mat,u0,v1);
    }
    void tri(float ax,float ay,float az,float bx,float by,float bz,float cx,float cy,float cz,int color,int mat){
        normal((by-ay)*(cz-az)-(bz-az)*(cy-ay),(bz-az)*(cx-ax)-(bx-ax)*(cz-az),
            (bx-ax)*(cy-ay)-(by-ay)*(cx-ax));
        ensure(3);
        vertex(ax,ay,az,color,mat,0,1);vertex(bx,by,bz,color,mat,1,1);vertex(cx,cy,cz,color,mat,.5f,0);
    }
    void flat(float x,float y,float z,float w,float d,int color,int mat){
        float l=x-w/2,r=x+w/2,b=z+d/2,t=z-d/2;
        quad(l,y,b,r,y,b,r,y,t,l,y,t,color,mat);
    }
    void box(float x,float y,float z,float w,float h,float d,int color){box(x,y,z,w,h,d,color,MATTE);}
    void box(float x,float y,float z,float w,float h,float d,int color,int mat){
        float l=x-w/2,r=x+w/2,b=z+d/2,t=z-d/2,u=y+h/2,v=y-h/2;
        quad(l,v,b,r,v,b,r,u,b,l,u,b,color,mat);
        quad(r,v,t,l,v,t,l,u,t,r,u,t,color,mat);
        quad(l,v,t,l,v,b,l,u,b,l,u,t,color,mat);
        quad(r,v,b,r,v,t,r,u,t,r,u,b,color,mat);
        quad(l,u,b,r,u,b,r,u,t,l,u,t,color,mat);
        if(v>-.01f)quad(l,v,t,r,v,t,r,v,b,l,v,b,color,mat);
    }
    /** Tapered, optionally offset rectangular section; useful for coats, roofs and bodywork. */
    void frustum(float x,float y,float z,float w,float d,float x2,float y2,float z2,float w2,float d2,int c,int mat){
        float l=x-w/2,r=x+w/2,b=z+d/2,t=z-d/2,L=x2-w2/2,R=x2+w2/2,B=z2+d2/2,T=z2-d2/2;
        quad(l,y,b,r,y,b,R,y2,B,L,y2,B,c,mat);
        quad(r,y,t,l,y,t,L,y2,T,R,y2,T,c,mat);
        quad(l,y,t,l,y,b,L,y2,B,L,y2,T,c,mat);
        quad(r,y,b,r,y,t,R,y2,T,R,y2,B,c,mat);
        quad(L,y2,B,R,y2,B,R,y2,T,L,y2,T,c,mat);
    }
    void pole(float x,float y,float z,float x2,float y2,float z2,float r,int c){
        tube(x,y,z,x2,y2,z2,r,r,6,c,MATTE);
    }
    /** Closed faceted cylinder with different endpoint radii. */
    void tube(float x,float y,float z,float x2,float y2,float z2,float r,float end,int n,int c,int mat){
        float dx=x2-x,dy=y2-y,dz=z2-z;
        float magnitude=(float)Math.sqrt(dx*dx+dy*dy+dz*dz);
        if(magnitude<.0001f)return;
        dx/=magnitude;dy/=magnitude;dz/=magnitude;
        float ax,ay,az;
        if(Math.abs(dy)>.998f){ax=1;ay=0;az=0;}
        else{float q=1/len(dx,dz);ax=dz*q;ay=0;az=-dx*q;}
        float bx=dy*az-dz*ay,by=dz*ax-dx*az,bz=dx*ay-dy*ax;
        for(int i=0;i<n;i++){
            float co=cos(TAU*i/n),si=sin(TAU*i/n);
            px[i]=co*ax+si*bx;py[i]=co*ay+si*by;pz[i]=co*az+si*bz;
        }
        for(int i=0;i<n;i++){
            int j=(i+1)%n;
            float X=x+r*px[i],Y=y+r*py[i],Z=z+r*pz[i];
            float X1=x+r*px[j],Y1=y+r*py[j],Z1=z+r*pz[j];
            float X2=x2+end*px[j],Y2=y2+end*py[j],Z2=z2+end*pz[j];
            float X3=x2+end*px[i],Y3=y2+end*py[i],Z3=z2+end*pz[i];
            quad(X,Y,Z,X1,Y1,Z1,X2,Y2,Z2,X3,Y3,Z3,c,mat);
            if(end>.003f)tri(x2,y2,z2,X3,Y3,Z3,X2,Y2,Z2,c,mat);
            if(r>.003f)tri(x,y,z,X1,Y1,Z1,X,Y,Z,c,mat);
        }
    }
    void label(float x,float y,float z,float w,float h,int index){
        float l=x-w/2f,r=x+w/2f,b=y-h/2,t=y+h/2;
        float u=(index%4)*.25f,v=(index/4)*.0625f;
        uv(l,b,z,r,b,z,r,t,z,l,t,z,0xffffff,LABEL,u+.001f,v+.001f,u+.249f,v+.0615f);
    }
    void ring(float x,float y,float z,float r,float width,int n,int color,int mat){
        for(int i=0;i<n;i++){
            float a=TAU*i/n,b=TAU*(i+1)/n,d=r-width;
            quad(x+sin(a)*r,y,z+cos(a)*r,x+sin(b)*r,y,z+cos(b)*r,
                x+sin(b)*d,y,z+cos(b)*d,x+sin(a)*d,y,z+cos(a)*d,color,mat);
        }
    }
}
