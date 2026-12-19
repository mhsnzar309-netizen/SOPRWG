package net.soprwg;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class Trend extends View {
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    final float[][] values=new float[2][48];
    private final int[] colors;
    long previous=-1,previousUp=-1;
    Trend(Context c,int accent){
        super(c);
        colors=new int[]{accent,0xffff69c6};
        pen.setStrokeWidth(2*getResources().getDisplayMetrics().density);
        pen.setStrokeCap(Paint.Cap.ROUND);
        setContentDescription("نمودار سرعت دریافت و ارسال");
    }
    void sample(long down,long up){
        for(float[] row:values)System.arraycopy(row,1,row,0,47);
        values[0][47]=previous<0?0:Math.max(0,down-previous);
        values[1][47]=previousUp<0?0:Math.max(0,up-previousUp);
        previous=down;previousUp=up;
        invalidate();
    }
    protected void onDraw(Canvas canvas){
        float w=getWidth()/47f,h=getHeight()-12;
        float max=1024;
        for(float[] row:values)for(float v:row)max=Math.max(max,v);
        pen.setColor(0x33444488);
        for(int i=0;i<4;i++)canvas.drawLine(0,6+h*i/3,getWidth(),6+h*i/3,pen);
        for(int k=0;k<2;k++){
            pen.setColor(colors[k]);
            for(int i=1;i<48;i++)canvas.drawLine((i-1)*w,6+h*(1-values[k][i-1]/max),i*w,6+h*(1-values[k][i]/max),pen);
        }
    }
}
