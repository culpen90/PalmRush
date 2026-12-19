package dev.palmrush.game;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.opengl.GLSurfaceView;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;

public final class MainActivity extends Activity {
    private GLSurfaceView surface;
    private Game game;
    private Hud hud;
    private Synth synth;
    private SaveStore store;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        store=new SaveStore(this);game=new Game(store.load());synth=new Synth();game.audio=synth;
        surface=new GLSurfaceView(this);
        surface.setEGLContextClientVersion(3);
        surface.setEGLConfigChooser(8,8,8,0,24,0);
        surface.setPreserveEGLContextOnPause(true);
        hud=new Hud(this,game,surface);
        surface.setRenderer(new Renderer(this,game,hud,synth,store));
        FrameLayout layout=new FrameLayout(this);layout.addView(surface);layout.addView(hud);
        setContentView(layout);immersive();
        if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0,this::back);
    }
    @SuppressWarnings("deprecation")
    private void immersive(){
        if(Build.VERSION.SDK_INT>=30){
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controls=getWindow().getInsetsController();
            if(controls!=null){
                controls.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controls.hide(WindowInsets.Type.systemBars());
            }
        }else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE|
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)immersive();}
    @Override protected void onResume(){super.onResume();surface.onResume();synth.start();immersive();}
    @Override protected void onPause(){
        synchronized(game){game.pause();store.save(game.profile);}
        surface.onPause();synth.stop();super.onPause();
    }
    @Override public boolean onKeyDown(int code,KeyEvent event){return hud.keyboard(code,true,event.getRepeatCount())||super.onKeyDown(code,event);}
    @Override public boolean onKeyUp(int code,KeyEvent event){return hud.keyboard(code,false,0)||super.onKeyUp(code,event);}
    private void back(){
        synchronized(game){
            if(game.screen==Game.Screen.TITLE)finish();else game.back();
            hud.invalidate();surface.requestRender();
        }
    }
    // API 33+ uses the dispatcher registered in onCreate. Older devices call this method.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @SuppressWarnings("deprecation")
    @Override public void onBackPressed(){back();}
}
