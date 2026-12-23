package com.leva.foodhealing.production;

import java.math.BigInteger;
import com.leva.foodhealing.mixin.YieldCarrier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Native inventories and their save format stay native. We own undelivered surplus
 * and receipts backing the turbine's volatile, non-persisted output window.
 * A broken block may carry a single-use receipt, never stock. An old/copied receipt
 * cannot mint output. A missing drop leaves the book at the original site.
 */
public final class YieldLedger extends SavedData {
    private static final String FILE = "foodhealing_industrial_v1";
    private static final String ANCHOR = "foodhealing:assembly_receipt";
    private static final String RECEIPT = "foodhealing:industrial_receipt";
    private static final BigInteger ZERO = BigInteger.ZERO;
    public record Site(String dimension, long position, String machine) {
        public static Site at(ServerLevel level, BlockPos pos, String machine) {
            return new Site(level.dimension().location().toString(), pos.asLong(), machine);
        }
        public static Site at(BlockEntity be) {
            var id = ForgeRegistries.BLOCKS.getKey(be.getBlockState().getBlock());
            return at((ServerLevel)be.getLevel(), be.getBlockPos(), String.valueOf(id));
        }
    }
    /** Old rows have no Route. A named destination never aliases a numeric
     * lane, even when read by an older build that only checks Port. */
    public record Product(String kind, int port, CompoundTag material, String route) {
        public static final int NAMED = Integer.MAX_VALUE;
        public static final String UNRESOLVED = "unresolved";
        public Product(String kind, int port, CompoundTag material) {
            this(kind, port, material, "");
        }
        public Product {
            material = material.copy();
            Objects.requireNonNull(route);
        }
        // Only the original, ordinal Mekanism format. Other non-negative
        // numbers (ore output count, AE key, condensate, harvest) are not ports.
        public boolean legacyPort() {
            if (port < 0 || port == NAMED || !route.isEmpty() && !route.equals("legacy/1/owner")
                    && !route.equals("legacy/1/layout")) return false;
            return switch (kind) {
                case "item", "fluid", "gas", "infuse", "pigment", "slurry", "energy",
                     "supply/item", "supply/fluid", "supply/gas", "supply/infuse", "supply/pigment",
                     "supply/slurry", "supply/energy" -> true;
                default -> false;
            };
        }
        boolean isolated() {
            if (port < 0) return true;
            if (port == NAMED) return !route.startsWith("member/1/");
            return !route.isEmpty() && !route.startsWith("index/1/");
        }
        public static Product item(String kind, int port, ItemStack stack) {
            return new Product(kind, port, stack.copyWithCount(1).save(new CompoundTag()));
        }
    }

    private static final class Account {
        UUID number;
        boolean unbound;
        final YieldBatch<Product> batch = new YieldBatch<>();
        Account(UUID key) { number = key; }
    }
    private final Map<Site, Account> accounts = new HashMap<>();
    private final Map<UUID, Site> tickets = new HashMap<>();
    // Per-world local lookup. No scan of loaded machines or accounts, and idle
    // tiles do not build a registry name when a different machine has overflow.
    private final Map<ResourceLocation, it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap> positions = new HashMap<>();
    private int structures;
    private final ListTag unknown = new ListTag();
    private MinecraftServer server;

    private static boolean assembly(Site site) { return site.machine().startsWith("multiblock/"); }

    private void index(Site site, int delta) {
        if (assembly(site)) structures+=delta;
        var id=ResourceLocation.tryParse(site.dimension());
        if (id==null) return;
        var map=positions.computeIfAbsent(id, k -> new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap());
        if (map.addTo(site.position(),delta)+delta<=0) map.remove(site.position());
        if (map.isEmpty()) positions.remove(id);
    }

    public boolean hasAssemblies() { return structures>0; }
    public boolean needed(BlockEntity tile) {
        if (accounts.isEmpty() || tile.getLevel()==null) return false;
        var map=positions.get(tile.getLevel().dimension().location());
        if (map!=null && map.containsKey(tile.getBlockPos().asLong())) return true;
        var data=((YieldCarrier)tile).foodhealing$existingPersistentData();
        return data!=null && data.hasUUID(RECEIPT);
    }

    private BlockEntity loaded(Site site) {
        if (server == null) return null;
        ResourceLocation id = ResourceLocation.tryParse(site.dimension());
        if (id == null) return null;
        var level = server.getLevel(ResourceKey.create(Registries.DIMENSION,id));
        var pos = BlockPos.of(site.position());
        if (level == null || !level.hasChunkAt(pos)) return null;
        var tile = level.getBlockEntity(pos);
        return tile != null && !tile.isRemoved() && (assembly(site) || Site.at(tile).equals(site)) ? tile : null;
    }

    private static UUID carried(BlockEntity be) { return carried(be,RECEIPT); }
    private static UUID carried(BlockEntity be, String key) {
        var tag = ((YieldCarrier)be).foodhealing$existingPersistentData();
        return tag != null && tag.hasUUID(key) ? tag.getUUID(key) : null;
    }

    private static void stamp(BlockEntity tile, UUID ticket) {
        stamp(tile, ticket, RECEIPT);
    }

    private static void stamp(BlockEntity tile, UUID ticket, String key) {
        if (tile == null || Objects.equals(carried(tile,key),ticket)) return;
        if (ticket == null) tile.getPersistentData().remove(key);
        else tile.getPersistentData().putUUID(key,ticket);
        tile.setChanged();
    }

    /** Full-tile movers (e.g. a cardboard box) preserve ForgeData. Resolve only
     * from a live server tick, after Forge has had a chance to cancel placement.
     * The UUID is a single-use reference; the transferable item holds no stock. */
    public Site resume(BlockEntity tile) {
        Site dest = Site.at(tile);
        UUID ticket = carried(tile);
        if (ticket != null && !dest.equals(tickets.get(ticket))) {
            Site origin = tickets.get(ticket);
            if (origin != null && loaded(origin) == null) redeem(ticket,dest);
            var a = accounts.get(dest);
            stamp(tile, a == null ? null : a.number);
        }
        return dest;
    }

    /** A formed structure uses its minimum corner as its receipt carrier.
     * When the frame is rebuilt the former corner may occur anywhere in its shell.
     * Only the current controller calls this, once per formation. The previous
     * structure must no longer own the block. Never request an unloaded chunk. */
    public void resumeAssembly(ServerLevel level, Site dest, Collection<BlockPos> frame) {
        if (structures==0 || !assembly(dest) || !level.getServer().isSameThread()) return;
        for (BlockPos pos:frame) {
            if (!level.hasChunkAt(pos)) continue;
            var part=level.getBlockEntity(pos);
            if (part==null || part.isRemoved()) continue;
            var id=carried(part,ANCHOR);
            if (id==null) continue;
            var origin=tickets.get(id);
            if (origin==null) {stamp(part,null,ANCHOR);continue;}
            if (origin.equals(dest) || !origin.machine().equals(dest.machine())) continue;
            var original=loaded(origin);
            if (original!=null && original!=part && id.equals(carried(original,ANCHOR))) continue;
            if (redeem(id,dest)) stamp(part,null,ANCHOR);
        }
        var a=accounts.get(dest);
        if (a!=null) stamp(loaded(dest),a.number,ANCHOR);
    }

    public static YieldLedger get(ServerLevel level) {
        var book = level.getServer().overworld().getDataStorage().computeIfAbsent(
                YieldLedger::load, YieldLedger::new, FILE);
        book.server = level.getServer();
        return book;
    }

    public boolean has(Site site) { return accounts.containsKey(site); }
    public boolean empty() { return accounts.isEmpty(); }
    public BigInteger pending(Site site, String kind) {
        var a = accounts.get(site);
        if (a == null) return ZERO;
        BigInteger total = ZERO;
        for (var e : a.batch.entries().entrySet())
            if (kind.equals(e.getKey().kind())) total = total.add(e.getValue());
        return total;
    }

    public void credit(Site site, Product product, BigInteger amount) {
        if (amount.signum() <= 0) return;
        var account = accounts.computeIfAbsent(site, s -> {
            var a = new Account(UUID.randomUUID());
            tickets.put(a.number, s);
            index(s,1);
            stamp(loaded(s),a.number,assembly(s)?ANCHOR:RECEIPT);
            return a;
        });
        account.unbound |= product.legacyPort();
        account.batch.deposit(product, amount);
        setDirty();
    }

    public record Stock(Product product, BigInteger quantity) {}

    public Stock stock(Site site, String kind, Product preferred) {
        var a = accounts.get(site);
        if (a == null) return null;
        var entries = a.batch.entries();
        if (preferred != null && entries.containsKey(preferred)) return new Stock(preferred, entries.get(preferred));
        for (var e : entries.entrySet())
            if (e.getKey().kind().equals(kind)) return new Stock(e.getKey(), e.getValue());
        return null;
    }

    /** Reclassify an exact legacy key in the same book, without issuing goods,
     * changing the receipt, touching other sites, or reapplying a multiplier.
     * Reject ambiguous products. Only the guarded turbine adapter calls this. */
    public BigInteger restoreCondensate(Site site, CompoundTag plainWater) {
        if (!site.machine().equals("multiblock/mekanism.generators.common.content.turbine.TurbineMultiblockData")
                || plainWater.size() != 2 || !"minecraft:water".equals(plainWater.getString("FluidName"))
                || plainWater.getInt("Amount") != 1) return ZERO;
        var account = accounts.get(site);
        if (account == null) return ZERO;
        var prior = new Product("fluid", -1, plainWater);
        var units = account.batch.entries().get(prior);
        if (units == null || !account.batch.withdraw(prior, units)) return ZERO;
        account.batch.deposit(new Product("condensate", 0, plainWater), units);
        setDirty();
        return units;
    }

    public void withdraw(Site site, Product product, BigInteger amount) {
        var a = accounts.get(site);
        if (a != null && a.batch.withdraw(product, amount)) changed(site, a);
    }

    @FunctionalInterface
    public interface LegacyBinding {
        /** A validated owner member, or a reason for preserving the old row. */
        String identify(Product old, Map<Product, BigInteger> originals);
    }

    /** Bind before inserting anything, so a full slot or an earlier credit
     * cannot erase evidence for another lane. Only once per loaded account.
     * No optional classes are linked by the ledger. */
    public void bindLegacy(Site site, java.util.function.Supplier<LegacyBinding> binding) {
        Account a = accounts.get(site);
        if (a == null || !a.unbound) return;
        BlockEntity tile = loaded(site);
        boolean owner = tile != null && a.number.equals(carried(tile, assembly(site) ? ANCHOR : RECEIPT));
        if (bind(a.batch, owner ? binding.get() : (k, entries) -> "owner")) setDirty();
        a.unbound = false;
    }

    static boolean bind(YieldBatch<Product> batch, LegacyBinding binding) {
        var originals = batch.entries();
        var changes = new LinkedHashMap<Product,Product>();
        for (var k : originals.keySet()) {
            if (!k.legacyPort()) continue;
            String decision = Objects.requireNonNull(binding.identify(k, originals));
            boolean matched = decision.startsWith("member/1/");
            String route = matched ? decision : "legacy/1/" + decision;
            if (!route.equals(k.route())) changes.put(k, new Product(k.kind(),
                    matched ? Product.NAMED : k.port(), k.material(), route));
        }
        // A newly bound old row can coexist with an identical modern credit.
        // Merge the remaining units exactly, without a new receipt or multiplier.
        changes.forEach((old, next) -> {
            var units = batch.entries().get(old);
            if (!batch.withdraw(old, units)) throw new IllegalStateException("Industrial balance changed while binding");
            batch.deposit(next, units);
        });
        return !changes.isEmpty();
    }

    public void flush(Site site, int budget, YieldBatch.Receiver<Product> receiver) {
        var a = accounts.get(site);
        if (a == null) return;
        if (a.batch.pay(budget, receiver)) changed(site, a);
    }

    private void changed(Site site, Account a) {
        if (a.batch.isEmpty()) {
            tickets.remove(a.number);
            accounts.remove(site);
            index(site,-1);
            stamp(loaded(site),null,assembly(site)?ANCHOR:RECEIPT);
        }
        setDirty();
    }

    public static void markDrop(ServerLevel level, BlockEntity be, List<ItemStack> drops) {
        if (be == null || be.getLevel() != level || drops.isEmpty() || !level.getServer().isSameThread()) return;
        var book = get(level);
        if (book.empty()) return;
        var a = book.accounts.get(Site.at(be));
        if (a == null && book.hasAssemblies()) {
            UUID key=carried(be,ANCHOR);
            Site root=book.tickets.get(key);
            if (root!=null && assembly(root) && root.position()==be.getBlockPos().asLong()
                    && root.dimension().equals(level.dimension().location().toString()))
                a=book.accounts.get(root);
        }
        if (a == null) return;
        var block = be.getBlockState().getBlock().asItem();
        for (var stack : drops) {
            if (stack.getCount() == 1 && stack.is(block)) {
                stack.getOrCreateTag().putUUID(RECEIPT, a.number);
                return;
            }
        }
    }

    public static void placed(Level level, BlockPos pos, ItemStack stack) {
        if (!(level instanceof ServerLevel server) || !stack.hasTag() || !stack.getTag().hasUUID(RECEIPT)) return;
        var be = server.getBlockEntity(pos);
        UUID id = stack.getTag().getUUID(RECEIPT);
        var from=get(server).tickets.get(id);
        if (be!=null && from!=null) stamp(be,id,assembly(from)?ANCHOR:RECEIPT);
    }

    boolean redeem(UUID id, Site dest) {
        Site from = tickets.get(id);
        if (from == null || !dest.machine().equals(from.machine())) return false;
        Account previous = accounts.remove(from);
        tickets.remove(id);
        if (previous == null) return false;
        index(from,-1);
        previous.batch.entries().forEach((product, quantity) -> credit(dest, product, quantity));
        setDirty();
        return true;
    }

    @Override public CompoundTag save(CompoundTag root) {
        ListTag list = unknown.copy();
        for (var entry : accounts.entrySet()) {
            Site s = entry.getKey();
            var a = entry.getValue();
            var row = new CompoundTag();
            row.putString("Dimension", s.dimension());
            row.putLong("Pos", s.position());
            row.putString("Machine", s.machine());
            row.putUUID("Receipt", a.number);
            var products = new ListTag();
            a.batch.entries().forEach((k, n) -> {
                var product = new CompoundTag();
                product.putString("Kind", k.kind());
                product.putInt("Port", k.port());
                if (!k.route().isEmpty()) product.putString("Route", k.route());
                product.put("Prototype", k.material().copy());
                product.putString("Units", n.toString());
                products.add(product);
            });
            row.put("Outstanding", products);
            list.add(row);
        }
        root.put("Batches", list);
        return root;
    }

    public static YieldLedger load(CompoundTag root) {
        YieldLedger book = new YieldLedger();
        int unresolved = 0;
        for (Tag t : root.getList("Batches", Tag.TAG_COMPOUND)) {
            var row = (CompoundTag)t;
            try {
                Site s = new Site(row.getString("Dimension"), row.getLong("Pos"), row.getString("Machine"));
                if (s.dimension().isBlank() || s.machine().isBlank() || !row.contains("Pos",Tag.TAG_LONG)
                        || !row.hasUUID("Receipt") || book.accounts.containsKey(s))
                    throw new IllegalArgumentException("unrecognized site");
                var account = new Account(row.getUUID("Receipt"));
                if (book.tickets.containsKey(account.number)) throw new IllegalArgumentException("duplicate receipt");
                for (Tag value : row.getList("Outstanding", Tag.TAG_COMPOUND)) {
                    CompoundTag product = (CompoundTag)value;
                    String units = product.getString("Units");
                    if (units.length()>512 || !units.matches("[1-9][0-9]*") || product.getString("Kind").isBlank()
                            || !product.contains("Prototype",Tag.TAG_COMPOUND) || !product.contains("Port",Tag.TAG_INT))
                        throw new IllegalArgumentException("unrecognized product");
                    if (product.contains("Route") && (!product.contains("Route", Tag.TAG_STRING)
                            || product.getString("Route").isBlank() || product.getString("Route").length()>1024))
                        throw new IllegalArgumentException("invalid route");
                    var key = new Product(product.getString("Kind"), product.getInt("Port"),
                            product.getCompound("Prototype"), product.getString("Route"));
                    if (key.isolated()) unresolved++;
                    account.unbound |= key.legacyPort();
                    account.batch.deposit(key, new BigInteger(units));
                }
                if (account.batch.isEmpty()) throw new IllegalArgumentException("empty receipt");
                book.accounts.put(s, account);
                book.index(s,1);
                book.tickets.put(account.number, s);
            } catch (IllegalArgumentException ex) {
                // Fail closed, keeping bytes for later recovery, never create a synthetic replacement.
                book.unknown.add(row.copy());
            }
        }
        if (unresolved != 0 || !book.unknown.isEmpty()) {
            com.mojang.logging.LogUtils.getLogger().warn(
                    "[FoodHealing] Unresolved industrial output on load: {} routes, {} unreadable rows. "
                    + "Preserved in {}. Only proven destinations can release these balances.",
                    unresolved, book.unknown.size(), FILE);
        }
        return book;
    }
}
