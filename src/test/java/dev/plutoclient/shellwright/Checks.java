package dev.plutoclient.shellwright;

import static dev.plutoclient.shellwright.Core.*;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

public class Checks {
    public static void main(String[] args) throws Exception {
        var dome=build("dome 17 9 15 1 glass");
        assert !dome.at(8,0,7) && dome.at(8,8,7) && dome.at(0,0,7);
        assert build("dome 17 9 15 solid glass").at(8,0,7);
        for(String profile:List.of("torus","dome","ellipsoid")) {
            var m=build(profile+" 28 9 22 1 stone_bricks");
            var thick=build(profile+" 28 9 22 2 stone_bricks");
            assert m.count()<=thick.count();
            assert Arrays.stream(m.layers()).sum()==m.count();
            int total=0;
            for(int y=0;y<m.h();y++) for(var row:m.runs(y)) {
                assert row[3]-row[2]+1==row[4];
                total+=row[4];
            }
            assert total==m.count();
            try(var in=new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(m.schematic())))) {
                assert in.readUnsignedByte()==10 && in.readUTF().equals("Schematic");
                var bytes=in.readAllBytes();
                assert Arrays.equals(bytes,bytes.length-m.data().length-1,bytes.length-1,m.data(),0,m.data().length);
            }
            if(args.length>0) Files.write(Path.of(args[0],profile+".schem"),m.schematic());
        }
    }
}
