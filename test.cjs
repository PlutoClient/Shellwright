const test=require('node:test'),assert=require('node:assert/strict');
const {gunzipSync}=require('node:zlib');
const {build,nbt,runs,schematic}=require('./engine.js');
const dims={shape:'dome',w:17,h:9,l:15};
test('dome has an open base, capped top and correct cross-section',()=>{
    const m=build(dims);
    assert.equal(m.data[7*17+8],0);
    assert.equal(m.data[7*17],1);
    assert.equal(m.data[8*17*15+7*17+8],1);
    assert.equal(build({...dims,solid:true}).data[7*17+8],1);
});
test('thicker walls include thinner walls and never exceed solid volume',()=>{
    for(const shape of ['dome','torus','ellipsoid']) {
        const a=build({...dims,shape}),b=build({...dims,shape,wall:2}),c=build({...dims,shape,solid:true});
        assert.ok(a.data.every((x,i)=>x<=b.data[i]&&b.data[i]<=c.data[i]));
        assert.equal(a.layers.reduce((v,n)=>v+n,0),a.count);
    }
});
test('rows reconstruct every voxel including even dimensions',()=>{
    const m=build({...dims,shape:'torus',w:28,l:22});
    const result=new Uint8Array(m.data.length);
    for(let y=0;y<m.h;y++) for(const [level,z,x0,x1,n] of runs(m,y)) {
        assert.equal(x1-x0+1,n);
        for(let x=x0;x<=x1;x++) result[(level*m.l+z)*m.w+x]=1;
    }
    assert.deepEqual(result,m.data);
});
test('reject invalid bounds and palette values',()=>{
    assert.throws(()=>build({...dims,w:200}));
    assert.throws(()=>build({...dims,h:2.5}));
    assert.throws(()=>nbt(build(dims),'unknown'));
    assert.throws(()=>runs(build(dims),9));
});
test('solid torus has a clear center column',()=>{
    const m=build({...dims,shape:'torus',solid:true});
    for(let y=0;y<m.h;y++) assert.equal(m.data[(y*m.l+7)*m.w+8],0);
});
// Independent reader for the NBT subset in the export.
function read(bytes) {
    let pos=0;
    const byte=()=>bytes.readUInt8(pos++);
    function short(){ const n=bytes.readUInt16BE(pos); pos+=2; return n; }
    function int(){ const n=bytes.readInt32BE(pos); pos+=4; return n; }
    function str(){ const n=short(); pos+=n; return bytes.toString('utf8',pos-n,pos); }
    function value(tag) {
        switch(tag) {
            case 2: return short();
            case 3: return int();
            case 7: {
                const n=int(); pos+=n; return bytes.subarray(pos-n,pos);
            }
            case 8: return str();
            case 9: {
                const kind=byte(); return Array.from({length:int()},()=>value(kind));
            }
            case 10: {
                const fields={};
                for(let type=byte();type!==0;type=byte()) fields[str()]=value(type);
                return fields;
            }
            case 11: return Array.from({length:int()},int);
            default: throw Error('Unsupported tag '+tag);
        }
    }
    assert.equal(byte(),10);
    assert.equal(str(),'Schematic');
    const root=value(10);
    assert.equal(pos,bytes.length);
    return root;
}
test('compressed schematic round trip, dimensions, palette and blocks',async()=>{
    const m=build(dims);
    const root=read(gunzipSync(await schematic(m,'glass')));
    assert.equal(root.Version,2);
    assert.equal(root.DataVersion,3700);
    assert.deepEqual([root.Width,root.Height,root.Length],[17,9,15]);
    assert.deepEqual(root.Offset,[0,0,0]);
    assert.equal(root.PaletteMax,2);
    assert.deepEqual(root.Palette,{'minecraft:air':0,'minecraft:glass':1});
    assert.deepEqual(root.BlockEntities,[]);
    assert.deepEqual(root.BlockData,Buffer.from(m.data));
});
