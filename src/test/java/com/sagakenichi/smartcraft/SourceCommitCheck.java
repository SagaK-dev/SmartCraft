package com.sagakenichi.smartcraft;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import java.lang.reflect.*;
import java.util.List;

/** Executes the real planner and slot backing with synthetic inventory failures. */
public final class SourceCommitCheck {
    private static final class MockSlot implements InvocationHandler {
        ItemStack item = new ItemStack(Material.STONE, 8);
        boolean fail;
        boolean writeBeforeFailure;
        boolean failRollback;
        int writes;

        Inventory inventory() {
            return (Inventory) Proxy.newProxyInstance(Inventory.class.getClassLoader(),
                    new Class<?>[]{Inventory.class}, this);
        }

        @Override public Object invoke(Object proxy, Method method, Object[] args) {
            if (method.getName().equals("getItem")) return item == null ? null : item.clone();
            if (method.getName().equals("setItem")) {
                writes++;
                if (failRollback && writes > 1) throw new IllegalStateException("synthetic rollback failure");
                ItemStack replacement = (ItemStack)args[1];
                if (fail) {
                    fail = false;
                    if (writeBeforeFailure) item = replacement == null ? null : replacement.clone();
                    throw new IllegalStateException("synthetic inventory failure");
                }
                item = replacement == null ? null : replacement.clone();
                return null;
            }
            throw new UnsupportedOperationException(method.getName());
        }
    }

    public static void main(String[] args) throws Exception {
        run(false, false, false);
        run(true, false, false);
        run(true, true, false);
        run(true, true, true);
        System.out.println("SmartCraft source commit: 4 cases passed");
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void run(boolean fail, boolean afterWrite, boolean rollbackFailure) throws Exception {
        String prefix = CraftService.class.getName() + "$";
        Class<?> backingType = Class.forName(prefix+"SourceBacking");
        Class<?> slotBacking = Class.forName(prefix+"InventorySlotBacking");
        Class<?> slotType = Class.forName(prefix+"SourceSlot");
        Class<?> originType = Class.forName(prefix+"Origin");
        Class<?> plannerType = Class.forName(prefix+"PlannerState");
        Constructor<?> backing = slotBacking.getDeclaredConstructor(Inventory.class,int.class,ItemStack.class);
        Constructor<?> slot = slotType.getDeclaredConstructor(backingType,int.class,ItemStack.class,originType);
        Constructor<?> planner = plannerType.getDeclaredConstructor(List.class);
        backing.setAccessible(true);slot.setAccessible(true);planner.setAccessible(true);
        Object origin = Enum.valueOf((Class)originType,"CHEST");
        MockSlot first=new MockSlot(), second=new MockSlot();
        second.fail=fail;second.writeBeforeFailure=afterWrite;second.failRollback=rollbackFailure;
        Object a=slot.newInstance(backing.newInstance(first.inventory(),0,first.item),0,first.item.clone(),origin);
        Object b=slot.newInstance(backing.newInstance(second.inventory(),0,second.item),0,second.item.clone(),origin);
        Object plan=planner.newInstance(List.of(a,b));
        Field remaining=plannerType.getDeclaredField("remaining");remaining.setAccessible(true);remaining.set(plan,new int[]{3,4});
        Method commit=plannerType.getDeclaredMethod("commitSources");commit.setAccessible(true);
        Throwable failure=null;
        try{commit.invoke(plan);}catch(InvocationTargetException thrown){failure=thrown.getCause();}
        if(!fail){
            require(failure==null && first.item.getAmount()==3 && second.item.getAmount()==4,"successful commit mismatch");
        }else{
            require(failure!=null,"injected failure was not returned");
            require(first.item.getAmount()==8,"earlier inventory slot not restored");
            if(rollbackFailure){
                require(failure.getSuppressed().length==1,"rollback failure must be surfaced");
            }else{
                require(second.item.getAmount()==8,"failing inventory slot not restored");
            }
        }
    }
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
