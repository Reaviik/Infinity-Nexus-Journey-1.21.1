package com.Infinity.Nexus.Farm.items;


import com.Infinity.Nexus.Farm.InfinityNexusFarm;
import com.Infinity.Nexus.Farm.items.custom.Resource;
import com.Infinity.Nexus.Farm.items.custom.UsableCoin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(InfinityNexusFarm.MOD_ID);

    public static final DeferredItem<Item> GUIDE_ME = ITEMS.register("guide", () -> new Item(new Item.Properties().stacksTo(1)));



    //Recursos Era I
    public static final DeferredItem<Item> WOOD_LOG = ITEMS.register("wood_log", () -> new Resource(new Item.Properties())); //Feito na GREENHOUSE usando tag saplings + Agua + energia T1
    public static final DeferredItem<Item> CHARCOAL = ITEMS.register("charcoal", () -> new Resource(new Item.Properties())); //Feito com WOOD_LOG na FURNACE usando apenas WOOD_LOG T1
    public static final DeferredItem<Item> RICH_COBBLESTONE = ITEMS.register("rich_cobblestone", () -> new Resource(new Item.Properties())); //Gerado na QUARRY usando energia T1
    public static final DeferredItem<Item> RAW_GRAVEL = ITEMS.register("raw_gravel", () -> new Resource(new Item.Properties())); //Gerado no CRUSHER usnado COBBLESTONE + energia T1
    public static final DeferredItem<Item> DARK_SAND = ITEMS.register("dark_sand", () -> new Resource(new Item.Properties())); //Gerado no CRUSHER usnao GRAVEL + energia T1
    public static final DeferredItem<Item> COPPER_AGGREGATE = ITEMS.register("copper_aggregate", () -> new Resource(new Item.Properties())); //Gerado no WASHER usando GRAVEL e água + energia T1
    public static final DeferredItem<Item> COPPER_PIECE = ITEMS.register("copper_piece", () -> new Resource(new Item.Properties())); //Gerado no WASHER usando GRAVEL e água + energia T1
    public static final DeferredItem<Item> FLINT_ARROW = ITEMS.register("flint_arrow", () -> new UsableCoin(new Item.Properties()));
    public static final DeferredItem<Item> STONE_CANNON_BALL = ITEMS.register("stone_cannon_ball", () -> new UsableCoin(new Item.Properties()));
    public static final DeferredItem<Item> COPPER_COIN = ITEMS.register("copper_coin", () -> new UsableCoin(new Item.Properties().rarity(Rarity.COMMON))); //Gerado no GOLEM_COPPER_PRESS usando COPPER_PIECE + energia T1-FINAL

    //Recursos Era II
    public static final DeferredItem<Item> SHINE_SILVER = ITEMS.register("shine_silver", () -> new UsableCoin(new Item.Properties().rarity(Rarity.COMMON)));
    public static final DeferredItem<Item> IRON_AGGREGATE = ITEMS.register("iron_aggregate", () -> new Resource(new Item.Properties())); //Gerado WASHER usando GRAVEL e água + energia T2
    //Recursos Era III
    public static final DeferredItem<Item> SUN_COIN = ITEMS.register("sun_coin", () -> new UsableCoin(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> CINNABAR_AGGREGATE = ITEMS.register("cinnabar_aggregate", () -> new Resource(new Item.Properties())); //Gerado no WASHER usando água e energia T3
    public static final DeferredItem<Item> MERCURY_FLASK = ITEMS.register("mercury_flask", () -> new Resource(new Item.Properties())); //Gerado no ENCAPSULADOR T1
    public static final DeferredItem<Item> GOLD_AGGREGATE = ITEMS.register("gold_aggregate", () -> new Resource(new Item.Properties())); //Gerado WASHER usando GRAVEL, água e mercurio + energia T3
    //Recursos Era IV
    public static final DeferredItem<Item> DEW_PEARL = ITEMS.register("dew_pearl", () -> new UsableCoin(new Item.Properties().rarity(Rarity.UNCOMMON)));
    //Recursos Era V
    public static final DeferredItem<Item> GOLD_BAR = ITEMS.register("gold_bar", () -> new UsableCoin(new Item.Properties().rarity(Rarity.RARE)));
    //Recursos Era VI
    public static final DeferredItem<Item> ASTRAL_DIAMOND = ITEMS.register("astral_diamond", () -> new UsableCoin(new Item.Properties().rarity(Rarity.RARE)));
    //Recursos Era VII
    public static final DeferredItem<Item> ETERNAL_PLATINUM = ITEMS.register("eternal_platinum", () -> new UsableCoin(new Item.Properties().rarity(Rarity.EPIC)));
    //Recursos Era VIII
    public static final DeferredItem<Item> EDEN_FRAGMENT = ITEMS.register("eden_fragment", () -> new UsableCoin(new Item.Properties().rarity(Rarity.EPIC)));


    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}