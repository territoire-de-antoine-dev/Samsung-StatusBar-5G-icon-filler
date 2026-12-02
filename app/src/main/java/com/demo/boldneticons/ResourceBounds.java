package com.demo.boldneticons;
import java.nio.*;
import java.util.*;
import java.io.*;
import java.util.zip.*;
final class ResourceBounds {
    private static int u16(ByteBuffer b,int p){return b.getShort(p)&65535;}
    private static int end(ByteBuffer b,int p,int limit){
        if(p<0||limit-p<8)throw new IllegalArgumentException("short chunk");
        int h=u16(b,p+2),s=b.getInt(p+4);
        if(h<8||s<h||s>limit-p)throw new IllegalArgumentException("bad chunk");
        return p+s;
    }
    static Map<Integer,Integer> parse(byte[] data){
        ByteBuffer b=ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int e=end(b,0,data.length);
        if(u16(b,0)!=2)throw new IllegalArgumentException("not resource table");
        Map<Integer,Integer> out=new HashMap<>();
        for(int p=u16(b,2);p<e;){
            int next=end(b,p,e),h=u16(b,p+2);
            if(u16(b,p)==0x200){
                if(h<284)throw new IllegalArgumentException("short package");
                int pkg=b.getInt(p+8),shift=h>=288?b.getInt(p+284):0;
                for(int q=p+h;q<next;){
                    int qEnd=end(b,q,next);
                    if(u16(b,q)==0x202){
                        if(u16(b,q+2)<16)throw new IllegalArgumentException("short type spec");
                        int type=(b.get(q+8)&255)+shift,count=b.getInt(q+12);
                        if(pkg<1||pkg>255||type<1||type>255||count<0||count>65536)throw new IllegalArgumentException("invalid type");
                        out.merge((pkg<<24)|(type<<16),count,Math::max);
                    }
                    q=qEnd;
                }
            }
            p=next;
        }
        return out;
    }
    static Map<Integer,Integer> read(String[] paths){
        Map<Integer,Integer> all=new HashMap<>();
        try{
            for(String path:paths)try(ZipFile zip=new ZipFile(path)){
                ZipEntry e=zip.getEntry("resources.arsc");if(e==null)continue;
                if(e.getSize()<0||e.getSize()>64L*1024*1024)throw new IOException("size");
                try(InputStream in=zip.getInputStream(e);ByteArrayOutputStream out=new ByteArrayOutputStream()){
                    byte[] buf=new byte[32768];int n;
                    while((n=in.read(buf))!=-1){if(out.size()+n>64*1024*1024)throw new IOException("limit");out.write(buf,0,n);}
                    for(Map.Entry<Integer,Integer> v:parse(out.toByteArray()).entrySet())all.merge(v.getKey(),v.getValue(),Math::max);
                }
            }
            return all;
        }catch(Exception e){return Collections.emptyMap();}
    }
}
