package com.zenyatus.tuborapido;

import com.zenyatus.tuborapido.network.PacketConfigBocal;
import com.zenyatus.tuborapido.network.PacketFiltroFG;
import com.zenyatus.tuborapido.network.PacketFiltroFGLista;
import com.zenyatus.tuborapido.network.PacketStatsPedido;
import com.zenyatus.tuborapido.network.PacketStatsResposta;
import com.zenyatus.tuborapido.network.PacketToggleFiltro;
import com.zenyatus.tuborapido.network.PacketToggleTipo;
import com.zenyatus.tuborapido.network.PacketTunnel;
import com.zenyatus.tuborapido.network.PacketTunnelLista;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.Mod.Instance;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLInterModComms;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.common.registry.LanguageRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import org.apache.logging.log4j.Logger;

@Mod(modid = TuboRapido.MODID, version = TuboRapido.VERSION, name = "OmniPipes")
public class TuboRapido {

    public static final String MODID = "tuborapido";
    public static final String VERSION = "4.0.0";

    @Instance(MODID)
    public static TuboRapido instance;

    public static Logger logger;

    public static Block blocoTuboUniversal;
    public static Item itemOmniCore;
    public static Item itemOmniTool;

    public static int taxaTransferenciaLiquido = Integer.MAX_VALUE;
    /**
     * Multi-pass de liquidos: cada passada move ate Integer.MAX_VALUE (~2,14G mB)
     * por tanque. 1024 passadas = ~2,2 Trilhoes mB/t sem custo quando parado.
     */
    public static int passesFluidoPorTick = 1024;
    public static double taxaTransferenciaCalor = 1.0E9;
    public static int passesEnergiaPorTick = 1024;
    public static int passesItensPorTick = 256;
    public static int maquinasPorRede = 100000;
    public static int tubosPorWeb = 100000;
    public static int renderIdTubo;

    public static final int GUI_ID_TUBO = 1;
    public static final int GUI_ID_TUNNEL = 2;
    public static final int GUI_ID_OMNICORE = 3;
    public static final int GUI_ID_FILTRO_BOCAL = 10;
    public static final int GUI_ID_MENU = 20;

    public static SimpleNetworkWrapper network;

    public static CreativeTabs abaTransferidor = new CreativeTabs(TuboRapido.MODID) {
        @Override @SideOnly(Side.CLIENT) public Item getTabIconItem() { return Item.getItemFromBlock(TuboRapido.blocoTuboUniversal); }
        @Override @SideOnly(Side.CLIENT) public String getTranslatedTabLabel() { return "OmniPipes"; }
        @Override @SideOnly(Side.CLIENT) public ItemStack getIconItemStack() { return new ItemStack(TuboRapido.blocoTuboUniversal); }
    };

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        logger = event.getModLog();

        if (event.getSide() == Side.CLIENT) {
            HookCliente.registrarTexturasProcedurais();
        }

        network = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        network.registerMessage(PacketToggleFiltro.Handler.class, PacketToggleFiltro.class, 0, Side.SERVER);
        network.registerMessage(PacketToggleTipo.Handler.class, PacketToggleTipo.class, 1, Side.SERVER);
        network.registerMessage(PacketTunnel.Handler.class, PacketTunnel.class, 2, Side.SERVER);
        network.registerMessage(PacketTunnelLista.Handler.class, PacketTunnelLista.class, 3, Side.CLIENT);
        network.registerMessage(PacketStatsPedido.Handler.class, PacketStatsPedido.class, 4, Side.SERVER);
        network.registerMessage(PacketStatsResposta.Handler.class, PacketStatsResposta.class, 5, Side.CLIENT);
        network.registerMessage(PacketFiltroFG.Handler.class, PacketFiltroFG.class, 6, Side.SERVER);
        network.registerMessage(PacketFiltroFGLista.Handler.class, PacketFiltroFGLista.class, 7, Side.CLIENT);
        network.registerMessage(PacketConfigBocal.Handler.class, PacketConfigBocal.class, 8, Side.SERVER);

        Configuration config = new Configuration(event.getSuggestedConfigurationFile());
        config.load();

        try {
            Property prop = config.get(
                    Configuration.CATEGORY_GENERAL,
                    "taxaTransferenciaLiquido",
                    String.valueOf(Integer.MAX_VALUE),
                    "mB por operacao de fluido. Padrao: 2147483647 (combinado com passesFluidoPorTick = trilhoes de mB/t)."
            );
            taxaTransferenciaLiquido = prop.getInt(Integer.MAX_VALUE);
            if (taxaTransferenciaLiquido <= 0) taxaTransferenciaLiquido = Integer.MAX_VALUE;
        } catch (Exception e) {
            taxaTransferenciaLiquido = Integer.MAX_VALUE;
        }

        try {
            Property propPassesLiq = config.get(
                    Configuration.CATEGORY_GENERAL,
                    "passesFluidoPorTick",
                    "1024",
                    "Passadas de fluido por tick. 1024 x 2,14G = ~2,2 Trilhoes mB/t. Custo zero quando parado."
            );
            passesFluidoPorTick = propPassesLiq.getInt(1024);
            if (passesFluidoPorTick < 1) passesFluidoPorTick = 1;
        } catch (Exception e) {
            passesFluidoPorTick = 1024;
        }

        try {
            Property propPasses = config.get(
                    Configuration.CATEGORY_GENERAL,
                    "passesEnergiaPorTick",
                    "1024",
                    "Passadas de energia por tick. 1024 passadas = ~2,2 T RF/t por receptor. Custa CPU apenas quando fluindo."
            );
            passesEnergiaPorTick = propPasses.getInt(1024);
            if (passesEnergiaPorTick < 1) passesEnergiaPorTick = 1;
        } catch (Exception e) {
            passesEnergiaPorTick = 1024;
        }

        try {
            Property propItens = config.get(
                    Configuration.CATEGORY_GENERAL,
                    "passesItensPorTick",
                    "256",
                    "Passadas de itens por tick. 256 passadas = ~16 mil itens/tick por slot. Custo zero quando parado."
            );
            passesItensPorTick = propItens.getInt(256);
            if (passesItensPorTick < 1) passesItensPorTick = 1;
        } catch (Exception e) {
            passesItensPorTick = 256;
        }

        try {
            Property propCalor = config.get(
                    Configuration.CATEGORY_GENERAL,
                    "taxaTransferenciaCalor",
                    "1000000000",
                    "Calor por tick movido pelo tubo (Mekanism). Padrao: 1 bilhao de calor/tick."
            );
            taxaTransferenciaCalor = propCalor.getDouble(1.0E9);
            if (taxaTransferenciaCalor <= 0) taxaTransferenciaCalor = 1.0E9;
        } catch (Exception e) {
            taxaTransferenciaCalor = 1.0E9;
        }

        try {
            Property propMaquinas = config.get(
                    Configuration.CATEGORY_GENERAL,
                    "maquinasPorRedeOverall",
                    "100000",
                    "Teto de maquinas lidas por bocal overall (padrao 100000)."
            );
            maquinasPorRede = propMaquinas.getInt(100000);
            if (maquinasPorRede < 1000) maquinasPorRede = 1000;
        } catch (Exception e) {
            maquinasPorRede = 100000;
        }
        TileEntityTuboUniversal.MAX_MAQUINAS_REDE = maquinasPorRede;

        try {
            Property propWeb = config.get(
                    Configuration.CATEGORY_GENERAL,
                    "tubosPorWeb",
                    "100000",
                    "Teto de tubos por web de tuneis (padrao 100000)."
            );
            tubosPorWeb = propWeb.getInt(100000);
            if (tubosPorWeb < 1024) tubosPorWeb = 1024;
        } catch (Exception e) {
            tubosPorWeb = 100000;
        }
        TileEntityTuboUniversal.MAX_TUBOS_WEB = tubosPorWeb;

        config.save();

        logger.info("OmniPipes v" + VERSION + " carregado: transferencia multi-trilhao (itens/fluidos/energia/gas/calor), compatibilidade AE2/AE2Stuff/IC2/IndustrialUpgrade e protecoes anti-lag ativas.");

        blocoTuboUniversal = new BlocoTuboUniversal().setBlockName("blocoTuboUniversal").setCreativeTab(abaTransferidor);
        GameRegistry.registerBlock(blocoTuboUniversal, "blocoTuboUniversal");
        GameRegistry.registerTileEntity(TileEntityTuboUniversal.class, "tileEntityTuboUniversal");

        itemOmniCore = new ItemOmniCore().setUnlocalizedName("omniCore").setMaxStackSize(1).setCreativeTab(abaTransferidor);
        GameRegistry.registerItem(itemOmniCore, "omniCore");

        itemOmniTool = new ItemOmniTool().setUnlocalizedName("omniCoreTool").setMaxStackSize(1).setCreativeTab(abaTransferidor);
        GameRegistry.registerItem(itemOmniTool, "omniCoreTool");
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        registrarIdiomaDosChats();

        LanguageRegistry.instance().addStringLocalization("tile.blocoTuboUniversal.name", "Omni Pipe");
        LanguageRegistry.instance().addStringLocalization("item.omniCore.name", "OmniCore Terminal");
        LanguageRegistry.instance().addStringLocalization("item.omniCoreTool.name", "OmniCore Tool");

        if (event.getSide() == Side.CLIENT) {
            HookCliente.registrarEfeitos();
        }

        renderIdTubo = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(renderIdTubo, new RenderTubo());

        NetworkRegistry.INSTANCE.registerGuiHandler(instance, new GuiHandler());

        GameRegistry.addShapedRecipe(new ItemStack(blocoTuboUniversal, 8),
            "IGI", "DND", "IRI",
            'I', Items.iron_ingot,
            'G', Blocks.glass_pane,
            'D', Items.diamond,
            'N', Items.nether_star,
            'R', Items.redstone
        );

        GameRegistry.addShapedRecipe(new ItemStack(itemOmniCore),
            "GDG", "DND", "GDG",
            'G', Items.glowstone_dust,
            'D', Items.diamond,
            'N', Items.nether_star
        );

        GameRegistry.addShapedRecipe(new ItemStack(itemOmniTool),
            " I ",
            "IDI",
            " S ",
            'I', Items.iron_ingot,
            'D', Items.diamond,
            'S', Items.stick
        );

        FMLInterModComms.sendMessage("Waila", "register", "com.zenyatus.tuborapido.WailaTuboProvider.callbackRegister");
    }

    private static void registrarIdiomaDosChats() {
        LanguageRegistry lr = LanguageRegistry.instance();

        lr.addStringLocalization("tuborapido.chat.canais", "pt_BR", "Bocal %s -> Canais: %s");
        lr.addStringLocalization("tuborapido.chat.prioridade", "pt_BR", "Bocal %s -> Prioridade: %s (maior = recebe primeiro)");
        lr.addStringLocalization("tuborapido.chat.retencao", "pt_BR", "Bocal %s -> Reserva: %s por slot (baus drenam tudo)");
        lr.addStringLocalization("tuborapido.chat.retencaoOff", "pt_BR", "Bocal %s -> Reserva desligada");
        lr.addStringLocalization("tuborapido.chat.nomeInvalido", "pt_BR", "Nome invalido! Use ate 16 caracteres: letras, numeros, _ e -");
        lr.addStringLocalization("tuborapido.chat.tunelAlheio", "pt_BR", "Este tunel pertence a %s.");
        lr.addStringLocalization("tuborapido.chat.tunelVinculadoPublico", "pt_BR", "Tubo vinculado ao Tunel '%s' (publico).");
        lr.addStringLocalization("tuborapido.chat.tunelVinculadoPrivado", "pt_BR", "Tubo vinculado ao Tunel '%s' (seu canal privado).");
        lr.addStringLocalization("tuborapido.chat.tunelRemovido", "pt_BR", "Vinculo do Tunel Dimensional removido deste tubo.");
        lr.addStringLocalization("tuborapido.chat.modo", "pt_BR", "Bocal %s -> Modo: %s");
        lr.addStringLocalization("tuborapido.chat.energia", "pt_BR", "Transferencia de Energia: %s");
        lr.addStringLocalization("tuborapido.chat.ligado", "pt_BR", "Ligado");
        lr.addStringLocalization("tuborapido.chat.desligado", "pt_BR", "Desligado");
        lr.addStringLocalization("tuborapido.chat.jaBlacklist", "pt_BR", "Item ja esta na Blacklist.");
        lr.addStringLocalization("tuborapido.chat.jaWhitelist", "pt_BR", "Item ja esta na Whitelist.");

        lr.addStringLocalization("tuborapido.chat.canais", "en_US", "Nozzle %s -> Channels: %s");
        lr.addStringLocalization("tuborapido.chat.prioridade", "en_US", "Nozzle %s -> Priority: %s (higher = receives first)");
        lr.addStringLocalization("tuborapido.chat.retencao", "en_US", "Nozzle %s -> Keep: %s per slot (chests drain fully)");
        lr.addStringLocalization("tuborapido.chat.retencaoOff", "en_US", "Nozzle %s -> Keep disabled");
        lr.addStringLocalization("tuborapido.chat.nomeInvalido", "en_US", "Invalid name! Use up to 16 characters: letters, numbers, _ and -");
        lr.addStringLocalization("tuborapido.chat.tunelAlheio", "en_US", "This tunnel belongs to %s.");
        lr.addStringLocalization("tuborapido.chat.tunelVinculadoPublico", "en_US", "Pipe linked to Tunnel '%s' (public).");
        lr.addStringLocalization("tuborapido.chat.tunelVinculadoPrivado", "en_US", "Pipe linked to Tunnel '%s' (your private channel).");
        lr.addStringLocalization("tuborapido.chat.tunelRemovido", "en_US", "Dimensional Tunnel link removed from this pipe.");
        lr.addStringLocalization("tuborapido.chat.modo", "en_US", "Nozzle %s -> Mode: %s");
        lr.addStringLocalization("tuborapido.chat.energia", "en_US", "Energy Transfer: %s");
        lr.addStringLocalization("tuborapido.chat.ligado", "en_US", "On");
        lr.addStringLocalization("tuborapido.chat.desligado", "en_US", "Off");
        lr.addStringLocalization("tuborapido.chat.jaBlacklist", "en_US", "Item is already in the Blacklist.");
        lr.addStringLocalization("tuborapido.chat.jaWhitelist", "en_US", "Item is already in the Whitelist.");
    }
}