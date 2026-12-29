package com.komaro.island;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentTransaction;
import com.komaro.island.game.IslandApplication;

public final class IslandActivity extends FragmentActivity {
    private IslandApplication game;
    private ControlOverlay controls;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN |
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        FrameLayout root = new FrameLayout(this);
        int containerId = View.generateViewId();
        FrameLayout container = new FrameLayout(this);
        container.setId(containerId);
        root.addView(container, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);

        game = new IslandApplication();
        IslandFragment fragment = new IslandFragment(game);
        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        tx.replace(containerId, fragment, "jme-game");
        tx.commitNow();

        controls = new ControlOverlay();
        root.addView(controls, new FrameLayout.LayoutParams(-1, -1, Gravity.FILL));
    }

    @Override protected void onPause() {
        super.onPause();
        if (game != null) game.setMove(0, 0);
    }

    private final class ControlOverlay extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int moveId = -1, lookId = -1;
        private float moveX, moveY, lastLookX, lastLookY;
        private float stickX, stickY, radius;
        ControlOverlay() {
            super(IslandActivity.this);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            p.setStrokeWidth(3f);
            setFocusable(false);
        }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w=getWidth(), h=getHeight();
            radius=Math.min(w,h)*.085f;
            stickX=radius*1.65f; stickY=h-radius*1.55f;
            p.setColor(0x55303030); p.setStyle(Paint.Style.FILL);
            c.drawCircle(stickX,stickY,radius,p);
            p.setColor(0x99FFFFFF); p.setStyle(Paint.Style.STROKE);
            c.drawCircle(stickX,stickY,radius,p);
            p.setStyle(Paint.Style.FILL); p.setColor(0x99FFFFFF);
            c.drawCircle(stickX+moveX*radius*.55f,stickY+moveY*radius*.55f,radius*.32f,p);
            float bx=w-radius*1.55f, by=h-radius*1.45f;
            p.setColor(0x66404040); c.drawCircle(bx,by,radius*.68f,p);
            p.setColor(Color.WHITE); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(radius*.28f);
            c.drawText("ПРЫЖОК",bx,by+radius*.09f,p);
            p.setTextAlign(Paint.Align.LEFT); p.setTextSize(radius*.22f);
            c.drawText("ЛЕВО: ДВИЖЕНИЕ",radius*.45f,radius*.5f,p);
            c.drawText("ПРАВО: ОБЗОР",w-radius*3.1f,radius*.5f,p);
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            int action=e.getActionMasked(), index=e.getActionIndex(), id=e.getPointerId(index);
            if(action==MotionEvent.ACTION_DOWN || action==MotionEvent.ACTION_POINTER_DOWN) {
                float x=e.getX(index), y=e.getY(index);
                if(x < getWidth()*.43f && moveId==-1) moveId=id;
                else if(x >= getWidth()*.43f && lookId==-1) { lookId=id; lastLookX=x; lastLookY=y; }
                updateMove(e);
                return true;
            }
            if(action==MotionEvent.ACTION_MOVE) {
                for(int i=0;i<e.getPointerCount();i++) {
                    int pid=e.getPointerId(i);
                    float x=e.getX(i), y=e.getY(i);
                    if(pid==lookId) {
                        float dx=x-lastLookX, dy=y-lastLookY;
                        if(game!=null) game.rotateView(dx*.22f,dy*.18f);
                        lastLookX=x; lastLookY=y;
                    }
                }
                updateMove(e);
                return true;
            }
            if(action==MotionEvent.ACTION_UP || action==MotionEvent.ACTION_POINTER_UP || action==MotionEvent.ACTION_CANCEL) {
                if(id==moveId) { moveId=-1; moveX=moveY=0; if(game!=null) game.setMove(0,0); }
                if(id==lookId) lookId=-1;
                invalidate();
                return true;
            }
            return true;
        }
        private void updateMove(MotionEvent e) {
            if(moveId!=-1) {
                int i=e.findPointerIndex(moveId);
                if(i>=0) {
                    float dx=e.getX(i)-stickX, dy=e.getY(i)-stickY;
                    float r=Math.max(1,radius);
                    float len=(float)Math.sqrt(dx*dx+dy*dy);
                    if(len>r){dx=dx*r/len;dy=dy*r/len;}
                    moveX=dx/r; moveY=dy/r;
                    if(game!=null) game.setMove(moveX,moveY);
                    invalidate();
                }
            }
        }
    }
}
