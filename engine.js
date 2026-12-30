'use strict';
const Shell = (()=>{
    const blocks=['stone_bricks','smooth_quartz','glass','deepslate_tiles','prismarine','yellow_concrete','oxidized_copper','sea_lantern'];

    function build({shape,w,h,l,wall=1,solid=false,hole=40}) {
        if(!['dome','ellipsoid','torus'].includes(shape)) throw Error('Unknown shape.');
        for(const n of [w,h,l]) if(!Number.isInteger(n) || n<3 || n>129) throw Error('Dimensions must be integers from 3 to 129.');
        if(!Number.isInteger(wall) || wall<1 || wall>64) throw Error('Use a wall thickness of 1–64.');
        if(!Number.isInteger(hole) || hole<10 || hole>80) throw Error('Use a hole diameter of 10–80%.');
        const stride=w*l;
        const data=new Uint8Array(stride*h);
        const ring=(1+hole/100)/2;
        for(let z=0;z<l;z++) for(let x=0;x<w;x++) {
            const dx=(2*x+1-w)/w, dz=(2*z+1-l)/l;
            const r2=dx*dx+dz*dz;
            const horizontal=shape==='torus'?((Math.sqrt(r2)-ring)/(1-ring))**2:r2;
            for(let y=0;y<h;y++) {
                const dy=shape==='dome'?y/(h-.5):(2*y+1-h)/h;
                if(horizontal+dy*dy<=1+1e-12) data[x+w*z+stride*y]=255;
            }
        }
        // Two Manhattan distance sweeps from air. For domes, ignore air below the base.
        if(!solid) {
            for(let i=0;i<data.length;i++) if(data[i]) {
                const x=i%w,z=Math.floor(i/w)%l;
                data[i]=Math.min(x?data[i-1]:0,z?data[i-w]:0,i>=stride?data[i-stride]:shape==='dome'?254:0,254)+1;
            }
            for(let i=data.length-1;i>=0;i--) if(data[i]) {
                const x=i%w,z=Math.floor(i/w)%l;
                data[i]=Math.min(data[i],1+Math.min(x<w-1?data[i+1]:0,z<l-1?data[i+w]:0,i+stride<data.length?data[i+stride]:0));
            }
        }
        const layers=Array(h).fill(0);
        let count=0;
        for(let i=0;i<data.length;i++) {
            data[i]=data[i] && (solid || data[i]<=wall)?1:0;
            if(data[i]) {
                layers[Math.floor(i/stride)]++;
                count++;
            }
        }
        if(!count) throw Error('No blocks fit. Widen the shape or reduce the hole.');
        return {shape,w,h,l,data,count,layers};
    }

    function runs(model,y) {
        const {w,h,l,data}=model;
        if(!Number.isInteger(y)||y<0||y>=h) throw Error('Layer outside the model.');
        const rows=[];
        for(let z=0;z<l;z++) {
            let start=-1;
            const base=(y*l+z)*w;
            for(let x=0;x<=w;x++) {
                if(x<w && data[base+x]) {
                    if(start===-1) start=x;
                } else if(start>=0) {
                    rows.push([y,z,start,x-1,x-start]);
                    start=-1;
                }
            }
        }
        return rows;
    }

    // Sponge v2 uses an NBT compound, big-endian numbers and a VarInt per voxel.
    // Palette indices 0 and 1 each fit in one byte. All names here are ASCII.
    function nbt(model,block) {
        if(!blocks.includes(block)) throw Error('Choose a supported block.');
        const {w,h,l,data}=model;
        if(data.length!==w*h*l || data.some(b=>b>1)) throw Error('Invalid voxel array.');
        const prefix=[];
        const short=n=>prefix.push((n>>>8)&255,n&255);
        function int(n) {
            short(n>>>16);
            short(n);
        }
        function str(s) {
            short(s.length);
            for(const c of s) prefix.push(c.charCodeAt(0));
        }
        function tag(kind,key) {
            prefix.push(kind);
            str(key);
        }
        function integer(key,n) {
            tag(3,key);
            int(n);
        }
        tag(10,'Schematic');
        integer('Version',2);
        integer('DataVersion',3700);
        for(const [key,n] of [['Width',w],['Height',h],['Length',l]]) {
            tag(2,key);
            short(n);
        }
        tag(11,'Offset');
        int(3);
        int(0); int(0); int(0);
        integer('PaletteMax',2);
        tag(10,'Palette');
        integer('minecraft:air',0);
        integer('minecraft:'+block,1);
        prefix.push(0);
        tag(10,'Metadata');
        tag(8,'Name');
        str('Shellwright '+model.shape);
        prefix.push(0);
        for(const key of ['BlockEntities','Entities']) {
            tag(9,key);
            prefix.push(10);
            int(0);
        }
        tag(7,'BlockData');
        int(data.length);
        const result=new Uint8Array(prefix.length+data.length+1);
        result.set(prefix);
        result.set(data,prefix.length);
        // The zero-initialized final byte closes the root compound.
        return result;
    }

    async function schematic(model,block) {
        if(typeof CompressionStream==='undefined') throw Error('This browser lacks gzip. Use a newer browser or export layer CSV.');
        const source=new Blob([nbt(model,block)]).stream();
        const compressed=source.pipeThrough(new CompressionStream('gzip'));
        return new Uint8Array(await new Response(compressed).arrayBuffer());
    }
    return {build,blocks,runs,nbt,schematic};
})();
if(typeof module!=='undefined') module.exports=Shell;
