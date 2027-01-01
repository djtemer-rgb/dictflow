package app.recflow;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

class Art extends Drawable {
    final int id,side;
    final Paint p=new Paint(1);
    Art(Context c,int id,int color){
        this.id=id;side=Math.round(24*c.getResources().getDisplayMetrics().density);
        p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.8f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
    }
    public int getIntrinsicWidth(){return side;}
    public int getIntrinsicHeight(){return side;}
    public void setAlpha(int a){p.setAlpha(a);}
    public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    public void draw(Canvas c){
        c.save();c.translate(getBounds().left,getBounds().top);c.scale(getBounds().width()/24f,getBounds().height()/24f);
        switch(id){
            case 0:c.drawRoundRect(4,3,20,21,4,4,p);c.drawLine(8,9,16,9,p);c.drawLine(8,14,13,14,p);break;
            case 1:
                int[] a={3,7,10,5,2};
                for(int i=0;i<5;i++)c.drawLine(3+4.5f*i,12-a[i],3+4.5f*i,12+a[i],p);break;
            case 2:
                for(int y=6;y<19;y+=6){
                    float x=y==12?15:9;
                    c.drawLine(3,y,x-2.2f,y,p);c.drawCircle(x,y,2.2f,p);c.drawLine(x+2.2f,y,21,y,p);
                }break;
            case 3:c.drawLine(5,12,19,12,p);c.drawLine(12,5,12,19,p);break;
            case 4:c.drawRoundRect(8,8,21,21,3,3,p);c.drawArc(3,3,9,9,180,90,false,p);c.drawLine(6,3,14,3,p);c.drawLine(3,6,3,14,p);break;
            case 5:c.drawLine(6,6,18,18,p);c.drawLine(6,18,18,6,p);break;
            case 6:c.drawLine(5,7,19,7,p);c.drawLine(9,4,15,4,p);c.drawRoundRect(7,7,17,21,2,2,p);break;
            case 7:c.drawLine(6,10,12,16,p);c.drawLine(12,16,18,10,p);break;
            case 8:c.drawLine(5,12,19,12,p);c.drawLine(13,6,19,12,p);c.drawLine(13,18,19,12,p);break;
        }
        c.restore();
    }
    static class Signal extends View {
        Signal(Context c){super(c);}
        protected void onDraw(Canvas c){
            Paint p=new Paint(1);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(getResources().getDisplayMetrics().density*.94f);
            int w=getWidth(),h=getHeight();
            for(int i=0;i<26;i++){
                Path line=new Path();double t=i/25.;
                for(int x=0;x<=w;x+=2){
                    double u=x/(double)w;
                    double amp=.42*Math.pow(Math.sin(Math.PI*u),1.25);
                    float y=(float)(h*(.5+amp*(Math.sin(u*11.4-1.6+t*3.1)*.84+Math.cos(u*20+t*4.4)*.26)+.09*(t-.5)));
                    if(x==0)line.moveTo(x,y);else line.lineTo(x,y);
                }
                p.setARGB(130+(int)(110*t),90+(int)(105*t),201+(int)(48*t),192-(int)(64*t));c.drawPath(line,p);
            }
        }
    }
}
