package dev.plutoclient.shellwright;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import static dev.plutoclient.shellwright.Core.*;

public final class Tool extends Panel {
    Shape shape;
    int layer;
    boolean preview;
    public Tool() {
        super("dome / ellipsoid / torus   X Y Z   wall (0 solid)   block   [hole %]","dome 47 21 47 1 stone_bricks");
    }
    @Override void controls() {
        action("Build",6,this::generate);
        action("Y -",6,()->change(-1));
        action("Y +",6,()->change(1));
        action("3D / 2D",6,()->{preview=!preview; display();});
        action(".schem",6,()->save(timed(shape.kind(),"schem"),shape::schematic));
        action("Rows CSV",6,()->save(timed(shape.kind(),"csv"),shape::csv));
    }
    @Override void start() { shape=build(input()); display(); }
    @Override void enter() { generate(); }
    void generate() {
        String recipe=input();
        job("Sampling voxels...",()->build(recipe),s->{shape=s;layer=0;display();});
    }
    void change(int step) {
        layer=Math.clamp(layer+step,0,shape.h()-1);
        display();
    }
    void display() {
        reset(shape.kind()+"   /   "+shape.count()+" "+shape.block()+"   /   "+((shape.count()+63)/64)
            +" stacks   /   "+((shape.count()+1727)/1728)+" boxes");
        lines.add("Y "+layer+" of 0-"+(shape.h()-1)+"    "+shape.layers()[layer]+" blocks");
        for(int[] r:shape.runs(layer)) lines.add("Z "+r[1]+"    X "+r[2]+" to "+r[3]+"    x"+r[4]);
        info(preview?"3D overview  /  Exports include the full shape and air.":"North up, NW = 0,0  /  Exports use last build, including air.");
    }
    @Override int diagramSize() { return 220; }
    @Override void paint(DrawContext c,int x,int y,int s,int mx,int my) {
        c.fill(x,y,x+s,y+s,0xff070f18);
        int w=shape.w(),l=shape.l(),h=shape.h();
        if(preview) {
            // Project solid columns onto a bounded isometric canvas.
            double scale=(s-6.0)/Math.max(w+l,h+(w+l)*.5);
            int half=Math.max(1,(int)Math.ceil(scale));
            int stride=(int)Math.max(1,Math.ceil(Math.max(w,l)/80.0));
            for(int z=0;z<l;z+=stride) for(int a=0;a<w;a+=stride) {
                int b=h-1,lo=0;
                while(b>=0 && !shape.at(a,b,z)) b--;
                if(b<0) continue;
                while(lo<b && !shape.at(a,lo,z)) lo++;
                int px=x+s/2+(int)((a-z-(w-l)*.5)*scale);
                double base=y+s*.5+((a+z)*.5-(w+l)*.25+h*.5)*scale;
                int py=(int)(base-b*scale);
                c.fill(px-half,py,px+half,(int)(base-lo*scale)+half,0xff447052);
                c.fill(px-half,py,px+half,py+half,((a+z)%2==0)?ACCENT:0xff91bc66);
            }
            return;
        }
        double scale=(double)s/Math.max(w,l);
        int ox=x+(int)((s-w*scale)/2),oy=y+(int)((s-l*scale)/2);
        for(int[] r:shape.runs(layer)) {
            c.fill(ox+(int)(r[2]*scale),oy+(int)(r[1]*scale),
                ox+(int)Math.ceil((r[3]+1)*scale),oy+(int)Math.ceil((r[1]+1)*scale),ACCENT);
        }
        if(scale>=4) {
            for(int i=0;i<=w;i++) c.fill(ox+(int)(i*scale),oy,ox+(int)(i*scale)+1,oy+(int)(l*scale),0x7738474f);
            for(int i=0;i<=l;i++) c.fill(ox,oy+(int)(i*scale),ox+(int)(w*scale),oy+(int)(i*scale)+1,0x7738474f);
        }
        int a=(int)Math.floor((mx-ox)/scale),z=(int)Math.floor((my-oy)/scale);
        if(a>=0 && a<w && z>=0 && z<l)
            setTooltip(Text.literal(a+" "+layer+" "+z+"   "+(shape.at(a,layer,z)?shape.block():"air")));
    }
}
