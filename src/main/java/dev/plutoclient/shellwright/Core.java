package dev.plutoclient.shellwright;

import java.util.*;
import java.util.zip.GZIPOutputStream;
import java.io.*;
import java.nio.charset.StandardCharsets;

final class Core {
    static final List<String> blocks=List.of("stone_bricks","smooth_quartz","glass","deepslate_tiles",
        "prismarine","yellow_concrete","oxidized_copper","sea_lantern");
    record Shape(String kind,int w,int h,int l,String block,byte[] data,int[] layers,int count) {
        boolean at(int x,int y,int z) { return data[(y*l+z)*w+x]!=0; }
        List<int[]> runs(int y) {
            List<int[]> rows=new ArrayList<>();
            for(int z=0;z<l;z++) {
                int start=-1;
                for(int x=0;x<=w;x++) {
                    if(x<w && at(x,y,z)) {
                        if(start==-1) start=x;
                    } else if(start>=0) {
                        rows.add(new int[]{y,z,start,x-1,x-start});
                        start=-1;
                    }
                }
            }
            return rows;
        }
        byte[] csv() {
            StringBuilder out=new StringBuilder("Y,Z,First X,Last X,Blocks\n");
            for(int y=0;y<h;y++) for(var row:runs(y))
                out.append(row[0]).append(',').append(row[1]).append(',').append(row[2])
                    .append(',').append(row[3]).append(',').append(row[4]).append('\n');
            return out.toString().getBytes(StandardCharsets.UTF_8);
        }
        byte[] schematic() throws IOException {
            var buffer=new ByteArrayOutputStream();
            try(var out=new DataOutputStream(new GZIPOutputStream(buffer))) {
                tag(out,10,"Schematic");
                integer(out,"Version",2);
                integer(out,"DataVersion",3700);
                tag(out,2,"Width"); out.writeShort(w);
                tag(out,2,"Height"); out.writeShort(h);
                tag(out,2,"Length"); out.writeShort(l);
                tag(out,11,"Offset"); out.writeInt(3);
                for(int i=0;i<3;i++) out.writeInt(0);
                integer(out,"PaletteMax",2);
                tag(out,10,"Palette");
                integer(out,"minecraft:air",0);
                integer(out,"minecraft:"+block,1);
                out.writeByte(0);
                tag(out,10,"Metadata");
                tag(out,8,"Name"); out.writeUTF("Shellwright "+kind);
                out.writeByte(0);
                for(String key:List.of("BlockEntities","Entities")) {
                    tag(out,9,key); out.writeByte(10); out.writeInt(0);
                }
                // Two palette indices, so each VarInt occupies one byte.
                tag(out,7,"BlockData");
                out.writeInt(data.length); out.write(data); out.writeByte(0);
            }
            return buffer.toByteArray();
        }
    }
    static void tag(DataOutputStream out,int type,String key) throws IOException {
        out.writeByte(type); out.writeUTF(key);
    }
    static void integer(DataOutputStream out,String key,int n) throws IOException {
        tag(out,3,key); out.writeInt(n);
    }
    static Shape build(String input) {
        var p=input.strip().toLowerCase(Locale.ROOT).split("[,\\s]+");
        if (p.length<6 || p.length>7 || !List.of("dome","ellipsoid","torus").contains(p[0]))
            throw new IllegalArgumentException("Use dome, ellipsoid or torus W H D wall block [hole%]");
        int w=Integer.parseInt(p[1]),h=Integer.parseInt(p[2]),l=Integer.parseInt(p[3]);
        int wall=p[4].equals("solid")?0:Integer.parseInt(p[4]);
        int hole=p.length==7?Integer.parseInt(p[6]):40;
        for(int n:new int[]{w,h,l}) if(n<3 || n>129) throw new IllegalArgumentException("Dimensions: 3 to 129.");
        if(wall<0 || wall>64 || hole<10 || hole>80) throw new IllegalArgumentException("Wall: 0-64, hole: 10-80.");
        if(!blocks.contains(p[5])) throw new IllegalArgumentException("Try stone_bricks, glass or smooth_quartz.");
        boolean dome=p[0].equals("dome"),torus=p[0].equals("torus");
        int stride=w*l;
        byte[] data=new byte[stride*h];
        double mid=(1+hole/100.0)/2;
        for(int z=0;z<l;z++) for(int x=0;x<w;x++) {
            double dx=(2*x+1-w)/(double)w,dz=(2*z+1-l)/(double)l;
            double r=dx*dx+dz*dz;
            if(torus) r=Math.pow((Math.sqrt(r)-mid)/(1-mid),2);
            for(int y=0;y<h;y++) {
                double dy=dome?y/(h-.5):(2*y+1-h)/(double)h;
                if(r+dy*dy<=1+1e-12) data[y*stride+z*w+x]=100;
            }
        }
        // Distance to air in six directions. Keep the flat bottom of a dome open.
        if(wall>0) {
            for(int i=0;i<data.length;i++) if(data[i]>0) {
                int x=i%w,z=(i/w)%l;
                data[i]=(byte)Math.min(100,1+Math.min(Math.min(x>0?data[i-1]:0,
                    z>0?data[i-w]:0),i>=stride?data[i-stride]:dome?100:0));
            }
            for(int i=data.length-1;i>=0;i--) if(data[i]>0) {
                int x=i%w,z=(i/w)%l;
                data[i]=(byte)Math.min(data[i],1+Math.min(Math.min(x<w-1?data[i+1]:0,
                    z<l-1?data[i+w]:0),i+stride<data.length?data[i+stride]:0));
            }
        }
        int count=0;
        int[] layers=new int[h];
        for(int i=0;i<data.length;i++) {
            data[i]=(byte)(data[i]>0 && (wall==0 || data[i]<=wall)?1:0);
            layers[i/stride]+=data[i];
            count+=data[i];
        }
        if(count==0) throw new IllegalArgumentException("No voxels. Increase dimensions.");
        return new Shape(p[0],w,h,l,p[5],data,layers,count);
    }
}
