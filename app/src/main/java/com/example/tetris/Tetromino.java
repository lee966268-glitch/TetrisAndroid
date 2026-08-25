package com.example.tetris;
import android.graphics.Color;
import java.util.Random;

public class Tetromino {
    public int[][] shape;
    public int color;
    public int x,y;
    private static final int[][][] SHAPES = {
        {{1,1,1,1}}, // I
        {{1,1},{1,1}}, // O
        {{0,1,0},{1,1,1}}, // T
        {{1,0,0},{1,1,1}}, // J
        {{0,0,1},{1,1,1}}, // L
        {{1,1,0},{0,1,1}}, // S
        {{0,1,1},{1,1,0}}  // Z
    };
    private static final int[] COLORS = {
        Color.rgb(0,240,240), Color.rgb(240,240,0), Color.rgb(160,0,240),
        Color.rgb(0,0,240), Color.rgb(240,160,0), Color.rgb(0,240,0), Color.rgb(240,0,0)
    };

    public Tetromino(int[][] s,int col){ shape=pad(s); color=col; }
    private static int[][] pad(int[][] s){
        int[][] out=new int[4][4];
        for(int r=0;r<s.length;r++) for(int c=0;c<s[0].length;c++) out[r][c]=s[r][c];
        return out;
    }
    public static Tetromino random(Random r){
        int i=r.nextInt(SHAPES.length);
        return new Tetromino(SHAPES[i], COLORS[i]);
    }
    public Tetromino rotated(){
        int[][] ns=new int[4][4];
        for(int r=0;r<4;r++) for(int c=0;c<4;c++) ns[c][3-r]=shape[r][c];
        // normalize to top-left
        Tetromino t=new Tetromino(new int[][]{{0}}, color);
        t.shape=ns; t.x=x; t.y=y;
        // trim empty rows
        return t;
    }
}