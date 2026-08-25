package com.example.tetris;

import android.content.Context;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;
import java.util.Random;

public class TetrisView extends View implements Runnable {
    private static final int COLS = 10, ROWS = 20;
    private static final int EMPTY = 0;
    private Thread gameThread;
    private volatile boolean running = false;
    private boolean paused = false;
    private int[][] board = new int[ROWS][COLS];
    private Tetromino current;
    private Tetromino next;
    private int score = 0, level = 1, lines = 0;
    private long lastDrop = 0;
    private long dropInterval = 600; // ms
    private Random random = new Random();
    private Paint paint = new Paint();
    private Paint textPaint = new Paint();
    private Paint gridPaint = new Paint();
    private int blockSize;
    private int offsetX, offsetY;
    private float touchStartX, touchStartY;

    public TetrisView(Context ctx){
        super(ctx);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(48);
        textPaint.setAntiAlias(true);
        gridPaint.setColor(Color.argb(30,255,255,255));
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(2);
        spawn();
    }

    private void spawn(){
        if(next==null) next = Tetromino.random(random);
        current = next;
        next = Tetromino.random(random);
        current.x = COLS/2 - 1;
        current.y = 0;
        if(!isValid(current,0,0)){
            // Game Over
            running = false;
            board = new int[ROWS][COLS];
            score = 0; lines = 0; level = 1;
            dropInterval = 600;
        }
    }

    private boolean isValid(Tetromino t,int dx,int dy){
        for(int r=0;r<4;r++) for(int c=0;c<4;c++){
            if(t.shape[r][c]==0) continue;
            int nx = t.x + c + dx;
            int ny = t.y + r + dy;
            if(nx<0||nx>=COLS||ny>=ROWS) return false;
            if(ny>=0 && board[ny][nx]!=0) return false;
        }
        return true;
    }

    private void merge(){
        for(int r=0;r<4;r++) for(int c=0;c<4;c++){
            if(current.shape[r][c]==0) continue;
            int y = current.y + r;
            int x = current.x + c;
            if(y>=0 && y<ROWS && x>=0 && x<COLS) board[y][x]=current.color;
        }
    }

    private void clearLines(){
        int cleared=0;
        for(int r=ROWS-1;r>=0;){
            boolean full=true;
            for(int c=0;c<COLS;c++) if(board[r][c]==0){full=false;break;}
            if(full){
                cleared++;
                for(int rr=r;rr>0;rr--) System.arraycopy(board[rr-1],0,board[rr],0,COLS);
                for(int c=0;c<COLS;c++) board[0][c]=0;
            } else r--;
        }
        if(cleared>0){
            lines+=cleared;
            score+= new int[]{0,100,300,500,800}[cleared] * level;
            level = lines/10 + 1;
            dropInterval = Math.max(100, 600 - (level-1)*50);
        }
    }

    @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){
        blockSize = Math.min(w/12, h/24);
        int bw = COLS*blockSize;
        int bh = ROWS*blockSize;
        offsetX = (w - bw)/2;
        offsetY = 80;
    }

    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        canvas.drawColor(Color.rgb(18,18,22));
        // board bg
        Paint bg = new Paint(); bg.setColor(Color.rgb(32,32,38));
        canvas.drawRoundRect(offsetX-8, offsetY-8, offsetX+COLS*blockSize+8, offsetY+ROWS*blockSize+8, 18,18, bg);

        // draw board
        for(int r=0;r<ROWS;r++) for(int c=0;c<COLS;c++){
            int x = offsetX + c*blockSize;
            int y = offsetY + r*blockSize;
            if(board[r][c]!=0){
                drawBlock(canvas, x, y, board[r][c]);
            } else {
                canvas.drawRect(x+1, y+1, x+blockSize-1, y+blockSize-1, gridPaint);
            }
        }
        // current
        if(current!=null){
            for(int r=0;r<4;r++) for(int c=0;c<4;c++){
                if(current.shape[r][c]==0) continue;
                int x = offsetX + (current.x + c)*blockSize;
                int y = offsetY + (current.y + r)*blockSize;
                drawBlock(canvas, x, y, current.color);
            }
        }
        // HUD
        canvas.drawText("分数: "+score, 30, 60, textPaint);
        canvas.drawText("等级: "+level+"  行数: "+lines, 300, 60, textPaint);
        canvas.drawText("下一个:", offsetX+COLS*blockSize+20, offsetY+40, textPaint);
        if(next!=null){
            for(int r=0;r<4;r++) for(int c=0;c<4;c++) if(next.shape[r][c]!=0){
                int x = offsetX+COLS*blockSize+40 + c* (blockSize/2+2);
                int y = offsetY+80 + r* (blockSize/2+2);
                drawBlock(canvas,x,y,next.color, blockSize/2);
            }
        }
        // controls hint
        textPaint.setTextSize(30);
        canvas.drawText("◀▶滑动移动  点击旋转  长按加速", 30, offsetY+ROWS*blockSize+60, textPaint);
        textPaint.setTextSize(48);
    }

    private void drawBlock(Canvas c,int x,int y,int color){ drawBlock(c,x,y,color,blockSize); }
    private void drawBlock(Canvas canvas,int x,int y,int color,int size){
        Paint p = new Paint();
        p.setColor(color);
        canvas.drawRoundRect(x+2,y+2,x+size-2,y+size-2,8,8,p);
        Paint light = new Paint(); light.setColor(Color.argb(80,255,255,255));
        canvas.drawRoundRect(x+2,y+2,x+size-2,y+size/2,8,8,light);
    }

    @Override public boolean onTouchEvent(MotionEvent e){
        switch(e.getAction()){
            case MotionEvent.ACTION_DOWN:
                touchStartX = e.getX(); touchStartY = e.getY();
                return true;
            case MotionEvent.ACTION_UP:
                float dx = e.getX() - touchStartX;
                float dy = e.getY() - touchStartY;
                if(Math.abs(dx)<20 && Math.abs(dy)<20){
                    // tap -> rotate
                    Tetromino rot = current.rotated();
                    if(isValid(rot,0,0)) current = rot;
                } else if(Math.abs(dx) > Math.abs(dy)){
                    if(dx>50 && isValid(current,1,0)) current.x++;
                    else if(dx<-50 && isValid(current,-1,0)) current.x--;
                } else {
                    if(dy>80){
                        // hard drop
                        while(isValid(current,0,1)) current.y++;
                        merge(); clearLines(); spawn();
                    }
                }
                invalidate();
                break;
            case MotionEvent.ACTION_MOVE:
                if(e.getY() - touchStartY > blockSize*2){
                    if(isValid(current,0,1)) current.y++;
                    touchStartY = e.getY();
                    invalidate();
                }
                break;
        }
        return true;
    }

    @Override public void run(){
        while(running){
            if(!paused){
                long now = System.currentTimeMillis();
                if(now - lastDrop > dropInterval){
                    if(isValid(current,0,1)) current.y++;
                    else { merge(); clearLines(); spawn(); }
                    lastDrop = now;
                    postInvalidate();
                }
            }
            try{ Thread.sleep(16);} catch(Exception ignored){}
        }
    }

    public void pause(){ paused=true; running=false; }
    public void resume(){
        if(!running){ running=true; lastDrop=System.currentTimeMillis(); gameThread=new Thread(this); gameThread.start(); }
        paused=false;
    }
}