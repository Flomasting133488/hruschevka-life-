package com.example.khrushchevkalife.world;

import com.example.khrushchevkalife.ModComponents;
import com.example.khrushchevkalife.net.Msg;
import com.example.khrushchevkalife.state.Flat;
import com.example.khrushchevkalife.state.KhState;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.village.VillagerProfession;
import net.minecraft.world.Heightmap;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.UUID;

/**
 * Генерация квартала при первом заходе: площадка, три хрущёвки (5 этажей, 2 квартиры на этаж, подъезд со
 * лестницей), магазин, участок, ломбард, шаурмечная. Работа разбита на задачи, по одной-две за тик.
 */
public final class QuarterGenerator {
    private static final Deque<Runnable> TASKS = new ArrayDeque<>();

    private static final int X_MIN = -8, X_MAX = 100, Z_MIN = -22, Z_MAX = 26, HEIGHT = 22;
    private static final int[] BUILDING_X = {4, 36, 68};
    private static final int HOUSE_Z = 12;
    private static final int[] PRICES = {6000, 10000, 18000};
    private static final int SHOP_Z_BACK = -18;
    private static final int[] SHOP_X = {4, 20, 36, 52};

    private static final BlockState PAVE = Blocks.STONE_BRICKS.getDefaultState();
    private static final BlockState ROAD = Blocks.GRAY_CONCRETE.getDefaultState();
    private static final BlockState FLOOR = Blocks.POLISHED_ANDESITE.getDefaultState();
    private static final BlockState ROOF = Blocks.DEEPSLATE_TILES.getDefaultState();
    private static final BlockState AIR = Blocks.AIR.getDefaultState();
    private static final BlockState GLASS = Blocks.GLASS.getDefaultState();
    private static final BlockState LIGHT = Blocks.GLOWSTONE.getDefaultState();
    private static final BlockState STAIR = Blocks.STONE_BRICK_STAIRS.getDefaultState();
    private static final BlockState LANDING = Blocks.STONE_BRICKS.getDefaultState();
    private static final BlockState[] HOUSE_WALL = {
            Blocks.LIGHT_GRAY_CONCRETE.getDefaultState(), Blocks.WHITE_CONCRETE.getDefaultState(), Blocks.BRICKS.getDefaultState()};
    private static final BlockState[] SHOP_WALL = {
            Blocks.LIME_CONCRETE.getDefaultState(), Blocks.BLUE_CONCRETE.getDefaultState(),
            Blocks.BROWN_CONCRETE.getDefaultState(), Blocks.ORANGE_CONCRETE.getDefaultState()};

    private static final String[] RESIDENTS = {"Баба Люда", "Дядя Вася", "Тётя Зина", "Дед Михалыч", "Баба Нина",
            "Сосед Витёк", "Тётя Галя", "Дед Фёдор", "Студент Ваня", "Анжела из пятой", "Дядя Коля", "Бабка Клава"};
    private static final VillagerProfession[] LOOKS = {VillagerProfession.FARMER, VillagerProfession.LIBRARIAN,
            VillagerProfession.BUTCHER, VillagerProfession.CLERIC, VillagerProfession.SHEPHERD, VillagerProfession.NITWIT};

    private record Loot(Item item, String name) {}

    private static final Loot[] LOOT = {
            new Loot(Items.GOLD_INGOT, "Золотой зуб бабы Нины"),
            new Loot(Items.DIAMOND, "Брильянт из серёжки"),
            new Loot(Items.EMERALD, "Заначка в банке из-под кофе"),
            new Loot(Items.CLOCK, "Часы «Победа»"),
            new Loot(Items.GOLDEN_APPLE, "Золотое яблоко с дачи"),
            new Loot(Items.COMPASS, "Компас дяди Коли"),
            new Loot(Items.IRON_INGOT, "Подкова на счастье")
    };

    public static void tick(MinecraftServer server) {
        if (TASKS.isEmpty()) return;
        long end = System.nanoTime() + 30_000_000L;
        while (!TASKS.isEmpty() && System.nanoTime() < end) TASKS.poll().run();
    }

    public static void start(MinecraftServer server, ServerPlayerEntity player) {
        ServerWorld w = server.getOverworld();
        KhState st = KhState.get(server);
        st.generated = true;
        int ox = player.getBlockX(), oz = player.getBlockZ();
        int gy = w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ox, oz) - 1;
        Gen g = new Gen(server, w, ox, gy, oz);
        st.origin = new BlockPos(ox, gy, oz);
        st.markDirty();
        UUID playerId = player.getUuid();

        for (int x = X_MIN; x <= X_MAX; x += 6) {
            final int x0 = x;
            TASKS.add(() -> g.clearSlice(x0, Math.min(x0 + 5, X_MAX)));
        }
        TASKS.add(() -> lampPosts(g));
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TASKS.add(() -> buildHouse(g, st, idx));
            TASKS.add(() -> spawnResidents(g, st, idx));
        }
        for (int i = 0; i < 4; i++) {
            final int kind = i;
            TASKS.add(() -> buildShop(g, st, kind));
        }
        TASKS.add(() -> {
            st.markDirty();
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(playerId);
            if (p != null) Msg.say(p, "kh.quarter.ready");
        });
    }

    // ---------------------------------------------------------------- helpers

    private static final class Gen {
        final MinecraftServer server;
        final ServerWorld w;
        final int ox, gy, oz;

        Gen(MinecraftServer server, ServerWorld w, int ox, int gy, int oz) {
            this.server = server;
            this.w = w;
            this.ox = ox;
            this.gy = gy;
            this.oz = oz;
        }

        BlockPos p(int x, int y, int z) {
            return new BlockPos(ox + x, gy + y, oz + z);
        }

        void set(int x, int y, int z, BlockState s) {
            w.setBlockState(p(x, y, z), s, Block.NOTIFY_LISTENERS);
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
            for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
                for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                    for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) set(x, y, z, s);
        }

        void clearSlice(int xa, int xb) {
            for (int x = xa; x <= xb; x++) {
                for (int z = Z_MIN; z <= Z_MAX; z++) {
                    for (int y = -3; y <= HEIGHT; y++) {
                        BlockPos pos = p(x, y, z);
                        BlockState cur = w.getBlockState(pos);
                        if (y > 0) {
                            if (!cur.isAir()) w.setBlockState(pos, AIR, Block.NOTIFY_LISTENERS);
                        } else if (y == 0) {
                            boolean road = z >= 0 && z <= 7;
                            w.setBlockState(pos, road ? ROAD : PAVE, Block.NOTIFY_LISTENERS);
                        } else if (cur.isAir() || !cur.getFluidState().isEmpty() || cur.isReplaceable()) {
                            w.setBlockState(pos, Blocks.DIRT.getDefaultState(), Block.NOTIFY_LISTENERS);
                        }
                    }
                }
            }
        }

        void sign(String text, String color, double x, double y, double z, double scale) {
            String cmd = String.format(Locale.ROOT,
                    "summon minecraft:text_display %.2f %.2f %.2f {text:'{\"text\":\"%s\",\"color\":\"%s\",\"bold\":true}',"
                            + "billboard:\"center\",background:0,line_width:300,"
                            + "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
                            + "translation:[0f,0f,0f],scale:[%.1ff,%.1ff,%.1ff]},Tags:[\"kh_sign\"]}",
                    ox + x, gy + y, oz + z, text, color, scale, scale, scale);
            server.getCommandManager().executeWithPrefix(server.getCommandSource().withSilent().withWorld(w), cmd);
        }

        VillagerEntity npc(double x, double y, double z, Text name, VillagerProfession prof, String... tags) {
            VillagerEntity v = EntityType.VILLAGER.create(w);
            if (v == null) return null;
            v.refreshPositionAndAngles(ox + x, gy + y, oz + z, 0f, 0f);
            v.setVillagerData(v.getVillagerData().withProfession(prof));
            v.setCustomName(name);
            v.setCustomNameVisible(true);
            v.setAiDisabled(true);
            v.setPersistent();
            v.addCommandTag("kh_npc");
            for (String t : tags) v.addCommandTag(t);
            w.spawnEntity(v);
            return v;
        }
    }

    private static void lampPosts(Gen g) {
        for (int x = 0; x <= 96; x += 16) {
            for (int z : new int[]{-2, 9}) {
                g.fill(x, 1, z, x, 3, z, Blocks.COBBLESTONE_WALL.getDefaultState());
                g.set(x, 4, z, Blocks.SEA_LANTERN.getDefaultState());
            }
        }
    }

    // ---------------------------------------------------------------- хрущёвки

    private static BlockState door(Direction facing, DoubleBlockHalf half) {
        return Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING, facing).with(DoorBlock.HALF, half);
    }

    private static void buildHouse(Gen g, KhState st, int idx) {
        int bx = BUILDING_X[idx], bz = HOUSE_Z;
        BlockState wall = HOUSE_WALL[idx];
        g.fill(bx, 0, bz, bx + 23, 0, bz + 9, FLOOR);
        for (int k = 1; k <= 4; k++) g.fill(bx, 4 * k, bz, bx + 23, 4 * k, bz + 9, FLOOR);
        g.fill(bx, 20, bz, bx + 23, 20, bz + 9, ROOF);
        g.fill(bx, 21, bz, bx + 23, 21, bz, Blocks.STONE_BRICKS.getDefaultState());
        g.fill(bx, 21, bz + 9, bx + 23, 21, bz + 9, Blocks.STONE_BRICKS.getDefaultState());
        g.fill(bx, 21, bz, bx, 21, bz + 9, Blocks.STONE_BRICKS.getDefaultState());
        g.fill(bx + 23, 21, bz, bx + 23, 21, bz + 9, Blocks.STONE_BRICKS.getDefaultState());

        for (int k = 0; k <= 4; k++) {
            int y1 = 4 * k + 1, y3 = 4 * k + 3;
            g.fill(bx, y1, bz, bx + 23, y3, bz, wall);
            g.fill(bx, y1, bz + 9, bx + 23, y3, bz + 9, wall);
            g.fill(bx, y1, bz, bx, y3, bz + 9, wall);
            g.fill(bx + 23, y1, bz, bx + 23, y3, bz + 9, wall);
            g.fill(bx + 9, y1, bz, bx + 9, y3, bz + 9, wall);
            g.fill(bx + 14, y1, bz, bx + 14, y3, bz + 9, wall);
            // окна
            for (int x : new int[]{3, 6, 16, 19}) {
                g.fill(bx + x, y1 + 1, bz, bx + x, y3, bz, GLASS);
                g.fill(bx + x, y1 + 1, bz + 9, bx + x, y3, bz + 9, GLASS);
            }
            g.fill(bx + 11, y1 + 1, bz + 9, bx + 12, y3, bz + 9, GLASS);
            for (int z : new int[]{3, 6}) {
                g.fill(bx, y1 + 1, bz + z, bx, y3, bz + z, GLASS);
                g.fill(bx + 23, y1 + 1, bz + z, bx + 23, y3, bz + z, GLASS);
            }
            // двери квартир в подъезд
            g.set(bx + 9, y1, bz + 1, door(Direction.EAST, DoubleBlockHalf.LOWER));
            g.set(bx + 9, y1 + 1, bz + 1, door(Direction.EAST, DoubleBlockHalf.UPPER));
            g.set(bx + 14, y1, bz + 1, door(Direction.EAST, DoubleBlockHalf.LOWER));
            g.set(bx + 14, y1 + 1, bz + 1, door(Direction.EAST, DoubleBlockHalf.UPPER));
            // свет в подъезде
            g.set(bx + 11, y3, bz + 1, LIGHT);
            g.set(bx + 12, y3, bz + 6, LIGHT);
        }
        // вход в подъезд
        g.fill(bx + 11, 1, bz, bx + 12, 2, bz, AIR);

        // лестница: два марша с площадкой, этаж = 4 блока
        for (int k = 0; k <= 3; k++) {
            int y = 4 * k;
            BlockState south = STAIR.with(StairsBlock.FACING, Direction.SOUTH);
            BlockState north = STAIR.with(StairsBlock.FACING, Direction.NORTH);
            g.fill(bx + 10, y + 4, bz + 3, bx + 13, y + 4, bz + 4, AIR);               // проём в перекрытии
            g.set(bx + 10, y + 1, bz + 2, south);
            g.set(bx + 11, y + 1, bz + 2, south);
            g.set(bx + 10, y + 2, bz + 3, south);
            g.set(bx + 11, y + 2, bz + 3, south);
            g.fill(bx + 10, y + 2, bz + 4, bx + 13, y + 2, bz + 4, LANDING);           // площадка
            g.set(bx + 12, y + 3, bz + 3, north);
            g.set(bx + 13, y + 3, bz + 3, north);
            g.set(bx + 12, y + 4, bz + 2, north);
            g.set(bx + 13, y + 4, bz + 2, north);
        }

        // квартиры
        for (int k = 0; k <= 4; k++) {
            for (int side = 0; side < 2; side++) {
                boolean left = side == 0;
                int minx = left ? bx + 1 : bx + 15;
                int y = 4 * k + 1;
                Flat f = new Flat();
                f.id = "b" + idx + "f" + (k + 1) + (left ? "L" : "R");
                f.building = idx;
                f.floor = k + 1;
                f.left = left;
                f.min = g.p(minx, y, bz + 1);
                f.max = g.p(minx + 7, y + 2, bz + 8);
                f.price = PRICES[idx];
                f.resident = (idx * 7 + k * 3 + (left ? 0 : 5)) % 3 != 0;
                st.flats.put(f.id, f);

                g.set(minx + 3, y + 2, bz + 4, LIGHT);
                g.set(minx, y, bz + 7, Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.SOUTH).with(BedBlock.PART, BedPart.FOOT));
                g.set(minx, y, bz + 8, Blocks.RED_BED.getDefaultState().with(BedBlock.FACING, Direction.SOUTH).with(BedBlock.PART, BedPart.HEAD));
                g.set(minx + 6, y, bz + 8, Blocks.CRAFTING_TABLE.getDefaultState());
                g.set(minx + 7, y, bz + 8, Blocks.CAULDRON.getDefaultState());
                if (f.resident) {
                    BlockPos cp = g.p(minx + 3, y, bz + 8);
                    g.w.setBlockState(cp, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, Direction.NORTH), Block.NOTIFY_LISTENERS);
                    fillChest(g, cp, RESIDENTS[(idx * 5 + k * 2 + side) % RESIDENTS.length]);
                }
            }
        }
        double cx = bx + 11.5;
        g.sign(idx == 0 ? "Хромая Коза" : idx == 1 ? "Кросовок" : "Дом", idx == 0 ? "gray" : idx == 1 ? "aqua" : "gold",
                cx, 3.6, bz - 0.5, 2.5);
        g.sign(PRICES[idx] + " ₽ за квартиру", "yellow", cx, 5.2, bz - 0.5, 1.3);
        st.markDirty();
    }

    private static void fillChest(Gen g, BlockPos pos, String owner) {
        BlockEntity be = g.w.getBlockEntity(pos);
        if (!(be instanceof ChestBlockEntity chest)) return;
        int n = 2 + g.w.random.nextInt(3);
        for (int i = 0; i < n; i++) {
            Loot loot = LOOT[g.w.random.nextInt(LOOT.length)];
            ItemStack s = new ItemStack(loot.item(), 1 + g.w.random.nextInt(2));
            s.set(DataComponentTypes.CUSTOM_NAME, Text.literal(loot.name()));
            s.set(ModComponents.OWNER, owner);
            chest.setStack(g.w.random.nextInt(chest.size()), s);
        }
        chest.markDirty();
    }

    private static void spawnResidents(Gen g, KhState st, int idx) {
        int bx = BUILDING_X[idx], bz = HOUSE_Z;
        for (int k = 0; k <= 4; k++) {
            for (int side = 0; side < 2; side++) {
                boolean left = side == 0;
                Flat f = st.flats.get("b" + idx + "f" + (k + 1) + (left ? "L" : "R"));
                if (f == null || !f.resident) continue;
                int minx = left ? bx + 1 : bx + 15;
                String name = RESIDENTS[(idx * 5 + k * 2 + side) % RESIDENTS.length];
                g.npc(minx + 4.5, 4 * k + 1, bz + 4.5, Text.literal(name), LOOKS[(k + side + idx) % LOOKS.length], "kh_resident");
            }
        }
    }

    // ---------------------------------------------------------------- магазин, участок, ломбард, шаурмечная

    private static void buildShop(Gen g, KhState st, int kind) {
        int sx = SHOP_X[kind];
        int zb = SHOP_Z_BACK;               // задняя стена; лицевая — zb + 8
        BlockState wall = SHOP_WALL[kind];
        g.fill(sx, 0, zb, sx + 11, 0, zb + 8, FLOOR);
        g.fill(sx, 4, zb, sx + 11, 4, zb + 8, ROOF);
        g.fill(sx, 1, zb, sx + 11, 3, zb, wall);
        g.fill(sx, 1, zb + 8, sx + 11, 3, zb + 8, wall);
        g.fill(sx, 1, zb, sx, 3, zb + 8, wall);
        g.fill(sx + 11, 1, zb, sx + 11, 3, zb + 8, wall);
        g.fill(sx + 5, 1, zb + 8, sx + 6, 2, zb + 8, AIR);                       // вход
        g.fill(sx + 2, 2, zb + 8, sx + 3, 3, zb + 8, GLASS);
        g.fill(sx + 8, 2, zb + 8, sx + 9, 3, zb + 8, GLASS);
        g.set(sx + 3, 3, zb + 4, LIGHT);
        g.set(sx + 8, 3, zb + 4, LIGHT);
        double fx = sx + 6.0, fz = zb + 8.5;
        BlockState counter = Blocks.QUARTZ_BLOCK.getDefaultState();
        switch (kind) {
            case 0 -> {
                g.fill(sx + 3, 1, zb + 1, sx + 10, 2, zb + 1, Blocks.BOOKSHELF.getDefaultState());
                g.fill(sx + 4, 1, zb + 5, sx + 9, 1, zb + 5, counter);
                g.fill(sx + 1, 1, zb + 2, sx + 2, 1, zb + 3, Blocks.BARREL.getDefaultState());
                g.set(sx + 10, 1, zb + 6, Blocks.BOOKSHELF.getDefaultState());
                st.storageMin = g.p(sx + 1, 1, zb + 2);
                st.storageMax = g.p(sx + 2, 1, zb + 3);
                st.dropMin = g.p(sx + 10, 1, zb + 6);
                st.dropMax = g.p(sx + 10, 1, zb + 6);
                g.npc(sx + 6.5, 1, zb + 3.5, Text.translatable("kh.npc.seller"), VillagerProfession.FARMER, "kh_seller");
                g.sign("ПРОДУКТЫ", "green", fx, 4.8, fz, 2.2);
            }
            case 1 -> {
                g.fill(sx + 1, 1, zb + 1, sx + 3, 2, zb + 3, Blocks.IRON_BARS.getDefaultState());
                g.fill(sx + 6, 1, zb + 4, sx + 8, 1, zb + 4, Blocks.SMOOTH_STONE.getDefaultState());
                g.npc(sx + 7.5, 1, zb + 2.5, Text.translatable("kh.npc.cop"), VillagerProfession.ARMORER, "kh_cop");
                st.policePos = g.p(sx + 5, 1, zb + 10);
                g.sign("ПОЛИЦИЯ", "blue", fx, 4.8, fz, 2.2);
            }
            case 2 -> {
                g.fill(sx + 3, 1, zb + 5, sx + 8, 1, zb + 5, counter);
                g.fill(sx + 3, 2, zb + 5, sx + 8, 2, zb + 5, GLASS);
                g.fill(sx + 2, 1, zb + 1, sx + 9, 2, zb + 1, Blocks.BOOKSHELF.getDefaultState());
                g.npc(sx + 5.5, 1, zb + 3.5, Text.translatable("kh.npc.pawn"), VillagerProfession.WEAPONSMITH, "kh_pawn");
                g.sign("ЛОМБАРД", "gold", fx, 4.8, fz, 2.2);
            }
            default -> {
                g.fill(sx + 2, 2, zb + 8, sx + 3, 3, zb + 8, AIR);
                g.fill(sx + 8, 2, zb + 8, sx + 9, 3, zb + 8, AIR);
                g.fill(sx + 3, 1, zb + 7, sx + 8, 1, zb + 7, Blocks.SMOOTH_STONE.getDefaultState());
                g.set(sx + 5, 1, zb + 2, Blocks.FURNACE.getDefaultState());
                g.set(sx + 6, 1, zb + 2, Blocks.SMOKER.getDefaultState());
                g.npc(sx + 5.5, 1, zb + 5.5, Text.translatable("kh.npc.shaurma"), VillagerProfession.BUTCHER, "kh_shaurma");
                g.sign("ШАУРМА", "red", fx, 4.8, fz, 2.2);
            }
        }
        st.markDirty();
    }

    private QuarterGenerator() {}
}
