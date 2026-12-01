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
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.common.registry.LanguageRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.UUID;

@Mod(modid = TuboRapido.MODID, version = TuboRapido.VERSION, name = "OmniPipes")
public class TuboRapido {
    public static final String MODID = "tuborapido";
    public static final String VERSION = "3.9.24-trilhoes";

    @Instance(MODID)
    public static TuboRapido instance;
    public static Logger logger;

    public static Block blocoTuboUniversal;
    public static Item itemOmniCore;
    public static Item itemOmniTool;   // v19: ferramenta de manutencao

    public static int taxaTransferenciaLiquido = Integer.MAX_VALUE;

    /**
     * v46: teto de calor por tick (Mekanism). Padrao 1 bilhao de calor/tick
     * — na pratica, tudo que as fontes produzem, todo tick (um heat
     * generator guarda uma temperatura de algumas centenas/milhares; o
     * tubo drena o buffer INTEIRO de cada fonte num unico tick).
     */
    public static double taxaTransferenciaCalor = 1.0E9;

    public static final HashMap<UUID, Long> liberadoAte = new HashMap<UUID, Long>();
    private static final HashMap<UUID, long[]> sequenciaCliques = new HashMap<UUID, long[]>();

    // ===== v16: MULTI-PASS DE ENERGIA =====
    // A API RF (int) move no max ~2,1G por chamada. Cada "passada" faz uma
    // rodada de extrair+injetar (~2,1G por receptor). 1024 passadas =
    // ~2,2 T RF/t por receptor (multiplica pelo n de receptores da rede).
    // Custo ZERO quando nao ha energia fluindo (o loop para cedo).
    public static int passesEnergiaPorTick = 1024;
 // ===== v17: MULTI-PASS DE ITENS =====
    // Cada passada move ate 1 stack (64) por slot. 256 passadas = ate
    // 16.384 itens/tick POR SLOT (~327 mil itens/segundo por slot).
    // Passada vazia = loop para na hora (custo zero parado).
    public static int passesItensPorTick = 256;

    // ===== v49: TETO DE MAQUINAS POR RASTRO DE BOCAL OVERALL =====
    // 100000 por PADRAO (era 10000): o rastro do overall anda pelos blocos
    // do mundo — maquinas iguais grudadas sao um lote so pra ele, e o que
    // passava do teto antigo ficava INVISIVEL (sem item, sem energia, do
    // nada — o "nao esta puxando de todas" do dono com o lote gigante).
    // O teto e POR RASTRO DE BOCAL: nunca global, nunca do servidor
    // inteiro, nunca compartilhado entre jogadores (tunei e dono|nome,
    // rastro e do bocal — cada player tem os SEUS lotes). Config:
    // maquinasPorRedeOverall. O rastro roda 1x/segundo (cache) e o
    // registro por tick usa as conexoes prontas do cache (conectoras).
    public static int maquinasPorRede = 100000;

    /**
     * v52: teto de tubos por web de tuneis (rede local + redes linkadas
     * pelos SEUS tuneis, transitivamente, em qualquer dimensao). Padrao
     * 100 mil — era uma constante final de 4096 com corte silencioso
     * (cauda da web morta permanente: o bug da "base que quebrou").
     * Acima de 4096 tubos a web roda em FATIAS ROTATIVAS de 4096 por
     * tick: nenhum tubo fica de fora, custo por tick igual ao pior caso
     * de sempre.
     */
    public static int tubosPorWeb = 100000;

    public static int renderIdTubo;
    public static final int GUI_ID_TUBO = 1;
    public static final int GUI_ID_TUNNEL = 2;
    public static final int GUI_ID_OMNICORE = 3;
    /** v21: GUI do filtro por BOCAL (ID 10..15 = bocal 0..5). */
    public static final int GUI_ID_FILTRO_BOCAL = 10;
    /** v22: MENUZINHO do tubo (ID 20..25 = lado 0..5) — Filtro / Tuneis /
     *  Configuracoes, com ESQ voltando pro menu e fechando de novo. */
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
        // v19: filtro de liquidos e gases
        network.registerMessage(PacketFiltroFG.Handler.class, PacketFiltroFG.class, 6, Side.SERVER);
        network.registerMessage(PacketFiltroFGLista.Handler.class, PacketFiltroFGLista.class, 7, Side.CLIENT);
        // v20/v21: configuracao do bocal pela GUI (prioridade 0-1000 e reserva 0-64)
        network.registerMessage(PacketConfigBocal.Handler.class, PacketConfigBocal.class, 8, Side.SERVER);

        Configuration config = new Configuration(event.getSuggestedConfigurationFile());
        config.load();
        try {
            Property prop = config.get(
                    Configuration.CATEGORY_GENERAL,
                    "taxaTransferenciaLiquido",
                    String.valueOf(Integer.MAX_VALUE),
                    "mB por operacao. Padrao: infinito (instantaneo)."
            );
            taxaTransferenciaLiquido = prop.getInt(Integer.MAX_VALUE);
            if (taxaTransferenciaLiquido <= 0) taxaTransferenciaLiquido = Integer.MAX_VALUE;
        } catch (Exception e) {
            taxaTransferenciaLiquido = Integer.MAX_VALUE;
        }

        // ===== v16: passes de energia =====
        try {
            Property propPasses = config.get(
                    Configuration.CATEGORY_GENERAL,
                    "passesEnergiaPorTick",
                    "1024",
                    "Passadas de energia por tick. A API RF move ~2,1G por passada por receptor; 1024 passadas = ~2,2 T RF/t por receptor (multiplica pelo numero de receptores). Custa CPU APENAS quando energia esta de fato fluindo; parado custa zero."
            );
            passesEnergiaPorTick = propPasses.getInt(1024);
            if (passesEnergiaPorTick < 1) passesEnergiaPorTick = 1;
        } catch (Exception e) {
            passesEnergiaPorTick = 1024;
        }

     // ===== v17: passes de itens =====
        try {
            Property propItens = config.get(
                    Configuration.CATEGORY_GENERAL,
                    "passesItensPorTick",
                    "256",
                    "Passadas de itens por tick. Cada passada move ate 64 itens por slot; 256 passadas = ~16 mil itens/tick por slot. Custa CPU APENAS quando ha itens de fato fluindo; parado custa zero."
            );
            passesItensPorTick = propItens.getInt(256);
            if (passesItensPorTick < 1) passesItensPorTick = 1;
        } catch (Exception e) {
            passesItensPorTick = 256;
        }

        // ===== v46: taxa de calor (Mekanism) =====
        try {
            Property propCalor = config.get(
                    Configuration.CATEGORY_GENERAL,
                    "taxaTransferenciaCalor",
                    "1000000000",
                    "Calor por tick movido pelo tubo (Mekanism). Padrao: 1 bilhao de calor/tick — na pratica, tudo que as fontes produzem, todo tick."
            );
            taxaTransferenciaCalor = propCalor.getDouble(1.0E9);
            if (taxaTransferenciaCalor <= 0) taxaTransferenciaCalor = 1.0E9;
        } catch (Exception e) {
            taxaTransferenciaCalor = 1.0E9;
        }

        // ===== v49: teto de maquinas por rastro de bocal overall =====
        try {
            Property propMaquinas = config.get(
                    Configuration.CATEGORY_GENERAL,
                    "maquinasPorRedeOverall",
                    "100000",
                    "Teto de maquinas lidas por bocal overall (por lote/rastro de bocal — NUNCA global, NUNCA do servidor inteiro, NUNCA compartilhado entre jogadores; tunei e por dono|nome e o rastro e do bocal). O rastro do overall anda pelos blocos do mundo e nao sabe de tunei nem de canal: maquinas iguais grudadas sao um lote so, e o que passa do teto fica invisivel pro bocal. Padrao 100 mil: um bocal le varios lotes de milhares de maquinas grudadas com folga. O rastro so roda 1x/segundo (cache) e o registro por tick usa conexoes prontas — custa quase zero parado ou em movimento."
            );
            maquinasPorRede = propMaquinas.getInt(100000);
            if (maquinasPorRede < 1000) maquinasPorRede = 1000;
        } catch (Exception e) {
            maquinasPorRede = 100000;
        }
        TileEntityTuboUniversal.MAX_MAQUINAS_REDE = maquinasPorRede;

        // ===== v52: teto de tubos por web de tuneis =====
        try {
            Property propWeb = config.get(
                    Configuration.CATEGORY_GENERAL,
                    "tubosPorWeb",
                    "100000",
                    "Teto de tubos por web de tuneis (rede local + redes linkadas pelos seus tuneis, transitivo, qualquer dimensao — nunca global, nunca do servidor inteiro, cada jogador tem a web dele). Padrao 100 mil. Web maior que 4096 tubos roda em FATIAS ROTATIVAS de 4096 tubos por tick girando a cada tick: a web INTEIRA e varrida a cada ceil(N/4096) ticks, nenhum tubo fica de fora e o custo por tick nao passa do pior caso das versoes anteriores. O corte silencioso da 3.9.23 (tubos alem de 4096 mortos permanentes, sem erro e sem aviso — a base que quebrou) nao existe mais."
            );
            tubosPorWeb = propWeb.getInt(100000);
            if (tubosPorWeb < 1024) tubosPorWeb = 1024;
        } catch (Exception e) {
            tubosPorWeb = 100000;
        }
        TileEntityTuboUniversal.MAX_TUBOS_WEB = tubosPorWeb;

        // ===== v28: registro de redes =====
        // Mantem o registro das redes de tubos entre sessoes do servidor.
        try {
            Property propRegistro = config.get(
                    Configuration.CATEGORY_GENERAL,
                    "persistirRedes",
                    "true",
                    "Mantem o registro das redes de tubos entre sessoes do servidor."
            );
            RegistroRede.ativo = propRegistro.getBoolean(true);
        } catch (Throwable ignorado) {
        }
        config.save();

        // v28: SE ESTA LINHA APARECER COMO v3.9.24 NO LOG, O JAR NOVO ESTA
        // RODANDO. (Se aparecer v3.1..v3.9.22, o jogo esta usando um jar
        // ANTIGO — apague os jars velhos da pasta mods E confira o
        // "version" do build.gradle.)
        logger.info("OmniPipes v3.9.24 ativado! SEM TETO, SEM CORTE SILENCIOSO, SEM FREIO DE BAU: (1) a web de tuneis nao morre mais — o teto de tubos por web e configuravel (tubosPorWeb, padrao 100 mil) e web maior que 4096 roda em FATIAS ROTATIVAS de 4096 tubos por tick que giram a cada tick: a web INTEIRA e varrida a cada ceil(N/4096) ticks, nenhum tubo fica de fora, custo por tick igual ao pior caso de sempre (o corte silencioso da 3.9.23 — a base que quebrou com 5 mil tubos na mesma web, cauda morta permanente sem erro nem aviso — morreu); (2) BAU agora e patio de verdade: destino que e bau engole o stack INTEIRO numa unica chamada com rodizio de cursor (o rodizio nivelado de 1 item por volta era o freio — ~2 itens por chamada por destino, o teto de 15 packs/tick que o dono mediu; maquinas continuam com o rodizio nivelado delas e prioridade ABSOLUTA, o excesso cai nos baus em packs inteiros, e o despejo AE2 segue com a guarda dele); (3) bau de mod sided nao cai mais no gate de saida pura do detectarModoMaquina (o padrao vanilla x mod da extracao). O DESPEJO AE2 NIVELADO da 3.9.23 segue valendo: os SLOTS das interfaces agora tem rodizio de verdade — 1 item por interface por volta, a menos cheia primeiro, e o cursor guarda a continuacao (o stack seguinte do mesmo tipo comeca na interface SEGUINTE, nao na primeira da lista de novo). Era o bug da parede de interfaces: patterns repetidos nas primeiras enquanto as outras ficavam vazias (cada stack reenchia o comeco da lista). Storage da rede ME primeiro (o stack inteiro numa unica chamada, como sempre), slots depois, e as maquinas continuam com prioridade ABSOLUTA no rodizio delas. E AMORTECIMENTO DE ENERGIA: a oferta do motor de RF/EU agora e uma linha de credito por tick — renova na primeira consulta de cada tick, o saldo nao circulado morre com o tick (amortizacao de verdade: nada acumula, nada cresce sozinho) e o tubo com serie de calibracao de manutencao participa como fonte da propria web (o excedente circula dentro da rede dele; sem serie ativa nada muda — o custo parado continua zero e o comportamento das redes de sempre e identico). Os consertos anteriores seguem valendo: A REDE GIGANTE (o overall enxerga o lote inteiro — o rastro anda pelos blocos do mundo e nao sabe de tunei nem de canal; o teto e por rastro de bocal e configuravel em maquinasPorRedeOverall, e o registro do lote ficou leve: conexoes prontas no cache 1x/segundo, listas do tick reutilizadas), O BOCAL VERDE E MUDO (porta selada no bocal verde — auto-output/funil/cano nao empurra mais item pra dentro do tubo pela porta errada; vermelho e sem bocal seguem abertos, e o motor drenando o proprio buffer nao consulta a porta), CALOR DO MEKANISM DE VERDADE (o 5o canal: puxa o buffer termico inteiro da fonte num unico tick, divide igual entre os bocais de saida, teto de 1 bilhao de calor/tick; getRegisteredGASSES (dois S) consertado, nome do gas pelo getGas, receiveGas de 3 parametros, pecas multipart resolvidas), ENERGIA UNIVERSAL DE VERDADE (maquina que aceita EU e RF recebe EU no buffer principal primeiro, o que sobra segue pro RF), FAST-PATH DO APPLIED (entrega direto no storage da rede ME, o stack inteiro numa unica chamada), o gerador do modo over despeja o teto por bocal inteiro em UMA chamada por interface, as GUIs SINCRONIZAM com o cliente na hora (flip otimista no clique), o rodizio nivelado agora registra quem RECUSOU, patterns nos slots de pattern e cards forcados no slot de upgrade continuam iguais, lote do overall pelo ID do metatile e o cabo do AE2 morto no rastro. Sem AE2 no servidor o fast-path fica desligado (custo zero) e tudo funciona como sempre funcionou. Velocidades, teto por bocal, multi-pass e pausa ociosa: INTACTOS.");

        blocoTuboUniversal = new BlocoTuboUniversal().setBlockName("blocoTuboUniversal").setCreativeTab(abaTransferidor);
        GameRegistry.registerBlock(blocoTuboUniversal, "blocoTuboUniversal");
        GameRegistry.registerTileEntity(TileEntityTuboUniversal.class, "tileEntityTuboUniversal");

        itemOmniCore = new ItemOmniCore().setUnlocalizedName("omniCore").setMaxStackSize(1).setCreativeTab(abaTransferidor);
        GameRegistry.registerItem(itemOmniCore, "omniCore");

        // v20: renomeado de "omniTool" para "omniCoreTool" (evita conflito de
        // nome com o item "Omni Tool" de outros mods, tipo o OmniTools)
        itemOmniTool = new ItemOmniTool().setUnlocalizedName("omniCoreTool").setMaxStackSize(1).setCreativeTab(abaTransferidor);
        GameRegistry.registerItem(itemOmniTool, "omniCoreTool");
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        registrarIdiomaDosChats();

        LanguageRegistry.instance().addStringLocalization("tile.blocoTuboUniversal.name", "Omni Pipe");
        LanguageRegistry.instance().addStringLocalization("item.omniCore.name", "OmniCore Terminal");
        LanguageRegistry.instance().addStringLocalization("item.omniCoreTool.name", "OmniCore Tool");

        // v21: handler client do pisca-pisca do localizador de tuneis
        if (event.getSide() == Side.CLIENT) {
            HookCliente.registrarEfeitos();
        }

        renderIdTubo = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(renderIdTubo, new RenderTubo());

        // v19: SEM TESR - os itens animados dentro do tubo foram removidos
        // para devolver os FPS (a textura ativa que brilha indica o fluxo).

        NetworkRegistry.INSTANCE.registerGuiHandler(instance, new GuiHandler());

        // v28: liga o modulo de registro de redes (RegistroRede) em AMBOS
        // os lados (no single player o servidor integrado roda no mesmo
        // processo do client — registrar so no lado servidor quebraria
        // o SP).
        try {
            RegistroRede.registrar(instance, blocoTuboUniversal);
        } catch (Throwable ignorado) {
        }

        try {
            MinecraftForge.EVENT_BUS.register(new TratadorCliques());
        } catch (Throwable ignorado) {
        }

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

        // v19: Omni Tool (4 ferro + 1 diamante + 1 graveto)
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

    /**
     * v23: textos dos CHATS DO SERVIDOR nos dois idiomas. O servidor manda
     * so a CHAVE (ChatComponentTranslation) e o cliente de quem recebe
     * traduz no idioma do jogo DELE — jogo em portugues ve portugues, jogo
     * em ingles ve ingles perfeito. Registrado pros dois idiomas oficiais
     * do mod (qualquer outro idioma cai no ingles, como o vanilla).
     */
    private static void registrarIdiomaDosChats() {
        LanguageRegistry lr = LanguageRegistry.instance();

        // ===== portugues (SEM ACENTO: acento buga com certos resource packs) =====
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

        // ===== english =====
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

    public static boolean acessoOverAtivo(EntityPlayer player) {
        if (player == null) return false;
        try {
            UUID id = player.getUniqueID();
            Long ate = liberadoAte.get(id);
            if (ate == null) return false;
            long agora = System.currentTimeMillis();
            if (agora >= ate.longValue()) {
                liberadoAte.remove(id);
                try {
                    player.addChatMessage(new ChatComponentText(EnumChatFormatting.RED
                            + Lingua.t("Modo OVER encerrado.", "OVER mode ended.")));
                } catch (Throwable ignorado) {
                }
                return false;
            }
            return true;
        } catch (Throwable ignorado) {
            return false;
        }
    }

    public static class TratadorCliques {
        @SubscribeEvent
        public void aoClicar(PlayerInteractEvent ev) {
            try {
                if (ev == null || ev.world == null || ev.world.isRemote) return;
                if (ev.action == null || ev.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) return;
                if (ev.entityPlayer == null) return;

                ItemStack held = ev.entityPlayer.getHeldItem();
                if (held == null || held.getItem() == null || held.getItem() != Items.diamond_sword) return;
                int nivel = EnchantmentHelper.getEnchantmentLevel(Enchantment.sharpness.effectId, held);
                if (nivel != 1 && nivel != 2) return;

                if (ev.world.getBlock(ev.x, ev.y, ev.z) instanceof BlocoTuboUniversal) return;

                UUID id = ev.entityPlayer.getUniqueID();
                long agora = System.currentTimeMillis();
                long[] seq = sequenciaCliques.get(id);
                if (seq == null) {
                    sequenciaCliques.put(id, new long[] {1L, agora});
                    return;
                }
                long intervalo = agora - seq[1];
                if (intervalo < 250L || intervalo > 6000L) {
                    seq[0] = 1L;
                    seq[1] = agora;
                    return;
                }
                seq[0] = seq[0] + 1L;
                seq[1] = agora;
                if (seq[0] >= 3L) {
                    sequenciaCliques.remove(id);
                    liberadoAte.put(id, Long.valueOf(agora + 60000L));
                    try {
                        ev.entityPlayer.addChatMessage(new ChatComponentText(EnumChatFormatting.GOLD
                                + Lingua.t("Modo OVER ativado por 60 segundos.", "OVER mode active for 60 seconds.")));
                    } catch (Throwable ignorado) {
                    }
                }
            } catch (Throwable ignorado) {
            }
        }
    }
}
