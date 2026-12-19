package dev.palmrush.game;

import android.graphics.*;
import static dev.palmrush.game.Maths.*;

/** HUD drawing in logical landscape coordinates. All icons are vector paths. */
final class Art {
    static final int PAPER=0xfffff9e7,WHITE=0xffffffff,INK=0xff11172e,SOFT=0xffa4afca,
            MINT=0xff44f1cc,ORANGE=0xffffb62d,LEMON=0xffffdb55,RED=0xffff5969,
            GLASS=0xdf121930,EDGE=0x52ffffff,DIM=0x4c111a34;
    static final int LEFT=1,RIGHT=2,PAUSE=3,GO=4,ENTER=5,FIRE=6,JUMP=7,GAS=8,BRAKE=9,
            DRIFT=10,NITRO=11,EXIT=12,GEAR=13,AUDIO=14,MUTE=15,HEART=16,CAR=17,
            TAPE=18,FLAG=19,BACK=20,LOCK=21,CHECK=22,MAP=23,WRENCH=24,STAR=25,
            LIGHTNING=26,CLOSE=27,INFO=28,HOME=29,COMPASS=30,PERSON=31;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    final Path path=new Path();
    final Typeface heavy=Typeface.create("sans-serif-black",Typeface.NORMAL);
    final Typeface compact=Typeface.create("sans-serif-condensed",Typeface.BOLD);
    final Typeface plain=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    Canvas c;
    void color(int col){
        p.setColor(col);p.setStyle(Paint.Style.FILL);p.setShader(null);p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
    }
    void rect(float x,float y,float w,float h,float r,int col){
        color(col);c.drawRoundRect(x,y,x+w,y+h,r,r,p);
    }
    void line(float x,float y,float x2,float y2,float width,int col){
        color(col);p.setStrokeWidth(width);c.drawLine(x,y,x2,y2,p);
    }
    void disk(float x,float y,float r,int col){color(col);c.drawCircle(x,y,r,p);}
    void circle(float x,float y,float r,float width,int col){
        color(col);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);c.drawCircle(x,y,r,p);
    }
    void arc(float x,float y,float r,float angle,float span,float width,int col){
        color(col);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);
        c.drawArc(x-r,y-r,x+r,y+r,angle,span,false,p);
    }
    void poly(int col,float... points){
        color(col);path.reset();path.moveTo(points[0],points[1]);
        for(int i=2;i<points.length;i+=2)path.lineTo(points[i],points[i+1]);
        path.close();c.drawPath(path,p);
    }
    void slab(float x,float y,float w,float h,float skew,int col){
        poly(col,x+skew,y,x+w,y,x+w-skew,y+h,x,y+h);
    }
    void text(String s,float x,float y,float size,int col,Paint.Align align,Typeface face,boolean slanted,float max){
        color(col);p.setTypeface(face);p.setTextAlign(align);p.setTextSize(size);
        p.setTextSkewX(slanted?-.19f:0);p.setTextScaleX(1);
        p.setFakeBoldText(false);
        if(max>0&&p.measureText(s)>max)p.setTextScaleX(max/p.measureText(s));
        c.drawText(s,x,y,p);
    }
    void label(String s,float x,float y,float size,int col){text(s,x,y,size,col,Paint.Align.LEFT,compact,false,0);}
    void bold(String s,float x,float y,float size,int col,float max){text(s,x,y,size,col,Paint.Align.LEFT,heavy,false,max);}
    void center(String s,float x,float y,float size,int col,float max){text(s,x,y,size,col,Paint.Align.CENTER,heavy,false,max);}
    void right(String s,float x,float y,float size,int col){text(s,x,y,size,col,Paint.Align.RIGHT,heavy,false,0);}
    void italic(String s,float x,float y,float size,int col,float max){text(s,x,y,size,col,Paint.Align.LEFT,heavy,true,max);}
    void gradient(float x,float y,float w,float h,int start,int end,boolean horizontal){
        color(WHITE);p.setShader(new LinearGradient(x,y,horizontal?x+w:x,horizontal?y:y+h,start,end,Shader.TileMode.CLAMP));
        c.drawRect(x,y,x+w,y+h,p);p.setShader(null);
    }
    void word(String s,float x,float y,float size,float scale,int col){
        color(col);p.setTypeface(heavy);p.setTextAlign(Paint.Align.LEFT);p.setTextSize(size);
        p.setTextSkewX(-.235f);p.setTextScaleX(scale);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(size*.092f);
        p.setColor(0xff080e28);c.drawText(s,x-2,y+9,p);
        p.setColor(INK);c.drawText(s,x,y,p);
        p.setStyle(Paint.Style.FILL_AND_STROKE);p.setStrokeWidth(size*.022f);
        p.setColor(col);c.drawText(s,x,y,p);
    }
    void icon(int id,float x,float y,float size,int col){
        c.save();c.translate(x,y);c.scale(size/32,size/32);
        int contrast=col==INK?LEMON:INK;
        switch(id){
            case LEFT,RIGHT,BACK -> {
                if(id==RIGHT)c.scale(-1,1);
                line(5,-10,-5,0,4.7f,col);line(-5,0,5,10,4.7f,col);
                if(id==BACK)line(-5,0,14,0,4,col);
            }
            case GO -> poly(col,-7,-12,12,0,-7,12);
            case PAUSE -> {rect(-9,-11,6.6f,22,1.6f,col);rect(2.4f,-11,6.6f,22,1.6f,col);}
            case ENTER,EXIT -> {
                if(id==EXIT)c.scale(-1,1);
                poly(col,-14,-7,-3,-14,11,-14,11,10,-14,10);
                poly(contrast,-10,-5,-2,-11,8,-11,8,-4,-10,-4);
                line(-8,0,-4,0,1.8f,contrast);
                poly(contrast,2,-1,9,4,2,9,2,6,-3,6,-3,2,2,2);
            }
            case FIRE -> {
                circle(0,0,10,2.7f,col);disk(0,0,2.6f,col);
                for(int i=0;i<4;i++){line(0,-6,0,-14,2.6f,col);c.rotate(90);}
            }
            case JUMP -> {
                disk(2,-10,3.4f,col);line(1,-5,-2,4,4.6f,col);line(-2,4,-10,10,3.5f,col);
                line(-2,4,5,2,3.5f,col);line(5,2,9,9,3.5f,col);
                line(0,-4,-8,-1,3.5f,col);line(0,-4,7,-4,3.5f,col);line(7,-4,12,-13,3.5f,col);
            }
            case GAS,BRAKE -> {
                if(id==GAS){
                    c.rotate(11);rect(-8,-14,16,28,4,col);
                    for(int i=-4;i<=4;i+=4)line(i,-9,i,9,1.7f,col==INK?MINT:INK);
                }else{
                    rect(-14,-9,28,18,4,col);
                    for(int i=-9;i<=9;i+=6)line(i,-4,i,4,2,INK);
                }
            }
            case DRIFT -> {
                c.rotate(-21);rect(-12,-6,24,9,2,col);rect(-8,-12,16,7,2,col);
                rect(-9,-3,4,2,1,INK);rect(5,-3,4,2,1,INK);
                for(int s=-1;s<=1;s+=2){
                    line(s*7,5,s*7+3,9,2.6f,col);line(s*7+3,9,s*7-1,14,2.6f,col);
                }
            }
            case NITRO,LIGHTNING -> poly(col,0,-14,-11,3,-2,3,-5,15,12,-4,3,-4,9,-14);
            case GEAR -> {
                circle(0,0,8,4,col);
                for(int i=0;i<8;i++){line(0,-9,0,-12,4.3f,col);c.rotate(45);}
            }
            case AUDIO,MUTE -> {
                poly(col,-13,-5,-8,-5,-1,-11,-1,11,-8,5,-13,5);
                if(id==AUDIO){arc(0,0,7,-49,98,2.6f,col);arc(0,0,13,-49,98,2.6f,col);}
                else{line(4,-4,12,4,2.5f,col);line(4,4,12,-4,2.5f,col);}
            }
            case HEART -> {
                disk(-5,-4,7,col);disk(5,-4,7,col);poly(col,-11,0,11,0,0,12);
            }
            case CAR -> {
                rect(-13,-4,26,12,3,col);poly(col,-12,-3,-8,-11,8,-11,12,-3);
                poly(INK,-8,-4,-6,-8,6,-8,8,-4);
                for(int s=-1;s<=1;s+=2){disk(8*s,2,2,contrast);disk(s*9,8,3,col);}
            }
            case TAPE -> {
                rect(-14,-9,28,18,2,col);rect(-11,-6,22,8,3,INK);
                for(int s=-1;s<=1;s+=2)disk(s*7,-2,2.3f,col);
                rect(-8,5,16,4,1,INK);
            }
            case FLAG -> {
                line(-9,12,-9,-12,2.5f,col);poly(col,-9,-11,13,-11,9,-4,13,3,-9,3);
            }
            case LOCK -> {rect(-10,-1,20,14,3,col);arc(0,-2,6,180,180,3,col);disk(0,5,2,INK);}
            case CHECK -> {line(-10,0,-3,7,4,col);line(-3,7,11,-9,4,col);}
            case CLOSE -> {line(-8,-8,8,8,3.4f,col);line(-8,8,8,-8,3.4f,col);}
            case MAP -> {for(int i=-1;i<=1;i++){int d=i==0?3:-3;poly(col,i*9-3,-10-d,i*9+4,-10+d,i*9+4,10+d,i*9-3,10-d);}}
            case WRENCH -> {
                line(-10,10,6,-6,6,col);disk(6,-6,7,col);disk(-10,10,4,col);
                poly(INK,6,-14,6,-6,14,-6,15,-15);
            }
            case STAR -> {
                path.reset();for(int i=0;i<10;i++){
                    float r=i%2==0?14:7.2f;
                    if(i==0)path.moveTo(0,-r);else path.lineTo(sin(i*PI/5)*r,-cos(i*PI/5)*r);
                }
                color(col);path.close();c.drawPath(path,p);
            }
            case COMPASS -> poly(col,0,-15,11,12,0,7,-11,12);
            case INFO -> {circle(0,0,12,2.4f,col);disk(0,-6,1.8f,col);line(0,-1,0,6,3,col);}
            case PERSON -> {disk(0,-7,6,col);rect(-10,1,20,12,6,col);}
            default -> disk(0,0,7,col);
        }
        c.restore();
    }
}
