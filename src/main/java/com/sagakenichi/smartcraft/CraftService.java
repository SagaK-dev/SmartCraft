package com.sagakenichi.smartcraft;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.meta.BlockStateMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class CraftService {

    public record CraftOutcome(boolean success, String message, int producedAmount) {
        public static CraftOutcome failure(String message) {
            return new CraftOutcome(false, message, 0);
        }

        public static CraftOutcome success(String message, int producedAmount) {
            return new CraftOutcome(true, message, producedAmount);
        }
    }

    private enum Origin {
        PLAYER,
        CHEST
    }

    /** A transactionally validated physical item source. */
    private interface SourceBacking {
        boolean validate();

        void stage(int slot, ItemStack original, int remaining);

        void commit();

        void rollback();
    }

    /** One ordinary inventory slot. */
    private static final class InventorySlotBacking implements SourceBacking {
        private final Inventory inventory;
        private final int slot;
        private final ItemStack original;
        private ItemStack staged;

        private InventorySlotBacking(Inventory inventory, int slot, ItemStack original) {
            this.inventory = inventory;
            this.slot = slot;
            this.original = original.clone();
            this.staged = original.clone();
        }

        @Override
        public boolean validate() {
            ItemStack current = inventory.getItem(slot);
            return current != null
                    && current.getAmount() == original.getAmount()
                    && current.isSimilar(original);
        }

        @Override
        public void stage(int ignoredSlot, ItemStack ignoredOriginal, int remaining) {
            if (remaining <= 0) {
                staged = null;
            } else {
                staged = original.clone();
                staged.setAmount(remaining);
            }
        }

        @Override
        public void commit() {
            inventory.setItem(slot, staged == null ? null : staged.clone());
        }

        @Override
        public void rollback() {
            inventory.setItem(slot, original.clone());
        }
    }

    /**
     * Contents stored inside a shulker-box ItemStack located in a registered
     * chest. The copied BlockState is written back to BlockStateMeta only once
     * after all changed inner slots have been staged.
     */
    private static final class ShulkerBacking implements SourceBacking {
        private final Inventory parentInventory;
        private final int parentSlot;
        private final ItemStack originalContainer;
        private final ItemStack[] stagedContents;

        private ShulkerBacking(
                Inventory parentInventory,
                int parentSlot,
                ItemStack originalContainer,
                ItemStack[] originalContents
        ) {
            this.parentInventory = parentInventory;
            this.parentSlot = parentSlot;
            this.originalContainer = originalContainer.clone();
            this.stagedContents = cloneContents(originalContents);
        }

        @Override
        public boolean validate() {
            ItemStack current = parentInventory.getItem(parentSlot);
            return current != null
                    && current.getAmount() == originalContainer.getAmount()
                    && current.isSimilar(originalContainer);
        }

        @Override
        public void stage(int innerSlot, ItemStack original, int remaining) {
            if (innerSlot < 0 || innerSlot >= stagedContents.length) {
                return;
            }
            if (remaining <= 0) {
                stagedContents[innerSlot] = null;
            } else {
                ItemStack updated = original.clone();
                updated.setAmount(remaining);
                stagedContents[innerSlot] = updated;
            }
        }

        @Override
        public void commit() {
            ItemStack updatedContainer = originalContainer.clone();
            if (!(updatedContainer.getItemMeta() instanceof BlockStateMeta meta)) {
                throw new IllegalStateException("Shulker box item lost BlockStateMeta during commit.");
            }
            BlockState state = meta.getBlockState();
            if (!(state instanceof ShulkerBox shulkerBox)) {
                throw new IllegalStateException("Shulker box item lost ShulkerBox state during commit.");
            }
            shulkerBox.getInventory().setContents(cloneContents(stagedContents));
            meta.setBlockState(shulkerBox);
            updatedContainer.setItemMeta(meta);
            parentInventory.setItem(parentSlot, updatedContainer);
        }

        @Override
        public void rollback() {
            parentInventory.setItem(parentSlot, originalContainer.clone());
        }
    }

    private record SourceSlot(SourceBacking backing, int backingSlot, ItemStack original, Origin origin) {
    }

    private record ConsumedItem(ItemStack stack) {
    }

    private static final class VirtualStack {
        private final long id;
        private final ItemStack stack;
        private int amount;

        private VirtualStack(long id, ItemStack stack, int amount) {
            this.id = id;
            this.stack = stack.clone();
            this.stack.setAmount(1);
            this.amount = amount;
        }

        private VirtualStack copy() {
            return new VirtualStack(id, stack, amount);
        }

        private ItemStack asItemStack() {
            ItemStack result = stack.clone();
            result.setAmount(amount);
            return result;
        }
    }

    private static final class PlannerState {
        private final List<SourceSlot> slots;
        private int[] remaining;
        private List<VirtualStack> virtualStacks;
        private long nextVirtualId;

        private PlannerState(List<SourceSlot> slots) {
            this.slots = slots;
            this.remaining = new int[slots.size()];
            for (int index = 0; index < slots.size(); index++) {
                remaining[index] = slots.get(index).original().getAmount();
            }
            this.virtualStacks = new ArrayList<>();
            this.nextVirtualId = 1L;
        }

        private PlannerState copy() {
            PlannerState copy = new PlannerState(slots);
            copy.remaining = Arrays.copyOf(remaining, remaining.length);
            copy.virtualStacks = virtualStacks.stream()
                    .map(VirtualStack::copy)
                    .collect(ArrayList::new, List::add, List::addAll);
            copy.nextVirtualId = nextVirtualId;
            return copy;
        }

        private void replaceFrom(PlannerState other) {
            this.remaining = Arrays.copyOf(other.remaining, other.remaining.length);
            this.virtualStacks = other.virtualStacks.stream()
                    .map(VirtualStack::copy)
                    .collect(ArrayList::new, List::add, List::addAll);
            this.nextVirtualId = other.nextVirtualId;
        }

        private ConsumedItem consumeOne(RecipeChoice choice) {
            ConsumedItem fromPlayer = consumePhysical(choice, Origin.PLAYER);
            if (fromPlayer != null) {
                return fromPlayer;
            }

            for (int index = 0; index < virtualStacks.size(); index++) {
                VirtualStack virtual = virtualStacks.get(index);
                ItemStack candidate = virtual.stack.clone();
                candidate.setAmount(1);
                if (virtual.amount > 0 && choice.test(candidate)) {
                    virtual.amount--;
                    if (virtual.amount == 0) {
                        virtualStacks.remove(index);
                    }
                    return new ConsumedItem(candidate);
                }
            }

            return consumePhysical(choice, Origin.CHEST);
        }

        private ConsumedItem consumePhysical(RecipeChoice choice, Origin origin) {
            for (int index = 0; index < slots.size(); index++) {
                SourceSlot source = slots.get(index);
                if (source.origin() != origin || remaining[index] <= 0) {
                    continue;
                }
                ItemStack candidate = source.original().clone();
                candidate.setAmount(1);
                if (choice.test(candidate)) {
                    remaining[index]--;
                    return new ConsumedItem(candidate);
                }
            }
            return null;
        }

        private long addVirtual(ItemStack stack, int amount) {
            if (amount <= 0 || stack.getType().isAir()) {
                return -1L;
            }
            long id = nextVirtualId++;
            virtualStacks.add(new VirtualStack(id, stack, amount));
            return id;
        }

        private ItemStack removeVirtual(long id) {
            for (int index = 0; index < virtualStacks.size(); index++) {
                VirtualStack virtual = virtualStacks.get(index);
                if (virtual.id == id) {
                    virtualStacks.remove(index);
                    return virtual.asItemStack();
                }
            }
            return null;
        }

        private List<ItemStack> getVirtualItems() {
            List<ItemStack> items = new ArrayList<>();
            for (VirtualStack virtual : virtualStacks) {
                if (virtual.amount > 0) {
                    items.add(virtual.asItemStack());
                }
            }
            return items;
        }

        private Set<SourceBacking> changedBackings() {
            Set<SourceBacking> changed = new LinkedHashSet<>();
            for (int index = 0; index < slots.size(); index++) {
                SourceSlot source = slots.get(index);
                if (remaining[index] != source.original().getAmount()) {
                    changed.add(source.backing());
                }
            }
            return changed;
        }

        private boolean validateSources() {
            for (SourceBacking backing : changedBackings()) {
                if (!backing.validate()) {
                    return false;
                }
            }
            return true;
        }

        private void commitSources() {
            Set<SourceBacking> changed = changedBackings();
            for (int index = 0; index < slots.size(); index++) {
                SourceSlot source = slots.get(index);
                if (remaining[index] == source.original().getAmount()) {
                    continue;
                }
                source.backing().stage(source.backingSlot(), source.original(), remaining[index]);
            }
            List<SourceBacking> attempted = new ArrayList<>();
            try {
                for (SourceBacking backing : changed) {
                    // A storage write may modify its slot and then throw.
                    attempted.add(backing);
                    backing.commit();
                }
            } catch (RuntimeException failure) {
                for (int index = attempted.size() - 1; index >= 0; index--) {
                    try {
                        attempted.get(index).rollback();
                    } catch (RuntimeException restoreFailure) {
                        if (restoreFailure != failure) failure.addSuppressed(restoreFailure);
                    }
                }
                throw failure;
            }
        }
    }

    private static final class PlannerContext {
        private int remainingAttempts;

        private PlannerContext(int remainingAttempts) {
            this.remainingAttempts = remainingAttempts;
        }

        private boolean useAttempt() {
            return remainingAttempts-- > 0;
        }
    }

    private record Plan(PlannerState state, List<ItemStack> deliveries, int producedTargetAmount, String recipeKey) {
    }

    private final SmartCraftPlugin plugin;
    private final RecipeRegistry recipeRegistry;
    private final StorageManager storageManager;

    public CraftService(
            SmartCraftPlugin plugin,
            RecipeRegistry recipeRegistry,
            StorageManager storageManager
    ) {
        this.plugin = plugin;
        this.recipeRegistry = recipeRegistry;
        this.storageManager = storageManager;
    }

    /** Crafts recipe items, or retrieves non-recipe survival items from storage. */
    public CraftOutcome craft(Player player, Material target, int requestedAmount) {
        if (!recipeRegistry.isSupported(target)) {
            return CraftOutcome.failure(ChatColor.RED + "そのアイテムはサバイバル対象外です。");
        }

        int maxAmount = Math.max(1, plugin.getConfig().getInt("craft.max-request-amount", 2304));
        if (requestedAmount < 1 || requestedAmount > maxAmount) {
            return CraftOutcome.failure(ChatColor.RED + "個数は1から" + maxAmount + "で指定してください。");
        }

        if (!recipeRegistry.isCraftable(target)) {
            return retrieveFromStorage(player, target, requestedAmount);
        }

        StorageManager.ResolvedStorage resolvedStorage = storageManager.resolveInventories(player);
        PlannerState baseState = captureSources(player, resolvedStorage.inventories(), true);
        int maxDepth = Math.max(1, plugin.getConfig().getInt("craft.max-recursion-depth", 12));
        Plan plan = createPlan(baseState, target, requestedAmount, maxDepth);

        if (plan == null) {
            String unavailable = resolvedStorage.unavailableCount() > 0
                    ? ChatColor.GRAY + "（利用できない登録チェスト: " + resolvedStorage.unavailableCount() + "）"
                    : "";
            return CraftOutcome.failure(
                    ChatColor.RED + "素材が不足しているか、必要な中間レシピを解決できませんでした。" + unavailable
            );
        }

        if (!plan.state().validateSources()) {
            return CraftOutcome.failure(ChatColor.RED + "処理中に素材スロットが変更されたため中止しました。");
        }

        try {
            plan.state().commitSources();
        } catch (RuntimeException exception) {
            return sourceCommitFailure("craft", exception);
        }

        List<ItemStack> deliveries = normalizeStacks(plan.deliveries());
        deliver(player, deliveries);

        String batchNotice = plan.producedTargetAmount() > requestedAmount
                ? ChatColor.YELLOW + " レシピ単位のため" + plan.producedTargetAmount() + "個完成しました。"
                : "";
        return CraftOutcome.success(
                ChatColor.GREEN + JapaneseItemNames.displayName(target) + "を作成して配送しました。" + batchNotice,
                plan.producedTargetAmount()
        );
    }

    private CraftOutcome sourceCommitFailure(String operation, RuntimeException failure) {
        boolean rollbackFailed = failure.getSuppressed().length != 0;
        plugin.getLogger().log(rollbackFailed ? java.util.logging.Level.SEVERE : java.util.logging.Level.WARNING,
                "SmartCraft " + operation + " source update failed; " +
                        (rollbackFailed ? "rollback incomplete" : "attempted writes restored"), failure);
        return CraftOutcome.failure(ChatColor.RED + (rollbackFailed
                ? "素材の復元にも失敗しました。管理者に連絡してください。"
                : "素材の保存に失敗したため処理を中止しました。"));
    }

    private CraftOutcome retrieveFromStorage(Player player, Material target, int requestedAmount) {
        StorageManager.ResolvedStorage resolvedStorage = storageManager.resolveInventories(player);
        PlannerState state = captureSources(player, resolvedStorage.inventories(), false);
        RecipeChoice choice = new RecipeChoice.MaterialChoice(target);
        List<ItemStack> deliveries = new ArrayList<>();

        for (int count = 0; count < requestedAmount; count++) {
            ConsumedItem consumed = state.consumeOne(choice);
            if (consumed == null) {
                String unavailable = resolvedStorage.unavailableCount() > 0
                        ? ChatColor.GRAY + "（利用できない登録チェスト: " + resolvedStorage.unavailableCount() + "）"
                        : "";
                return CraftOutcome.failure(
                        ChatColor.RED + "登録倉庫に" + JapaneseItemNames.displayName(target)
                                + "が" + requestedAmount + "個ありません。" + unavailable
                );
            }
            deliveries.add(consumed.stack());
        }

        if (!state.validateSources()) {
            return CraftOutcome.failure(ChatColor.RED + "処理中に倉庫内容が変更されたため中止しました。");
        }
        try {
            state.commitSources();
        } catch (RuntimeException exception) {
            return sourceCommitFailure("retrieval", exception);
        }

        deliver(player, normalizeStacks(deliveries));
        return CraftOutcome.success(
                ChatColor.GREEN + JapaneseItemNames.displayName(target) + "を倉庫から"
                        + requestedAmount + "個取り出して配送しました。",
                requestedAmount
        );
    }

    private Plan createPlan(PlannerState baseState, Material target, int requestedAmount, int maxDepth) {
        for (RecipeDefinition recipe : recipeRegistry.getRecipes(target)) {
            PlannerState trial = baseState.copy();
            List<ItemStack> finalOutputs = new ArrayList<>();
            int resultPerRun = Math.max(1, recipe.result().getAmount());
            int runs = (requestedAmount + resultPerRun - 1) / resultPerRun;
            PlannerContext context = new PlannerContext(Math.max(20_000, runs * 200));
            boolean success = true;

            for (int run = 0; run < runs; run++) {
                Long producedId = executeRecipe(
                        recipe,
                        trial,
                        0,
                        maxDepth,
                        new LinkedHashSet<>(),
                        context
                );
                if (producedId == null) {
                    success = false;
                    break;
                }
                ItemStack produced = trial.removeVirtual(producedId);
                if (produced == null) {
                    success = false;
                    break;
                }
                finalOutputs.add(produced);
            }

            if (!success) {
                continue;
            }

            finalOutputs.addAll(trial.getVirtualItems());
            return new Plan(trial, finalOutputs, runs * resultPerRun, recipe.key());
        }
        return null;
    }

    private Long executeRecipe(
            RecipeDefinition recipe,
            PlannerState state,
            int depth,
            int maxDepth,
            Set<String> activeRecipes,
            PlannerContext context
    ) {
        if (depth > maxDepth || !context.useAttempt() || !activeRecipes.add(recipe.key())) {
            return null;
        }

        try {
            List<ItemStack> remainders = new ArrayList<>();
            for (RecipeChoice ingredient : recipe.ingredients()) {
                ConsumedItem consumed = ensureAndConsume(
                        ingredient,
                        state,
                        depth + 1,
                        maxDepth,
                        activeRecipes,
                        context
                );
                if (consumed == null) {
                    return null;
                }
                Material remainder = consumed.stack().getType().getCraftingRemainingItem();
                if (remainder != null && remainder.isItem() && !remainder.isAir()) {
                    remainders.add(new ItemStack(remainder, 1));
                }
            }

            for (ItemStack remainder : remainders) {
                state.addVirtual(remainder, remainder.getAmount());
            }

            ItemStack result = recipe.result().clone();
            return state.addVirtual(result, result.getAmount());
        } finally {
            activeRecipes.remove(recipe.key());
        }
    }

    private ConsumedItem ensureAndConsume(
            RecipeChoice choice,
            PlannerState state,
            int depth,
            int maxDepth,
            Set<String> activeRecipes,
            PlannerContext context
    ) {
        ConsumedItem direct = state.consumeOne(choice);
        if (direct != null) {
            return direct;
        }
        if (depth > maxDepth) {
            return null;
        }

        for (ItemStack candidate : candidateItems(choice)) {
            for (RecipeDefinition recipe : recipeRegistry.getRecipes(candidate.getType())) {
                if (!choice.test(recipe.result())) {
                    continue;
                }

                PlannerState trial = state.copy();
                Long producedId = executeRecipe(
                        recipe,
                        trial,
                        depth,
                        maxDepth,
                        activeRecipes,
                        context
                );
                if (producedId == null) {
                    continue;
                }

                ConsumedItem consumed = trial.consumeOne(choice);
                if (consumed != null) {
                    state.replaceFrom(trial);
                    return consumed;
                }
            }
        }

        return null;
    }

    private List<ItemStack> candidateItems(RecipeChoice choice) {
        List<ItemStack> candidates = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        if (choice instanceof RecipeChoice.MaterialChoice materialChoice) {
            for (Material material : materialChoice.getChoices()) {
                if (material.isItem() && !material.isAir() && seen.add(material.name())) {
                    candidates.add(new ItemStack(material, 1));
                }
            }
        } else if (choice instanceof RecipeChoice.ExactChoice exactChoice) {
            for (ItemStack item : exactChoice.getChoices()) {
                if (item != null && item.getType().isItem() && !item.getType().isAir()) {
                    ItemStack copy = item.clone();
                    copy.setAmount(1);
                    String key = copy.getType().name() + ":" + copy;
                    if (seen.add(key)) {
                        candidates.add(copy);
                    }
                }
            }
        }

        return candidates;
    }

    private PlannerState captureSources(Player player, List<Inventory> chestInventories, boolean includePlayer) {
        List<SourceSlot> sources = new ArrayList<>();

        if (includePlayer) {
            PlayerInventory playerInventory = player.getInventory();
            int heldSlot = playerInventory.getHeldItemSlot();
            addDirectSource(sources, playerInventory, heldSlot, Origin.PLAYER);
            for (int slot = 0; slot < 9; slot++) {
                if (slot != heldSlot) {
                    addDirectSource(sources, playerInventory, slot, Origin.PLAYER);
                }
            }
            for (int slot = 9; slot < playerInventory.getStorageContents().length; slot++) {
                addDirectSource(sources, playerInventory, slot, Origin.PLAYER);
            }
        }

        boolean scanShulkers = plugin.getConfig().getBoolean("storage.search-shulker-boxes", true);
        for (Inventory inventory : chestInventories) {
            ItemStack[] contents = inventory.getStorageContents();
            for (int slot = 0; slot < contents.length; slot++) {
                ItemStack item = inventory.getItem(slot);
                if (item == null || item.getType().isAir() || item.getAmount() <= 0) {
                    continue;
                }

                if (scanShulkers && isShulkerBox(item.getType())) {
                    ItemStack[] shulkerContents = readShulkerContents(item);
                    if (containsItems(shulkerContents)) {
                        ShulkerBacking backing = new ShulkerBacking(inventory, slot, item, shulkerContents);
                        for (int innerSlot = 0; innerSlot < shulkerContents.length; innerSlot++) {
                            ItemStack inner = shulkerContents[innerSlot];
                            if (inner == null || inner.getType().isAir() || inner.getAmount() <= 0) {
                                continue;
                            }
                            sources.add(new SourceSlot(backing, innerSlot, inner.clone(), Origin.CHEST));
                        }
                        // A non-empty shulker is treated as a container, not an ingredient.
                        continue;
                    }
                }

                addDirectSource(sources, inventory, slot, Origin.CHEST);
            }
        }

        return new PlannerState(sources);
    }

    private void addDirectSource(List<SourceSlot> sources, Inventory inventory, int slot, Origin origin) {
        ItemStack item = inventory.getItem(slot);
        if (item == null || item.getType().isAir() || item.getAmount() <= 0) {
            return;
        }
        ItemStack original = item.clone();
        sources.add(new SourceSlot(
                new InventorySlotBacking(inventory, slot, original),
                0,
                original,
                origin
        ));
    }

    private static boolean isShulkerBox(Material material) {
        String name = material.name();
        return name.equals("SHULKER_BOX") || name.endsWith("_SHULKER_BOX");
    }

    private static ItemStack[] readShulkerContents(ItemStack item) {
        if (!(item.getItemMeta() instanceof BlockStateMeta meta)) {
            return new ItemStack[0];
        }
        BlockState state = meta.getBlockState();
        if (!(state instanceof ShulkerBox shulkerBox)) {
            return new ItemStack[0];
        }
        return cloneContents(shulkerBox.getInventory().getStorageContents());
    }

    private static boolean containsItems(ItemStack[] contents) {
        for (ItemStack item : contents) {
            if (item != null && !item.getType().isAir() && item.getAmount() > 0) {
                return true;
            }
        }
        return false;
    }

    private static ItemStack[] cloneContents(ItemStack[] input) {
        ItemStack[] copy = new ItemStack[input.length];
        for (int index = 0; index < input.length; index++) {
            copy[index] = input[index] == null ? null : input[index].clone();
        }
        return copy;
    }

    private List<ItemStack> normalizeStacks(List<ItemStack> input) {
        List<ItemStack> combined = new ArrayList<>();
        for (ItemStack stack : input) {
            if (stack == null || stack.getType().isAir() || stack.getAmount() <= 0) {
                continue;
            }
            int remaining = stack.getAmount();
            for (ItemStack existing : combined) {
                int max = existing.getMaxStackSize();
                if (remaining <= 0 || !existing.isSimilar(stack) || existing.getAmount() >= max) {
                    continue;
                }
                int move = Math.min(remaining, max - existing.getAmount());
                existing.setAmount(existing.getAmount() + move);
                remaining -= move;
            }
            while (remaining > 0) {
                ItemStack split = stack.clone();
                int amount = Math.min(remaining, split.getMaxStackSize());
                split.setAmount(amount);
                combined.add(split);
                remaining -= amount;
            }
        }
        return combined;
    }

    private void deliver(Player player, List<ItemStack> items) {
        PlayerInventory inventory = player.getInventory();
        int storageSize = inventory.getStorageContents().length;

        for (ItemStack delivery : items) {
            int remaining = delivery.getAmount();
            int maxStackSize = Math.max(1, delivery.getMaxStackSize());

            for (int slot = 0; slot < storageSize && remaining > 0; slot++) {
                ItemStack current = inventory.getItem(slot);
                if (current == null || !current.isSimilar(delivery)) {
                    continue;
                }
                int max = Math.max(1, current.getMaxStackSize());
                if (current.getAmount() >= max) {
                    continue;
                }
                int move = Math.min(remaining, max - current.getAmount());
                ItemStack updated = current.clone();
                updated.setAmount(current.getAmount() + move);
                inventory.setItem(slot, updated);
                remaining -= move;
            }

            for (int slot = 0; slot < storageSize && remaining > 0; slot++) {
                ItemStack current = inventory.getItem(slot);
                if (current != null && !current.getType().isAir()) {
                    continue;
                }
                int move = Math.min(remaining, maxStackSize);
                ItemStack inserted = delivery.clone();
                inserted.setAmount(move);
                inventory.setItem(slot, inserted);
                remaining -= move;
            }

            while (remaining > 0) {
                int move = Math.min(remaining, maxStackSize);
                ItemStack overflow = delivery.clone();
                overflow.setAmount(move);
                player.getWorld().dropItemNaturally(player.getLocation(), overflow);
                remaining -= move;
            }
        }
    }

    public static String humanize(Material material) {
        String[] words = material.name().toLowerCase().split("_");
        StringBuilder builder = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return builder.toString();
    }
}
