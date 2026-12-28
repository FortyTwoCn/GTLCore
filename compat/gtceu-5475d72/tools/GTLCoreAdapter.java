import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;
import java.util.*;
import static org.objectweb.asm.Opcodes.*;

/** Changes specific to GTLCore, applied before shared GTCEu instruction remapping. */
final class GTLCoreAdapter extends Port {
 static void prepare(ClassNode c) {
  if(c.name.endsWith("/MultiblockInfoCategoryMixin")){
   int calls=0;
   for(var m:c.methods)for(var n:m.instructions.toArray())if(n instanceof FieldInsnNode f && f.owner.equals("brachy/modularui/integration/jei/ModularUIJeiPlugin") && f.name.equals("jeiHelpers") && f.getOpcode()==GETSTATIC){
    m.instructions.set(n,new MethodInsnNode(INVOKESTATIC,f.owner,"getJeiHelpers","()"+f.desc,false));calls++;
   }
   if(calls!=1)throw new IllegalStateException("unexpected JEI helper access");
  }
  // AE2 Things already owns disk_manager. Keep the GTL infinity cell data in a separate SavedData file.
  if(c.name.equals("org/gtlcore/gtlcore/utils/StorageManager")){
   int keys=0;
   for(var m:c.methods)for(var i:m.instructions.toArray())if(i instanceof LdcInsnNode key && "disk_manager".equals(key.cst)){
    key.cst="gtlcore_disk_manager";keys++;
   }
   if(keys!=1)throw new IllegalStateException("unexpected disk manager key");
  }
  if(c.name.equals("org/gtlcore/gtlcore/mixin/extendedae/ContainerPatternModifierMixin"))
   c.methods.removeIf(m->m.name.equals("replace")&&m.desc.equals("()V"));
  if(c.name.endsWith("/CPUSelectionListMixin")){
   c.methods.removeIf(m->m.name.equals("formatStorage")||m.name.equals("gtlcore$formatLongCoProcessors"));
   for(var m:c.methods)if(m.name.equals("gtlcore$useLongCoProcessorsInTooltip"))for(var a:m.visibleAnnotations)if(a.desc.endsWith("/ModifyArg;"))
    for(var v:a.values)if(v instanceof AnnotationNode at && at.desc.endsWith("/At;"))at.visit("ordinal",0);
  }
  if(c.name.endsWith("/FancyMachineUIWidgetMixin"))for(var m:c.methods)if(m.name.equals("gtlcore$configureMEStorageColumns")){
   m.desc="(Lbrachy/modularui/factory/PosGuiData;"+m.desc.substring(1);
   for(var n:m.instructions.toArray()){
    if(n instanceof VarInsnNode v && v.var>=1)v.var++;
    if(n instanceof FrameNode f)f.local.add(1,"brachy/modularui/factory/PosGuiData");
   }
   if(m.localVariables!=null)for(var v:m.localVariables)if(v.index>=1)v.index++;
   m.parameters=null;m.maxLocals++;
  }
  if(c.name.endsWith("/CraftingPlanSummaryMixin"))for(var m:c.methods)if(m.name.endsWith("GraphIdentity")){
   m.desc=m.desc.replace("Lnet/minecraft/network/FriendlyByteBuf;","Lnet/minecraft/network/RegistryFriendlyByteBuf;");
   if(m.signature!=null)m.signature=m.signature.replace("Lnet/minecraft/network/FriendlyByteBuf;","Lnet/minecraft/network/RegistryFriendlyByteBuf;");
   if(m.localVariables!=null)for(var v:m.localVariables)if(v.name.equals("buffer"))v.desc="Lnet/minecraft/network/RegistryFriendlyByteBuf;";
   for(var n:m.instructions.toArray())if(n instanceof FrameNode f)f.local.replaceAll(x->"net/minecraft/network/FriendlyByteBuf".equals(x)?"net/minecraft/network/RegistryFriendlyByteBuf":x);
  }
  // Keep the GTL implementation and leave its dispatch and calculation call sites available to Thunderbolt's wrappers.
  if(c.name.endsWith("/ae2/logic/CraftingCpuLogicMixin")||c.name.endsWith("/ae2/crafting/CraftingCalculationMixin")){
   for(var a:c.invisibleAnnotations)if(a.desc.endsWith("/Mixin;")){
    int i=a.values.indexOf("priority");if(i<0)a.visit("priority",900);else a.values.set(i+1,900);
   }
   if(c.name.endsWith("/CraftingCpuLogicMixin")){
    MethodNode head=c.methods.stream().filter(m->m.name.equals("tickCraftingLogic")).findFirst().orElseThrow();
    MethodNode body=c.methods.stream().filter(m->m.name.equals("gtlcore$tickCraftingLogic")).findFirst().orElseThrow();
    for(var i:head.instructions.toArray())if(i instanceof MethodInsnNode call && call.name.equals(body.name)){
     AbstractInsnNode start=call;for(int j=0;j<3;j++){start=start.getPrevious();if(start.getOpcode()!=ALOAD)throw new IllegalStateException();}
     var pre=new InsnList();
     while(head.instructions.getFirst()!=start){var q=head.instructions.getFirst();head.instructions.remove(q);pre.add(q);}
     body.instructions.insert(pre);body.name=head.name;body.access=head.access;body.visibleAnnotations=head.visibleAnnotations;body.invisibleAnnotations=head.invisibleAnnotations;
     c.methods.remove(head);break;
    }
    if(c.methods.contains(head))throw new IllegalStateException("unexpected tick");
   }
  }
  if(c.name.endsWith("/NumberEntryWidgetMixin"))for(var f:c.fields)if(f.name.equals("STEPS"))f.name="STEPS_1000";
  if(c.name.endsWith("/GTDynamicTagsMixin")){
   for(var a:c.invisibleAnnotations)if(a.desc.endsWith("/Mixin;"))a.values.set(1,List.of(Type.getObjectType(G+"data/dynamic/DynamicTagHandler")));
   for(var m:c.methods)if(m.visibleAnnotations!=null)for(var a:m.visibleAnnotations)if(a.desc.endsWith("/Inject;")){
    for(int j=0;j<a.values.size();j+=2)if(a.values.get(j).equals("method"))a.values.set(j+1,List.of("generateDynamicTags"));
   }
  }
 }
 static void prepareMethod(ClassNode c, MethodNode m) {
   InsnList l=m.instructions;
   if(c.name.endsWith("/GTMachineUtilsMixin")&&(m.name.equals("gtlcore$generator")||m.name.equals("gtlcore$turbine"))){
    boolean gen=m.name.equals("gtlcore$generator");
    m.desc=m.desc.replaceFirst(t(S),t(D)+(gen?"Z":""));m.signature=null;
    m.parameters=null; m.visibleParameterAnnotations=null;m.invisibleParameterAnnotations=null;
    for(var ann:m.visibleAnnotations)if(ann.values!=null)for(Object x:ann.values)if(x instanceof List items)for(int i=0;i<items.size();i++)
     if(items.get(i) instanceof String s&&s.startsWith("registerLargeTurbine("))items.set(i,s.replaceFirst(t(S),t(D)));
    for(var x:l.toArray()){
     if(gen&&x instanceof VarInsnNode v&&v.var>=3)v.var++;
     if(gen&&x instanceof IincInsnNode v&&v.var>=3)v.var++;
     if(x instanceof FrameNode f&&f.local!=null&&f.local.size()>(gen?2:3)){f.local.set(gen?2:3,D);if(gen)f.local.add(3,INTEGER);}
    }
    m.localVariables=null;
   }
   if(c.name.endsWith("/common/data/material/MaterialBuilder")){
    for(var x:l.toArray())if(x instanceof TypeInsnNode tn&&tn.getOpcode()==NEW&&tn.desc.equals(I)){
     var dup=x.getNext();l.remove(dup);l.remove(x);
    }else if(x instanceof MethodInsnNode q&&q.owner.equals(I)&&q.name.equals("<init>")){
     l.set(q,call("lookupIcon",q.desc.replace(")V",")"+t(I))));
    }
   }
 }
}
