package dev.palmrush.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;
import android.opengl.Matrix;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

import static android.opengl.GLES30.*;
import static dev.palmrush.game.Actors.*;
import static dev.palmrush.game.Maths.*;

/** One GL thread owns the fixed-step simulation and submits a shadow pass and colour pass. */
final class Renderer implements GLSurfaceView.Renderer {
    private static final String TAG="PalmRush";
    private static final int SHADOW_SIZE=1536;
    private final Game g;
    private final Context context;
    private final Hud hud;
    private final Synth sound;
    private final SaveStore store;
    private final ArrayList<Tile> tiles=new ArrayList<>();
    private final Batch[][] cars=new Batch[6][2];
    private static final class VisibleCar {
        float x,y,z,a,tilt,roll,d;
        int color,model;
        boolean brake;
    }
    private final ArrayList<VisibleCar> visible=new ArrayList<>();
    private int carCount;
    private float clock,night,nitro;
    private final float[] headlight=new float[4],patrol=new float[3];
    private final Mesh dynamic=new Mesh(65000);
    private final Batch actors=new Batch(),effects=new Batch();
    private final Mesh cone=new Mesh(128);
    private final float[] view=new float[16],proj=new float[16],vp=new float[16],inverse=new float[16],
        light=new float[16],model=new float[16],identity=new float[16],tmp=new float[4],clip=new float[4];
    private int scene,depth,sky,labels,depthMap,fbo,width=1,height=1,vao;
    private boolean shadowOK,filtered;
    private int finish,frame,colorTex,zBuffer,targetW,targetH;
    private int sceneModel,depthModel,paint,brake;
    private float eyeX,eyeY,eyeZ,viewA,aspect;
    private FloatBuffer staging;
    private long last;
    private float debt;
    private int revision=-1;
    private static final class Batch {int id,count;}
    private static final class Tile {
        final Batch near=new Batch(),far=new Batch();
        float x,z;
        boolean always,noShadow;
    }

    Renderer(Context context,Game game,Hud hud,Synth sound,SaveStore store){
        this.context=context;this.g=game;this.hud=hud;this.sound=sound;this.store=store;
        Matrix.setIdentityM(identity,0);
    }
    @Override public void onSurfaceCreated(GL10 unused,EGLConfig config){
        long start=System.nanoTime();
        Log.i(TAG,"GL "+glGetString(GL_RENDERER)+" / "+glGetString(GL_VERSION));
        scene=program(R.raw.scene_vert,R.raw.scene_frag);
        depth=program(R.raw.depth_vert,R.raw.depth_frag);
        sky=program(R.raw.sky_vert,R.raw.sky_frag);
        finish=program(R.raw.finish_vert,R.raw.finish_frag);
        frame=colorTex=zBuffer=0;
        depthModel=uniform(depth,"model");sceneModel=uniform(scene,"model");
        paint=uniform(scene,"paint");brake=uniform(scene,"brake");
        labels=createLabels();shadowOK=createShadowMap();
        int[] a=new int[1];glGenVertexArrays(1,a,0);vao=a[0];glBindVertexArray(vao);
        glEnableVertexAttribArray(0);glEnableVertexAttribArray(1);glEnableVertexAttribArray(2);
        glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);
        glDisable(GL_CULL_FACE);
        glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
        Mesh m=new Mesh(30000);
        tiles.clear();actors.id=0;
        Architecture.ground(m,g.city);addTile(m,0,0,true,true);
        Architecture.skyline(m);addTile(m,0,0,true,true);
        Architecture.pier(m);addTile(m,374,0,false,false);
        for(int i=City.NORTH;i<City.SOUTH;i++){
            Architecture.shore(m,i);addTile(m,345,i*80+40,false,false);
        }
        int vertices=0;
        for(City.Block b:g.city.land){
            Architecture.block(m,b,false);Tile t=addTile(m,b.x,b.z,false,false);
            Architecture.block(m,b,true);upload(m,t.far,false);
            vertices+=t.near.count+t.far.count;m.reset();
        }
        for(int i=0;i<cars.length;i++)for(int j=0;j<2;j++){
            Models.car(m,i,j==1);cars[i][j]=new Batch();upload(m,cars[i][j],false);m.reset();
        }
        last=0;debt=0;
        check("init");
        Log.i(TAG,"World uploaded: "+vertices+" vertices in "+(System.nanoTime()-start)/1000000+"ms, shadows="+shadowOK);
    }
    private Tile addTile(Mesh m,float x,float z,boolean always,boolean noShadow){
        Tile t=new Tile();t.x=x;t.z=z;t.always=always;t.noShadow=noShadow;
        upload(m,t.near,false);m.reset();tiles.add(t);return t;
    }
    private void upload(Mesh m,Batch batch,boolean streamed){
        if(batch.id==0){int[] a=new int[1];glGenBuffers(1,a,0);batch.id=a[0];}
        batch.count=m.ptr/Mesh.STRIDE;
        if(staging==null||staging.capacity()<m.ptr)
            staging=ByteBuffer.allocateDirect(4*Math.max(m.ptr,Mesh.STRIDE*68000)).order(ByteOrder.nativeOrder()).asFloatBuffer();
        staging.clear();staging.put(m.data,0,m.ptr);staging.flip();
        glBindBuffer(GL_ARRAY_BUFFER,batch.id);
        glBufferData(GL_ARRAY_BUFFER,m.ptr*4,staging,streamed?GL_STREAM_DRAW:GL_STATIC_DRAW);
    }
    private static void draw(Batch batch) {
        if(batch.count==0)return;
        glBindBuffer(GL_ARRAY_BUFFER,batch.id);
        glVertexAttribPointer(0,3,GL_FLOAT,false,Mesh.STRIDE*4,0);
        glVertexAttribPointer(1,3,GL_FLOAT,false,Mesh.STRIDE*4,12);
        glVertexAttribPointer(2,4,GL_FLOAT,false,Mesh.STRIDE*4,24);
        glDrawArrays(GL_TRIANGLES,0,batch.count);
    }
    private int createLabels(){
        Bitmap atlas=Bitmap.createBitmap(1024,1024,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(atlas);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD_ITALIC));
        p.setTextAlign(Paint.Align.CENTER);
        for(int i=0;i<Architecture.SIGNS.length;i++){
            int x=i%4*256,y=i/4*64;
            String text=Architecture.SIGNS[i];
            p.setColor(0xff000000|Architecture.SIGN_COLORS[i%8]);
            canvas.drawRect(x,y,x+256,y+64,p);
            p.setColor(i%3==0?0xffffe379:0xfffff8ea);
            p.setTextSize(53);p.setTextSize(Math.min(53,53*231/p.measureText(text)));
            canvas.drawText(text,x+128,y+32-(p.ascent()+p.descent())/2,p);
            canvas.drawRect(x+8,y+4,x+248,y+6,p);canvas.drawRect(x+8,y+58,x+248,y+60,p);
        }
        int[] id=new int[1];glGenTextures(1,id,0);glBindTexture(GL_TEXTURE_2D,id[0]);
        GLUtils.texImage2D(GL_TEXTURE_2D,0,atlas,0);atlas.recycle();glGenerateMipmap(GL_TEXTURE_2D);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        return id[0];
    }
    private boolean createShadowMap(){
        int[] id=new int[1];
        glGenTextures(1,id,0);depthMap=id[0];glBindTexture(GL_TEXTURE_2D,depthMap);
        glTexImage2D(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT24,SHADOW_SIZE,SHADOW_SIZE,0,GL_DEPTH_COMPONENT,GL_UNSIGNED_INT,null);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_COMPARE_MODE,GL_COMPARE_REF_TO_TEXTURE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_COMPARE_FUNC,GL_LEQUAL);
        glGenFramebuffers(1,id,0);fbo=id[0];glBindFramebuffer(GL_FRAMEBUFFER,fbo);
        glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,depthMap,0);
        glDrawBuffers(1,new int[]{GL_NONE},0);glReadBuffer(GL_NONE);
        boolean ok=glCheckFramebufferStatus(GL_FRAMEBUFFER)==GL_FRAMEBUFFER_COMPLETE;
        glBindFramebuffer(GL_FRAMEBUFFER,0);
        return ok;
    }
    @Override public void onSurfaceChanged(GL10 unused,int w,int h){
        width=w;height=h;aspect=(float)w/h;
        if(frame!=0){
            glDeleteFramebuffers(1,new int[]{frame},0);glDeleteTextures(1,new int[]{colorTex},0);
            glDeleteRenderbuffers(1,new int[]{zBuffer},0);
        }
        // Keep the Android overlay at native resolution even on high-density phones.
        float factor=Math.min(1,Math.min(1800f/w,960f/h));
        targetW=Math.max(1,Math.round(w*factor));targetH=Math.max(1,Math.round(h*factor));
        int[] ids=new int[1];
        glGenTextures(1,ids,0);colorTex=ids[0];glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,colorTex);
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,targetW,targetH,0,GL_RGBA,GL_UNSIGNED_BYTE,null);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        glGenRenderbuffers(1,ids,0);zBuffer=ids[0];glBindRenderbuffer(GL_RENDERBUFFER,zBuffer);
        glRenderbufferStorage(GL_RENDERBUFFER,GL_DEPTH_COMPONENT24,targetW,targetH);
        glGenFramebuffers(1,ids,0);frame=ids[0];glBindFramebuffer(GL_FRAMEBUFFER,frame);
        glFramebufferTexture2D(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,colorTex,0);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_RENDERBUFFER,zBuffer);
        filtered=glCheckFramebufferStatus(GL_FRAMEBUFFER)==GL_FRAMEBUFFER_COMPLETE;
        glBindFramebuffer(GL_FRAMEBUFFER,0);
        check("resize");
    }
    private void finishFrame(){
        glBindFramebuffer(GL_FRAMEBUFFER,0);glViewport(0,0,width,height);
        glDisable(GL_DEPTH_TEST);glUseProgram(finish);
        glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,colorTex);
        glUniform1i(uniform(finish,"frame"),0);glUniform2f(uniform(finish,"pixel"),1f/targetW,1f/targetH);
        glUniform1f(uniform(finish,"night"),night);
        glUniform1f(uniform(finish,"boost"),nitro);
        glDrawArrays(GL_TRIANGLES,0,3);glEnable(GL_DEPTH_TEST);
    }
    private void camera(){
        float x=g.x(),z=g.z(),y=g.height();
        boolean driving=g.driving();
        float fov=driving?57:54,tilt;
        if(g.screen==Game.Screen.TITLE){
            float arc=.59f+.16f*sin(g.clock*.24f);
            float distance=Math.max(7.12f,13.4f/aspect);
            eyeX=g.starter.x-sin(arc)*distance;eyeZ=g.starter.z+cos(arc)*distance;eyeY=1.68f+.18f*sin(g.clock*.36f);
            viewA=arc-.159f*aspect;tilt=.067f;fov=45;
        }else{
            viewA=g.yaw;
            float dist=driving?7.31f:4.38f,up=driving?3.51f:2.38f;
            dist+=driving?g.speed()*.029f:0;
            float dir=g.pitch;
            float away=dist*cos(dir)-up*sin(dir);
            float dx=-sin(viewA)*away,dz=cos(viewA)*away;
            float fraction=g.city.trace(x,z,x+dx,z+dz,.58f);
            eyeX=x+dx*fraction;eyeZ=z+dz*fraction;
            float dy=up*cos(dir)+dist*sin(dir);
            eyeY=y*.75f+Math.max(1.12f,mix(driving?1.5f:1.72f,dy,fraction));
            tilt=(float)Math.atan2(eyeY-y*.85f-(driving?1.014f:1.43f),Math.max(.44f,away*fraction));
            if(driving)fov+=g.speed()*.135f+(g.ride.nitro?4:0);
            if(g.profile.shake){
                tilt+=.018f*g.shake*sin(g.time*77);
                viewA+=.023f*g.shake*cos(g.time*53);
            }
        }
        Matrix.setLookAtM(view,0,eyeX,eyeY,eyeZ,eyeX+sin(viewA)*cos(tilt),
                eyeY-sin(tilt),eyeZ-cos(viewA)*cos(tilt),0,1,0);
        Matrix.perspectiveM(proj,0,fov,aspect,.14f,2160);
        Matrix.multiplyMM(vp,0,proj,0,view,0);
        Matrix.invertM(inverse,0,vp,0);
        x=Math.round(x+sin(viewA)*17);z=Math.round(z-cos(viewA)*17);
        Matrix.setLookAtM(view,0,x+87.4f,145.8f,z-105.2f,x,0,z,0,1,0);
        Matrix.orthoM(proj,0,-58,58,-58,58,1,370);
        Matrix.multiplyMM(light,0,proj,0,view,0);
    }
    private void project(Hud.Point p,float x,float y,float z){
        tmp[0]=x;tmp[1]=y;tmp[2]=z;tmp[3]=1;
        Matrix.multiplyMV(clip,0,vp,0,tmp,0);
        p.visible=clip[3]>.1f;
        if(p.visible){p.x=.5f+.5f*clip[0]/clip[3];p.y=.5f-.5f*clip[1]/clip[3];}
    }
    /** Snapshot the small amount of state needed by GL. GPU stalls must not block touch. */
    private void snapshot(){
        clock=g.clock;night=g.profile.night?1:0;nitro=g.driving()&&g.ride.nitro?1:0;
        headlight[0]=g.x();headlight[1]=g.z();
        headlight[2]=g.driving()?sin(g.ride.a):0;headlight[3]=g.driving()?-cos(g.ride.a):0;
        patrol[2]=0;carCount=0;
        float best=65;
        for(int i=0;i<g.cars.size();i++){
            Car c=g.cars.get(i);
            float d=c.distance(eyeX,eyeZ);
            if(d>157)continue;
            if(c.model==Car.COP&&d<best){best=d;patrol[0]=c.x;patrol[1]=c.z;patrol[2]=1;}
            if(visible.size()<=carCount)visible.add(new VisibleCar());
            VisibleCar item=visible.get(carCount++);
            item.x=c.x;item.y=c.y;item.z=c.z;item.a=c.a;item.roll=c.roll;item.tilt=c.tilt;item.d=d;
            item.model=c.model;item.brake=c.braking;item.color=c.state==Car.WRECK?0x352937:c.paint;
        }
    }
    private void world(boolean shadow){
        int program=shadow?depth:scene;
        int modelLoc=shadow?depthModel:sceneModel;
        glUseProgram(program);
        glUniformMatrix4fv(uniform(program,"sunMatrix"),1,false,light,0);
        glUniformMatrix4fv(modelLoc,1,false,identity,0);
        if(!shadow) {
            glUniformMatrix4fv(uniform(scene,"viewProj"),1,false,vp,0);
            environment(scene);
            glUniform4fv(uniform(scene,"headlights"),1,headlight,0);
            glUniform3fv(uniform(scene,"patrol"),1,patrol,0);
            glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,labels);glUniform1i(uniform(scene,"labels"),0);
            glActiveTexture(GL_TEXTURE1);glBindTexture(GL_TEXTURE_2D,depthMap);glUniform1i(uniform(scene,"depthMap"),1);
            glUniform1f(uniform(scene,"shadows"),shadowOK?1:0);
        }
        float fx=sin(viewA),fz=-cos(viewA),cone=aspect*.61f;
        for(int i=0;i<tiles.size();i++){
            Tile t=tiles.get(i);
            float dx=t.x-eyeX,dz=t.z-eyeZ;
            float d=dx*dx+dz*dz;
            if(shadow){
                if(t.noShadow||d>150*150)continue;
            }else if(!t.always){
                float front=dx*fx+dz*fz;
                if(d>465*465||front< -67||Math.abs(dx*fz-dz*fx)>cone*Math.max(0,front)+105)continue;
            }
            draw(d>148*148&&t.far.count>0?t.far:t.near);
        }
        if(!shadow)glEnable(GL_BLEND);
        draw(actors);
        if(!shadow)glDisable(GL_BLEND);
        for(int i=0;i<carCount;i++){
            VisibleCar c=visible.get(i);
            float d=c.d;
            if(d>(shadow?90:157)||(!shadow&&(c.x-eyeX)*fx+(c.z-eyeZ)*fz< -4))continue;
            Matrix.setIdentityM(model,0);Matrix.translateM(model,0,c.x,c.y,c.z);
            Matrix.rotateM(model,0,-c.a*57.29578f,0,1,0);
            if(c.tilt!=0)Matrix.rotateM(model,0,c.tilt*57.29578f,1,0,0);
            if(c.roll!=0)Matrix.rotateM(model,0,c.roll*57.29578f,0,0,1);
            glUniformMatrix4fv(modelLoc,1,false,model,0);
            if(!shadow){
                int color=c.color;
                glUniform3f(paint,((color>>16)&255)/255f,((color>>8)&255)/255f,(color&255)/255f);
                glUniform1f(brake,c.brake?1:0);
            }
            draw(cars[c.model][d<38?1:0]);
        }
        if(!shadow&&effects.count>0){
            glUniformMatrix4fv(modelLoc,1,false,identity,0);
            glEnable(GL_BLEND);glDepthMask(false);draw(effects);glDepthMask(true);glDisable(GL_BLEND);
        }
    }
    private void environment(int program){
        glUniform1f(uniform(program,"time"),clock);
        glUniform1f(uniform(program,"night"),night);
        glUniform3f(uniform(program,"eye"),eyeX,eyeY,eyeZ);
    }
    @Override public void onDrawFrame(GL10 unused){
        long now=System.nanoTime();
        float dt=last==0?0:Math.min(.12f,(now-last)*1e-9f);
        last=now;
        synchronized(g){
            debt+=dt;
            while(debt>=1/60f){g.tick(1/60f);debt-=1/60f;}
            if(revision!=g.profile.revision){store.save(g.profile);revision=g.profile.revision;}
            sound.update(g);camera();
            if(g.destination)project(hud.marker,g.destinationX,3.6f,g.destinationZ);
            if(g.focus!=null)project(hud.target,g.focus.x,1.13f,g.focus.z);
            Models.animate(dynamic,g);cone.reset();g.helicopter.cone(cone);snapshot();
            if(g.screen!=Game.Screen.PLAY&&g.screen!=Game.Screen.TITLE)last=0;
        }
        upload(dynamic,actors,true);
        if(cone.ptr>0)upload(cone,effects,true);else effects.count=0;
        if(shadowOK){
            glBindFramebuffer(GL_FRAMEBUFFER,fbo);glViewport(0,0,SHADOW_SIZE,SHADOW_SIZE);
            glClear(GL_DEPTH_BUFFER_BIT);world(true);glBindFramebuffer(GL_FRAMEBUFFER,0);
        }
        if(filtered){glBindFramebuffer(GL_FRAMEBUFFER,frame);glViewport(0,0,targetW,targetH);}
        else glViewport(0,0,width,height);
        glClear(GL_DEPTH_BUFFER_BIT|GL_COLOR_BUFFER_BIT);
        glUseProgram(sky);glUniformMatrix4fv(uniform(sky,"inverseVP"),1,false,inverse,0);
        environment(sky);glDrawArrays(GL_TRIANGLES,0,3);world(false);
        if(filtered)finishFrame();
        hud.ready=true;hud.postInvalidateOnAnimation();
    }
    private static int uniform(int p,String name){return glGetUniformLocation(p,name);}
    private int shader(int type,int resource){
        String src;
        try(InputStream in=context.getResources().openRawResource(resource);
            ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] b=new byte[4096];int len;
            while((len=in.read(b))>0)out.write(b,0,len);
            src=out.toString("UTF-8");
        }catch(IOException e){throw new IllegalStateException(e);}
        int s=glCreateShader(type);glShaderSource(s,src);glCompileShader(s);
        int[] ok=new int[1];glGetShaderiv(s,GL_COMPILE_STATUS,ok,0);
        if(ok[0]==0)throw new IllegalStateException("Shader "+resource+" "+glGetShaderInfoLog(s));
        return s;
    }
    private int program(int v,int f){
        int vs=shader(GL_VERTEX_SHADER,v),fs=shader(GL_FRAGMENT_SHADER,f);
        int p=glCreateProgram();glAttachShader(p,vs);glAttachShader(p,fs);glLinkProgram(p);
        int[] ok=new int[1];glGetProgramiv(p,GL_LINK_STATUS,ok,0);
        if(ok[0]==0)throw new IllegalStateException("Program "+glGetProgramInfoLog(p));
        glDeleteShader(vs);glDeleteShader(fs);return p;
    }
    private static void check(String where){
        int error=glGetError();if(error!=GL_NO_ERROR)Log.e(TAG,where+" GL error "+error);
    }
}
