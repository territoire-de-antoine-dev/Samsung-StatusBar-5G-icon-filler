package com.demo.boldneticons;
import java.nio.*;
public final class ResourceBoundsTest {
    static byte[] table(int count,int shift){
        int packageSize=288+16;
        ByteBuffer b=ByteBuffer.allocate(12+packageSize).order(ByteOrder.LITTLE_ENDIAN);
        b.putShort((short)2).putShort((short)12).putInt(b.capacity()).putInt(1);
        int p=b.position();b.putShort((short)0x200).putShort((short)288).putInt(packageSize).putInt(0x7f);
        b.putInt(p+284,shift);b.position(p+288);
        b.putShort((short)0x202).putShort((short)16).putInt(16).put((byte)2).put((byte)0).putShort((short)0).putInt(count);
        return b.array();
    }
    public static void main(String[] args){
        if(!Integer.valueOf(1234).equals(ResourceBounds.parse(table(1234,0)).get(0x7f020000)))throw new AssertionError("count");
        if(!Integer.valueOf(65536).equals(ResourceBounds.parse(table(65536,1)).get(0x7f030000)))throw new AssertionError("offset");
        try{ResourceBounds.parse(table(65537,0));throw new AssertionError("invalid accepted");}catch(IllegalArgumentException expected){}
        try{ResourceBounds.parse(new byte[4]);throw new AssertionError("short accepted");}catch(IllegalArgumentException expected){}
        System.out.println("Resource bounds tests passed");
    }
}
