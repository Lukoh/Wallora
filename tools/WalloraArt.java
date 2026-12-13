import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Random;
import javax.imageio.ImageIO;

/** Original, deterministic offline artwork. Run from the project root using Java 17. */
public class WalloraArt {
    static final String[] palettes = {
        "102943 76bedd fbd6ad fff0c2 336a89 0c2946", "080d36 203777 53deb0 bdfbe7 245765 0d1535",
        "110e34 96486a fe9a78 ffe8bc 593966 160f31", "064e80 10b4b9 8ad8cc fff4cc 167c9f 082f65",
        "25465b 95bcb4 e5d7ab fff0c9 458079 0b3835", "100629 5a24a6 f952ab c8f8ff 392286 100b32"
    };
    public static void main(String[] args) throws Exception {
        File dir = new File("core/network/src/main/assets/studio");
        dir.mkdirs();
        for (int i=0;i<24;i++) {
            int theme=i%6, v=i/6, w=v==3?3840:2160, h=v==3?2160:3840;
            Color[] c = java.util.Arrays.stream(palettes[theme].split(" ")).map(s->Color.decode("#"+s)).toArray(Color[]::new);
            Random rng=new Random(811+i*319);
            BufferedImage art=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
            Graphics2D g=art.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new LinearGradientPaint(0,0,w*.12f,h*.78f,new float[]{0,.55f,1},new Color[]{c[0],c[1],c[2]}));
            g.fillRect(0,0,w,h);
            for(int k=0;k<360;k++){
                g.setColor(new Color(255,255,255,40+rng.nextInt(155)));
                int r=1+rng.nextInt(5);
                g.fillOval(rng.nextInt(w),rng.nextInt(h/2),r,r);
            }
            int x=(int)(w*(.29+.13*v)), y=(int)(h*(.43-.035*v)), r=180+v*42;
            g.setPaint(new RadialGradientPaint(x,y,3*r,new float[]{0,.38f,1},new Color[]{c[3],new Color(255,240,210,78),new Color(255,255,255,0)}));
            g.fillOval(x-3*r,y-3*r,6*r,6*r);
            g.setColor(c[3]); g.fillOval(x-r,y-r,2*r,2*r);
            if(theme==1||theme==5){
                for(int k=0;k<w;k++){
                    int mid=(int)(h*(.34+.1*Math.sin((double)k/w*6+v)+.05*Math.sin((double)k/w*12)));
                    g.setPaint(new GradientPaint(k,mid-h/3,new Color(0,255,245,0),k,mid,new Color(104,255,238,80+rng.nextInt(60))));
                    g.drawLine(k,mid-h/3,k,mid);
                }
            }
            for(int row=0;row<8;row++){
                int base=(int)(h*(.54+row*.058)), amp=theme==3?51:155;
                double phase=rng.nextDouble()*6;
                Path2D layer=new Path2D.Double();
                layer.moveTo(0,h);
                Color near=mix(c[4],c[5],row/7f);
                for(int j=0;j<=w;j+=2){
                    double u=(double)j/w;
                    int top=base+(int)(amp*(Math.sin(u*6+phase)+.42*Math.cos(u*11+v*2)));
                    layer.lineTo(j,top);
                    if(theme==2&&j%56==0){
                        int a=40+rng.nextInt(230);
                        g.setColor(near);g.fillRect(j,top-a,52,a+28);
                        g.setColor(c[3]);for(int p=0;p<a-20;p+=21)if(rng.nextBoolean())g.fillRect(j+12,top-a+p+10,12,6);
                    }
                    if(theme==4&&j%22==0){
                        int a=rng.nextInt(130)+22;
                        g.setColor(near);g.fillPolygon(new int[]{j-33,j,j+33},new int[]{top+22,top-a,top+22},3);
                    }
                }
                layer.lineTo(w,h);layer.closePath();
                g.setPaint(new GradientPaint(0,base-125,near,0,base+260,mix(near,c[1],.27f)));
                g.fill(layer);
                if(theme==5||theme==3){g.setStroke(new BasicStroke(5));g.setColor(mix(c[3],near,.48f));g.draw(layer);}
            }
            g.dispose();
            ImageIO.write(art,"jpg",new File(dir,"atlas-"+i+".jpg"));
            BufferedImage thumb=new BufferedImage(w/5,h/5,BufferedImage.TYPE_INT_RGB);
            Graphics2D t=thumb.createGraphics();
            t.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            t.drawImage(art,0,0,w/5,h/5,null); t.dispose();
            ImageIO.write(thumb,"jpg",new File(dir,"small-"+i+".jpg"));
        }
    }
    static Color mix(Color a,Color b,float t) {
        return new Color((int)(a.getRed()*(1-t)+b.getRed()*t),(int)(a.getGreen()*(1-t)+b.getGreen()*t),(int)(a.getBlue()*(1-t)+b.getBlue()*t));
    }
}
