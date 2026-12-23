package com.leva.foodhealing.compat.hyperlink;
import java.util.*;import java.io.*;import net.minecraft.nbt.*;
/** PRIVATE executable SRG prototype. Writes entity receipt only; never Health/DeathTime or Player authority. */
public final class FumetsuReceiptCodec {
 static final String KEY="foodhealing:fumetsu_terminal";
 static final Set<String> FIELDS=Set.of("Version","Entity","Dimension","Revision","HealthBits","DeathTime","RewardsCompleted");
 static void write(CompoundTag nativeTag,FumetsuTerminalState.Receipt r){
  if(r==null||r.deathTicks()<0||r.deathTicks()>Short.MAX_VALUE)throw new IllegalArgumentException("No completed death receipt");
  if(!nativeTag.contains("Health",5)||!nativeTag.contains("DeathTime",2)||Float.floatToRawIntBits(nativeTag.getFloat("Health"))!=r.healthBits()||nativeTag.getShort("DeathTime")!=r.deathTicks())throw new IllegalArgumentException("native save mismatch");
  CompoundTag t=new CompoundTag();t.putInt("Version",r.version());t.putUUID("Entity",r.uuid());t.putString("Dimension",r.dimension());t.putLong("Revision",r.revision());t.putInt("HealthBits",r.healthBits());t.putInt("DeathTime",r.deathTicks());t.putBoolean("RewardsCompleted",r.rewardsCompleted());nativeTag.put(KEY,t);
 }
 static FumetsuTerminalState.Receipt read(CompoundTag nativeTag,UUID uuid,String dimension){
  if(!nativeTag.contains(KEY,10)||!nativeTag.contains("Health",5)||!nativeTag.contains("DeathTime",2))return null;
  CompoundTag t=nativeTag.getCompound(KEY);
  if(!t.getAllKeys().equals(FIELDS)||!t.contains("Version",3)||!t.hasUUID("Entity")||!t.contains("Dimension",8)||!t.contains("Revision",4)||!t.contains("HealthBits",3)||!t.contains("DeathTime",3)||!t.contains("RewardsCompleted",1))return null;
  float h=nativeTag.getFloat("Health");int ticks=nativeTag.getShort("DeathTime");
  if(t.getInt("Version")!=1||!uuid.equals(t.getUUID("Entity"))||!dimension.equals(t.getString("Dimension"))||t.getLong("Revision")<=0||!t.getBoolean("RewardsCompleted")||!Float.isFinite(h)||h>0||Float.floatToRawIntBits(h)!=t.getInt("HealthBits")||ticks<0||ticks>Short.MAX_VALUE||ticks!=t.getInt("DeathTime"))return null;
  return new FumetsuTerminalState.Receipt(1,uuid,dimension,t.getLong("Revision"),Float.floatToRawIntBits(h),ticks,true);
 }
 static FumetsuTerminalState.Receipt readOrReject(CompoundTag tag,UUID id,String dimension){
  if(!tag.contains(KEY))return null;
  var receipt=read(tag,id,dimension);if(receipt==null)throw new IllegalStateException("Invalid FHR terminal receipt; refuse silent NORMAL fallback");return receipt;
 }
 static int checks;static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static CompoundTag roundtrip(CompoundTag t)throws Exception{var bytes=new ByteArrayOutputStream();NbtIo.write(t,new DataOutputStream(bytes));return NbtIo.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));}
 public static void main(String[]a)throws Exception{
  Object server=new Object(),level=new Object(),entity=new Object();UUID id=new UUID(0,1);var c=new FumetsuTerminalState.Context(entity,id,level,"minecraft:overworld",server);var state=new FumetsuTerminalState(server);var ticket=state.begin(c,new Object(),true,18,-2);check(ticket!=null,"intent");check(state.deathReturned(ticket,c,false,new FumetsuTerminalState.Native(0,true,0)),"commit");
  CompoundTag nativeTag=new CompoundTag();nativeTag.putFloat("Health",0);nativeTag.putShort("DeathTime",(short)7);nativeTag.putString("Unrelated","preserve");var r=state.save(ticket,c,new FumetsuTerminalState.Native(0,true,7));write(nativeTag,r);var copy=roundtrip(nativeTag);check(r.equals(read(copy,id,c.dimension())),"actual binary NBT receipt roundtrip");check(copy.getString("Unrelated").equals("preserve"),"other data preserved");check(copy.getFloat("Health")==0&&copy.getShort("DeathTime")==7,"native state unchanged");
  check(read(copy,new UUID(0,2),c.dimension())==null,"wrong uuid");check(read(copy,id,"minecraft:the_end")==null,"wrong dimension");
  for(String field: FIELDS){var bad=roundtrip(copy);bad.getCompound(KEY).remove(field);check(read(bad,id,c.dimension())==null,"missing "+field);}
  for(float h:new float[]{1,Float.NaN,Float.POSITIVE_INFINITY,-1}){var bad=roundtrip(copy);bad.putFloat("Health",h);check(read(bad,id,c.dimension())==null,"health mismatch "+h);}
  var bad=roundtrip(copy);bad.getCompound(KEY).putInt("Version",2);check(read(bad,id,c.dimension())==null,"future version");bad=roundtrip(copy);bad.getCompound(KEY).putString("Player","forbidden");check(read(bad,id,c.dimension())==null,"no authority fields");
  bad=roundtrip(copy);bad.putShort("DeathTime",(short)8);check(read(bad,id,c.dimension())==null,"ticks mismatch");bad=roundtrip(copy);bad.getCompound(KEY).putBoolean("RewardsCompleted",false);check(read(bad,id,c.dimension())==null,"partial rewards rejected");
  state.close();Object nextServer=new Object();var nextState=new FumetsuTerminalState(nextServer);var loaded=new FumetsuTerminalState.Context(new Object(),id,new Object(),c.dimension(),nextServer);var restored=nextState.restore(loaded,read(copy,id,c.dimension()),0,7,true,true);check(restored!=null,"new generation restore without player");check(!restored.retainsHit(),"no attack authority restored");
  check(readOrReject(new CompoundTag(),id,c.dimension())==null,"old world absent receipt is NORMAL");
  var malformed=roundtrip(copy);malformed.getCompound(KEY).putInt("Version",2);boolean refused=false;try{readOrReject(malformed,id,c.dimension());}catch(IllegalStateException expected){refused=true;}check(refused,"present invalidreceipt never NORMAL");
  check(nextState.terminal(restored,loaded,new FumetsuTerminalState.Native(0,false,7)),"native dead flag is notpersisted; validreceipt continues");
  check(!nextState.mayEnterNativeDeath(restored,loaded,new Object(),true),"loaded corpse cannot replay native die");
  var continued=new FumetsuTerminalState.Receipt(1,id,c.dimension(),2,Float.floatToRawIntBits(0f),21,true);var native21=new CompoundTag();native21.putFloat("Health",0);native21.putShort("DeathTime",(short)21);write(native21,continued);check(continued.equals(read(roundtrip(native21),id,c.dimension())),"delayed native removal persists tick21 without timer rewrite");
  System.out.println("NBT_CODEC_GREEN="+checks+" actual CompoundTag/NbtIo, not world integration");
 }
}
