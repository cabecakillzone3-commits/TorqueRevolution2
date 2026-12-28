package br.com.torqueevolution.data;

import java.util.Locale;

/** Parses the common ELM327 ATMA text representation of an 11-hex-digit J1939 CAN frame. */
public final class J1939FrameParser {
    private J1939FrameParser() {}
    public static final class Frame {
        public final long canId; public final int priority, pgn, sourceAddress, destinationAddress; public final String payload;
        Frame(long id,int priority,int pgn,int source,int destination,String payload){this.canId=id;this.priority=priority;this.pgn=pgn;this.sourceAddress=source;this.destinationAddress=destination;this.payload=payload;}
        public String idHex(){return String.format(Locale.US,"%08X",canId);}
    }
    public static Frame parseElmLine(String line) {
        if (line == null) return null;
        String[] tokens=line.trim().toUpperCase(Locale.ROOT).split("\\s+");
        String id=null, data=null;
        int idIndex=-1;
        for (int i=0;i<tokens.length;i++) {
            String t=tokens[i].replaceAll("[^0-9A-F]", "");
            if (t.matches("[0-9A-F]{8}") && (t.charAt(0)=='0' || t.charAt(0)=='1')) { id=t; idIndex=i; break; }
        }
        if(id!=null){
            StringBuilder bytes=new StringBuilder();
            for(int i=idIndex+1;i<tokens.length && bytes.length()<16;i++){
                String t=tokens[i].replaceAll("[^0-9A-F]", "");
                if(t.matches("[0-9A-F]")) continue; // ELM DLC token
                if(t.matches("[0-9A-F]{2}")) bytes.append(t);
                else if(t.matches("(?:[0-9A-F]{2}){1,8}")) bytes.append(t);
                else if(!t.isEmpty()) break;
            }
            data=bytes.toString();
        }
        if (id==null || data==null) return null;
        try {
            long canId=Long.parseLong(id,16); int priority=(int)((canId>>>26)&7);
            int pf=(int)((canId>>>16)&0xFF), ps=(int)((canId>>>8)&0xFF), sa=(int)(canId&0xFF);
            int pgn=(int)((canId>>>8)&0x3FFFF);
            int destination=255;
            if(pf<240){pgn &= 0x3FF00; destination=ps;}
            return new Frame(canId,priority,pgn,sa,destination,data);
        } catch(Exception e){return null;}
    }
}
