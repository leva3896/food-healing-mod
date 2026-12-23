package com.leva.foodhealing.compat.fantasyending;

import java.util.function.BooleanSupplier;

/** One-use permission for the existing vanilla Health-load call. Never writes HP. */
public final class UomLoadState {
    private static final ThreadLocal<Frame> CURRENT=new ThreadLocal<>();
    private UomLoadState() { }
    public static final class Frame implements AutoCloseable {
        final Object owner,tag,data;
        final float saved;
        final int preceding;
        final BooleanSupplier current;
        final Thread thread=Thread.currentThread();
        final Frame previous;
        final boolean eligible;
        int writes,setters;
        boolean token,consumed,invalid,closed,completed;
        Frame(Object owner,Object tag,Object data,float saved,int preceding,boolean eligible,BooleanSupplier current) {
            this.owner=owner;this.tag=tag;this.data=data;this.saved=saved;this.preceding=preceding;this.current=current;
            previous=CURRENT.get();
            if(previous!=null)previous.invalid=true;
            this.eligible=eligible&&previous==null&&owner!=null&&tag!=null&&data!=null
                    &&Float.isFinite(saved)&&saved>0&&Float.floatToRawIntBits(saved)!=Float.floatToRawIntBits(.3999f)
                    &&(preceding==0||preceding==1);
            CURRENT.set(this);
        }
        boolean valid(){return eligible&&!invalid&&!closed&&thread==Thread.currentThread()&&CURRENT.get()==this&&current.getAsBoolean();}
        public boolean accepted(){return completed&&consumed&&!invalid&&writes==preceding+1&&setters==1;}
        public void completed(){completed=true;if(eligible&&(!valid()||token||!consumed||setters!=1||writes!=preceding+1))invalid=true;}
        @Override public void close(){
            if(closed||thread!=Thread.currentThread()||CURRENT.get()!=this)throw new IllegalStateException("UOM load scope order");
            token=false;closed=true;if(previous==null)CURRENT.remove();else CURRENT.set(previous);
        }
    }
    public static Frame open(Object owner,Object tag,Object data,float saved,int preceding,boolean eligible,BooleanSupplier current){
        return new Frame(owner,tag,data,saved,preceding,eligible,current);
    }
    /** A missing/denied frame leaves the original setter untouched. */
    public static boolean beginSetter(Object owner,Object tag,float requested){
        Frame f=CURRENT.get();if(f==null)return false;
        f.setters++;
        if(!f.valid()||f.owner!=owner||f.tag!=tag||f.token||f.consumed||f.setters!=1||f.writes!=f.preceding
                ||Float.floatToRawIntBits(requested)!=Float.floatToRawIntBits(f.saved)) {f.invalid=true;return false;}
        f.token=true;return true;
    }
    public static void endSetter(boolean opened,boolean returned){
        Frame f=CURRENT.get();if(!opened||f==null)return;
        if(!returned||!f.token||!f.consumed||!f.valid())f.invalid=true;
        f.token=false;
    }
    /** Counts native HEALTH comparisons; only the leased comparison may skip the damage branch. */
    public static boolean comparison(Object owner,Object data,boolean healthKey,Object requested){
        Frame f=CURRENT.get();if(f==null||!healthKey)return false;
        if(f.owner!=owner||f.data!=data){f.invalid=true;return false;}
        f.writes++;
        if(!f.valid()||!(requested instanceof Float value)||Float.floatToRawIntBits(value)!=Float.floatToRawIntBits(f.saved)){
            f.invalid=true;return false;
        }
        if(!f.token){if(f.writes>f.preceding)f.invalid=true;return false;}
        if(f.consumed||f.writes!=f.preceding+1){f.invalid=true;return false;}
        f.consumed=true;return true;
    }
    public static boolean active(){return CURRENT.get()!=null;}
}
