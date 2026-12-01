// ========== TileEntityTuboUniversal.java (OmniPipe v19) ==========
// v52 (3.9.24): SEM TETO, SEM CORTE, SEM FREIO. (1) A WEB GIGANTE NAO
//   MORRE MAIS: o teto de tubos por web era constante final 4096 com
//   corte SILENCIOSO deterministico — a web era truncada no mesmo ponto
//   a cada remontagem e a cauda (tubos novos, tuneis longe do lider)
//   ficava PERMANENTEMENTE fora do processamento, sem erro e sem aviso:
//   o bug da "base que quebrou" do servidor do dono (5 mil tubos, varios
//   em tuneis, na MESMA web; o amigo com 2 mil estava em web menor e por
//   isso nao quebrou; montagem longe da base = web nova = funcionava).
//   Agora o teto e configuravel (tubosPorWeb, padrao 100 mil) e web
//   maior que FATIA_WEB (4096) roda em FATIAS ROTATIVAS: o lider
//   processa janelas de 4096 tubos que giram a cada tick — a web
//   inteira e varrida a cada ceil(N/4096) ticks (5 mil = 2 ticks; 100
//   mil = 25 ticks), nenhum tubo fica de fora e o custo por tick NAO
//   PASSA do pior caso das versoes anteriores (nao e mais carato, so
//   nao mata mais ninguem). Aviso calmo no chat quando a web fatia.
//   (2) BAU E PATIO: o rodizio nivelado de 1 item por volta (nivel +
//   resgate) movia ~2 itens POR CHAMADA por destino — era o "teto por
//   rede" que o dono mediu (15 packs/tick com 256 passadas de sobra e
//   baU com espaco de sobra; outro cabo separado puxava MAIS 960).
//   Agora: destino que e BAU engole o STACK INTEIRO numa unica chamada
//   (o inserirEmUmDestino espalha por varios slots sozinho), com
//   rodizio de cursor por bau e volta por stack. Rede so de baus: o
//   rodizio nivelado nem roda. Maquina na rede: rodizio nivelado DELA
//   intacto com prioridade ABSOLUTA (baus nao "competem" mais por nivel
//   com fornalha — bau tambem nao segurava item na forca) e o EXCESSO
//   da rodada cai nos baus em packs inteiros ANTES de voltar pra fonte;
//   o despejo AE2 segue com a guarda dele de sempre. (3) BAU DE MOD
//   SIDED NAO E MAQUINA: o detectarModoMaquina engolia bau de mod com
//   slot restrito no gate de "saida pura" e travava a extracao dele (o
//   padrao "baU de mod nao puxa, vanilla puxa"). Bau = armazem: extrai
//   de qualquer slot que algum lado deixar extrair.
// v19: TUNEIS POR JOGADOR COM NOME (letras!), rede "web" de tuneis que
//   conserta o bug de 3+ tubos ativos parando a transferencia entre
//   dimensoes (fantasmas no registro nao elegem mais lider morto),
//   FILTRO DE LIQUIDOS E GASES por tubo, PRIORIDADE agora tambem em
//   fluidos/gases/RF/EU (cascata igual EnderIO, round-robin dentro da
//   mesma prioridade), GAS do Mekanism puxa/empurra de QUALQUER lado
//   (fallback de lado - era isso que fazia so "alguns gases" fluirem),
//   RETENCAO so em MAQUINAS/fornalhas (baus drenam TUDO, v23),
//   OMNI TOOL (travar bocais/lados),
//   e o FX virou 1 textura ativa que brilha (sem animacao = sem perda
//   de FPS; o TESR de itens foi removido junto).
// VELOCIDADE: 1024 passadas de energia/tick, 256 de itens/tick e fluido
//   infinito por operacao CONTINUAM EXATAMENTE IGUAIS (propositalmente
//   insanos - o mod e pra ser quebrado mesmo).
// v25 (3.9): PERFORMANCE DO SERVIDOR. (1) eleicao de master era O(N^2)
//   (cada tubo refazia o BFS da rede inteira a cada 20t) - agora pergunta
//   ao vizinho e so faz BFS se ninguem souber. (2) o BFS da rede rodava
//   TODO TICK no master - agora tem cache que so refaz quando a topologia
//   muda. (3) coletores RF/EU usavam List.contains O(n^2) por tick -
//   agora set de identidade O(1). (4) FX com fluxo intermitente
//   flip-flopava a sincronizacao a cada tick (chuva de pacotes pra rede
//   toda) - agora o brilho segura o decaimento e a sincronizacao tem
//   intervalo minimo.
// v27 (3.9.2): eleicao de master A PROVA DE DEADLOCK (rede de 3+ tubos
//   morta apos areas descarregarem/recarregarem) + GUI de volta abrindo
//   SO no bocal (reversao do sneak-no-centro da v22).
// v28 (3.9.3): registro de redes (classe RegistroRede): o TileEntity
//   avisa o registro quando o cache da rede e refeito e quando um tubo
//   quebra, tudo embrulhado em try/catch (o registro nunca derruba o
//   mod). v29 (3.9.4): ajustes internos do registro; config
//   "persistirRedes" no arquivo de config.
// v40 (3.9.13): BUFFER DE ENTRADA. O tubo implementa IInventory (era o
//   filtro da GUI) e aceitava EMPURRAO de qualquer maquina: o ME
//   Interface do AE2, ao executar um padrao, EMPURRA os ingredientes pro
//   tile vizinho — que era o tubo — e os itens caiam DENTRO do array do
//   filtro (54 slots de 1 item) e ficavam presos pra sempre (o motor so
//   processa inventarios VIZINHOS; o inventario do proprio tubo nao era
//   fonte de nada). Agora: filtro SELADO (so a GUI mexe, pelo SlotFiltro)
//   + buffer de entrada (slots 54..62) que a rede drena como fonte.
//   Craft do ME Interface flui: interface empurra -> buffer -> rede ->
//   maquina/bau do bocal de saida.
// v46 (3.9.19): O 5o CANAL — CALOR (Mekanism) + OS GASES DO MEKANISM DE
//   VERDADE. (1) CALOR: o tubo agora conversa com a API de calor do
//   Mekanism 1.7.10 (mekanism.api.IHeatTransfer — Heat Generator,
//   Thermodynamic Conductors, Boiler, Fuel Heater...) por reflexao, no
//   mesmo padrao do gas: puxa o buffer termico inteiro da fonte (a
//   condutividade do tubo e de supercondutor — o inverso e ~0,000001, a
//   fonte entrega TUDO num tick so, a mesma formula do HeatUtils do
//   Mekanism) e divide IGUAL entre todos os destinos (calor nao tem
//   "cheio": o Mekanism empurra a mesma fatia pra cada vizinho — dividir
//   igual e a unica conta que nao deixa ninguem a seco). Sem filtro (nao
//   existe "tipo" de calor), com toggle proprio na GUI de configuracoes,
//   prioridade de bocal, canais, overall e stats (Calor/t na GUI do
//   OmniCore e no WAILA). (2) GASES: a lista da GUI vinha VAZIA desde a
//   v21 — o reflexao chamava getRegisteredGases (um S) e o metodo do
//   Mekanism 1.7.10 (original E Community Edition) e getRegisteredGASSES
//   (dois S, grafia do proprio Mekanism) — NoSuchMethodException
//   silenciosa = zero gases na lista. E o nome do gas do GasStack vinha
//   null: o codigo procurava um campo publico "gas" que nao existe (no
//   1.7.10 o campo e PRIVADO "type" e o acesso e pelo metodo getGas()).
//   (3) MULTIPART: tubo pressurizado e condutor termodinamico do Mekanism
//   sao PECAS dentro de um tile multipart — o getTileEntity devolve o
//   CONTAINER, e o container nao implementa IGasHandler/IHeatTransfer. O
//   resolvedor generico (jPartList/partList do ForgeMultipart) acha as
//   pecas de dentro, cacheado por classe — agora o tubo conversa tambem
//   com a rede de tubos/condutores do Mekanism encostada nele.
// v45 (3.9.18): ENERGIA UNIVERSAL DE VERDADE + FAST-PATH DO APPLIED.
//   (1) Maquina que aceita EU e RF ao mesmo tempo (Industrial Upgrade e
//   afins: buffer EU + buffer RF) ficava SEM energia no buffer principal —
//   o coletor de sinks EU pulava qualquer tile que tambem implementasse a
//   API de RF (IEnergyReceiver/IEnergyProvider), e a maquina do IU
//   implementa AS DUAS. Agora quem e IEnergySink recebe EU, ponto (a
//   injeção usa a DIRECAO REAL do contato, com segunda chance no formato
//   antigo se a maquina recusar a direção); o EU roda ANTES do RF (o
//   buffer principal das maquinas enche primeiro, e a oferta que sobrar
//   das fontes segue pro caminho RF como sempre); o caminho RF continua
//   valendo pros tiles CoFH puros e pro buffer RF das maquinas mistas.
//   (2) Entrega em interface do AE2 entra DIRETO no storage da rede ME
//   (reflexao resolvida UMA vez, padrao do gas do Mekanism; a MESMA
//   chamada que a interface usa pra drenar os proprios slots) — o stack
//   inteiro numa unica chamada, sem os 9 slots de 64 no caminho. As
//   interfaces NAO entram no rodizio das maquinas (rede ME aceita tudo,
//   "nivel" nao faz sentido; e uma interface na conta do minimo
//   prenderia o nivel em 0 de novo) — elas recebem O QUE SOBRA das
//   maquinas, na mesma cascata de prioridade de sempre. O gerador do
//   modo over despeja o teto inteiro em UMA chamada por interface (antes
//   eram milhares de lotes de 64 batendo nos slots — era esse o peso com
//   varios tubos e varias interfaces; o lote de 64 continua valendo pro
//   destino que nao e AE2, exatamente igual, e o despejo que nao couber
//   na rede ME cai no caminho de slots de sempre).
// v41 (3.9.14): PATTERNS E CARDS NO SLOT CERTO, FORCADO. (1) Pattern
//   codificado do AE2 (item que implementa ICraftingPatternItem COM
//   receita dentro — o ItemEncodedPattern de verdade; pattern EM BRANCO
//   nao tem receita e e item comum) agora entra nos SLOTS DE PATTERN da
//   interface: o inventario de patterns NAO aparece no IInventory do
//   tile (que so expoe os 9 slots de storage — por isso funil/tubo/cano
//   nenhum alcancava); e pego por getInventoryByName("patterns") e o
//   pattern entra FORCADO, 1 por slot vazio LIBERADO (9 de fabrica + 9
//   por card de capacidade). Interface cheia = recusado (pattern NUNCA
//   desce pro storage); destino sem slots de pattern (bau) segue o fluxo
//   normal de armazenamento. (2) Card de upgrade entra FORCADO no slot
//   de upgrade de qualquer maquina: o "metodo da paz" (isItemValidForSlot
//   do inventario de upgrade) consulta o registro Upgrades do AE2 — e no
//   servidor dedicado do pacote do teu amigo o acelerador NAO esta
//   registrado la (por isso entrava no singleplayer e era recusado no
//   servidor). Agora slot de upgrade VAZIO = entra, ponto (1 por slot,
//   como a GUI coloca). A busca do inventario de upgrade ganhou 2 fontes:
//   getInventoryByName("upgrades") (a interface do AE2 guarda os upgrades
//   DENTRO da duality dela — o campo nao esta na classe do tile) e o
//   casamento pelo TIPO do campo (DefinitionUpgradeInventory e irmas),
//   alem do nome upgrade/acceleration/cards de sempre.
package com.zenyatus.tuborapido;

import cofh.api.energy.IEnergyProvider;
import cofh.api.energy.IEnergyReceiver;
import ic2.api.energy.EnergyNet;
import ic2.api.energy.tile.IEnergySink;
import ic2.api.energy.tile.IEnergySource;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.inventory.InventoryLargeChest;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

public class TileEntityTuboUniversal extends TileEntity implements IFluidHandler, IEnergyReceiver, IEnergyProvider, IInventory, ISidedInventory {

    public ModoConexao[] modos = new ModoConexao[6];
    // v44: publico como os outros 3 toggles — a GUI de configuracoes faz o
    // flip otimista no cliente (o servidor continua sendo a verdade: o
    // pacote de sincronizacao do markBlockForUpdate chega logo depois e
    // sobrescreve com o estado de verdade).
    public boolean energiaLigada = true;

    public long rfTransferidoTick = 0;
    public long euTransferidoTick = 0;
    public long jTransferidoTick = 0;      // v15: energia de origem Mekanism (J)
    public int gasTransferidoTick = 0;     // v15
    public long itensTransferidoTick = 0;
    public FluidStack ultimoFluido = null;

    public boolean filtroModoWhitelist = true;
    /** v15: BITMASK de canais por bocal (bit N = canal N; 0 = neutro/todos). */
    public int[] canais = new int[6];
    /** v15: prioridade do bocal de SAIDA (maior = recebe primeiro). */
    public int[] prioridade = new int[6];
    /** v15: itens que a FONTE sempre retem por slot (0 = sem retencao). */
    public int[] retencao = new int[6];

    // ===== v19: TUNEL POR JOGADOR E COM NOME =====
    /** Nome do tunel deste tubo ("" = sem tunel). Aceita letras. */
    public String tunnelNome = "";
    /** UUID do dono do tunel ("" = publico, de mundos antigos). */
    public String tunnelDono = "";
    /** Nome de exibicao do dono (pra WAILA/GUI). */
    public String tunnelDonoNome = "";
    private boolean registradoTunnel = false;

    // ===== v19: OMNI TOOL =====
    /** Lados desligados pela Omni Tool (bocal removido / tubos desgrudados). */
    public boolean[] ladoDesativado = new boolean[6];

    // ===== v21: FILTRO DE LIQUIDOS E GASES (por tubo, listas SEPARADAS) =====
    // Igual ao filtro de itens: a whitelist e a blacklist sao listas
    // DIFERENTES. O botao da GUI so troca qual delas aparece; um fluido/gas
    // nunca fica nas duas ao mesmo tempo (marcar numa tira da outra).
    public final Set<String> filtroFluidosWhite = new LinkedHashSet<String>();
    public final Set<String> filtroFluidosBlack = new LinkedHashSet<String>();
    /** Modo atual do filtro de fluidos (true = GUI mostra/usa a whitelist). */
    public boolean filtroFluidosWhitelist = true;
    public final Set<String> filtroGasesWhite = new LinkedHashSet<String>();
    public final Set<String> filtroGasesBlack = new LinkedHashSet<String>();
    /** Modo atual do filtro de gases (true = GUI mostra/usa a whitelist). */
    public boolean filtroGasesWhitelist = true;

    public boolean transferenciaItensLigada = true;
    public boolean transferenciaFluidosLigada = true;
    /** v21: gases ganharam toggle proprio (antes iam junto com liquidos). */
    public boolean transferenciaGasesLigada = true;
    /** v46: calor (Mekanism) — o 5o canal, com toggle proprio igual aos outros. */
    public boolean transferenciaCalorLigada = true;
    /** v46: calor movido neste tick (stats da GUI/WAILA). */
    public double calorTransferidoTick = 0;
    /**
     * v46: calor em transito — a sobra do despejo que nao achou destino
     * neste tick espera o proximo (capado na taxa, nunca cresce sem limite).
     */
    private double bufferCalor = 0;

    public boolean fxItens = false;
    public boolean fxFluido = false;
    public boolean fxEnergia = false;
    public ItemStack itemDemo = null;      // v15: ultimo item que passou (pro historico)

    public static final int MAX_RF_TRANSFER = Integer.MAX_VALUE;
    public static final double RF_POR_EU = 4.0;
    /**
     * v30: teto de maquinas por rede OVERALL. Era 512, virou 10000. v49: o
     * dono montou 10 lotes de 2000 (20000 maquinas) — e maquina alem do teto
     * era INVISIVEL pro bocal: sem item, sem energia, do nada, exatamente o
     * "nao esta puxando de todas" que ele viu. O detalhe que engana: o rastro
     * do overall anda pelos BLOCOS do mundo (maquina igual grudada em
     * maquina igual) — ele NAO sabe de tunei nem de canal: lotes que se
     * encostam sao UM lote so pro rastro, e o que passa do teto nao e lido.
     * O teto agora e 100000 por rastro de bocal (config maquinasPorRede
     * no arquivo de configuracao). PRIVACIDADE INTACTA: o teto e por rastro
     * (por bocal, por lote) — nunca global, nunca do servidor inteiro, nunca
     * compartilhado entre jogadores (tunei e "dono|nome", rastro e do
     * bocal). O BFS so roda quando o cache expira (1x/segundo) e o
     * registro por tick de um lote gigante virou cache de conexoes
     * (conectoras) — dezenas de milhares de maquinas sem chuva de GC.
     */
    public static int MAX_MAQUINAS_REDE = 100000;
    /**
     * v52: teto de tubos por web de tuneis — agora CONFIGURAVEL
     * (tubosPorWeb no arquivo de config, padrao 100 mil). Era uma
     * constante final de 4096 com corte SILENCIOSO e deterministico:
     * a web era truncada no mesmo ponto a cada remontagem e a cauda
     * (tubos novos, tuneis longe do lider) ficava PERMANENTEMENTE fora
     * do processamento — o bug da "base que quebrou" do servidor do
     * dono (5 mil tubos na mesma web). Com o teto alto o corte nao
     * morde ninguem; e o custo por tick continua limitado ao pior caso
     * de sempre pelas FATIAS ROTATIVAS (FATIA_WEB abaixo): web maior
     * que a fatia roda em janelas que giram — ninguem fica de fora.
     */
    public static int MAX_TUBOS_WEB = 100000;
    /**
     * v52: tamanho da fatia rotativa — o numero de tubos que o lider
     * processa POR TICK quando a web passa disso (e o pior caso de
     * custo por tick de TODAS as versoes anteriores: a 3.9.23
     * processava no maximo 4096 e matava o resto; a v52 processa 4096
     * POR TICK GIRANDO — a web inteira e varrida a cada
     * ceil(tamanho/4096) ticks, sem morte e sem custo novo).
     */
    private static final int FATIA_WEB = 4096;
    /** v52: cursor da fatia atual (campo do LIDER da web, transiente). */
    private int cursorFatiaWeb = 0;
    /** v52: throttle do aviso de fatiamento (1 aviso por 5 min, global). */
    private static long ultimoAvisoFatiaTempo = 0L;
    /** v21: faixa da prioridade por bocal (digitavel na GUI do filtro). */
    public static final int PRIORIDADE_MAX = 1000;
    /** v21: faixa da retencao ("reserva") por bocal, itens por slot. */
    public static final int RETENCAO_MAX = 64;
    private static final long REDE_REFRESH_TICKS = 20L;
    private static final long REELEICAO_MASTER_TICKS = 20L;
    private static final int FX_DECAY_TICKS = 20;
    /** v26: ticks sem NADA se mover (item/fluido/gas/energia) antes da rede
     *  entrar em PAUSA OCIOSA (varredura completa 2x/s em vez de 20x/s). */
    private static final int OCIOSO_APOS_TICKS = 20;
    /** v26: intervalo da varredura leve com a rede em pausa (10t = 2x/s). */
    private static final int OCIOSO_INTERVALO_TICKS = 10;
    private static final int[] CICLO_RETENCAO = {0, 8, 16, 32, 64};

    private ItemStack[] filtroWhitelist = new ItemStack[54];
    private ItemStack[] filtroBlacklist = new ItemStack[54];

    /** v40: BUFFER DE ENTRADA (9 slots) — por onde entra item EMPURRADO
     * pro tubo de fora (ME Interface do AE2 executando padrao de craft,
     * funil, auto-output de maquina, qualquer cano que empurra). Sao a
     * unica faixa do IInventory aberta pra automacao (slots 54..62); o
     * filtro (0..53) virou terreno fechado. A rede drena o buffer como
     * se fosse uma fonte: mesmo motor, mesmo rodizio dos destinos. */
    public ItemStack[] bufferEntrada = new ItemStack[9];
    public static final int SLOTS_FILTRO = 54;
    public static final int SLOTS_BUFFER = 9;

    private boolean filtroWhitelistIsEmpty = true;
    private boolean filtroBlacklistIsEmpty = true;

    /**
     * v30: cursor do robin-round de itens — posicao da PROXIMA maquina a
     * ser servida. Anda 1 posicao POR MAQUINA SERVIDA, na hora (a cada
     * stack movido — nao "+1 por tick" como antes): 20 packs de 64 itens
     * = 1280 MAQUINAS com 1 cada, e a proxima leva continua exatamente de
     * onde parou. Ninguem recebe o 2o item antes de a ultima maquina da
     * fila receber o 1o.
     */
    private int roundRobinIndexItens = 0;
    /**
     * v51: cursor do despejo de SLOTS das interfaces AE2 (a segunda fase do
     * despejo direto — ver inserirNosDestinos). O mesmo contrato do cursor
     * das maquinas: o stack seguinte do mesmo tipo continua na interface
     * SEGUINTE, em vez de todo stack comecar na primeira interface da lista
     * de novo (era o bug da parede de 112 interfaces: o 1o pattern enchia a
     * interface 0, o stack seguinte enchia a 0 DE NOVO — 2 patterns numa,
     * 110 vazias; a ordem da lista nunca mudava e ninguem espalhava nada).
     */
    private int cursorSlotsAE2 = 0;
    /**
     * v31: de que TIPO de item e a continuacao guardada em
     * roundRobinIndexItens. O cursor so vale pra CONTINUAR a rodada do
     * MESMO tipo (o stack seguinte do mesmo bau segue na maquina seguinte,
     * sem re-sonda-la): stack de OUTRO tipo = rodada NOVA = comeca na
     * maquina mais perto do bocal. Era o bug da fileira de 32 maquinas
     * (a rodada comecava no MEIO da lista por causa de um cursor velho de
     * outro fluxo, e as vazias sobravam NO MEIO em vez de sobrarem as
     * mais longe do bocal).
     */
    private ItemStack cursorTipoItem = null;
    /**
     * v30: dica de nivel para o robin-round consciente do conteudo. O nivel
     * de uma maquina = quantos itens DAQUELE TIPO ela ja guarda (compressa
     * nao conta como redstone). A dica e o nivel da rodada anterior do
     * MESMO item: sem ela, a maquina logo a frente do cursor (que pode ser
     * das mais cheias) viraria "a menos cheia" e seria servida de novo.
     */
    private int nivelHintItens = -1;
    private ItemStack nivelHintItem = null;
    private int roundRobinIndexRF = 0;
    private int roundRobinIndexEU = 0;
    private int roundRobinIndexFluidos = 0;
    private int roundRobinIndexGases = 0;
    private int roundRobinIndexCalor = 0;

    private int fxTicksRestantes = 0;
    private int fxMaskSync = 0;
    private boolean gasFluiuTick = false;

    private static UUID ultimoJogadorAvisado = null;
    private static long ultimoAvisoTempo = 0;

    private TileEntityTuboUniversal masterCache = null;
    private long proximaReeleicaoMaster = 0L;
    /**
     * v27: geracao da topologia em que ESTA eleicao foi feita. Eleicoes de
     * geracao velha (feitas antes de um tubo entrar/sair/um chunk carregar)
     * sao rejeitadas — e isso que impede um master ERRADO ficar travado na
     * rede pra sempre (o deadlock que matava itens/fluidos em redes de
     * 3+ tubos: o master errado esperava o lider da web processar, o lider
     * esperava o master errado... e ninguem processava nada).
     */
    private long geracaoEleicao = -1L;

    // ===== v19: cache da WEB de tuneis (rede local + redes linkadas) =====
    private ArrayList<TileEntityTuboUniversal> webCache = null;
    private TileEntityTuboUniversal liderWebCache = null;
    private long proximaReconstrucaoWeb = 0L;

    private final IdentityHashMap<TileEntity, CacheRedeMaquinas> cachesRedePorContato = new IdentityHashMap<TileEntity, CacheRedeMaquinas>();
    /** v42: cache da rede do overall de ITENS — o LOTE de maquinas DO MESMO
     * TIPO do contato (separado do cache aberto, que energia/fluidos/gases
     * continuam usando do mesmo jeito de sempre). */
    private final IdentityHashMap<TileEntity, CacheRedeMaquinas> cachesRedeDeMesmoTipo = new IdentityHashMap<TileEntity, CacheRedeMaquinas>();
    private final IdentityHashMap<TileEntity, IInventory> cacheResolucaoInventarios = new IdentityHashMap<TileEntity, IInventory>();
    private final IdentityHashMap<IInventory, Boolean> cacheModoMaquina = new IdentityHashMap<IInventory, Boolean>();

    // ===== v25: cache da rede local (o BFS por tick no master era caro;
    // refaz so quando a topologia muda OU a cada 600t de seguranca) =====
    private static long geracaoTopologiaRede = 0L;
    private long geracaoRedeCache = -1L;
    private long expiraRedeCache = 0L;
    private ArrayList<TileEntityTuboUniversal> redeCache = null;
    /** v25: ultima mascara de FX nao-zero (segura o brilho no decaimento). */
    private int fxMaskAtivo = 0;
    /** v25: intervalo minimo entre sincronizacoes de FX (anti chuva de pacotes). */
    private long ultimoSyncFx = -1000L;
    /** v26: ticks de ociosidade da web liderada por este tubo (pausa ociosa). */
    private int ticksOcioso = 0;
    /**
     * v26: baus tocados no tick — o markDirty deles e entregue EM LOTE no
     * fim da rodada de itens (1 aviso por bau por tick). Antes cada SLOT
     * movido avisava o bau na hora: com 256 passadas o Iron Chest
     * reordenava o bau inteiro e o AE2 recalculava os cabos de novo a
     * CADA slot — centenas de vezes por tick. Agora: 1 vez por tick, com
     * o estado final. O que e salvo no mundo fica identico.
     */
    private final Set<IInventory> inventariosAvisar = Collections.newSetFromMap(new IdentityHashMap<IInventory, Boolean>());

    private final ArrayList<ConexaoInventario> bocaisOver = new ArrayList<ConexaoInventario>(2);

    /**
     * v49: as listas do tick do motor de itens, REUTILIZADAS (clear por
     * tick) — num lote gigante o array de fontes tinha dezenas de milhares
     * de posicoes e NASCIA DE NOVO todo tick (so de lixo de GC, antes de
     * mover 1 item). Clear mantem a capacidade alocada: depois de esquentar,
     * o tick nao aloca mais nada nisso. So o lider da web escreve nelas,
     * tudo dentro do mesmo tick (o mesmo contrato da fila de avisos).
     */
    private final ArrayList<ConexaoInventario> fontesTick = new ArrayList<ConexaoInventario>();
    private final ArrayList<ConexaoInventario> destinosTick = new ArrayList<ConexaoInventario>();
    private final ArrayList<List<ConexaoInventario>> destinosPorFonteTick = new ArrayList<List<ConexaoInventario>>();
    private final ArrayList<List<ItemStack>> saturadosPorFonteTick = new ArrayList<List<ItemStack>>();

    // ============================================================
    // v50: AMORTECIMENTO DE ENERGIA (linha de credito por tick)
    // ============================================================
    /**
     * v50/v51: serie de calibracao ativa neste tubo (0 = nenhuma; 1..6 = o
     * lado sondado). E estado de MANUTENCAO, nao de gameplay: nasce da
     * sondagem da ferramenta no bocal de entrada com o cadeado de
     * manutencao liberado (ver alternarSerieCalibracao), persiste no NBT
     * ("SerieCalib") pra sobreviver ao reload e so define DE ONDE a linha
     * de credito abaixo drena — os canais daquele lado seguem valendo pra
     * rotear.
     */
    private int serieCalibracao = 0;
    /**
     * v50: saldo da linha de credito do tick. Renova 1x/tick (lazy, na
     * primeira consulta do tick) e o que nao circulou MORRE com o tick —
     * amortizacao de verdade: media, nunca saldo acumulado. Rede parada
     * nao consulta nada (custo zero).
     */
    private long creditoEnergiaTick = 0L;
    /** v50: tick da ultima renovacao da linha (lazy). */
    private long tickDoCredito = -1L;
    /** v50: fatores de amortizacao da linha (padrao do projetista). */
    private static final long FATOR_AMORT_A = 4096L;
    private static final long FATOR_AMORT_B = 244140625L;

    private static final IdentityHashMap<Class<?>, Boolean> cacheMekanism = new IdentityHashMap<Class<?>, Boolean>();

    // ============================================================
    // GASES (Mekanism) VIA REFLECTION
    // ============================================================
    private static boolean gasApiResolvida = false;
    private static boolean gasApiOk = false;
    private static Class<?> classeGasHandler = null;
    private static final IdentityHashMap<Class<?>, CacheMetodosGas> cacheMetodosGas = new IdentityHashMap<Class<?>, CacheMetodosGas>();

    private static class CacheMetodosGas {
        Method mDraw;
        Method mReceive;
        /** v46: true = receiveGas(side, GasStack, boolean doTransfer) — assinatura atual do Mekanism 1.7.10. */
        boolean receiveComBool;
        Field fAmount;
        /** v46: GasStack.getGas() — no 1.7.10 o campo "type" e PRIVADO, o acesso e pelo metodo. */
        Method mGetGasStack;
        Field fGas;
        Method mGasName;
        boolean valido;
    }

    private static boolean gasApiDisponivel() {
        if (gasApiResolvida) return gasApiOk;
        gasApiResolvida = true;
        try {
            classeGasHandler = Class.forName("mekanism.api.gas.IGasHandler");
            gasApiOk = true;
        } catch (Throwable t) {
            gasApiOk = false;
        }
        return gasApiOk;
    }

    private static boolean ehGasHandler(TileEntity te) {
        if (te == null || te.isInvalid()) return false;
        if (!gasApiDisponivel()) return false;
        try {
            return classeGasHandler.isInstance(te);
        } catch (Throwable t) {
            return false;
        }
    }

    private static CacheMetodosGas cacheGas(Class<?> c) {
        CacheMetodosGas mc = cacheMetodosGas.get(c);
        if (mc != null) return mc;
        mc = new CacheMetodosGas();
        try {
            Method[] metodos = c.getMethods();
            for (int i = 0; i < metodos.length; i++) {
                Method m = metodos[i];
                Class<?>[] ps = m.getParameterTypes();
                if (m.getName().equals("drawGas") && ps.length == 3
                        && ps[0] == ForgeDirection.class && ps[1] == int.class && ps[2] == boolean.class) {
                    mc.mDraw = m;
                }
                // v46: receiveGas DE 3 PARAMETROS (side, GasStack, doTransfer)
                // e a assinatura ATUAL do Mekanism 1.7.10 (original e CE) —
                // chamamos com doTransfer=TRUE. A de 2 (deprecated nos builds
                // atuais, unica nos bem antigos) continua como fallback.
                if (m.getName().equals("receiveGas") && ps.length == 3
                        && ps[0] == ForgeDirection.class && ps[2] == boolean.class) {
                    mc.mReceive = m;
                    mc.receiveComBool = true;
                }
                if (m.getName().equals("receiveGas") && ps.length == 2 && ps[0] == ForgeDirection.class
                        && mc.mReceive == null) {
                    mc.mReceive = m;
                    mc.receiveComBool = false;
                }
            }
            mc.valido = (mc.mDraw != null && mc.mReceive != null);
            if (mc.valido) {
                Class<?> classeGasStack = mc.mDraw.getReturnType();
                try {
                    mc.fAmount = classeGasStack.getField("amount");
                } catch (Throwable t) {
                    mc.fAmount = null;
                }
                if (mc.fAmount == null) mc.valido = false;
                // v46: o gas do GasStack. No Mekanism 1.7.10 (original E
                // Community Edition) o campo e PRIVADO ("type") e o acesso
                // e pelo METODO getGas(). O campo publico "gas" da era v8
                // continua como fallback dos builds raros que ainda tem.
                try {
                    mc.mGetGasStack = classeGasStack.getMethod("getGas");
                } catch (Throwable t) {
                    mc.mGetGasStack = null;
                }
                if (mc.mGetGasStack == null) {
                    try {
                        mc.fGas = classeGasStack.getField("gas");
                    } catch (Throwable t) {
                        mc.fGas = null;
                    }
                }
                if (mc.mGetGasStack != null || mc.fGas != null) {
                    try {
                        Class<?> classeGas = (mc.mGetGasStack != null)
                                ? mc.mGetGasStack.getReturnType() : mc.fGas.getType();
                        mc.mGasName = classeGas.getMethod("getName");
                    } catch (Throwable t) {
                        mc.mGasName = null;
                    }
                }
            }
            mc.mDraw.setAccessible(true);
            mc.mReceive.setAccessible(true);
        } catch (Throwable t) {
            mc.valido = false;
        }
        cacheMetodosGas.put(c, mc);
        return mc;
    }

    /** v19: nome (chave) do gas de um GasStack; null se nao conseguir. */
    private static String nomeDoGas(CacheMetodosGas mc, Object gasStack) {
        try {
            if (mc == null || gasStack == null) return null;
            Object gas = null;
            if (mc.mGetGasStack != null) {
                gas = mc.mGetGasStack.invoke(gasStack);
            } else if (mc.fGas != null) {
                gas = mc.fGas.get(gasStack);
            }
            if (gas == null || mc.mGasName == null) return null;
            Object nome = mc.mGasName.invoke(gas);
            return (nome instanceof String) ? (String) nome : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** v19: todos os gases registrados no Mekanism (nomes ordenados). */
    public static String[] listarNomesGases() {
        if (!gasApiDisponivel()) return new String[0];
        try {
            Class<?> classeReg = Class.forName("mekanism.api.gas.GasRegistry");
            // v46: O BUG DA LISTA VAZIA. O metodo do Mekanism 1.7.10 —
            // original E Community Edition — chama getRegisteredGASSES
            // (DOIS S, grafia do proprio Mekanism). A v21 em diante
            // procurava getRegisteredGases (um S so): NoSuchMethodException
            // silenciosa, lista sempre vazia. Tenta os dois, com o certo
            // primeiro.
            Method mGet = null;
            try {
                mGet = classeReg.getMethod("getRegisteredGasses");
            } catch (Throwable t1) {
                try {
                    mGet = classeReg.getMethod("getRegisteredGases");
                } catch (Throwable t2) {
                    mGet = null;
                }
            }
            if (mGet == null) return new String[0];
            Object resultado = mGet.invoke(null);
            if (!(resultado instanceof List)) return new String[0];
            Class<?> classeGas = Class.forName("mekanism.api.gas.Gas");
            Method mNome = classeGas.getMethod("getName");
            List<?> lista = (List<?>) resultado;
            ArrayList<String> nomes = new ArrayList<String>();
            for (int i = 0; i < lista.size(); i++) {
                Object gas = lista.get(i);
                if (gas == null) continue;
                Object nome = mNome.invoke(gas);
                if (nome instanceof String && !((String) nome).isEmpty()) {
                    nomes.add((String) nome);
                }
            }
            Collections.sort(nomes);
            return nomes.toArray(new String[0]);
        } catch (Throwable t) {
            return new String[0];
        }
    }

    /** v15: deteccao de TE do Mekanism (cache por classe; so p/ rotular J/t). */
    private static boolean ehDoMekanism(TileEntity te) {
        if (te == null) return false;
        Boolean b = cacheMekanism.get(te.getClass());
        if (b != null) return b.booleanValue();
        boolean r = te.getClass().getName().startsWith("mekanism");
        cacheMekanism.put(te.getClass(), Boolean.valueOf(r));
        return r;
    }

    // ============================================================
    // v46: PECAS MULTIPART (tubos pressurizados / condutores termicos)
    // ============================================================
    // No 1.7.10 o tubo pressurizado (gas) e o condutor termodinamico
    // (calor) do Mekanism sao PECAS dentro de um tile multipart do
    // ForgeMultipart (codechicken.multipart.*) — o getTileEntity devolve o
    // CONTAINER, e o container NAO implementa IGasHandler/IHeatTransfer.
    // A peca certa (que implementa a API) esta la DENTRO. Por isso parte
    // dos vizinhos do Mekanism parecia "mudo": ninguem ia buscar a peca.
    // O resolvedor generico acha as pecas pelo metodo de listar
    // (jPartList/partList do ForgeMultipart; partMap de fallback),
    // cacheado por classe — custo por vizinho: 1 lookup de IdentityHashMap.
    private static final IdentityHashMap<Class<?>, Method> cacheMetodoPartes = new IdentityHashMap<Class<?>, Method>();
    private static final IdentityHashMap<Class<?>, Boolean> cacheSemMetodoPartes = new IdentityHashMap<Class<?>, Boolean>();

    /** Metodo de listar pecas do tile multipart (jPartList/partList); null se nao for multipart. */
    private static Method metodoListarPartes(Class<?> c) {
        Method m = cacheMetodoPartes.get(c);
        if (m != null) return m;
        if (cacheSemMetodoPartes.containsKey(c)) return null;
        try {
            Method[] metodos = c.getMethods();
            for (int i = 0; i < metodos.length; i++) {
                Method k = metodos[i];
                String n = k.getName();
                if ((!n.equals("jPartList") && !n.equals("partList")) || k.getParameterTypes().length != 0) continue;
                if (!Iterable.class.isAssignableFrom(k.getReturnType())) continue;
                m = k;
                m.setAccessible(true);
                break;
            }
        } catch (Throwable t) {
            m = null;
        }
        if (m != null) cacheMetodoPartes.put(c, m);
        else cacheSemMetodoPartes.put(c, Boolean.TRUE);
        return m;
    }

    /** v46: as pecas do tile multipart que implementam a interface pedida (gas ou calor). */
    private static void coletarPartesMultipart(TileEntity te, Class<?> iface, List<Object> achados) {
        if (te == null || iface == null || achados == null) return;
        try {
            Method m = metodoListarPartes(te.getClass());
            if (m == null) return;
            Iterable<?> partes = (Iterable<?>) m.invoke(te);
            if (partes == null) return;
            for (Object parte : partes) {
                if (parte != null && iface.isInstance(parte)) achados.add(parte);
            }
        } catch (Throwable t) {
        }
    }

    /** v46: vizinho -> handlers de GAS (o tile direto OU as pecas multipart de dentro). */
    private static void resolverGasHandlers(TileEntity te, List<Object> achados) {
        if (te == null || te.isInvalid()) return;
        if (ehGasHandler(te)) {
            achados.add(te);
            return;
        }
        coletarPartesMultipart(te, classeGasHandler, achados);
    }

    // ============================================================
    // v46: CALOR (Mekanism) VIA REFLECTION — o 5o canal do tubo
    // ============================================================
    // API real do Mekanism 1.7.10 (original e Community Edition):
    //   package mekanism.api;
    //   public interface IHeatTransfer {
    //       double getTemp();                        // temp acima do ambiente (0 = 300K)
    //       double getInverseConductionCoefficient(); // inverso da conducao (menor = conduz melhor)
    //       double getInsulationCoefficient(ForgeDirection side);
    //       void transferHeatTo(double heat);         // POSITIVO ganha calor, NEGATIVO perde
    //       double[] simulateHeat(); double applyTemperatureChange();
    //       boolean canConnectHeat(ForgeDirection side);
    //       IHeatTransfer getAdjacent(ForgeDirection side);
    //   }
    // O HeatUtils do Mekanism empurra calor assim: q = temp / (invCond_fonte
    // + invCond_destino). Com o tubo de inverso ~0 (supercondutor), a fonte
    // entrega o buffer INTEIRO dela num unico tick. E como calor nao tem
    // "cheio" (transferHeatTo aceita qualquer quantidade, a temperatura
    // apenas sobe), o Mekanism divide igual entre os vizinhos — o tubo
    // faz igual: FATIA IGUAL pra cada bocal de saida.
    private static boolean calorApiResolvida = false;
    private static boolean calorApiOk = false;
    private static Class<?> classeHeatTransfer = null;
    private static final IdentityHashMap<Class<?>, CacheMetodosCalor> cacheMetodosCalor = new IdentityHashMap<Class<?>, CacheMetodosCalor>();

    /** Condutividade termica do tubo: SUPERCONDUTOR (inverso quase zero). */
    private static final double INV_COND_CALOR_TUBO = 0.000001;

    private static class CacheMetodosCalor {
        Method mGetTemp;
        Method mInvCond;
        Method mTransfer;
        boolean valido;
    }

    private static boolean calorApiDisponivel() {
        if (calorApiResolvida) return calorApiOk;
        calorApiResolvida = true;
        try {
            classeHeatTransfer = Class.forName("mekanism.api.IHeatTransfer");
            calorApiOk = true;
        } catch (Throwable t) {
            calorApiOk = false;
        }
        return calorApiOk;
    }

    private static boolean ehHeatTransfer(Object o) {
        if (o == null || o instanceof TileEntityTuboUniversal) return false;
        if (!calorApiDisponivel()) return false;
        try {
            return classeHeatTransfer.isInstance(o);
        } catch (Throwable t) {
            return false;
        }
    }

    private static CacheMetodosCalor cacheCalor(Class<?> c) {
        CacheMetodosCalor mc = cacheMetodosCalor.get(c);
        if (mc != null) return mc;
        mc = new CacheMetodosCalor();
        try {
            Method[] metodos = c.getMethods();
            for (int i = 0; i < metodos.length; i++) {
                Method m = metodos[i];
                Class<?>[] ps = m.getParameterTypes();
                if (m.getName().equals("getTemp") && ps.length == 0) {
                    mc.mGetTemp = m;
                } else if (m.getName().equals("getInverseConductionCoefficient") && ps.length == 0) {
                    mc.mInvCond = m;
                } else if (m.getName().equals("transferHeatTo") && ps.length == 1 && ps[0] == double.class) {
                    mc.mTransfer = m;
                }
            }
            mc.valido = (mc.mGetTemp != null && mc.mInvCond != null && mc.mTransfer != null);
            if (mc.valido) {
                mc.mGetTemp.setAccessible(true);
                mc.mInvCond.setAccessible(true);
                mc.mTransfer.setAccessible(true);
            }
        } catch (Throwable t) {
            mc.valido = false;
        }
        cacheMetodosCalor.put(c, mc);
        return mc;
    }

    /** v46: vizinho -> handlers de CALOR (o tile direto OU as pecas multipart de dentro). */
    private static void resolverHeatHandlers(TileEntity te, List<Object> achados) {
        if (te == null || te.isInvalid()) return;
        if (ehHeatTransfer(te)) {
            achados.add(te);
            return;
        }
        coletarPartesMultipart(te, classeHeatTransfer, achados);
    }

    public TileEntityTuboUniversal() {
        for (int i = 0; i < 6; i++) {
            modos[i] = ModoConexao.NENHUM;
        }
    }

    @Override
    public void updateEntity() {
        // v19: CLIENT NAO FAZ MAIS NADA (a cada 6 ticks ele pedia
        // markBlockForUpdate de todo o chunk pra animar o FX - era isso
        // que derrubava o FPS olhando pro tubo ativo. A textura agora so
        // troca padrao<->ativa quando o estado muda de fato).
        if (worldObj.isRemote) return;

        if (this.temTunnel() && !this.registradoTunnel) {
            registrarTunnelAtual();
        }

        TileEntityTuboUniversal master = getMasterCacheado();
        if (master != this) {
            this.rfTransferidoTick = master.rfTransferidoTick;
            this.euTransferidoTick = master.euTransferidoTick;
            this.jTransferidoTick = master.jTransferidoTick;
            this.gasTransferidoTick = master.gasTransferidoTick;
            this.itensTransferidoTick = master.itensTransferidoTick;
            this.ultimoFluido = master.ultimoFluido;
            this.energiaLigada = master.energiaLigada;
            this.calorTransferidoTick = master.calorTransferidoTick;
            // v3.1.1: os caches de rede/inventario dos tubos NAO-master
            // tambem precisam de limpeza periodica (vazamento lento de memoria).
            if (worldObj.getTotalWorldTime() % 600L == 0L) {
                this.cachesRedePorContato.clear();
                this.cachesRedeDeMesmoTipo.clear();
                this.cacheResolucaoInventarios.clear();
                this.cacheModoMaquina.clear();
            }
            return;
        }

        this.rfTransferidoTick = 0;
        this.euTransferidoTick = 0;
        this.jTransferidoTick = 0;
        this.gasTransferidoTick = 0;
        this.ultimoFluido = null;
        this.itensTransferidoTick = 0;
        this.gasFluiuTick = false;
        this.calorTransferidoTick = 0;

        this.cacheResolucaoInventarios.clear();
        this.cacheModoMaquina.clear();
        if (worldObj.getTotalWorldTime() % 600L == 0L) {
            this.cachesRedePorContato.clear();
            this.cachesRedeDeMesmoTipo.clear();
        }

        // v26: PAUSA OCIOSA — rede parada ha 20 ticks (nada de item, fluido,
        // gas ou energia se mexendo) so faz a varredura completa 2x por
        // segundo, em vez de 20x por segundo a noite inteira. A pausa NAO
        // EXISTE com fluxo ativo: qualquer coisa movida zera o contador e a
        // rede roda todo tick na velocidade maxima de sempre. Item jogado em
        // bau de rede parada e pego em no maximo meio segundo (o hopper do
        // vanilla leva 0,4s pra mover 1 item so). O (x&15)*31+(z&15)*17
        // espalha o despertar das redes por ticks diferentes (evita todas
        // as redes do servidor acordarem no mesmo tick).
        if (this.ticksOcioso >= OCIOSO_APOS_TICKS
                && ((worldObj.getTotalWorldTime() + (this.xCoord & 0xF) * 31 + (this.zCoord & 0xF) * 17)
                        % OCIOSO_INTERVALO_TICKS) != 0L) {
            return;
        }

        // v25: rede local com CACHE (antes: BFS inteiro todo tick no master)
        ArrayList<TileEntityTuboUniversal> network = obterRedeLocal();

        // ===== v19: WEB DE TUNEIS =====
        // A rede local e estendida com as redes dos tubos linkados pelo
        // mesmo tunel (dono + nome), MESMO EM OUTRAS DIMENSOES. Um unico
        // lider (menor dim/x/y/z da web inteira) processa tudo por tick:
        // nada e processado em dobro e nenhum fantasma do registro consegue
        // travar a transferencia (foi o bug dos 3+ tubos ativos).
        ArrayList<TileEntityTuboUniversal> web = obterWeb(network);
        TileEntityTuboUniversal liderWeb = this.liderWebCache;
        if (liderWeb == null || liderWeb.isInvalid()) liderWeb = this;

        if (liderWeb != this) {
            // v27: MATADOR DE DEADLOCK (rede de 3+ tubos morta). O lider da
            // web so processa se ELE for master da rede DELE. Se a eleicao
            // dele aponta pra outro tubo, NINGUEM processa esta web: o
            // master errado espelha as stats do lider e o lider espelha as
            // do master errado — itens/fluidos/gas/energia mortos pra
            // sempre. A guarda de geracao (v27) ja deveria impedir isso de
            // nascer; isto aqui e a rede de seguranca: promove o lider na
            // hora, apontando a eleicao DELE pra ele mesmo. No proximo tick
            // dele, ele e master, ve que lidera a web e processa tudo.
            if (liderWeb.worldObj != null && !liderWeb.isInvalid()
                    && liderWeb.masterCache != liderWeb) {
                liderWeb.masterCache = liderWeb;
                liderWeb.geracaoEleicao = geracaoTopologiaRede;
                // relogio do mundo DO LIDER (a web pode cruzar dimensoes)
                liderWeb.proximaReeleicaoMaster = liderWeb.worldObj.getTotalWorldTime() + REELEICAO_MASTER_TICKS;
            }

            // outro tubo lidera a web (normalmente em outra dimensao/rede):
            // ele processa por todos; aqui so espelha as estatisticas.
            this.rfTransferidoTick = liderWeb.rfTransferidoTick;
            this.euTransferidoTick = liderWeb.euTransferidoTick;
            this.jTransferidoTick = liderWeb.jTransferidoTick;
            this.gasTransferidoTick = liderWeb.gasTransferidoTick;
            this.itensTransferidoTick = liderWeb.itensTransferidoTick;
            this.ultimoFluido = liderWeb.ultimoFluido;
            this.calorTransferidoTick = liderWeb.calorTransferidoTick;
            return;
        }

        // ===== v52: FATIA ROTATIVA DA WEB GIGANTE =====
        // Web maior que FATIA_WEB (4096 tubos) NAO morre mais no corte
        // silencioso (o bug da base do dono: 5 mil tubos na mesma web,
        // cauda morta permanente, sem erro e sem aviso). O lider processa
        // a web em janelas de FATIA_WEB tubos que giram a cada tick: a
        // web INTEIRA e varrida a cada ceil(N/4096) ticks (5 mil tubos =
        // 2 ticks; 100 mil = 25 ticks, ~1,25 s), o custo por tick nao
        // passa do pior caso de TODAS as versoes anteriores e nenhum tubo
        // fica de fora — ninguem morre de fome, ninguem precisa se
        // aproximar nem recarregar nada.
        if (web.size() > FATIA_WEB) {
            int n = web.size();
            if (this.cursorFatiaWeb < 0 || this.cursorFatiaWeb >= n) this.cursorFatiaWeb = 0;
            int fim = this.cursorFatiaWeb + FATIA_WEB;
            List<TileEntityTuboUniversal> fatia;
            if (fim <= n) {
                fatia = web.subList(this.cursorFatiaWeb, fim);
            } else {
                // volta ao comeco da lista: cauda + cabeca numa lista so
                ArrayList<TileEntityTuboUniversal> giro = new ArrayList<TileEntityTuboUniversal>(FATIA_WEB);
                giro.addAll(web.subList(this.cursorFatiaWeb, n));
                giro.addAll(web.subList(0, fim - n));
                fatia = giro;
            }
            this.cursorFatiaWeb += FATIA_WEB;
            if (this.cursorFatiaWeb >= n) this.cursorFatiaWeb = 0;
            avisoFatiaWeb(n);
            processarRede(fatia);
        } else {
            processarRede(web);
        }
    }

    /**
     * v52: aviso calmo de que esta web roda em fatias — 1 linha no chat,
     * no maximo 1x por 5 minutos, pro jogador mais perto do lider. A web
     * NAO quebrou: tudo vivo, so dividindo o segundo com as outras fatias.
     */
    private void avisoFatiaWeb(int tamanhoWeb) {
        long agora = System.currentTimeMillis();
        if (agora - ultimoAvisoFatiaTempo < 300000L) return;
        ultimoAvisoFatiaTempo = agora;
        try {
            EntityPlayer player = worldObj.getClosestPlayer(xCoord, yCoord, zCoord, 16);
            if (player != null) {
                ChatComponentText msg = new ChatComponentText(
                        "OmniPipes: web de " + tamanhoWeb + " tubos — rodando em fatias rotativas de "
                        + FATIA_WEB + "/tick (tudo vivo, sem teto, sem lag)");
                msg.getChatStyle().setColor(EnumChatFormatting.YELLOW);
                player.addChatMessage(msg);
            }
        } catch (Throwable ignorado) {
        }
    }

    private void processarRede(List<TileEntityTuboUniversal> rede) {
        executarTransferenciaItens(rede);
        executarTransferenciaFluidos(rede);
        executarTransferenciaGases(rede);
        // v46: o 5o canal — calor do Mekanism (depois do gas, antes da
        // energia; a ordem entre os canais nao interfere em nada)
        executarTransferenciaCalor(rede);
        // v45: EU ANTES do RF. Maquina que aceita os dois formatos
        // (Industrial Upgrade e cia: buffer EU principal + buffer RF)
        // enche PRIMEIRO o buffer que ela gasta de verdade; a oferta que
        // sobrar das fontes continua indo pro caminho RF (o buffer RF)
        // como sempre foi. Redes so-RF ou so-EU nao percebem diferenca.
        executarTransferenciaEU(rede);
        executarTransferenciaRF(rede);

        // v26: algo se mexeu em QUALQUER vetor (item, fluido, gas, calor,
        // RF, EU)? Sim = rede viva, roda todo tick. Nao = +1 tick de
        // ociosidade (apos OCIOSO_APOS_TICKS a pausa ociosa do updateEntity
        // assume sozinha).
        boolean fluiu = this.rfTransferidoTick != 0L || this.euTransferidoTick != 0L
                || this.jTransferidoTick != 0L || this.gasTransferidoTick != 0
                || this.itensTransferidoTick != 0L || this.ultimoFluido != null
                || this.gasFluiuTick || this.calorTransferidoTick > 0.0;
        if (fluiu) this.ticksOcioso = 0;
        else if (this.ticksOcioso < 1200) this.ticksOcioso++;

        propagarStats(rede, this.rfTransferidoTick, this.euTransferidoTick,
                this.jTransferidoTick, this.gasTransferidoTick, this.itensTransferidoTick,
                this.ultimoFluido, this.calorTransferidoTick);
        sincronizarFx(rede);
    }

    /** v19: espalha TODOS os contadores (RF/EU/J/gas/calor/itens/fluido) pela rede. */
    private void propagarStats(List<TileEntityTuboUniversal> rede, long rf, long eu, long j, long gas,
            long itens, FluidStack fluido, double calor) {
        for (int i = 0; i < rede.size(); i++) {
            TileEntityTuboUniversal tubo = rede.get(i);
            tubo.rfTransferidoTick = rf;
            tubo.euTransferidoTick = eu;
            tubo.jTransferidoTick = j;
            tubo.gasTransferidoTick = (int) Math.min(gas, Integer.MAX_VALUE);
            tubo.itensTransferidoTick = itens;
            tubo.ultimoFluido = fluido;
            tubo.calorTransferidoTick = calor;
        }
    }

    private void sincronizarFx(List<TileEntityTuboUniversal> rede) {
        int maskAtual = 0;
        if (this.itensTransferidoTick > 0) maskAtual |= 1;
        if (this.ultimoFluido != null || this.gasFluiuTick) maskAtual |= 2;
        // v46: calor acende o brilho de energia (e energia termica tambem)
        if (this.rfTransferidoTick > 0 || this.euTransferidoTick > 0 || this.calorTransferidoTick > 0) maskAtual |= 4;

        if (maskAtual != 0) {
            this.fxTicksRestantes = FX_DECAY_TICKS;
            this.fxMaskAtivo = maskAtual;
        } else if (this.fxTicksRestantes > 0) {
            this.fxTicksRestantes--;
        }

        // v25: durante o decaimento a mascara ANTIGA continua valendo (o
        // brilho segura). Sem isso, fluxo intermitente flip-flopava a
        // mascara a cada tick e detonava o servidor de pacotes.
        int maskFinal = (this.fxTicksRestantes > 0) ? this.fxMaskAtivo : 0;

        // v25: intervalo minimo de 10t entre sincronizacoes de FX (cada uma
        // empacota o NBT do tubo inteiro pra TODA a rede - tem que ser rara)
        long agora = worldObj.getTotalWorldTime();
        if (maskFinal != this.fxMaskSync && agora - this.ultimoSyncFx >= 10L) {
            this.fxMaskSync = maskFinal;
            this.ultimoSyncFx = agora;
            for (int i = 0; i < rede.size(); i++) {
                TileEntityTuboUniversal tubo = rede.get(i);
                tubo.fxItens = (maskFinal & 1) != 0;
                tubo.fxFluido = (maskFinal & 2) != 0;
                tubo.fxEnergia = (maskFinal & 4) != 0;
                tubo.markDirty();
            }
        }
    }

    // ============================================================
    // v15: CANAIS / PRIORIDADE / RETENCAO
    // ============================================================
    /** Compatibilidade de canais: neutro (0) conversa com todos; senao interseccao. */
    public static boolean canaisCompativeis(int a, int b) {
        return a == 0 || b == 0 || (a & b) != 0;
    }

    /** Corante/lã: adiciona ou remove o canal (multi-canal por bocal). */
    public void alternarCanal(int lado, int canalIdx) {
        if (worldObj.isRemote) return;
        if (lado < 0 || lado > 5 || canalIdx < 0 || canalIdx > 15) return;
        this.canais[lado] ^= (1 << canalIdx);

        this.markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);

        EntityPlayer player = worldObj.getClosestPlayer(xCoord, yCoord, zCoord, 10);
        if (player != null) {
            player.addChatMessage(new ChatComponentTranslation("tuborapido.chat.canais",
                    new ChatComponentText(EnumChatFormatting.YELLOW + ForgeDirection.getOrientation(lado).name()),
                    new ChatComponentText(nomesCanais(this.canais[lado]))));
        }
    }

    public void ciclarPrioridade(int lado) {
        ajustarPrioridade(lado, 1);
    }

    public void reduzirPrioridade(int lado) {
        ajustarPrioridade(lado, -1);
    }

    /**
     * v21: prioridade agora e 0..1000 (clamp, sem mais wrap mod 10). Usado
     * pelo redstone/glowstone no bocal (avisa no chat). A GUI do filtro usa
     * o setPrioridade silencioso (digitou, ESQ, salvou — sem spam de chat).
     */
    public void ajustarPrioridade(int lado, int delta) {
        if (worldObj.isRemote) return;
        if (lado < 0 || lado > 5) return;
        int p = this.prioridade[lado] + delta;
        if (p < 0) p = 0;
        if (p > PRIORIDADE_MAX) p = PRIORIDADE_MAX;
        this.prioridade[lado] = p;

        this.markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);

        EntityPlayer player = worldObj.getClosestPlayer(xCoord, yCoord, zCoord, 10);
        if (player != null) {
            player.addChatMessage(new ChatComponentTranslation("tuborapido.chat.prioridade",
                    new ChatComponentText(EnumChatFormatting.YELLOW + ForgeDirection.getOrientation(lado).name()),
                    new ChatComponentText(EnumChatFormatting.AQUA + String.valueOf(p))));
        }
    }

    /** v21: define a prioridade ABSOLUTA do bocal pela GUI (0..1000, sem chat). */
    public void setPrioridade(int lado, int valor) {
        if (worldObj == null || worldObj.isRemote) return;
        if (lado < 0 || lado > 5) return;
        int p = valor < 0 ? 0 : (valor > PRIORIDADE_MAX ? PRIORIDADE_MAX : valor);
        if (p == this.prioridade[lado]) return;
        this.prioridade[lado] = p;
        this.markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    /** v21: define a retencao ("reserva") ABSOLUTA do bocal pela GUI (0..64 por slot, sem chat). */
    public void setRetencao(int lado, int valor) {
        if (worldObj == null || worldObj.isRemote) return;
        if (lado < 0 || lado > 5) return;
        int r = valor < 0 ? 0 : (valor > RETENCAO_MAX ? RETENCAO_MAX : valor);
        if (r == this.retencao[lado]) return;
        this.retencao[lado] = r;
        this.markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    public void ciclarRetencao(int lado) {
        if (worldObj.isRemote) return;
        if (lado < 0 || lado > 5) return;
        int atual = this.retencao[lado];
        int novo = 0;
        for (int i = 0; i < CICLO_RETENCAO.length; i++) {
            if (CICLO_RETENCAO[i] == atual) {
                novo = CICLO_RETENCAO[(i + 1) % CICLO_RETENCAO.length];
                break;
            }
        }
        this.retencao[lado] = novo;

        this.markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);

        EntityPlayer player = worldObj.getClosestPlayer(xCoord, yCoord, zCoord, 10);
        if (player != null) {
            if (novo == 0) {
                player.addChatMessage(new ChatComponentTranslation("tuborapido.chat.retencaoOff",
                        new ChatComponentText(EnumChatFormatting.YELLOW + ForgeDirection.getOrientation(lado).name())));
            } else {
                player.addChatMessage(new ChatComponentTranslation("tuborapido.chat.retencao",
                        new ChatComponentText(EnumChatFormatting.YELLOW + ForgeDirection.getOrientation(lado).name()),
                        new ChatComponentText(EnumChatFormatting.GREEN + String.valueOf(novo))));
            }
        }
    }

    /** "Padrao (todos)" ou "Amarelo, Verde". */
    public static String nomesCanais(int mask) {
        if (mask == 0) return EnumChatFormatting.GRAY + Lingua.t("Padrao (todos)", "Default (all)");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            if ((mask & (1 << i)) != 0) {
                if (sb.length() > 0) sb.append(EnumChatFormatting.GRAY).append(", ");
                sb.append(getNomeCanal(i));
            }
        }
        return sb.toString();
    }

    // ============================================================
    // TUBO DIMENSIONAL (v19: POR JOGADOR E COM NOME)
    // ============================================================
    /** Registro: chave = "dono|nome" -> tubos. Chaves diferentes = canais isolados. */
    private static final Map<String, HashSet<TileEntityTuboUniversal>> REGISTRO_TUNNEL = new HashMap<String, HashSet<TileEntityTuboUniversal>>();

    public boolean temTunnel() {
        return this.tunnelNome != null && !this.tunnelNome.isEmpty();
    }

    private String chaveTunnel() {
        return this.tunnelDono + "|" + this.tunnelNome;
    }

    /** Valida o nome: 1-16 chars (letras, numeros, _ e -); minusculo. null = invalido. */
    public static String normalizarNomeTunnel(String bruto) {
        if (bruto == null) return null;
        String s = bruto.trim().toLowerCase();
        if (s.isEmpty() || s.length() > 16) return null;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!Character.isLetterOrDigit(c) && c != '_' && c != '-') return null;
        }
        return s;
    }

    private void registrarTunnelAtual() {
        if (!this.temTunnel()) return;
        String chave = chaveTunnel();
        HashSet<TileEntityTuboUniversal> set = REGISTRO_TUNNEL.get(chave);
        if (set == null) {
            set = new HashSet<TileEntityTuboUniversal>();
            REGISTRO_TUNNEL.put(chave, set);
        }
        set.add(this);
        this.registradoTunnel = true;
    }

    private void desregistrarTunnel() {
        if (!this.registradoTunnel) return;
        HashSet<TileEntityTuboUniversal> set = REGISTRO_TUNNEL.get(chaveTunnel());
        if (set != null) {
            set.remove(this);
            if (set.isEmpty()) REGISTRO_TUNNEL.remove(chaveTunnel());
        }
        this.registradoTunnel = false;
    }

    private boolean podeGerenciarTunnel(EntityPlayer player) {
        if (this.tunnelDono == null || this.tunnelDono.isEmpty()) return true; // publico/sem dono
        return player != null && this.tunnelDono.equals(player.getUniqueID().toString());
    }

    /**
     * v19: vincula este tubo a um tunel NOMEADO, PRIVADO DO JOGADOR que
     * definiu (igual tesseract: duas pessoas usando "base" cada uma tem o
     * seu próprio canal "base", sem interferencia).
     */
    public boolean setTunnel(String nome, EntityPlayer player) {
        if (worldObj == null || worldObj.isRemote) return false;
        String novo = normalizarNomeTunnel(nome);
        if (novo == null) {
            if (player != null) {
                ChatComponentTranslation msg = new ChatComponentTranslation("tuborapido.chat.nomeInvalido");
                msg.getChatStyle().setColor(EnumChatFormatting.RED);
                player.addChatMessage(msg);
            }
            return false;
        }
        if (!podeGerenciarTunnel(player)) {
            if (player != null) {
                ChatComponentTranslation msg = new ChatComponentTranslation("tuborapido.chat.tunelAlheio",
                        new ChatComponentText(EnumChatFormatting.YELLOW + this.tunnelDonoNome));
                msg.getChatStyle().setColor(EnumChatFormatting.RED);
                player.addChatMessage(msg);
            }
            return false;
        }

        desregistrarTunnel();
        this.tunnelNome = novo;
        this.tunnelDono = (player != null) ? player.getUniqueID().toString() : "";
        this.tunnelDonoNome = (player != null) ? player.getCommandSenderName() : "";
        registrarTunnelAtual();

        this.markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        this.webCache = null;
        this.proximaReconstrucaoWeb = 0L;

        if (player != null) {
            player.addChatMessage(new ChatComponentTranslation(
                    this.tunnelDono.isEmpty() ? "tuborapido.chat.tunelVinculadoPublico"
                                              : "tuborapido.chat.tunelVinculadoPrivado",
                    new ChatComponentText(EnumChatFormatting.GOLD + novo)));
        }
        return true;
    }

    public boolean removerTunnel(EntityPlayer player) {
        if (worldObj == null || worldObj.isRemote) return false;
        if (!podeGerenciarTunnel(player)) {
            if (player != null) {
                ChatComponentTranslation msg = new ChatComponentTranslation("tuborapido.chat.tunelAlheio",
                        new ChatComponentText(EnumChatFormatting.YELLOW + this.tunnelDonoNome));
                msg.getChatStyle().setColor(EnumChatFormatting.RED);
                player.addChatMessage(msg);
            }
            return false;
        }
        desregistrarTunnel();
        this.tunnelNome = "";
        this.tunnelDono = "";
        this.tunnelDonoNome = "";

        this.markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        this.webCache = null;
        this.proximaReconstrucaoWeb = 0L;

        if (player != null) {
            ChatComponentTranslation msg = new ChatComponentTranslation("tuborapido.chat.tunelRemovido");
            msg.getChatStyle().setColor(EnumChatFormatting.RED);
            player.addChatMessage(msg);
        }
        return true;
    }

    // ===== v19: saude do registro (mata os "fantasmas" que mostravam
    // "Ativos: ID 21089 (4)" e travavam o lider do tunel) =====

    /** Tubo realmente presente e carregado no mundo dele? */
    private static boolean tuboVerificadoNoMundo(TileEntityTuboUniversal t) {
        if (t == null || t.isInvalid() || t.worldObj == null) return false;
        try {
            if (!t.worldObj.blockExists(t.xCoord, t.yCoord, t.zCoord)) return false;
            if (t.worldObj.getBlock(t.xCoord, t.yCoord, t.zCoord) != TuboRapido.blocoTuboUniversal) return false;
            return t.worldObj.getTileEntity(t.xCoord, t.yCoord, t.zCoord) == t;
        } catch (Throwable e) {
            return false;
        }
    }

    /** Podemos remover esta entrada do registro com seguranca? */
    private static boolean tuboComprovadamenteSumiu(TileEntityTuboUniversal t) {
        if (t == null) return true;
        if (t.isInvalid()) return true;
        if (t.worldObj == null) return false; // nao da pra saber
        try {
            if (!t.worldObj.blockExists(t.xCoord, t.yCoord, t.zCoord)) return false; // chunk descarregado
            if (t.worldObj.getBlock(t.xCoord, t.yCoord, t.zCoord) != TuboRapido.blocoTuboUniversal) return true;
            return t.worldObj.getTileEntity(t.xCoord, t.yCoord, t.zCoord) != t;
        } catch (Throwable e) {
            return false;
        }
    }

    /** v21: um bocal (tubo) com tunel ativo — pro localizador da GUI. */
    public static class BocalTunel {
        public final int dim, x, y, z;
        public final String dimNome;

        public BocalTunel(int dim, int x, int y, int z, String dimNome) {
            this.dim = dim;
            this.x = x;
            this.y = y;
            this.z = z;
            this.dimNome = (dimNome == null || dimNome.isEmpty()) ? ("Dim " + dim) : dimNome;
        }
    }

    /** v21: um tunel do jogador (nome + dono + bocais ativos com coordenadas). */
    public static class TunelInfo {
        public final String nome;
        public final String donoUuid;
        public final String donoNome;
        public final ArrayList<BocalTunel> bocais = new ArrayList<BocalTunel>();

        public TunelInfo(String nome, String donoUuid, String donoNome) {
            this.nome = nome;
            this.donoUuid = donoUuid;
            this.donoNome = donoNome;
        }
    }

    /**
     * v21: lista de tuneis ativos do jogador (os DELE + publicos de mundos
     * antigos), agora com a POSICAO de cada bocal (dimensao + coords) — e o
     * que alimenta o localizador da GUI (duplo clique = coords no chat +
     * pisca-pisca no mundo).
     */
    public static ArrayList<TunelInfo> estatisticasTunnels(EntityPlayer jogador) {
        ArrayList<TunelInfo> lista = new ArrayList<TunelInfo>();
        String meuId = (jogador != null) ? jogador.getUniqueID().toString() : "";

        for (Map.Entry<String, HashSet<TileEntityTuboUniversal>> e : REGISTRO_TUNNEL.entrySet()) {
            String chave = e.getKey();
            int sep = chave.indexOf('|');
            String dono = (sep >= 0) ? chave.substring(0, sep) : "";
            if (!dono.isEmpty() && !dono.equals(meuId)) continue; // nao e meu

            String nome = (sep >= 0) ? chave.substring(sep + 1) : chave;
            String donoNome = "";
            ArrayList<BocalTunel> bocais = null;
            ArrayList<TileEntityTuboUniversal> sumiu = null;
            for (TileEntityTuboUniversal t : e.getValue()) {
                if (tuboComprovadamenteSumiu(t)) {
                    if (sumiu == null) sumiu = new ArrayList<TileEntityTuboUniversal>();
                    sumiu.add(t);
                    continue;
                }
                if (donoNome.isEmpty() && t.tunnelDonoNome != null) donoNome = t.tunnelDonoNome;
                if (tuboVerificadoNoMundo(t)) {
                    if (bocais == null) bocais = new ArrayList<BocalTunel>();
                    String dimNome = "";
                    try {
                        dimNome = t.worldObj.provider.getDimensionName();
                    } catch (Throwable ignorado) {
                    }
                    bocais.add(new BocalTunel(t.worldObj.provider.dimensionId,
                            t.xCoord, t.yCoord, t.zCoord, dimNome));
                }
            }
            if (sumiu != null) e.getValue().removeAll(sumiu);

            if (bocais != null && !bocais.isEmpty()) {
                TunelInfo info = new TunelInfo(nome, dono, donoNome);
                info.bocais.addAll(bocais);
                lista.add(info);
            }
        }
        return lista;
    }

    // ===== v19: WEB DE TUNEIS =====

    private static String idTubo(TileEntityTuboUniversal t) {
        return t.worldObj.provider.dimensionId + "#" + t.xCoord + "#" + t.yCoord + "#" + t.zCoord;
    }

    /** Dois tubos vizinhos estao conectados? (os DOIS lados em modo TUBO) */
    private static boolean tubosConectados(TileEntityTuboUniversal a, ForgeDirection dir) {
        if (a == null) return false;
        if (a.modos[dir.ordinal()] != ModoConexao.TUBO) return false;
        TileEntity viz = a.getTile(dir);
        if (!(viz instanceof TileEntityTuboUniversal)) return false;
        TileEntityTuboUniversal b = (TileEntityTuboUniversal) viz;
        return b.modos[dir.getOpposite().ordinal()] == ModoConexao.TUBO;
    }

    /**
     * Rede local + redes dos tubos linkados por tunel (transitivo), em
     * quaisquer dimensoes. Tubos de chunk descarregado ou fantasmas ficam
     * fora (inacessiveis neste tick) - e o que conserta a transferencia
     * entre dimensoes com 3+ tubos ativos.
     */
    private ArrayList<TileEntityTuboUniversal> construirWeb(ArrayList<TileEntityTuboUniversal> redeLocal) {
        ArrayList<TileEntityTuboUniversal> web = new ArrayList<TileEntityTuboUniversal>();
        HashSet<String> vistos = new HashSet<String>();
        ArrayList<TileEntityTuboUniversal> pilha = new ArrayList<TileEntityTuboUniversal>(redeLocal);

        while (!pilha.isEmpty() && web.size() < MAX_TUBOS_WEB) {
            TileEntityTuboUniversal t = pilha.remove(pilha.size() - 1);
            if (t == null || t.isInvalid() || t.worldObj == null) continue;
            if (!vistos.add(idTubo(t))) continue;
            web.add(t);

            // vizinhos fisicos (respeita Omni Tool: lado desgrudado nao conecta)
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                TileEntity viz = t.getTile(dir);
                if (viz instanceof TileEntityTuboUniversal && tubosConectados(t, dir)) {
                    TileEntityTuboUniversal vt = (TileEntityTuboUniversal) viz;
                    if (!vistos.contains(idTubo(vt))) pilha.add(vt);
                }
            }

            // tuneis (mesmo dono + nome, qualquer dimensao)
            if (t.temTunnel()) {
                HashSet<TileEntityTuboUniversal> set = REGISTRO_TUNNEL.get(t.chaveTunnel());
                if (set != null) {
                    ArrayList<TileEntityTuboUniversal> sumiu = null;
                    for (TileEntityTuboUniversal rt : set) {
                        if (tuboComprovadamenteSumiu(rt)) {
                            if (sumiu == null) sumiu = new ArrayList<TileEntityTuboUniversal>();
                            sumiu.add(rt);
                            continue;
                        }
                        if (!tuboVerificadoNoMundo(rt)) continue; // chunk descarregado: fora por agora
                        if (!vistos.contains(idTubo(rt))) pilha.add(rt);
                    }
                    if (sumiu != null) set.removeAll(sumiu);
                }
            }
        }
        return web;
    }

    private static TileEntityTuboUniversal menorCoord(List<TileEntityTuboUniversal> tubos) {
        TileEntityTuboUniversal menor = null;
        for (int i = 0; i < tubos.size(); i++) {
            TileEntityTuboUniversal t = tubos.get(i);
            if (t == null || t.isInvalid() || t.worldObj == null) continue;
            if (menor == null || compararPosTunnel(t, menor) < 0) menor = t;
        }
        return menor;
    }

    private ArrayList<TileEntityTuboUniversal> obterWeb(ArrayList<TileEntityTuboUniversal> redeLocal) {
        long agora = worldObj.getTotalWorldTime();
        if (this.webCache == null || agora >= this.proximaReconstrucaoWeb
                || this.liderWebCache == null || this.liderWebCache.isInvalid()) {
            this.webCache = construirWeb(redeLocal);
            this.liderWebCache = menorCoord(this.webCache);
            if (this.liderWebCache == null) this.liderWebCache = this;
            this.proximaReconstrucaoWeb = agora + REELEICAO_MASTER_TICKS;
        }
        return this.webCache;
    }

    private static int compararPosTunnel(TileEntityTuboUniversal a, TileEntityTuboUniversal b) {
        int da = a.worldObj.provider.dimensionId;
        int db = b.worldObj.provider.dimensionId;
        if (da != db) return da < db ? -1 : 1;
        if (a.xCoord != b.xCoord) return a.xCoord < b.xCoord ? -1 : 1;
        if (a.yCoord != b.yCoord) return a.yCoord < b.yCoord ? -1 : 1;
        if (a.zCoord != b.zCoord) return a.zCoord < b.zCoord ? -1 : 1;
        return 0;
    }

    public void aoQuebrarBloco() {
        if (worldObj == null || worldObj.isRemote) return;
        desregistrarTunnel();
        try {
            RegistroRede.notificarQuebra(worldObj, xCoord, yCoord, zCoord);
        } catch (Throwable ignorado) {
        }
    }

    public boolean aindaSouMaster() {
        return this.masterCache == this;
    }

    @Override
    public void invalidate() {
        if (worldObj != null && !worldObj.isRemote) {
            desregistrarTunnel();
            geracaoTopologiaRede++; // v25: topologia mudou - masters refazem o cache da rede
        }
        super.invalidate();
    }

    @Override
    public void onChunkUnload() {
        // v25: chunk descarregado = tubo sai do mapa por agora; os masters
        // precisam remontar a rede sem ele nos caches
        if (worldObj != null && !worldObj.isRemote) {
            geracaoTopologiaRede++;
        }
        super.onChunkUnload();
    }

    @Override
    public void validate() {
        // v27: tubo (re)entrando no mundo (recem colocado, ou o chunk dele
        // acabou de carregar) = a rede que cada tubo enxerga pode ter
        // mudado de tamanho — chunks carregam em ORDEM ALEATORIA, entao um
        // tubo pode ter elegido master com a rede PELA METADE (so os tubos
        // do chunk que carregou primeiro). O bump na geracao invalida esas
        // eleicoes pela metade: na proxima vez que cada tubo reeleger,
        // respostas de geracao velha sao rejeitadas e o BFS roda com a
        // rede completa. E o fechamento da corrida de chunks que travava
        // redes 3+ tubos depois de sair e voltar da area.
        if (worldObj != null && !worldObj.isRemote) {
            geracaoTopologiaRede++;
        }
        super.validate();
    }

    // ============================================================
    // MASTER / UTILIDADES PUBLICAS (v15: pro Terminal)
    // ============================================================
    public TileEntityTuboUniversal obterMasterRede() {
        return getMasterCacheado();
    }

    public int contarTubosRede() {
        ArrayList<TileEntityTuboUniversal> l = new ArrayList<TileEntityTuboUniversal>();
        buscarRedeCompleta(this, l);
        return l.size();
    }

    private TileEntityTuboUniversal getMasterCacheado() {
        long agora = worldObj.getTotalWorldTime();
        if (masterCache != null && !masterCache.isInvalid()
                && this.geracaoEleicao == geracaoTopologiaRede
                && agora < proximaReeleicaoMaster) {
            return masterCache;
        }

        // v25: antes de varrer a rede inteira, pergunta a um vizinho
        // CONECTADO (tubos conectados pertencem a MESMA rede, entao o
        // master valido do vizinho tambem e o meu). A eleicao antiga era
        // O(N^2): cada tubo refazia o BFS da rede a cada 20t - era um dos
        // motivos do TPS 1 em rede grande.
        // v27: so aceita resposta dada na GERACAO ATUAL da topologia (ou
        // seja, depois do ultimo tubo colocado/quebrado/chunk carregado).
        // Resposta de geracao velha pode ser o master de uma rede que JA
        // NAO EXISTE — adotar esse master fantasma travava a rede morta.
        // Com a guarda, cae no BFS abaixo, que le a verdade do mundo AGORA.
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (this.modos[dir.ordinal()] != ModoConexao.TUBO) continue;
            TileEntity viz = getTile(dir);
            if (!(viz instanceof TileEntityTuboUniversal)) continue;
            TileEntityTuboUniversal vizTubo = (TileEntityTuboUniversal) viz;
            if (vizTubo.modos[dir.getOpposite().ordinal()] != ModoConexao.TUBO) continue;

            TileEntityTuboUniversal m = vizTubo.masterCache;
            // so adota se o master do vizinho ainda esta VIVO no mundo
            // (chunk descarregado detacha o TE sem invalidar) E o vizinho
            // elegeu na geracao atual (v27: mata o master fantasma)
            if (m != null && !m.isInvalid() && tuboVerificadoNoMundo(m)
                    && vizTubo.geracaoEleicao == geracaoTopologiaRede
                    && agora < vizTubo.proximaReeleicaoMaster) {
                this.masterCache = m;
                this.geracaoEleicao = geracaoTopologiaRede;
                this.proximaReeleicaoMaster = agora + REELEICAO_MASTER_TICKS
                        + ((xCoord * 31 + yCoord * 7 + zCoord) & 15);
                return m;
            }
        }

        masterCache = elegerMaster(this);
        this.geracaoEleicao = geracaoTopologiaRede;
        // v25: jitter por coordenada evita que a rede INTEIRA reeleja no
        // mesmo tick (paredao de tubos colados de uma vez so)
        proximaReeleicaoMaster = agora + REELEICAO_MASTER_TICKS
                + ((xCoord * 31 + yCoord * 7 + zCoord) & 15);
        return masterCache;
    }

    /**
     * v25: rede local com cache. Refaz o BFS SO quando a topologia muda
     * (geracao global incrementada por quebra/colocacao/Omni Tool/unload)
     * ou quando expira (600t de seguranca). Antes o master refazia o BFS
     * da rede inteira TODO TICK - com 500+ tubos eram milhares de acessos
     * ao mundo por tick so pra descobrir o que ele ja sabia.
     */
    private ArrayList<TileEntityTuboUniversal> obterRedeLocal() {
        long agora = worldObj.getTotalWorldTime();
        if (this.redeCache != null && this.geracaoRedeCache == geracaoTopologiaRede
                && agora < this.expiraRedeCache) {
            return this.redeCache;
        }
        ArrayList<TileEntityTuboUniversal> rede = new ArrayList<TileEntityTuboUniversal>();
        buscarRedeCompleta(this, rede);
        this.redeCache = rede;
        this.geracaoRedeCache = geracaoTopologiaRede;
        this.expiraRedeCache = agora + 600L;

        // ===== v28: registro de redes =====
        // O cache da rede acabou de ser refeito de verdade (topologia
        // mudou ou o prazo de 600t venceu). Monta a visao setorial desta
        // rede (matematica pura, zero acesso ao mundo) e entrega pro
        // RegistroRede decidir sozinho o que fazer com ela (rede nova,
        // cresceu, encolheu, ou nada mudou). Tudo embrulhado: o registro
        // nunca derruba o mod.
        try {
            TileEntityTuboUniversal menor = null;
            for (int i = 0; i < rede.size(); i++) {
                TileEntityTuboUniversal t = rede.get(i);
                if (t == null || t.isInvalid()) continue;
                if (menor == null
                        || t.xCoord < menor.xCoord
                        || (t.xCoord == menor.xCoord && t.yCoord < menor.yCoord)
                        || (t.xCoord == menor.xCoord && t.yCoord == menor.yCoord && t.zCoord < menor.zCoord)) {
                    menor = t;
                }
            }
            if (menor != null) {
                TreeSet<Long> setores = new TreeSet<Long>();
                for (int i = 0; i < rede.size(); i++) {
                    TileEntityTuboUniversal t = rede.get(i);
                    if (t == null || t.isInvalid()) continue;
                    setores.add(Long.valueOf(packSetor(t.xCoord >> 4, t.zCoord >> 4)));
                    for (int lado = 0; lado < 6; lado++) {
                        ModoConexao modo = t.modos[lado];
                        if (modo == null || !modo.isBocal()) continue; // NENHUM/TUBO nao tocam maquina
                        ForgeDirection dir = ForgeDirection.getOrientation(lado);
                        setores.add(Long.valueOf(packSetor((t.xCoord + dir.offsetX) >> 4, (t.zCoord + dir.offsetZ) >> 4)));
                    }
                }
                long[] setoresDaRede = new long[setores.size()];
                int i = 0;
                for (Long c : setores) setoresDaRede[i++] = c.longValue();
                RegistroRede.notificarRede(worldObj, menor.xCoord, menor.yCoord, menor.zCoord, setoresDaRede, geracaoTopologiaRede);
            }
        } catch (Throwable ignorado) {
        }
        return rede;
    }

    private static long packSetor(int cx, int cz) {
        return ((long) cx << 32) | ((long) cz & 0xFFFFFFFFL);
    }

    private TileEntityTuboUniversal elegerMaster(TileEntityTuboUniversal inicio) {
        TileEntityTuboUniversal master = inicio;
        HashSet<Long> visitados = new HashSet<Long>();
        visitados.add(packCoord(inicio.xCoord, inicio.yCoord, inicio.zCoord));

        ArrayList<TileEntityTuboUniversal> fila = new ArrayList<TileEntityTuboUniversal>();
        fila.add(inicio);
        int i = 0;
        while (i < fila.size()) {
            TileEntityTuboUniversal atual = fila.get(i++);
            if (atual.xCoord < master.xCoord
                    || (atual.xCoord == master.xCoord && atual.yCoord < master.yCoord)
                    || (atual.xCoord == master.xCoord && atual.yCoord == master.yCoord && atual.zCoord < master.zCoord)) {
                master = atual;
            }
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                TileEntity vizinho = atual.getTile(dir);
                if (vizinho instanceof TileEntityTuboUniversal && tubosConectados(atual, dir)) {
                    long chave = packCoord(vizinho.xCoord, vizinho.yCoord, vizinho.zCoord);
                    if (visitados.add(chave)) {
                        fila.add((TileEntityTuboUniversal) vizinho);
                    }
                }
            }
        }

        // v27: o BFS acabou de visitar a rede inteira de graca — entrega o
        // master CORRETO pra todo mundo de uma vez (cada um com seu jitter
        // proprio). Assim UM unico BFS conserta a rede toda: os proximos
        // tubos a reeleger adotam a resposta fresca em O(1) em vez de
        // refazer o BFS. Sem isso, uma rede de N tubos podia refazer o BFS
        // N vezes no mesmo tick apos uma mudanca de topologia.
        long agoraEleicao = worldObj.getTotalWorldTime();
        for (int j = 0; j < fila.size(); j++) {
            TileEntityTuboUniversal t = fila.get(j);
            if (t == null || t.isInvalid()) continue;
            t.masterCache = master;
            t.geracaoEleicao = geracaoTopologiaRede;
            t.proximaReeleicaoMaster = agoraEleicao + REELEICAO_MASTER_TICKS
                    + ((t.xCoord * 31 + t.yCoord * 7 + t.zCoord) & 15);
        }
        return master;
    }

    private static long packCoord(int x, int y, int z) {
        return ((long) x & 0x3FFFFFFL) | (((long) z & 0x3FFFFFFL) << 26) | (((long) y & 0xFFFL) << 52);
    }

    // ============================================================
    // ENERGIA RF (v19: receptores ordenados por PRIORIDADE - maior
    // prioridade enche primeiro; com energia sobrando todo mundo enche
    // igual (multi-pass de 1024x INTACTO). Custo do sort: 1x por tick.)
    // ============================================================
    private void executarTransferenciaRF(List<TileEntityTuboUniversal> rede) {
        List<TileEntity> recvTE = new ArrayList<TileEntity>();
        List<ForgeDirection> recvDir = new ArrayList<ForgeDirection>();
        List<Integer> recvMask = new ArrayList<Integer>();
        List<Integer> recvPrio = new ArrayList<Integer>();
        coletarReceiversRF(rede, recvTE, recvDir, recvMask, recvPrio);
        if (recvTE.isEmpty()) return;

        List<TileEntity> provTE = new ArrayList<TileEntity>();
        List<ForgeDirection> provDir = new ArrayList<ForgeDirection>();
        List<Integer> provMask = new ArrayList<Integer>();
        coletarProvedoresRF(rede, provTE, provDir, provMask);

        List<TileEntity> euTE = new ArrayList<TileEntity>();
        List<Integer> euMask = new ArrayList<Integer>();
        coletarFontesEU(rede, euTE, euMask);

        // Sem nenhuma fonte de energia na rede: nem tenta (custo zero)
        if (provTE.isEmpty() && euTE.isEmpty()) return;

        // v19: prioridade maior primeiro (sort estavel preserva round-robin)
        ordenarComDirecoes(recvTE, recvDir, recvMask, recvPrio);

        int n = recvTE.size();
        long injetadoTotal = 0;

        // ===== v16: MULTI-PASS =====
        // A API CoFH usa int (~2,1G por chamada). Varias passadas por tick
        // empilham: 1024 passadas = ~2,2 T RF/t por receptor. Se uma passada
        // inteira nao mover NADA, o loop para na hora (custo zero parado).
        int passes = TuboRapido.passesEnergiaPorTick;
        for (int pass = 0; pass < passes; pass++) {
            long injetadoPass = 0L;

            for (int r = 0; r < n; r++) {
                int idx = (roundRobinIndexRF + r) % n;
                IEnergyReceiver recv = (IEnergyReceiver) recvTE.get(idx);
                ForgeDirection ladoRecv = recvDir.get(idx).getOpposite();
                int maskRecv = recvMask.get(idx).intValue();

                // 1) ve a demanda (simulado - nunca extrai sem pra onde por)
                long demanda = recv.receiveEnergy(ladoRecv, MAX_RF_TRANSFER, true);
                if (demanda <= 0) continue;

                long extraido = 0;

                // 2) puxa dos provedores RF (canais compativeis)
                for (int p = 0; p < provTE.size() && extraido < demanda; p++) {
                    if (!canaisCompativeis(provMask.get(p).intValue(), maskRecv)) continue;
                    long falta = demanda - extraido;
                    int aExtrair = (int) Math.min(falta, (long) Integer.MAX_VALUE);
                    if (aExtrair <= 0) break;
                    int got = ((IEnergyProvider) provTE.get(p)).extractEnergy(provDir.get(p), aExtrair, false);
                    if (got > 0) {
                        extraido += got;
                        if (ehDoMekanism(provTE.get(p))) this.jTransferidoTick += got; // rotulo J/t
                    }
                }

                // 3) ainda falta? converte EU -> RF (1 EU = 4 RF)
                if (extraido < demanda) {
                    for (int f = 0; f < euTE.size() && extraido < demanda; f++) {
                        if (!canaisCompativeis(euMask.get(f).intValue(), maskRecv)) continue;
                        IEnergySource fonte = (IEnergySource) euTE.get(f);
                        double oferecido = fonte.getOfferedEnergy();
                        if (oferecido <= 0) continue;
                        long rfFalta = demanda - extraido;
                        double aExtrair = Math.min(oferecido, rfFalta / RF_POR_EU);
                        if (aExtrair > 0) {
                            fonte.drawEnergy(aExtrair);
                            extraido += (long) (aExtrair * RF_POR_EU);
                        }
                    }
                }

                // 4) injeta o que realmente saiu da fonte
                if (extraido > 0) {
                    int injetar = (int) Math.min(extraido, Math.min(demanda, (long) Integer.MAX_VALUE));
                    if (injetar > 0) {
                        injetadoPass += recv.receiveEnergy(ladoRecv, injetar, false);
                    }
                }
            }

            injetadoTotal += injetadoPass;

            // Passada inteira sem mover nada = nao ha mais energia fluindo:
            // para IMEDIATAMENTE (parado custa igual a antes: zero).
            if (injetadoPass <= 0L) break;
        }

        if (n > 0) roundRobinIndexRF = (roundRobinIndexRF + 1) % n;

        this.rfTransferidoTick = injetadoTotal;
    }

    /** v19: sort estavel por prioridade desc em 4 listas paralelas. */
    private static void ordenarComDirecoes(List<TileEntity> tes, List<ForgeDirection> dirs,
            List<Integer> masks, List<Integer> prios) {
        int n = tes.size();
        if (n < 2) return;
        Integer[] idx = new Integer[n];
        for (int i = 0; i < n; i++) idx[i] = Integer.valueOf(i);
        final List<Integer> p = prios;
        Arrays.sort(idx, new Comparator<Integer>() {
            @Override
            public int compare(Integer a, Integer b) {
                return p.get(b.intValue()).intValue() - p.get(a.intValue()).intValue();
            }
        });
        List<TileEntity> tes2 = new ArrayList<TileEntity>(n);
        List<ForgeDirection> dirs2 = new ArrayList<ForgeDirection>(n);
        List<Integer> masks2 = new ArrayList<Integer>(n);
        List<Integer> prios2 = new ArrayList<Integer>(n);
        for (int i = 0; i < n; i++) {
            int j = idx[i].intValue();
            tes2.add(tes.get(j));
            dirs2.add(dirs.get(j));
            masks2.add(masks.get(j));
            prios2.add(prios.get(j));
        }
        tes.clear(); tes.addAll(tes2);
        dirs.clear(); dirs.addAll(dirs2);
        masks.clear(); masks.addAll(masks2);
        prios.clear(); prios.addAll(prios2);
    }

    /** v19: sort estavel por prioridade desc em 3 listas paralelas. */
    private static void ordenarSimples(List<TileEntity> tes, List<Integer> masks, List<Integer> prios) {
        int n = tes.size();
        if (n < 2) return;
        Integer[] idx = new Integer[n];
        for (int i = 0; i < n; i++) idx[i] = Integer.valueOf(i);
        final List<Integer> p = prios;
        Arrays.sort(idx, new Comparator<Integer>() {
            @Override
            public int compare(Integer a, Integer b) {
                return p.get(b.intValue()).intValue() - p.get(a.intValue()).intValue();
            }
        });
        List<TileEntity> tes2 = new ArrayList<TileEntity>(n);
        List<Integer> masks2 = new ArrayList<Integer>(n);
        List<Integer> prios2 = new ArrayList<Integer>(n);
        for (int i = 0; i < n; i++) {
            int j = idx[i].intValue();
            tes2.add(tes.get(j));
            masks2.add(masks.get(j));
            prios2.add(prios.get(j));
        }
        tes.clear(); tes.addAll(tes2);
        masks.clear(); masks.addAll(masks2);
        prios.clear(); prios.addAll(prios2);
    }

    private void coletarReceiversRF(List<TileEntityTuboUniversal> rede, List<TileEntity> recvTE,
            List<ForgeDirection> recvDir, List<Integer> recvMask, List<Integer> recvPrio) {
        // v25: contains em ArrayList e O(n) por candidato (O(n^2) por tick
        // com maquina demais). Set por IDENTIDADE dedupeda em O(1).
        Set<TileEntity> vistos = Collections.newSetFromMap(new IdentityHashMap<TileEntity, Boolean>());
        for (TileEntityTuboUniversal tubo : rede) {
            if (tubo.isInvalid()) continue;
            if (!tubo.energiaLigada) continue;
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                TileEntity vizinho = tubo.getTile(dir);
                if (vizinho == null || vizinho.isInvalid() || vizinho instanceof TileEntityTuboUniversal) continue;

                ModoConexao modo = tubo.modos[dir.ordinal()];
                if (modo == null || !modo.isBocal() || !modo.empurra()) continue;
                int mask = tubo.canais[dir.ordinal()];
                int prio = tubo.prioridade[dir.ordinal()];

                if (modo.isOverall()) {
                    CacheRedeMaquinas redeM = tubo.obterRedeMaquinas(vizinho);
                    for (int k = 0; k < redeM.maquinas.size(); k++) {
                        TileEntity te = redeM.maquinas.get(k);
                        if (te == null || te.isInvalid() || !(te instanceof IEnergyReceiver)) continue;
                        if (!vistos.add(te)) continue;
                        recvTE.add(te);
                        recvMask.add(Integer.valueOf(mask));
                        recvPrio.add(Integer.valueOf(prio));
                        if (k == 0) {
                            recvDir.add(dir);
                        } else {
                            recvDir.add(ForgeDirection.getOrientation(redeM.ladosEntrada.get(k).intValue()).getOpposite());
                        }
                    }
                } else if (vizinho instanceof IEnergyReceiver) {
                    if (vistos.add(vizinho)) {
                        recvTE.add(vizinho);
                        recvDir.add(dir);
                        recvMask.add(Integer.valueOf(mask));
                        recvPrio.add(Integer.valueOf(prio));
                    }
                }
            }
        }
    }

    private void coletarProvedoresRF(List<TileEntityTuboUniversal> rede, List<TileEntity> provTE,
            List<ForgeDirection> provDir, List<Integer> provMask) {
        // v25: dedupe O(1) por identidade (era List.contains O(n^2) por tick)
        Set<TileEntity> vistos = Collections.newSetFromMap(new IdentityHashMap<TileEntity, Boolean>());
        for (TileEntityTuboUniversal tubo : rede) {
            if (tubo.isInvalid()) continue;
            if (!tubo.energiaLigada) continue;
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                ModoConexao modo = tubo.modos[dir.ordinal()];
                if (modo == null || !modo.isBocal() || !modo.puxa()) continue;

                TileEntity te = tubo.getTile(dir);
                if (te == null || te.isInvalid() || te instanceof TileEntityTuboUniversal) continue;
                int mask = tubo.canais[dir.ordinal()];

                if (modo.isOverall()) {
                    CacheRedeMaquinas redeM = tubo.obterRedeMaquinas(te);
                    for (int k = 0; k < redeM.maquinas.size(); k++) {
                        TileEntity teF = redeM.maquinas.get(k);
                        if (teF == null || teF.isInvalid() || !(teF instanceof IEnergyProvider)) continue;
                        if (!vistos.add(teF)) continue;
                        provTE.add(teF);
                        provMask.add(Integer.valueOf(mask));
                        if (k == 0) {
                            provDir.add(dir.getOpposite());
                        } else {
                            provDir.add(ForgeDirection.getOrientation(redeM.ladosEntrada.get(k).intValue()));
                        }
                    }
                } else if (te instanceof IEnergyProvider) {
                    if (vistos.add(te)) {
                        provTE.add(te);
                        provDir.add(dir.getOpposite());
                        provMask.add(Integer.valueOf(mask));
                    }
                }
            }

            // ===== v50: FONTE INTERNA DA WEB =====
            // Tubo com serie de calibracao ativa participa como provedor da
            // PROPRIA web: a linha de credito de amortizacao dele drena pra
            // dentro da rede (o excedente de um tick circula pro proximo, o
            // saldo nunca sai da web). Os canais do lado da serie seguem
            // valendo pra rotear, e o extrato respeita o lado sondado — o
            // mesmo contrato de qualquer provedor vizinho. Rede parada nao
            // consulta nada (custo zero, como sempre).
            if (tubo.serieCalibracao > 0 && vistos.add(tubo)) {
                int ladoSerie = (tubo.serieCalibracao - 1) & 7;
                provTE.add(tubo);
                provDir.add(ForgeDirection.getOrientation(ladoSerie));
                provMask.add(Integer.valueOf(tubo.canais[ladoSerie]));
            }
        }
    }

    private void coletarFontesEU(List<TileEntityTuboUniversal> rede, List<TileEntity> euTE, List<Integer> euMask) {
        // v25: dedupe O(1) por identidade (era List.contains O(n^2) por tick)
        Set<TileEntity> vistos = Collections.newSetFromMap(new IdentityHashMap<TileEntity, Boolean>());
        for (TileEntityTuboUniversal tubo : rede) {
            if (tubo.isInvalid()) continue;
            if (!tubo.energiaLigada) continue;
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                ModoConexao modo = tubo.modos[dir.ordinal()];
                if (modo == null || !modo.isBocal() || !modo.puxa()) continue;

                TileEntity te = tubo.getTile(dir);
                if (te == null || te.isInvalid() || te instanceof TileEntityTuboUniversal) continue;
                if (te instanceof IEnergyReceiver || te instanceof IEnergyProvider) continue;
                if (!(te instanceof IEnergySource)) continue;
                int mask = tubo.canais[dir.ordinal()];

                if (modo.isOverall()) {
                    CacheRedeMaquinas redeM = tubo.obterRedeMaquinas(te);
                    for (int k = 0; k < redeM.maquinas.size(); k++) {
                        TileEntity teF = redeM.maquinas.get(k);
                        if (teF == null || teF.isInvalid()) continue;
                        if (teF instanceof IEnergyReceiver || teF instanceof IEnergyProvider) continue;
                        if (teF instanceof IEnergySource && vistos.add(teF)) {
                            euTE.add(teF);
                            euMask.add(Integer.valueOf(mask));
                        }
                    }
                } else if (vistos.add(te)) {
                    euTE.add(te);
                    euMask.add(Integer.valueOf(mask));
                }
            }
        }
    }

    private void coletarSinksEU(List<TileEntityTuboUniversal> rede, List<TileEntity> sinkTE,
            List<Integer> sinkMask, List<Integer> sinkPrio, List<ForgeDirection> sinkDir) {
        // v25: dedupe O(1) por identidade (era List.contains O(n^2) por tick)
        Set<TileEntity> vistos = Collections.newSetFromMap(new IdentityHashMap<TileEntity, Boolean>());
        for (TileEntityTuboUniversal tubo : rede) {
            if (tubo.isInvalid()) continue;
            if (!tubo.energiaLigada) continue;
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                ModoConexao modo = tubo.modos[dir.ordinal()];
                if (modo == null || !modo.isBocal() || !modo.empurra()) continue;

                TileEntity te = tubo.getTile(dir);
                if (te == null || te.isInvalid() || te instanceof TileEntityTuboUniversal) continue;
                // v45: REMOVIDO o pulo dos tiles de RF (IEnergyReceiver /
                // IEnergyProvider do CoFH). Era exatamente isso que deixava
                // a maquina do Industrial Upgrade sem energia: ela implementa
                // AS DUAS APIs (IEnergySink do IC2 pro buffer EU principal +
                // IEnergyHandler do CoFH pro buffer RF), o pulo a excluia do
                // caminho EU e sobrava so o RF. Quem e IEnergySink recebe EU
                // agora — tile CoFH puro nem chega aqui (o instanceof IEnergySink
                // ja filtra), e a maquina mista continua no caminho RF tambem,
                // pro buffer RF dela.
                if (!(te instanceof IEnergySink)) continue;
                int mask = tubo.canais[dir.ordinal()];
                int prio = tubo.prioridade[dir.ordinal()];

                if (modo.isOverall()) {
                    CacheRedeMaquinas redeM = tubo.obterRedeMaquinas(te);
                    for (int k = 0; k < redeM.maquinas.size(); k++) {
                        TileEntity teF = redeM.maquinas.get(k);
                        if (teF == null || teF.isInvalid()) continue;
                        // v45: mesmo fim do pulo CoFH no lote do overall
                        if (teF instanceof IEnergySink && vistos.add(teF)) {
                            sinkTE.add(teF);
                            sinkMask.add(Integer.valueOf(mask));
                            sinkPrio.add(Integer.valueOf(prio));
                            // v45: direcao REAL de onde a energia entra na
                            // maquina (a semantica que a rede do IC2 usa); no
                            // lote, o lado pelo qual o rastro ALCANCOU a
                            // maquina (k==0 = o proprio contato).
                            sinkDir.add(k == 0
                                    ? dir.getOpposite()
                                    : ForgeDirection.getOrientation(redeM.ladosEntrada.get(k).intValue()));
                        }
                    }
                } else if (vistos.add(te)) {
                    sinkTE.add(te);
                    sinkMask.add(Integer.valueOf(mask));
                    sinkPrio.add(Integer.valueOf(prio));
                    sinkDir.add(dir.getOpposite());
                }
            }
        }
    }

    // ============================================================
    // ITENS
    // ============================================================
    private static class ConexaoInventario {
        public final TileEntityTuboUniversal tubo;
        public final IInventory inventario;
        public final int lado;
        public final int canais;
        public final int prioridade;
        public final int retencao;
        /** v26: e um bau? resolvido 1x quando a conexao nasce (antes o teste
         *  de nome de classe rodava a cada passada de cada fonte: 256 passadas
         *  x fontes strings novas por tick). */
        public final boolean bau;
        /** v30: posicao do alvo no mundo — base da ordem de servico por
         *  proximidade (a maquina mais perto da FONTE e servida primeiro). */
        public final int px, py, pz;
        /** v45: e um tile do AE2 com rede viva (interface, drive, p2p —
         * qualquer IGridHost)? Resolvido UMA vez quando a conexao nasce
         * (igual ao campo bau). Destino AE2 NAO roda no rodizio das
         * maquinas: o que sobrar delas e despejado DIRETO no storage da
         * rede ME (1 chamada com o stack inteiro — sem os 9 slots de 64
         * da interface no caminho). */
        public final boolean ae2;
        /** v49: chaves de dedupe PRONTAS desta conexao — a de fonte
         * (inventario + tubo + lado) e a de destino (inventario + canal),
         * os MESMOS valores que eram montados por tick por maquina. Nas
         * conexoes do lote overall elas nascem junto com a conexao
         * (montarConectorasDoLote) e o tick so consulta; nas conexoes
         * criadas por tick (bocal normal, buffer) seguem null e o caminho
         * de sempre monta a string na hora. */
        String chaveFonte = null;
        String chaveDestino = null;
        /** v49: lista de destinos compativeis desta fonte no tick — MESMO
         * conteudo de sempre, agora REUTILIZADA (clear + refill por tick)
         * em vez de nascer nova por fonte por tick: milhares de fontes =
         * zero listas de lixo por tick. */
        ArrayList<ConexaoInventario> compativeisTick = null;

        public ConexaoInventario(TileEntityTuboUniversal t, IInventory i, int lado, int canais, int prioridade, int retencao,
                int px, int py, int pz) {
            this.tubo = t;
            this.inventario = i;
            this.lado = lado;
            this.canais = canais;
            this.prioridade = prioridade;
            this.retencao = retencao;
            this.bau = ehBau(i);
            this.ae2 = ehDestinoME(i);
            this.px = px;
            this.py = py;
            this.pz = pz;
        }
    }

    private static final Comparator<ConexaoInventario> COMPARADOR_PRIORIDADE = new Comparator<ConexaoInventario>() {
        @Override
        public int compare(ConexaoInventario a, ConexaoInventario b) {
            return b.prioridade - a.prioridade; // maior prioridade primeiro
        }
    };

    private void executarTransferenciaItens(List<TileEntityTuboUniversal> rede) {
        // v26: fila de avisos sempre comeca o tick limpa (defensivo)
        this.inventariosAvisar.clear();
        this.bocaisOver.clear();
        // v49: listas do tick REUTILIZADAS (clear mantem a capacidade) — o
        // array de fontes de um lote gigante nao nasce de novo todo tick.
        this.fontesTick.clear();
        this.destinosTick.clear();
        List<ConexaoInventario> fontes = this.fontesTick;
        List<ConexaoInventario> destinos = this.destinosTick;
        buscarInventarios(rede, fontes, destinos);

        if (destinos.isEmpty() || (fontes.isEmpty() && this.bocaisOver.isEmpty())) return;

        // ===== v17: pre-computa os destinos compativeis de cada fonte UMA vez
        // (nao re-filtra canal em cada passada - custo de filtragem igual ao de
        // antes, so a movimentacao se multiplica).
        // v49: a lista de compativeis ACOMPANHA a conexao (clear + refill por
        // tick, MESMO conteudo de sempre) em vez de nascer nova por fonte por
        // tick — milhares de fontes deixaram de gerar milhares de listas de
        // lixo por tick. (A lista paralela continua existindo do mesmo jeito.)
        ArrayList<List<ConexaoInventario>> destinosPorFonte = this.destinosPorFonteTick;
        destinosPorFonte.clear();
        for (int f = 0; f < fontes.size(); f++) {
            ConexaoInventario conexaoFonte = fontes.get(f);
            ArrayList<ConexaoInventario> comp;
            if (conexaoFonte != null && conexaoFonte.compativeisTick != null) {
                comp = conexaoFonte.compativeisTick;
                comp.clear();
            } else {
                comp = new ArrayList<ConexaoInventario>();
                if (conexaoFonte != null) conexaoFonte.compativeisTick = comp;
            }
            if (conexaoFonte != null && conexaoFonte.inventario != null) {
                for (int d = 0; d < destinos.size(); d++) {
                    ConexaoInventario dest = destinos.get(d);
                    if (dest == null || dest.inventario == null || dest.inventario == conexaoFonte.inventario) continue;
                    if (!canaisCompativeis(conexaoFonte.canais, dest.canais)) continue;
                    comp.add(dest);
                }
                // ===== v32: ORDEM DE SERVICO PELO CAMINHO DA REDE =====
                // A fila e a ordem em que a REDE descobre as maquinas a
                // partir do bocal — o BFS do overall ja entrega a lista
                // assim (maquina do bocal primeiro, depois as que ela toca,
                // e assim por diante = a ordem do rastro). NAO se ordena
                // por distancia em linha reta: na minhoca/zigue-zague a
                // linha reta EMBARALHAVA a fila — a cabeca E A CAUDA da
                // minhoca ficam perto do bocal (as duas contavam como
                // "perto") e o MEIO da minhoca (as voltas mais afastadas)
                // caia pro fim da fila. Era o bug do teste das 73 maquinas
                // com 32 itens: encheu as 21 primeiras + as 11 ultimas
                // (21+11=32, conta exata) e deixou as 41 do MEIO vazias —
                // quando o certo era encher 1, 2, 3... ate a 32 e deixar
                // as 41 ULTIMAS vazias. Ordem do rastro = a do BFS = custo
                // ZERO: a lista ja vem pronta do cache (1x/segundo); nem
                // tem mais sort aqui (o sort por linha reta custava 1
                // varredura por fonte por tick — tirar e anti-lag de graca).
                // Deterministico: mesma rede = mesma ordem, todo tick.
            }
            destinosPorFonte.add(comp);
        }

        // ===== v30: memo de saturacao POR FONTE, valido o tick inteiro =====
        // Item que TODA a rede recusou (nenhuma maquina aceitou nada dele)
        // nao e re-sondado neste tick: a rede nao muda no meio dele (so este
        // metodo insere, e quem recusou uma vez recusa de novo — maquina so
        // esvazia no tick DELA). Com 20 packs e rede cheia eram 20 varreduras
        // de 5600 maquinas POR PASSADA (256 passadas!); agora e 1 sonda por
        // tipo de item por bau por TICK. Anti-lag.
        // v49: a lista interna so NASCE quando a fonte de fato recusa algo
        // (rede saudavel = zero alocacao; milhares de fontes nao geram mais
        // milhares de listas vazias por tick — era chuva de GC pura).
        ArrayList<List<ItemStack>> saturadosPorFonte = this.saturadosPorFonteTick;
        saturadosPorFonte.clear();
        for (int sf = 0; sf < fontes.size(); sf++) saturadosPorFonte.add(null);

        // ===== v17: MULTI-PASS =====
        // 1 passada movia no max 64 itens/slot (1 stack). Varias passadas
        // empilham: 256 passadas = ~16.384 itens/tick POR SLOT. Se uma passada
        // inteira nao mover NADA, para IMEDIATAMENTE (parado = custo zero).
        int passes = TuboRapido.passesItensPorTick;
        long movidoTotal = 0L;

        if (!this.bocaisOver.isEmpty() && !destinos.isEmpty()) {
            movidoTotal += this.transferirDosBocaisOver(destinos);
        }

        for (int pass = 0; pass < passes; pass++) {
            long movidoPass = 0L;

            for (int f = 0; f < fontes.size(); f++) {
                ConexaoInventario conexaoFonte = fontes.get(f);
                if (conexaoFonte == null || conexaoFonte.tubo == null || conexaoFonte.inventario == null) continue;

                List<ConexaoInventario> destinosComp = destinosPorFonte.get(f);
                if (destinosComp == null || destinosComp.isEmpty()) continue;

                TileEntityTuboUniversal tuboFonte = conexaoFonte.tubo;
                IInventory inventarioFonte = conexaoFonte.inventario;

                try {
                    // v23: RESERVA FORA DOS BAUS (pedido do Cassi). Bau —
                    // vanilla, bau grande ou de mod (Iron Chests etc.) — NAO
                    // tem mais reserva nenhuma: o tubo drena TUDO. A reserva
                    // X/slot continua valendo pra fornalhas/maquinas
                    // multi-slot (Mekanism e cia).
                    int retencaoEfetiva = conexaoFonte.retencao;
                    if (retencaoEfetiva > 0 && conexaoFonte.bau) {
                        retencaoEfetiva = 0; // bau: sem reserva, drena tudo
                    }

                    int tamanho = inventarioFonte.getSizeInventory();
                    // v30: memo de saturacao desta fonte (ver saturadosPorFonte)
                    List<ItemStack> itensSaturados = saturadosPorFonte.get(f);
                    for (int i = 0; i < tamanho; i++) {
                        ItemStack stackNaFonte = inventarioFonte.getStackInSlot(i);

                        if (stackNaFonte == null || stackNaFonte.stackSize <= 0) continue;
                        if (stackNaFonte.getItem() == null) continue;

                        if (itemSaturado(stackNaFonte, itensSaturados)) continue;

                        if (!podeExtrairDaFonte(inventarioFonte, stackNaFonte, i)) continue;
                        // v40: fonte = buffer de um tubo (o inventario E o
                        // proprio tubo)? Filtro do tubo NAO se aplica: o item
                        // ja foi aceito dentro dele quando a maquina empurrou.
                        if (inventarioFonte != tuboFonte && !tuboFonte.checarFiltro(stackNaFonte)) continue;

                        // retencao: a fonte sempre retem o minimo por slot
                        // (baus chegam aqui com retencaoEfetiva = 0)
                        int limite = stackNaFonte.stackSize - retencaoEfetiva;
                        if (limite <= 0) continue;

                        ItemStack paraMover = stackNaFonte.copy();
                        if (paraMover.getItem() == null) continue;
                        if (paraMover.stackSize > limite) paraMover.stackSize = limite;

                        int stackSizeAntes = paraMover.stackSize;
                        ItemStack restante = inserirNosDestinosComPrioridade(paraMover, destinosComp, inventarioFonte);

                        int movido = stackSizeAntes - (restante != null ? restante.stackSize : 0);
                        if (movido > 0) {
                            stackNaFonte.stackSize -= movido;
                            if (stackNaFonte.stackSize <= 0) {
                                inventarioFonte.setInventorySlotContents(i, null);
                            } else {
                                inventarioFonte.setInventorySlotContents(i, stackNaFonte);
                            }
                            this.inventariosAvisar.add(inventarioFonte);
                            movidoPass += movido;
                            // icone do ultimo item que passou
                            if (this.itemDemo == null || !this.itemDemo.isItemEqual(stackNaFonte)) {
                                this.itemDemo = stackNaFonte.copy();
                                this.itemDemo.stackSize = 1;
                            }
                        } else {
                            // movido == 0: nenhum destino aceitou ESTE item
                            // (todos cheios pra ele) — os proximos slots com
                            // o mesmo item sao pulados no resto desta passada
                            // (v49: a lista so nasce AGORA, na primeira recusa
                            // desta fonte no tick — rede saudavel nao aloca)
                            if (itensSaturados == null) {
                                itensSaturados = new ArrayList<ItemStack>(4);
                                saturadosPorFonte.set(f, itensSaturados);
                            }
                            itensSaturados.add(stackNaFonte);
                        }
                    }
                } catch (Exception e) {
                    // inventario de mod exotico que lancou erro: segue o servidor vivo
                }
            }

            movidoTotal += movidoPass;

            // Passada inteira sem mover nada = nao ha mais itens: para NA HORA.
            if (movidoPass <= 0L) break;
        }

        // v26: entrega os avisos EM LOTE — 1 markDirty por bau tocado no
        // tick INTEIRO (todas as passadas juntas), nao 1 por slot movido.
        if (!this.inventariosAvisar.isEmpty()) {
            for (IInventory invAvisar : this.inventariosAvisar) {
                try {
                    if (invAvisar != null) invAvisar.markDirty();
                } catch (Exception e) {
                    // bau de mod exotico que explode no aviso: servidor segue vivo
                }
            }
            this.inventariosAvisar.clear();
        }

        this.itensTransferidoTick += movidoTotal;
        // (v31: o cursor do robin-round anda por VOLTA dentro de
        // inserirNosDestinos — e toda rodada nova comeca na maquina mais
        // perto do bocal; ver la.)
    }

    private long transferirDosBocaisOver(List<ConexaoInventario> destinos) {
        long total = 0L;
        for (int b = 0; b < this.bocaisOver.size(); b++) {
            ConexaoInventario bocal = this.bocaisOver.get(b);
            if (bocal == null || bocal.tubo == null) continue;

            ArrayList<ConexaoInventario> comp = new ArrayList<ConexaoInventario>();
            for (int d = 0; d < destinos.size(); d++) {
                ConexaoInventario dest = destinos.get(d);
                if (dest == null || dest.inventario == null) continue;
                if (!canaisCompativeis(bocal.canais, dest.canais)) continue;
                comp.add(dest);
            }
            if (comp.isEmpty()) continue;

            int fornecido = 1000000;
            // v44: o lote e criado UMA vez por bocal e so o stackSize e
            // ajustado a cada volta (eram milhares de "new ItemStack" por
            // tick por bocal no teto de sempre — chuva de GC a toa; o
            // inserirEmUmDestino nunca guarda a stack que recebe, so a
            // decrementa, entao reutilizar e seguro).
            ItemStack lote = new ItemStack(Blocks.cobblestone, 1);

            // ===== v45: DESPEJO GIGANTE NAS INTERFACES DO APPLIED =====
            // O teto inteiro em UMA unica chamada por interface, direto no
            // storage da rede ME (a API do AE2 aceita a stack gigante). Era
            // exatamente aqui que nascia o peso com varios tubos e varias
            // interfaces: milhares de lotes de 64 batendo nos slots, cada
            // um com a varredura de slots em cima. O que nao couber na
            // rede (cheia) ou nao for AE2 segue pro loop de lotes de
            // sempre, identico.
            CacheAE2 cAe2 = cacheAE2();
            if (cAe2.ok) {
                for (int d = 0; d < comp.size() && fornecido > 0; d++) {
                    ConexaoInventario dest = comp.get(d);
                    if (dest == null || dest.inventario == null || !dest.ae2) continue;
                    if (!dest.tubo.checarFiltro(lote)) continue;
                    try {
                        long entrou = injetarNaRedeME(dest.inventario, dest.lado, lote, fornecido);
                        if (entrou > 0L) {
                            total += entrou;
                            fornecido -= (int) Math.min(entrou, (long) fornecido);
                        }
                    } catch (Throwable ignorado) {
                    }
                }
            }

            while (fornecido > 0) {
                lote.stackSize = Math.min(64, fornecido);
                int antes = lote.stackSize;
                for (int d = 0; d < comp.size() && lote.stackSize > 0; d++) {
                    ConexaoInventario dest = comp.get(d);
                    if (dest == null || dest.tubo == null || dest.inventario == null) continue;
                    if (!dest.tubo.checarFiltro(lote)) continue;
                    try {
                        inserirEmUmDestino(lote, dest.inventario, dest.lado);
                    } catch (Throwable ignorado) {
                    }
                }
                int movido = antes - lote.stackSize;
                if (movido <= 0) break;
                total += movido;
                fornecido -= movido;
            }
        }
        if (total > 0L) {
            this.itemDemo = new ItemStack(Blocks.cobblestone, 1);
        }
        return total;
    }

    /**
     * v30: mesmo item+meta+NBT? (base do memo de saturacao — dois stacks do
     * mesmo pack se comportam igual na insercao; NBT diferente pode se
     * comportar diferente, entao NBT entra na comparação).
     */
    private static boolean mesmoTipoDeItem(ItemStack a, ItemStack b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a.getItem() != b.getItem() || a.getItemDamage() != b.getItemDamage()) return false;
        if (a.hasTagCompound()) {
            return b.hasTagCompound() && a.getTagCompound().equals(b.getTagCompound());
        }
        return !b.hasTagCompound();
    }

    /** v30: algum dos itens ja recusados pela rede e deste mesmo tipo? */
    private static boolean itemSaturado(ItemStack stack, List<ItemStack> saturados) {
        if (saturados == null) return false; // v49: lista preguicosa — nasce na 1a recusa
        for (int i = 0; i < saturados.size(); i++) {
            if (mesmoTipoDeItem(stack, saturados.get(i))) return true;
        }
        return false;
    }

    /**
     * v23: e um BAU? (vanilla, bau grande ou bau de mod tipo Iron Chests).
     * Bau NAO tem reserva — o tubo drena tudo; reserva (X por slot) e coisa
     * de fornalha/maquina multi-slot. Pega tambem os baus de mods pelo nome
     * da classe (TileEntityIronChest, TileEntityCopperChest...).
     * v30: cache do teste POR CLASSE — com 5600 maquinas por tick o teste
     * de nome de classe (2 strings alocadas por chamada) virava chuva de
     * GC; por classe e consulta O(1) sem alocacao nenhuma.
     */
    private static final IdentityHashMap<Class<?>, Boolean> cacheEhBau = new IdentityHashMap<Class<?>, Boolean>();

    private static boolean ehBau(IInventory inv) {
        if (inv == null) return false;
        if (inv instanceof TileEntityChest || inv instanceof InventoryLargeChest) return true;
        Class<?> classe = inv.getClass();
        Boolean emCache = cacheEhBau.get(classe);
        if (emCache != null) return emCache.booleanValue();
        String nome = classe.getName();
        boolean resultado = nome != null && nome.toLowerCase().contains("chest");
        cacheEhBau.put(classe, Boolean.valueOf(resultado));
        return resultado;
    }

    // ============================================================
    // v45: FAST-PATH DO APPLIED ENERGISTICS 2 (injeçao direta na rede ME)
    // ============================================================
    // Uma interface do AE2 tem 9 slots de 64 — o teto fisico da entrega
    // via slots. O fast-path entrega o que sobrou das maquinas DIRETO no
    // storage da rede ME (a MESMA chamada que a interface faz para drenar
    // os proprios slots), com o stack INTEIRO de uma vez — a API do AE2
    // aceita contagens gigantes numa unica stack, entao um bau inteiro
    // some num tick so, como sempre deveria. Tudo por reflexao resolvida
    // UMA vez (o mesmo padrao do gas do Mekanism); AE2 ausente ou API
    // desconhecida = fast-path desligado para sempre e o caminho de slots
    // de sempre — custo zero, risco zero, nada muda.
    private static final class CacheAE2 {
        boolean resolvido = false;
        boolean ok = false;
        Class<?> classeGridHost;
        Class<?> classeStorageGrid;
        Method mGetGridNode;
        Method mGetGrid;
        Method mGetCache;
        Method mGetItemInv;
        Method mInstance;
        Method mStorage;
        Method mCreateStack;
        Method mSetSize;
        Method mGetSize;
        Object enumModulate;
        Object sourceGlobal;
        Constructor<?> ctorSource;
    }

    private static final CacheAE2 CACHE_AE2 = new CacheAE2();

    /** v45: o injectItems da instancia de storage da rede, cacheado por classe. */
    private static final IdentityHashMap<Class<?>, Method> cacheInjectME = new IdentityHashMap<Class<?>, Method>();

    private static CacheAE2 cacheAE2() {
        CacheAE2 c = CACHE_AE2;
        if (c.resolvido) return c;
        c.resolvido = true;
        try {
            Class<?> classeGridHost = Class.forName("appeng.api.networking.IGridHost");
            Class<?> classeNode = Class.forName("appeng.api.networking.IGridNode");
            Class<?> classeGrid = Class.forName("appeng.api.networking.IGrid");
            Class<?> classeStorageGrid = Class.forName("appeng.api.storage.IStorageGrid");
            Class<?> classeApi = Class.forName("appeng.api.AEApi");
            Class<?> classeStorage = Class.forName("appeng.api.storage.IStorage");
            Class<?> classeIaeStack = Class.forName("appeng.api.storage.data.IAEStack");
            Class<?> classeActionable = Class.forName("appeng.api.config.Actionable");
            Class<?> classeSource = Class.forName("appeng.api.networking.security.BaseActionSource");

            c.classeGridHost = classeGridHost;
            c.classeStorageGrid = classeStorageGrid;
            c.mGetGridNode = classeGridHost.getMethod("getGridNode", ForgeDirection.class);
            c.mGetGrid = classeNode.getMethod("getGrid");
            c.mGetCache = classeGrid.getMethod("getCache", Class.class);
            c.mGetItemInv = classeStorageGrid.getMethod("getItemInventory");
            c.mInstance = classeApi.getMethod("instance");
            c.mStorage = classeApi.getMethod("storage");
            c.mCreateStack = classeStorage.getMethod("createItemStack", ItemStack.class);
            c.mSetSize = classeIaeStack.getMethod("setStackSize", long.class);
            c.mGetSize = classeIaeStack.getMethod("getStackSize");
            c.enumModulate = classeActionable.getField("MODULATE").get(null);

            Method[] paraAcelerar = { c.mGetGridNode, c.mGetGrid, c.mGetCache, c.mGetItemInv,
                    c.mInstance, c.mStorage, c.mCreateStack, c.mSetSize, c.mGetSize };
            for (int i = 0; i < paraAcelerar.length; i++) {
                try { paraAcelerar[i].setAccessible(true); } catch (Throwable t) {}
            }

            // fonte da acao (o 3o parametro do injectItems): BaseActionSource
            // sem args nos forks novos; nos classicos, MachineSource(host) por
            // chamada. Nenhum dos dois = fast-path desligado (fallback slots).
            try {
                c.sourceGlobal = classeSource.getConstructor().newInstance();
            } catch (Throwable t) {
                try {
                    Class<?> machineSource = Class.forName("appeng.api.networking.security.MachineSource");
                    Constructor<?>[] kt = machineSource.getConstructors();
                    for (int i = 0; i < kt.length; i++) {
                        Class<?>[] ps = kt[i].getParameterTypes();
                        if (ps.length == 1 && !ps[0].isPrimitive()) {
                            c.ctorSource = kt[i];
                            break;
                        }
                    }
                } catch (Throwable t2) {
                }
            }
            if (c.sourceGlobal == null && c.ctorSource == null) return c; // fica desligado

            c.ok = true;
        } catch (Throwable t) {
            c.ok = false;
        }
        return c;
    }

    /** v45: o inventario e um tile do AE2 ligado a uma rede (interface, p2p...)? */
    private static boolean ehDestinoME(IInventory inv) {
        if (inv == null || !(inv instanceof TileEntity)) return false;
        CacheAE2 c = cacheAE2();
        return c.ok && c.classeGridHost.isInstance(inv);
    }

    /**
     * v45: injeta direto no storage da rede ME da qual o tile participa.
     * Devolve quanto entrou de fato (0 = nao rolou: sem AE2, rede morta,
     * rede cheia — o chamador cai no caminho de slots de sempre).
     */
    private long injetarNaRedeME(IInventory destino, int lado, ItemStack item, long quantidade) {
        if (destino == null || item == null || quantidade <= 0) return 0L;
        CacheAE2 c = cacheAE2();
        if (!c.ok || !c.classeGridHost.isInstance(destino)) return 0L;
        try {
            // no da rede: primeiro pelo lado do contato, depois UNKNOWN
            Object node = null;
            try {
                node = c.mGetGridNode.invoke(destino, ForgeDirection.getOrientation(lado));
            } catch (Throwable t) {
                node = null;
            }
            if (node == null) {
                try {
                    node = c.mGetGridNode.invoke(destino, ForgeDirection.UNKNOWN);
                } catch (Throwable t) {
                    node = null;
                }
            }
            if (node == null) return 0L;

            Object grid = c.mGetGrid.invoke(node);
            if (grid == null) return 0L;

            Object storageGrid = c.mGetCache.invoke(grid, c.classeStorageGrid);
            if (storageGrid == null) return 0L;

            Object itemInv = c.mGetItemInv.invoke(storageGrid);
            if (itemInv == null) return 0L;

            Method mInj = cacheInjectME.get(itemInv.getClass());
            if (mInj == null) {
                Method[] todos = itemInv.getClass().getMethods();
                for (int i = 0; i < todos.length; i++) {
                    if (!todos[i].getName().equals("injectItems")) continue;
                    if (todos[i].getParameterTypes().length != 3) continue;
                    mInj = todos[i];
                    break;
                }
                if (mInj == null) return 0L;
                try { mInj.setAccessible(true); } catch (Throwable t) {}
                cacheInjectME.put(itemInv.getClass(), mInj);
            }

            Object source = c.sourceGlobal;
            if (source == null && c.ctorSource != null) {
                source = c.ctorSource.newInstance(destino);
            }
            if (source == null) return 0L;

            Object api = c.mInstance.invoke(null);
            if (api == null) return 0L;
            Object storage = c.mStorage.invoke(api);
            if (storage == null) return 0L;
            Object iae = c.mCreateStack.invoke(storage, item);
            if (iae == null) return 0L;
            c.mSetSize.invoke(iae, Long.valueOf(quantidade));

            Object resto = mInj.invoke(itemInv, iae, c.enumModulate, source);
            long sobrou = (resto == null) ? 0L : ((Number) c.mGetSize.invoke(resto)).longValue();
            long entrou = quantidade - sobrou;
            return entrou > 0L ? entrou : 0L;
        } catch (Throwable t) {
            return 0L;
        }
    }

    /** v15: cascata por prioridade (todas iguais = caminho unico classico). */
    private ItemStack inserirNosDestinosComPrioridade(ItemStack item, List<ConexaoInventario> destinos, IInventory fonteAtual) {
        boolean mesmaPrio = true;
        int p0 = destinos.get(0).prioridade;
        for (int i = 1; i < destinos.size(); i++) {
            if (destinos.get(i).prioridade != p0) {
                mesmaPrio = false;
                break;
            }
        }
        if (mesmaPrio) {
            return inserirNosDestinos(item, destinos, fonteAtual);
        }

        Collections.sort(destinos, COMPARADOR_PRIORIDADE);

        ItemStack restante = item;
        int i = 0;
        while (i < destinos.size() && restante != null && restante.stackSize > 0) {
            int prio = destinos.get(i).prioridade;
            int j = i;
            while (j < destinos.size() && destinos.get(j).prioridade == prio) j++;
            restante = inserirNosDestinos(restante, destinos.subList(i, j), fonteAtual);
            i = j;
        }
        return restante;
    }

    /**
     * v30: RODIZIO POR RODADAS, CONSCIENTE DO CONTEUDO DE CADA MAQUINA.
     *
     * Regras (o "RobinRound perfeito"):
     *  1. Cada maquina recebe 1 item por vez: um pack de 64 itens enche 64
     *     maquinas com 1 cada, na ordem da fila — e a fila e a ordem do
     *     RASTRO da rede (BFS do bocal: 1, 2, 3... na ordem do caminho).
     *  2. O cursor anda 1 posicao POR MAQUINA SERVIDA, na hora: o proximo
     *     stack do mesmo bau continua exatamente na maquina SEGUINTE (20
     *     packs de 64 = 1280 maquinas com 1 cada — nao 20 compressas
     *     empilhadas nas mesmas 64 maquinas de sempre).
     *  3. Antes de servir, CONTA quantos itens DAQUELE TIPO a maquina ja
     *     tem (compressa nao conta como redstone: cada item e reconhecido
     *     por ele mesmo). Maquina mais cheia que a menos cheia da fila e
     *     PULADA — ninguem recebe o 2o antes de a ultima maquina receber
     *     o 1o. Maquina cheia (slot no maximo) e pulada igual.
     *  4. Se o rodizio nivelado travar (o nivel subiu = rodada completa),
     *     entra o resgate: 1 por maquina que esteja no NIVEL NOVO (teto
     *     minimo + 1) — cobre rede ja enviesada e bau-destino sem empurrar
     *     item pra maquina mais cheia que a rodada. Se nem isso mexer, o
     *     item volta pra fonte e o memo de saturacao segura o resto do tick.
     *  5. v31: TODA rodada comeca na maquina MAIS PERTO do bocal (indice 0
     *     da lista = a 1a que a rede alcansa pelo CAMINHO, nao em linha
     *     reta — v32). O cursor so continua a rodada
     *     do MESMO tipo de item (anti-lag do multi-stack: 54 packs no bau
     *     nao re-sondam as ja servidas); rodada nova — outro tipo de item
     *     ou nivel que subiu — comeca do inicio outra vez. Era o bug da
     *     fileira de 32: sobravam vazias NO MEIO em vez de sobrarem as
     *     mais longe; e a rodada do +1 comecava "no meio" em vez de
     *     comecar na mais perto do bocal.
     */
    private ItemStack inserirNosDestinos(ItemStack item, List<ConexaoInventario> todosDestinos, IInventory fonteAtual) {
        try {
            if (item == null || item.stackSize <= 0 || todosDestinos == null || todosDestinos.isEmpty()) return item;

            int numDestinos = todosDestinos.size();
            int tocados = 0;
            boolean progresso = true;
            boolean porNivel = true;

            // ===== v52: REDE DE BAUS = PACKS INTEIROS =====
            // BaU (vanilla, Iron Chests e afins) e PATIO, nao maquina:
            // nivelamento de 1 item por volta nao faz sentido pra ele — e
            // era isso que segurava o fluxo em ~2 itens POR CHAMADA por
            // destino (o dono mediu 15 packs/tick com passadas de sobra: o
            // teto era o rodizio, nao as passadas). Se nenhum destino
            // nao-AE2 e maquina, o rodizio nivelado NEM RODA: cada bau
            // engole o stack INTEIRO numa unica chamada (o
            // inserirEmUmDestino ja espalha por varios slots sozinho),
            // com rodizio de cursor por bau e volta por stack. Se sobrou
            // algo (baus cheios), cai no caminho de sempre: o rodizio nao
            // serve ninguem (baus pulados) e o despejo AE2 cuida do resto.
            boolean temMaquina = false;
            for (int i = 0; i < numDestinos; i++) {
                ConexaoInventario dest = todosDestinos.get(i);
                if (dest == null || dest.inventario == null || dest.ae2) continue;
                if (!dest.bau) { temMaquina = true; break; }
            }
            if (!temMaquina) {
                despejarPacksNosBaus(item, todosDestinos);
                if (item.stackSize <= 0) return null;
                // sobrou (baus cheios ou filtro recusou): sem AE2 na rede,
                // devolve pra fonte NA HORA — nao roda rodizio nenhum; com
                // AE2 na rede, segue o fluxo: o rodizio ali embaixo pula
                // bau (e maquina nao existe), nao mexe em nada e o despejo
                // AE2 cuida do resto com a guarda dele.
                boolean temAe2 = false;
                for (int i = 0; i < numDestinos; i++) {
                    ConexaoInventario dest = todosDestinos.get(i);
                    if (dest != null && dest.inventario != null && dest.ae2) { temAe2 = true; break; }
                }
                if (!temAe2) return item;
            }

            // ===== v44: QUEM RECUSOU, SAI DA CONTA =====
            // Maquina que recusou receber ATE 1 item deste tipo nao pode
            // recebe-lo em quantidade nenhuma (a sonda e o pedido MINIMO
            // possivel). Ela sai do rodizio E da conta do nivel minimo pelo
            // resto DESTA chamada — sem isso ela prendia o minimo em 0 pra
            // sempre (o nivel DELA nunca sobe) e o resto do lote parava no
            // minimo+1 com o resto do stack voltando pro bau, todo tick.
            // Era o bug das fornalhas: cobblestone assando em 2 de 10,
            // minerio de ferro no overall — as 8 vazias recebiam SO 2 cada
            // ("como se visse que ja tem 1 tipo de item na rede") e o resto
            // ficava paradinho no bau. A recusa vale so nesta chamada: no
            // tick seguinte a maquina e sondada de novo (esvaziou/abriu
            // slot, volta ao rodizio na hora).
            IdentityHashMap<IInventory, Boolean> recusaram = null;
            boolean minPoluido = false;

            // ===== v44: SONDA REUTILIZADA =====
            // 1 copia por chamada em vez de 1 por item movido (o caminho
            // quente do rodizio). Seguro: inserirEmUmDestino NUNCA guarda a
            // stack que recebe — os 3 caminhos (pattern, upgrade, slots)
            // todos copiam antes de armazenar; aqui ela so e decrementada.
            ItemStack sonda = item.copy();
            sonda.stackSize = 1;

            // v30: dica do nivel da rodada anterior DESTE item. Sem ela, a
            // maquina logo a frente do cursor (que pode ser das mais cheias)
            // viraria "a menos cheia" e seria servida de novo. A dica e so
            // um teto: nivel menor encontrado na varredura derruba o minimo
            // na hora.
            int nivelMinimo = -1;
            if (this.nivelHintItem != null && mesmoTipoDeItem(item, this.nivelHintItem)) {
                nivelMinimo = this.nivelHintItens;
            }

            // v31: RODADA NOVA COMECA NA MAQUINA MAIS PERTO DO BOCAL (indice 0
            // da lista, que chega aqui ordenada da mais perto da fonte pra
            // mais longe). O cursor so guarda a CONTINUACAO da rodada do
            // MESMO tipo de item: stack de OUTRO tipo = rodada nova = comeca
            // do inicio. Era o bug da fileira de 32 maquinas / 30 circuitos:
            // a rodada comecava onde o cursor velho (de outro fluxo) tinha
            // parado, no MEIO da fila — encheu as 4 primeiras e as 26 ultimas
            // e deixou 2 vazias NO MEIO, em vez de encher da mais perto pra
            // mais longe e deixar as 2 ULTIMAS vazias.
            if (this.cursorTipoItem == null || !mesmoTipoDeItem(item, this.cursorTipoItem)) {
                roundRobinIndexItens = 0;
            }

            while (progresso && item.stackSize > 0) {
                progresso = false;
                int ultimoServidoVolta = -1;

                // v44: o minimo estava na mao de quem recusou? Esquece o
                // valor e recalcula pela janela do cursor contando SO quem
                // ainda aceita — senao as que aceitam ficam presas acima de
                // um minimo que ninguem consegue subir.
                if (minPoluido) {
                    nivelMinimo = -1;
                    minPoluido = false;
                }

                for (int i = 0; i < numDestinos; i++) {
                    if (item.stackSize <= 0) break;
                    int idx = (roundRobinIndexItens + i) % numDestinos;
                    ConexaoInventario conexaoDestino = todosDestinos.get(idx);

                    if (conexaoDestino == null || conexaoDestino.tubo == null || conexaoDestino.inventario == null) continue;
                    // v45: destino AE2 nao roda no rodizio das maquinas —
                    // rede ME aceita o stack inteiro ("nivel" nao faz
                    // sentido) e uma interface na conta do minimo prenderia
                    // o nivel em 0 de novo (o bug das fornalhas renascido).
                    // O despejo direto no fim da chamada cuida dela.
                    if (conexaoDestino.ae2) continue;
                    // v52: BAU tambem nao roda no rodizio nivelado das
                    // MAQUINAS — bau e patio, engole o excesso em packs
                    // INTEIROS no despejo aqui de baixo (antes so AE2
                    // tinha esse privilegio; bau "competia" por nivel com
                    // fornalha e podia segurar item na forca, 1 a 1).
                    if (conexaoDestino.bau) continue;
                    if (!conexaoDestino.tubo.checarFiltro(item)) continue;
                    // v44: quem recusou este item nesta chamada nem entra na
                    // conta (e nao e sondado de novo — a recusa ja foi paga)
                    if (recusaram != null && recusaram.containsKey(conexaoDestino.inventario)) continue;

                    if (porNivel) {
                        int nivel = contarItemNoInventario(conexaoDestino.inventario, item);
                        if (nivelMinimo == -1 || nivel < nivelMinimo) nivelMinimo = nivel;
                        if (nivel > nivelMinimo) continue; // mais cheia que a menos cheia: espera
                    } else {
                        // v31: resgate (o antigo "FIFO puro") agora respeita o
                        // teto nivel-minimo + 1: serve so quem esta no NIVEL
                        // NOVO (membro da rodada que fechou). Maquina mais
                        // cheia que a rodada continua esperando — a regra de
                        // ouro (ninguem recebe o 2o antes de TODAS terem o
                        // 1o) vale no resgate tambem.
                        int nivel = contarItemNoInventario(conexaoDestino.inventario, item);
                        if (nivelMinimo < 0) {
                            // v44: o minimo foi ESQUECIDO (poluido por
                            // recusa) — o resgate recalcula ele aqui em vez
                            // de morrer. Sem isto a volta de resgate com
                            // minimo -1 pulava TODO MUNDO (o "min < 0"
                            // antigo era codigo defensivo morto — nunca
                            // acontecia na v43 — que virou armadilha com o
                            // reset da v44: a rede travava no 3).
                            nivelMinimo = nivel;
                        } else if (nivel > nivelMinimo + 1) {
                            continue;
                        }
                    }

                    sonda.stackSize = 1;
                    ItemStack naoInserido = inserirEmUmDestino(sonda, conexaoDestino.inventario, conexaoDestino.lado);
                    if (naoInserido == null || naoInserido.stackSize <= 0) {
                        item.stackSize--;
                        tocados++;
                        progresso = true;
                        ultimoServidoVolta = idx;
                    } else {
                        // v44: recusou ATÉ 1 item — registra a recusa desta
                        // chamada e marca o minimo como suspeito (pode estar
                        // nas maos dela)
                        if (recusaram == null) recusaram = new IdentityHashMap<IInventory, Boolean>(8);
                        if (recusaram.put(conexaoDestino.inventario, Boolean.TRUE) == null) {
                            minPoluido = true;
                        }
                    }
                }

                // v31: o cursor marca o FIM DESTA VOLTA — o proximo stack do
                // MESMO tipo continua na maquina seguinte (o anti-lag do
                // multi-stack: 54 packs no bau nao re-sondam as ja servidas).
                // Volta que fecha o circulo inteiro (ultima servida = fim da
                // lista) cai em 0 sozinha: a rodada seguinte comeca na mais
                // perto. (O v30 somava "+tocados" no fim da chamada inteira:
                // numa chamada que atravessava o fim de rodada, contava as
                // maquinas da rodada ANTERIOR junto e o cursor pulava maquinas.)
                if (ultimoServidoVolta >= 0) {
                    roundRobinIndexItens = (ultimoServidoVolta + 1) % numDestinos;
                }

                // rodizio nivelado travou (o nivel subiu = rodada completa):
                // resgate, 1 por maquina no nivel novo
                if (!progresso && porNivel && item.stackSize > 0) {
                    // v31: rodada fechou = a PROXIMA rodada (a do +1) comeca
                    // na maquina MAIS PERTO do bocal — nao onde o cursor
                    // parou (era o "pegou as do meio primeiro" do +1).
                    roundRobinIndexItens = 0;
                    porNivel = false;
                    progresso = true;
                }
            }

            // memoriza o nivel desta rodada pro proximo stack do mesmo item
            // (v44: so se o minimo nao estava poluido por recusa — minimo
            // poluido nao e confiavel, melhor re-sondar no proximo stack)
            if (porNivel && nivelMinimo >= 0 && !minPoluido) {
                ItemStack marca = item.copy();
                marca.stackSize = 1;
                this.nivelHintItem = marca;
                this.nivelHintItens = nivelMinimo;
            } else {
                this.nivelHintItem = null; // rodada de resgate: nivel nao confiavel
            }

            // v31: guarda de que TIPO e a continuacao: o proximo stack do
            // MESMO tipo continua na maquina seguinte (cursor por volta,
            // la em cima); de outro tipo, a rodada comeca do 0 (mais perto
            // do bocal) — o reset no comeco cuida disso.
            if (tocados > 0) {
                ItemStack marcaCursor = item.copy();
                marcaCursor.stackSize = 1;
                this.cursorTipoItem = marcaCursor;
            }

            // ===== v52: EXCESSO DA RODADA = PACKS INTEIROS NOS BAUS =====
            // A rodada nivelada ali em cima e DAS MAQUINAS (prioridade
            // absoluta delas, como sempre). O que sobrou dela nao fica
            // mais quicando pra fonte esperando a passada seguinte: os
            // BAUS da rede engolem o excesso em packs inteiros AGORA —
            // patio e pra isso. O despejo AE2 logo abaixo continua com a
            // guarda dele de sempre (so quando NINGUEM mexeu nada).
            if (item.stackSize > 0) {
                despejarPacksNosBaus(item, todosDestinos);
            }

            // ===== v45/v51: DESPEJO DIRETO NA REDE ME (destinos AE2) =====
            // SO o que as maquinas nao quiseram DESTE STACK: se o rodizio
            // moveu qualquer coisa (tocados > 0), o resto volta pra fonte e
            // volta a ser processado na passada seguinte — as maquinas tem
            // prioridade ABSOLUTA e lotam primeiro, o excesso e que vai pro
            // sistema ME (sem essa guarda, cada stack vazava a maior parte
            // pra rede e as maquinas ficavam na meta forca — o bug das
            // "2 por maquina" de novo, disfarçado). O stack que o rodizio
            // nao conseguiu mover NADA (maquinas cheias, ou tipo recusado
            // por todas) segue pro despejo AE2, agora em DUAS FASES:
            //
            // (1) STORAGE DA REDE ME: 1 chamada com o stack inteiro, sem os
            //     9 slots de 64 no caminho. Rede cheia devolve o resto.
            // (2) v51: SLOTS DAS INTERFACES (o caminho de sempre — patterns
            //     nos slots de pattern, upgrades no de upgrade, o resto nos
            //     slots de storage): agora e um RODIZIO NIVELADO igual ao das
            //     maquinas — 1 item por interface por volta, a menos cheia
            //     primeiro (nivel), e o cursor guarda a continuacao: o stack
            //     SEGUINTE do mesmo tipo comeca na interface SEGUINTE, nao
            //     na primeira da lista de novo. Era o bug da parede de 112
            //     interfaces: cada stack enchia as primeiras da lista
            //     (patterns repetidos numa interface enquanto as outras
            //     ficavam vazias) porque a ordem era fixa e sem cursor.
            //     Detalhe honesto do nivel: o de patterns e um sub-inventario
            //     que o conta-itens nao ve — pra pattern o nivel le 0 pra
            //     todo mundo e quem espalha e o CURSOR (1 por interface por
            //     volta); pros itens comuns dos slots de storage o nivel e
            //     exato e vale a regra do "2o so depois do 1o de todas".
            if (item.stackSize > 0 && tocados == 0) {
                CacheAE2 c = cacheAE2();
                if (c.ok) {
                    // fase 1: storage da rede ME (intacto)
                    for (int i = 0; i < numDestinos && item.stackSize > 0; i++) {
                        ConexaoInventario dest = todosDestinos.get(i);
                        if (dest == null || !dest.ae2 || dest.inventario == null || dest.tubo == null) continue;
                        if (!dest.tubo.checarFiltro(item)) continue;
                        long entrou = injetarNaRedeME(dest.inventario, dest.lado, item, item.stackSize);
                        if (entrou > 0L) {
                            item.stackSize -= (int) Math.min(entrou, (long) item.stackSize);
                        }
                    }

                    // fase 2 (v51): slots das interfaces — rodizio nivelado
                    // com cursor. Sonda de 1 (o pedido minimo, igual ao
                    // rodizio das maquinas): interface que recusou nem
                    // entra na conta do nivel desta volta.
                    if (item.stackSize > 0) {
                        IdentityHashMap<IInventory, Boolean> recusaramDump = null;
                        boolean progressoDump = true;
                        while (progressoDump && item.stackSize > 0) {
                            progressoDump = false;
                            int nivelDump = -1; // recalculado a cada volta (o nivel sobe quando todos recebem)
                            int ultimoServidoDump = -1;
                            for (int i = 0; i < numDestinos && item.stackSize > 0; i++) {
                                int idx = (this.cursorSlotsAE2 + i) % numDestinos;
                                ConexaoInventario dest = todosDestinos.get(idx);
                                if (dest == null || !dest.ae2 || dest.inventario == null || dest.tubo == null) continue;
                                if (!dest.tubo.checarFiltro(item)) continue;
                                if (recusaramDump != null && recusaramDump.containsKey(dest.inventario)) continue;
                                int nivel = contarItemNoInventario(dest.inventario, item);
                                if (nivelDump == -1 || nivel < nivelDump) nivelDump = nivel;
                                if (nivel > nivelDump) continue; // mais cheia: espera a proxima volta
                                sonda.stackSize = 1;
                                ItemStack naoInserido = inserirEmUmDestino(sonda, dest.inventario, dest.lado);
                                if (naoInserido == null || naoInserido.stackSize <= 0) {
                                    item.stackSize--;
                                    progressoDump = true;
                                    ultimoServidoDump = idx;
                                } else {
                                    // recusou ATE 1: fora do rodizio desta chamada
                                    if (recusaramDump == null) recusaramDump = new IdentityHashMap<IInventory, Boolean>(8);
                                    recusaramDump.put(dest.inventario, Boolean.TRUE);
                                }
                            }
                            if (ultimoServidoDump >= 0) {
                                // cursor: o proximo stack do mesmo tipo
                                // continua na interface seguinte
                                this.cursorSlotsAE2 = (ultimoServidoDump + 1) % numDestinos;
                            }
                        }
                    }
                }
            }

            return (item == null || item.stackSize <= 0) ? null : item;

        } catch (Exception e) {
            System.out.println("[OmniPipe] ERRO CRITICO PREVENIDO: erro inesperado na transferencia de item. O servidor nao ira crashar.");
            e.printStackTrace();
            return item;
        }
    }

    /**
     * v52: DESPEJO DE PACKS INTEIROS NOS BAUS da lista de destinos.
     *
     * O rodizio nivelado (1 item por maquina por volta) e o motor certo
     * pra MAQUINA (fornalha, inscriber — justica de verdade entre
     * processadores). Pra BAU ele era o freio de mao puxado: bau nao
     * processa nada, tem espaco, e absorve stack inteiro na primeira
     * chamada — mas o rodizio antigo so servia ~2 itens por chamada por
     * bau (nivel + resgate), e era esse o "teto por rede" que o dono
     * mediu (15 packs/tick parados num bau com espaco de sobra).
     *
     * Aqui cada bau da lista recebe o STACK INTEIRO que resta (o
     * inserirEmUmDestino espalha por quantos slots precisar, sozinho),
     * em rodizio de cursor: um pack por bau por volta, a volta continua
     * de onde parou (mesmo cursor/cursorTipoItem do rodizio de sempre —
     * stack de outro tipo comeca da mais perto do bocal, como a v31).
     * Bau que recusou (cheio pro item) sai da conta DESTA chamada.
     * Devolve quantos itens entraram; o stack vem DECREMENTADO (o
     * inserirEmUmDestino nunca guarda a stack que recebe — so copia).
     */
    private int despejarPacksNosBaus(ItemStack item, List<ConexaoInventario> todosDestinos) {
        if (item == null || item.stackSize <= 0 || todosDestinos == null || todosDestinos.isEmpty()) return 0;
        int numDestinos = todosDestinos.size();
        int movidos = 0;

        // v31 de sempre: rodada nova começa na mais perto do bocal;
        // stack do MESMO tipo continua onde a volta anterior parou
        if (this.cursorTipoItem == null || !mesmoTipoDeItem(item, this.cursorTipoItem)) {
            roundRobinIndexItens = 0;
        }

        IdentityHashMap<IInventory, Boolean> recusaram = null;
        while (item.stackSize > 0) {
            int servidoVolta = -1;
            for (int i = 0; i < numDestinos && item.stackSize > 0; i++) {
                int idx = (roundRobinIndexItens + i) % numDestinos;
                ConexaoInventario dest = todosDestinos.get(idx);
                if (dest == null || dest.inventario == null || !dest.bau) continue; // so BAU aqui
                if (!dest.tubo.checarFiltro(item)) continue;
                if (recusaram != null && recusaram.containsKey(dest.inventario)) continue;

                int antes = item.stackSize;
                try {
                    inserirEmUmDestino(item, dest.inventario, dest.lado);
                } catch (Throwable ignorado) {
                    // bau de mod exotico: segue a rede viva
                }
                if (item.stackSize < antes) {
                    movidos += antes - item.stackSize;
                    servidoVolta = idx;
                } else {
                    // recusou o pack INTEIRO: cheio ou item nao aceito —
                    // fora da conta desta chamada
                    if (recusaram == null) recusaram = new IdentityHashMap<IInventory, Boolean>(8);
                    recusaram.put(dest.inventario, Boolean.TRUE);
                }
            }
            if (servidoVolta < 0) break; // ninguem aceitou nada: acabou
            // cursor guarda o FIM da volta (continuacao do mesmo tipo)
            roundRobinIndexItens = (servidoVolta + 1) % numDestinos;
        }

        if (movidos > 0) {
            ItemStack marcaCursor = item.copy();
            marcaCursor.stackSize = 1;
            this.cursorTipoItem = marcaCursor;
        }
        return movidos;
    }

    /**
     * v30: quantos itens deste tipo a maquina ja guarda. E o "olho" do
     * rodizio: o nivel de uma maquina muda de item pra item — inscriber com
     * compressa mas sem redstone tem nivel ZERO pra redstone (e aceita
     * redstone na hora) e nivel alto pra compressa (e pulada).
     */
    private static int contarItemNoInventario(IInventory inv, ItemStack item) {
        try {
            int total = 0;
            int n = inv.getSizeInventory();
            for (int i = 0; i < n; i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s != null && s.stackSize > 0 && s.isItemEqual(item)) total += s.stackSize;
            }
            return total;
        } catch (Exception e) {
            return Integer.MAX_VALUE; // inventario hostil: nunca parece "vazio"
        }
    }

    private ItemStack inserirEmUmDestino(ItemStack item, IInventory destino, int ladoEntrada) {
        try {
            // v41: PATTERN CODIFICADO -> SLOTS DE PATTERN da interface. O
            // inventario de patterns da interface do AE2 NAO aparece no
            // IInventory do tile (que so expoe os 9 slots de storage — por
            // isso funil/tubo/cano nenhum conseguia alcancar os patterns):
            // e pego por getInventoryByName("patterns") e o pattern entra
            // FORCADO, 1 por slot vazio LIBERADO pelos cards de capacidade.
            // Interface cheia de pattern = recusado (NUNCA desce pro
            // storage). Destino SEM slots de pattern (bau, maquina) segue
            // o fluxo normal — guardar pattern em bau e armazenamento
            // legitimo (a rede ME do AE2 puxa de la na hora de codificar).
            if (ehPatternCodificado(item)) {
                IInventory patterns = inventarioPorNome(destino, "patterns");
                if (patterns != null) {
                    encaixarPatternsNosSlots(item, patterns, capacidadeDePatterns(destino));
                    return (item.stackSize <= 0) ? null : item;
                }
            }
            if (ehModuloUpgradeAE2(item)) {
                inserirEmSlotsDeUpgrade(item, destino);
                return (item.stackSize <= 0) ? null : item;
            }
            int[] slots = slotsPermitidosInsercao(destino, item, ladoEntrada);

            if (slots == null) {
                int tamanho = destino.getSizeInventory();
                for (int j = 0; j < tamanho; j++) {
                    if (item == null || item.stackSize <= 0) return null;
                    ItemStack stackNoDestino = destino.getStackInSlot(j);
                    if (stackNoDestino != null && stackNoDestino.isItemEqual(item) && stackNoDestino.isStackable()
                            && destino.isItemValidForSlot(j, item)) {
                        int espacoLivre = Math.min(stackNoDestino.getMaxStackSize(), destino.getInventoryStackLimit()) - stackNoDestino.stackSize;
                        if (espacoLivre > 0) {
                            int aMover = Math.min(item.stackSize, espacoLivre);
                            stackNoDestino.stackSize += aMover;
                            item.stackSize -= aMover;
                            this.inventariosAvisar.add(destino);
                        }
                    }
                }

                for (int j = 0; j < tamanho; j++) {
                    if (item == null || item.stackSize <= 0) return null;
                    if (destino.getStackInSlot(j) == null && destino.isItemValidForSlot(j, item)) {
                        int aMover = Math.min(item.stackSize, destino.getInventoryStackLimit());
                        ItemStack novoStack = item.copy();
                        novoStack.stackSize = aMover;

                        destino.setInventorySlotContents(j, novoStack);
                        item.stackSize -= aMover;
                        this.inventariosAvisar.add(destino);
                    }
                }
                return item;
            }

            for (int s = 0; s < slots.length; s++) {
                if (item == null || item.stackSize <= 0) return null;
                int j = slots[s];
                ItemStack stackNoDestino = destino.getStackInSlot(j);
                if (stackNoDestino != null && stackNoDestino.isItemEqual(item) && stackNoDestino.isStackable()) {
                    int espacoLivre = Math.min(stackNoDestino.getMaxStackSize(), destino.getInventoryStackLimit()) - stackNoDestino.stackSize;
                    if (espacoLivre > 0) {
                        int aMover = Math.min(item.stackSize, espacoLivre);
                        stackNoDestino.stackSize += aMover;
                        item.stackSize -= aMover;
                        this.inventariosAvisar.add(destino);
                    }
                }
            }

            for (int s = 0; s < slots.length; s++) {
                if (item == null || item.stackSize <= 0) return null;
                int j = slots[s];
                if (destino.getStackInSlot(j) == null) {
                    int aMover = Math.min(item.stackSize, destino.getInventoryStackLimit());
                    ItemStack novoStack = item.copy();
                    novoStack.stackSize = aMover;

                    destino.setInventorySlotContents(j, novoStack);
                    item.stackSize -= aMover;
                    this.inventariosAvisar.add(destino);
                }
            }
            return item;
        } catch (Exception e) {
            return item;
        }
    }

    /**
     * v34: e um cartao de upgrade do AE2 (Acceleration Card e irmas)? O AE2
     * 1.7.10 NAO tem classe de item propria pra cartao: o cartao e uma META
     * do ItemMultiMaterial (appliedenergistics2:item.ItemMultiMaterial) — a
     * v33 procurava "UpgradeModule" no NOME da classe do item e por isso
     * nao reconhecia NADA (nem inseria no advanced, nem protegia o meio do
     * inscriber normal). O jeito certo e o MESMO que as maquinas usam pra
     * validar o slot de upgrade: o item implementa a interface
     * appeng.api.implementations.items.IUpgradeModule e o getType(stack)
     * devolve o tipo do upgrade — meta de material comum (silicio, prensa,
     * cristal) devolve null e NAO e cartao. Fallback: nome de classe de
     * addons com item de upgrade proprio (versoes novas do AE2 e derivados).
     */
    private static final IdentityHashMap<Item, Boolean> cacheModuloUpgrade = new IdentityHashMap<Item, Boolean>();
    private static Class<?> ifaceModuloUpgradeAE2 = null;
    private static boolean ifaceModuloUpgradeProcurada = false;
    private static final IdentityHashMap<Class<?>, Method> cacheMetodoGetType = new IdentityHashMap<Class<?>, Method>();

    private static boolean ehModuloUpgradeAE2(ItemStack stack) {
        if (stack == null || stack.getItem() == null) return false;
        Item item = stack.getItem();

        if (!ifaceModuloUpgradeProcurada) {
            ifaceModuloUpgradeProcurada = true;
            try {
                ifaceModuloUpgradeAE2 = Class.forName("appeng.api.implementations.items.IUpgradeModule");
            } catch (Throwable ignorado) {
                ifaceModuloUpgradeAE2 = null;
            }
        }
        if (ifaceModuloUpgradeAE2 != null && ifaceModuloUpgradeAE2.isInstance(item)) {
            try {
                Class<?> classeItem = item.getClass();
                Method getType = cacheMetodoGetType.get(classeItem);
                if (getType == null && !cacheMetodoGetType.containsKey(classeItem)) {
                    try {
                        getType = classeItem.getMethod("getType", ItemStack.class);
                    } catch (Throwable ignorado) {
                        getType = null;
                    }
                    cacheMetodoGetType.put(classeItem, getType);
                }
                if (getType == null) return false;
                return getType.invoke(item, stack) != null;
            } catch (Throwable ignorado) {
                return false;
            }
        }

        Boolean emCache = cacheModuloUpgrade.get(item);
        if (emCache != null) return emCache.booleanValue();
        String nome = item.getClass().getName();
        boolean resultado = nome != null && (nome.contains("UpgradeModule") || nome.contains("ItemUpgrade"));
        cacheModuloUpgrade.put(item, Boolean.valueOf(resultado));
        return resultado;
    }

    private static final IdentityHashMap<Class<?>, Object[]> cacheAcessoresUpgrade = new IdentityHashMap<Class<?>, Object[]>();

    private static Object[] acessoresDeUpgrade(Class<?> classe) {
        Object[] emCache = cacheAcessoresUpgrade.get(classe);
        if (emCache != null) return emCache;
        ArrayList<Object> achados = new ArrayList<Object>(2);
        try {
            Class<?> c = classe;
            for (int nivel = 0; c != null && nivel < 6; nivel++) {
                Field[] campos = c.getDeclaredFields();
                for (int i = 0; i < campos.length; i++) {
                    Field f = campos[i];
                    if (Modifier.isStatic(f.getModifiers())) continue;
                    if (!IInventory.class.isAssignableFrom(f.getType())) continue;
                    String nome = f.getName().toLowerCase();
                    // v41: casa tambem pelo TIPO do campo — no fork GTNH o
                    // inventario de upgrade e DefinitionUpgradeInventory
                    // (herdeira da UpgradeInventory do AE2), mesmo quando o
                    // nome do campo nao fala "upgrade"
                    String tipo = f.getType().getName();
                    if (!nome.contains("upgrade") && !nome.contains("acceleration") && !nome.contains("cards")
                            && !(tipo != null && tipo.contains("Upgrade"))) continue;
                    try { f.setAccessible(true); achados.add(f); } catch (Throwable ignorado) {}
                }
                c = c.getSuperclass();
            }
            Method[] metodos = classe.getMethods();
            for (int i = 0; i < metodos.length; i++) {
                Method m = metodos[i];
                if (m.getParameterTypes().length != 0) continue;
                if (!IInventory.class.isAssignableFrom(m.getReturnType())) continue;
                String nome = m.getName().toLowerCase();
                String tipo = m.getReturnType().getName();
                if (!nome.contains("upgrade") && !nome.contains("acceleration") && !nome.contains("cards")
                        && !(tipo != null && tipo.contains("Upgrade"))) continue;
                try { m.setAccessible(true); achados.add(m); } catch (Throwable ignorado) {}
            }
        } catch (Throwable ignorado) {
        }
        Object[] resultado = achados.toArray(new Object[achados.size()]);
        cacheAcessoresUpgrade.put(classe, resultado);
        return resultado;
    }

    /**
     * v41: encaixa o cartao de upgrade nos SLOTS DE UPGRADE da maquina,
     * FORCADO. O "metodo da paz" da v34 (so entrar onde o isItemValidForSlot
     * do inventario de upgrade aceitava) consultava o registro Upgrades do
     * AE2 — e no servidor dedicado do pacote do teu amigo o card do
     * acelerador NAO esta registrado la (o registro nasce no lado que tem o
     * mod de compatibilidade; por isso o card entrava no singleplayer e era
     * recusado no servidor). Agora: slot de upgrade VAZIO = entra, ponto —
     * 1 card por slot, do mesmo jeito que a GUI do AE2 coloca. Cartao
     * NUNCA vai pro inventario principal da maquina (e sem slot de upgrade
     * em lugar nenhum, como num bau, o card e recusado e continua na fonte).
     * v41: a busca do inventario de upgrade ganhou 2 fontes alem do nome do
     * campo/getter: getInventoryByName("upgrades") — a interface do AE2
     * guarda os upgrades DENTRO da duality dela, o campo nao esta na classe
     * do tile, so da pra achar por nome — e o casamento pelo TIPO do campo
     * (DefinitionUpgradeInventory/UpgradeInventory e herdeiras), que pega
     * as maquinas do fork cujo campo tem nome que nao fala upgrade.
     */
    private boolean inserirEmSlotsDeUpgrade(ItemStack item, IInventory destino) {
        try {
            if (item == null || item.stackSize <= 0 || destino == null) return false;
            if (destino instanceof InventoryLargeChest) return false;

            ArrayList<IInventory> subs = new ArrayList<IInventory>(4);

            // v41: fonte nova — getInventoryByName("upgrades") (a interface
            // do AE2 e as maquinas modernas do fork expoem assim)
            IInventory porNome = inventarioPorNome(destino, "upgrades");
            if (porNome != null && porNome != destino) subs.add(porNome);

            // v33/v34: fonte de sempre — campos/getters cujo nome (e agora
            // TAMBEM o tipo) fala upgrade/acceleration/cards, deduplicados
            // por identidade (a mesma maquina pode expor o MESMO inventario
            // duas vezes: campo privado "upgrades" E getter "upgrades()")
            Object[] acessores = acessoresDeUpgrade(destino.getClass());
            for (int a = 0; a < acessores.length; a++) {
                try {
                    Object o = (acessores[a] instanceof Field)
                            ? ((Field) acessores[a]).get(destino)
                            : ((Method) acessores[a]).invoke(destino);
                    if (!(o instanceof IInventory) || o == destino) continue;
                    boolean repetido = false;
                    for (int v = 0; v < subs.size(); v++) {
                        if (subs.get(v) == o) { repetido = true; break; }
                    }
                    if (!repetido) subs.add((IInventory) o);
                } catch (Throwable ignorado) {
                }
            }

            if (subs.isEmpty()) return false;

            // FORCADO: slot de upgrade VAZIO recebe o card (1 por slot),
            // sem perguntar NADA pro isItemValidForSlot do inventario
            for (int a = 0; a < subs.size() && item.stackSize > 0; a++) {
                IInventory sub = subs.get(a);
                int n = sub.getSizeInventory();
                for (int j = 0; j < n && item.stackSize > 0; j++) {
                    if (sub.getStackInSlot(j) != null) continue;
                    ItemStack novoStack = item.copy();
                    novoStack.stackSize = 1;
                    sub.setInventorySlotContents(j, novoStack);
                    item.stackSize -= 1;
                    this.inventariosAvisar.add(sub);
                }
            }
            return item.stackSize <= 0;
        } catch (Throwable ignorado) {
            return false;
        }
    }

    // ============================================================
    // v41: PATTERNS CODIFICADOS DO AE2 + INVENTARIO "POR NOME"
    // ============================================================

    /** Cache do metodo getInventoryByName(String) por classe de destino
     * (a interface do AE2 e as maquinas do fork expoem os sub-inventarios
     * assim: "patterns", "upgrades", "config", "storage"). */
    private static final IdentityHashMap<Class<?>, Method> cacheMetodoGetInventoryByName = new IdentityHashMap<Class<?>, Method>();

    /**
     * v41: inventario "por nome" do destino (getInventoryByName — padrao do
     * AE2 pra alcancar inventarios que o IInventory do tile NAO expoe). O
     * metodo e procurado 1 vez por classe e cacheado; retorna null se o
     * destino nao tiver (bau, maquina de outro mod, versao sem o metodo).
     */
    private static IInventory inventarioPorNome(IInventory destino, String nome) {
        if (destino == null || !(destino instanceof TileEntity)) return null;
        Class<?> classe = destino.getClass();
        Method m = cacheMetodoGetInventoryByName.get(classe);
        if (m == null && !cacheMetodoGetInventoryByName.containsKey(classe)) {
            try {
                m = classe.getMethod("getInventoryByName", String.class);
            } catch (Throwable ignorado) {
                m = null;
            }
            cacheMetodoGetInventoryByName.put(classe, m);
        }
        if (m == null) return null;
        try {
            Object r = m.invoke(destino, nome);
            return (r instanceof IInventory) ? (IInventory) r : null;
        } catch (Throwable ignorado) {
            return null;
        }
    }

    private static Class<?> ifacePatternAE2 = null;
    private static boolean ifacePatternProcurada = false;

    /**
     * v41: e um PATTERN CODIFICADO do AE2 (item que carrega uma receita de
     * craft ou processo)? O ItemEncodedPattern (o
     * appliedenergistics2:item.ItemEncodedPattern do fork GTNH) implementa
     * a interface appeng.api.implementations.ICraftingPatternItem — mas o
     * pattern EM BRANCO tambem implementa (e o MESMO item sem receita). A
     * diferenca e a receita codificada: o NBT do pattern de verdade carrega
     * a lista "in" (os ingredientes). So o codificado vai pros slots de
     * pattern; o branco e item comum (armazenamento, encoder de pattern).
     */
    private static boolean ehPatternCodificado(ItemStack stack) {
        if (stack == null || stack.getItem() == null) return false;
        if (!ifacePatternProcurada) {
            ifacePatternProcurada = true;
            try {
                ifacePatternAE2 = Class.forName("appeng.api.implementations.ICraftingPatternItem");
            } catch (Throwable ignorado) {
                ifacePatternAE2 = null;
            }
        }
        if (ifacePatternAE2 == null || !ifacePatternAE2.isInstance(stack.getItem())) return false;
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && tag.hasKey("in");
    }

    private static Class<?> classeUpgradesAE2 = null;
    private static Object constantePatternCapacity = null;
    private static boolean enumUpgradesProcurado = false;
    private static final IdentityHashMap<Class<?>, Method> cacheMetodoInstalledUpgrades = new IdentityHashMap<Class<?>, Method>();

    /**
     * v41: quantos slots de pattern estao LIBERADOS na interface: 9 de
     * fabrica + 9 por card de capacidade de pattern (ate 36 no total — a
     * GUI desenha 4 fileiras e so mostra as liberadas). Se nao der pra
     * ler (fork sem o enum, tile estranho), fica nos 9 de fabrica:
     * pattern em slot escondido e pattern perdido.
     */
    private int capacidadeDePatterns(IInventory destino) {
        try {
            if (!enumUpgradesProcurado) {
                enumUpgradesProcurado = true;
                try {
                    classeUpgradesAE2 = Class.forName("appeng.api.config.Upgrades");
                    constantePatternCapacity = classeUpgradesAE2.getField("PATTERN_CAPACITY").get(null);
                } catch (Throwable ignorado) {
                    classeUpgradesAE2 = null;
                    constantePatternCapacity = null;
                }
            }
            if (classeUpgradesAE2 == null || constantePatternCapacity == null) return 9;

            Class<?> classe = destino.getClass();
            Method m = cacheMetodoInstalledUpgrades.get(classe);
            if (m == null && !cacheMetodoInstalledUpgrades.containsKey(classe)) {
                try {
                    m = classe.getMethod("getInstalledUpgrades", classeUpgradesAE2);
                } catch (Throwable ignorado) {
                    m = null;
                }
                cacheMetodoInstalledUpgrades.put(classe, m);
            }
            if (m == null) return 9;

            Object qtd = m.invoke(destino, constantePatternCapacity);
            int cards = (qtd instanceof Integer) ? ((Integer) qtd).intValue() : 0;
            if (cards < 0) cards = 0;
            if (cards > 3) cards = 3;
            return 9 * (1 + cards);
        } catch (Throwable ignorado) {
            return 9;
        }
    }

    /**
     * v41: encaixa patterns codificados nos SLOTS DE PATTERN da interface —
     * FORCADO (o inventario de patterns nao passa pelo IInventory do tile:
     * nenhum funil/tubo/cano alcancava; aqui entra direto), 1 pattern por
     * slot VAZIO, so em slot LIBERADO pelos cards de capacidade. O AE2
     * escuta a mudanca no inventario de patterns e avisa a rede ME na hora
     * (o pattern fica disponivel pro craft no mesmo tick). Pattern nunca
     * desce pros slots de storage da interface.
     */
    private void encaixarPatternsNosSlots(ItemStack item, IInventory patterns, int liberados) {
        if (item == null || item.stackSize <= 0 || patterns == null) return;
        int n = patterns.getSizeInventory();
        if (liberados > n) liberados = n;
        if (liberados < 0) liberados = 0;
        for (int j = 0; j < liberados && item.stackSize > 0; j++) {
            if (patterns.getStackInSlot(j) != null) continue;
            ItemStack um = item.copy();
            um.stackSize = 1;
            patterns.setInventorySlotContents(j, um);
            item.stackSize -= 1;
            this.inventariosAvisar.add(patterns);
        }
    }

    private int[] slotsPermitidosInsercao(IInventory destino, ItemStack item, int ladoEntrada) {
        if (!(destino instanceof ISidedInventory)) return null;
        try {
            ISidedInventory sided = (ISidedInventory) destino;
            int tamanho = destino.getSizeInventory();
            if (tamanho <= 0) return new int[0];

            boolean[] permitido = new boolean[tamanho];
            boolean algum = false;
            for (int lado = 0; lado < 6; lado++) {
                int[] acessiveis = sided.getAccessibleSlotsFromSide(lado);
                if (acessiveis == null) continue;
                for (int a = 0; a < acessiveis.length; a++) {
                    int s = acessiveis[a];
                    if (s >= 0 && s < tamanho && !permitido[s] && sided.canInsertItem(s, item, lado)) {
                        permitido[s] = true;
                        algum = true;
                    }
                }
            }
            if (!algum) return new int[0];

            boolean[] usado = new boolean[tamanho];
            int[] ordenados = new int[tamanho];
            int n = 0;

            if (ladoEntrada >= 0 && ladoEntrada < 6) {
                int[] doLado = sided.getAccessibleSlotsFromSide(ladoEntrada);
                if (doLado != null) {
                    for (int a = 0; a < doLado.length; a++) {
                        int s = doLado[a];
                        if (s >= 0 && s < tamanho && permitido[s] && !usado[s]) {
                            ordenados[n++] = s;
                            usado[s] = true;
                        }
                    }
                }
            }
            for (int s = 0; s < tamanho; s++) {
                if (permitido[s] && !usado[s]) {
                    ordenados[n++] = s;
                    usado[s] = true;
                }
            }
            return Arrays.copyOf(ordenados, n);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * v18: extracao inteligente de fontes SIDED.
     *  - Inventario TEM slot de saida pura (extrai e rejeita insercao) ->
     *    e MAQUINA (fornalha, macerator): so extrai de slot de saida pura.
     *  - Nao tem NENHUM -> e ARMAZEM sided (interface do AE2, bau sided):
     *    extrai de qualquer slot extraivel.
     */
    private boolean podeExtrairDaFonte(IInventory inv, ItemStack stack, int slot) {
        // v48: o MOTOR drenando o BUFFER de um tubo (nosso) nao passa pela
        // consulta sided — o buffer e FONTE REGISTRADA do motor, nao um
        // vizinho externo. Sem isto, um tubo cujos 6 lados acabassem todos
        // em bocal VERDE (lados selados no ISidedInventory) nao exporia os
        // slots pra ninguem e o item que ja estava no buffer ficaria preso
        // pra dentro dele (deadlock). Fonte de tubo drena sempre.
        if (inv instanceof TileEntityTuboUniversal) return true;
        if (!(inv instanceof ISidedInventory)) return true;
        try {
            ISidedInventory sided = (ISidedInventory) inv;
            if (slot < 0 || slot >= inv.getSizeInventory()) return false;

            Boolean emCache = cacheModoMaquina.get(inv);
            boolean eMaquina;
            if (emCache != null) {
                eMaquina = emCache.booleanValue();
            } else {
                eMaquina = detectarModoMaquina(sided, stack);
                cacheModoMaquina.put(inv, Boolean.valueOf(eMaquina));
            }

            boolean algumLadoExpoe = false;
            boolean extraivel = false;
            boolean inserivelEmAlgumLado = false;

            for (int lado = 0; lado < 6; lado++) {
                int[] acessiveis = sided.getAccessibleSlotsFromSide(lado);
                if (acessiveis == null) continue;
                for (int a = 0; a < acessiveis.length; a++) {
                    if (acessiveis[a] != slot) continue;
                    algumLadoExpoe = true;
                    if (sided.canExtractItem(slot, stack, lado)) extraivel = true;
                    if (sided.canInsertItem(slot, stack, lado)) inserivelEmAlgumLado = true;
                }
            }

            if (!algumLadoExpoe) return false;
            if (!extraivel) return false;

            // v52: BAU de mod sided e ARMAZEM, NAO MAQUINA — nunca cai no
            // gate de "saida pura" do detectarModoMaquina. Bau de mod com
            // algum slot restrito era lido como "maquina com saida" e os
            // slots normais dele travavam na extracao (baU de mod nao
            // puxava, baU vanilla puxava — o padrao "vanilla x mod" que o
            // dono viu na base). Bau: qualquer slot que algum lado deixar
            // extrair, extrai.
            if (ehBau(inv)) return true;

            if (eMaquina) {
                return !inserivelEmAlgumLado; // so saida pura
            }
            return true; // armazem sided: qualquer slot extraivel
        } catch (Exception e) {
            return true;
        }
    }

    /** Existe algum slot que extrai E rejeita insercao? (= maquina) */
    private boolean detectarModoMaquina(ISidedInventory sided, ItemStack stack) {
        try {
            int tamanho = sided.getSizeInventory();
            for (int s = 0; s < tamanho; s++) {
                boolean ext = false, ins = false;
                for (int lado = 0; lado < 6 && !(ext && ins); lado++) {
                    int[] acessiveis = sided.getAccessibleSlotsFromSide(lado);
                    if (acessiveis == null) continue;
                    for (int a = 0; a < acessiveis.length; a++) {
                        if (acessiveis[a] != s) continue;
                        if (sided.canExtractItem(s, stack, lado)) ext = true;
                        if (sided.canInsertItem(s, stack, lado)) ins = true;
                    }
                }
                if (ext && !ins) return true;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }

    private void buscarInventarios(List<TileEntityTuboUniversal> visitados,
            List<ConexaoInventario> fontes, List<ConexaoInventario> destinos) {

        Set<String> fontesRegistradas = new HashSet<String>();
        Set<String> destinosRegistrados = new HashSet<String>();

        for (TileEntityTuboUniversal tubo : visitados) {
            if (tubo.isInvalid()) continue;
            if (!tubo.transferenciaItensLigada) continue;

            // ===== v40: O BUFFER DO PROPRIO TUBO E FONTE =====
            // Item que maquina EMPURROU pra dentro do tubo (slots 54..62 do
            // IInventory — ME Interface do AE2 executando padrao, funil etc.)
            // e drenado pelo motor como se o tubo puxasse de uma fonte:
            // mesmas passadas, mesmo rodizio, mesma cascata de prioridade.
            // Canal 0 = conversa com todo mundo; retencao 0 = drena tudo;
            // filtro DESTE tubo NAO se aplica (o item ja foi aceito LA
            // DENTRO ao ser empurrado — barra-lo agora seria prender de
            // novo, o bug antigo em versao nova). O filtro do bocal de
            // SAIDA continua valendo na entrega, como pra qualquer item.
            // Registro so quando TEM item: rede parada nao paga nada.
            if (tubo.temItensNoBuffer()) {
                String idBuffer = "buf:" + tubo.xCoord + ":" + tubo.yCoord + ":" + tubo.zCoord;
                if (fontesRegistradas.add(idBuffer)) {
                    fontes.add(new ConexaoInventario(tubo, tubo, 0, 0, 0, 0,
                            tubo.xCoord, tubo.yCoord, tubo.zCoord));
                }
            }

            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                TileEntity vizinho = tubo.getTile(dir);
                if (vizinho == null || vizinho.isInvalid() || vizinho instanceof TileEntityTuboUniversal) continue;
                if (!(vizinho instanceof IInventory)) continue;

                ModoConexao modo = tubo.modos[dir.ordinal()];
                if (modo == null || !modo.isBocal()) continue;

                int mask = tubo.canais[dir.ordinal()];
                int prio = tubo.prioridade[dir.ordinal()];
                int ret = tubo.retencao[dir.ordinal()];
                int ladoContato = dir.getOpposite().ordinal();

                if (modo.isOverall()) {
                    // v42: ITENS le o LOTE de maquinas DO MESMO TIPO do
                    // contato (fornalhas com fornalhas, GT do mesmo metatile) —
                    // e NADA alem dele. Era aqui que a rede antiga (aberta)
                    // atravessava a interface do AE2 vizinha, entrava pelos
                    // cabos do Applied e alcancava ME Controller/ME Drive lá
                    // de longe: os drives viravam FONTE (os HDs eram puxados
                    // pra dentro das interfaces!) e as interfaces da rede ME
                    // toda viravam DESTINO (o rodízio distribuía entre elas —
                    // as máquinas do lote ficavam paradas em 2 itens e o fluxo
                    // "sumia" pros 9 slots de cada interface distante).
                    //
                    // v49: o registro do lote agora usa as CONEXOES PRONTAS do
                    // cache do rastro (conectoras). Antes, cada maquina do
                    // lote era registrada do ZERO todo tick: 1 objeto de
                    // conexao + 2 chaves de dedupe (strings) + a reflexao dos
                    // slots de upgrade POR MAQUINA POR TICK — num lote de
                    // milhares era chuva de GC suficiente pra derrubar o TPS
                    // (e o teto de maquinas acabava de subir pra 100 mil).
                    // Agora: o rastro monta tudo 1x/SEGUNDO (ou na hora em que
                    // o bocal muda canal/prioridade/reserva/modo — a
                    // assinatura) e o tick so copia as referencias prontas.
                    // As chaves de dedupe sao as MESMAS de sempre (a de fonte
                    // = inventario + tubo + lado; a de destino = inventario +
                    // canal) — so que pre-computadas. Semantica byte-a-byte
                    // com a de sempre (incluindo a boca do gerador: 1 registro
                    // por maquina do lote, teto por boca).
                    CacheRedeMaquinas redeM = tubo.obterRedeDeMaquinasIguais(vizinho);
                    if (redeM.assinaturaModo != modo.ordinal()
                            || redeM.assinaturaCanais != mask
                            || redeM.assinaturaPrio != prio
                            || redeM.assinaturaRet != ret) {
                        montarConectorasDoLote(tubo, redeM, modo, mask, prio, ret, ladoContato);
                    }
                    if (modo == ModoConexao.ENTRADA_OVER) {
                        for (int k = 0; k < redeM.conectorasOver.size(); k++) {
                            this.bocaisOver.add(redeM.conectorasOver.get(k));
                        }
                    } else {
                        if (modo.puxa()) {
                            for (int k = 0; k < redeM.conectoras.size(); k++) {
                                ConexaoInventario conexaoLote = redeM.conectoras.get(k);
                                if (fontesRegistradas.add(conexaoLote.chaveFonte)) {
                                    fontes.add(conexaoLote);
                                }
                            }
                        }
                        if (modo.empurra()) {
                            for (int k = 0; k < redeM.conectorasDestino.size(); k++) {
                                ConexaoInventario conexaoLote = redeM.conectorasDestino.get(k);
                                if (destinosRegistrados.add(conexaoLote.chaveDestino)) {
                                    destinos.add(conexaoLote);
                                }
                            }
                        }
                    }
                } else {
                    IInventory inventario = tubo.resolverInventario(vizinho);
                    if (inventario == null) continue;

                    registrarInventarioNaRede(tubo, modo, inventario, ladoContato, mask, prio, ret,
                            vizinho.xCoord, vizinho.yCoord, vizinho.zCoord,
                            fontes, destinos, fontesRegistradas, destinosRegistrados);
                }
            }
        }
    }

    /**
     * v49: monta as CONEXOES PRONTAS do lote do bocal overall. E a MESMA
     * logica de sempre (registrarInventarioNaRede por maquina do rastro —
     * fonte com retencao do bocal + os slots de upgrade + destino sem
     * retencao + a boca do gerador com inventario null), tirada do caminho
     * por tick: roda 1x/segundo junto com o rastro, ou na hora em que o
     * bocal muda canal/prioridade/reserva/modo (a assinatura). As chaves de
     * dedupe nascem PRONTAS aqui (a de fonte = inventario + tubo + lado, a
     * de destino = inventario + canal — os MESMOS valores de sempre) e o
     * tick so consulta o set. A reflexao dos slots de upgrade (a parte
     * cara) tambem acontece AQUI — 1x por segundo, nao 20x.
     */
    private void montarConectorasDoLote(TileEntityTuboUniversal tubo, CacheRedeMaquinas redeM,
            ModoConexao modo, int mask, int prio, int ret, int ladoContato) {
        redeM.conectoras.clear();
        redeM.conectorasDestino.clear();
        redeM.conectorasOver.clear();
        redeM.assinaturaModo = modo.ordinal();
        redeM.assinaturaCanais = mask;
        redeM.assinaturaPrio = prio;
        redeM.assinaturaRet = ret;

        for (int k = 0; k < redeM.maquinas.size(); k++) {
            TileEntity alvoTE = redeM.maquinas.get(k);
            if (alvoTE == null || alvoTE.isInvalid() || !(alvoTE instanceof IInventory)) continue;

            IInventory inventario = tubo.resolverInventario(alvoTE);
            if (inventario == null) continue;

            int ladoAlvo = (k == 0) ? ladoContato : redeM.ladosEntrada.get(k).intValue();

            if (modo == ModoConexao.ENTRADA_OVER) {
                // boca do gerador: 1 registro por maquina do lote (o teto e
                // por boca — sempre foi assim)
                redeM.conectorasOver.add(new ConexaoInventario(tubo, null, ladoAlvo, mask, prio, 0,
                        alvoTE.xCoord, alvoTE.yCoord, alvoTE.zCoord));
                continue;
            }

            if (modo.puxa()) {
                ConexaoInventario fonte = new ConexaoInventario(tubo, inventario, ladoAlvo, mask, prio, ret,
                        alvoTE.xCoord, alvoTE.yCoord, alvoTE.zCoord);
                fonte.chaveFonte = System.identityHashCode(inventario) + ":" + tubo.xCoord + ":" + tubo.yCoord + ":" + tubo.zCoord + ":" + ladoAlvo;
                redeM.conectoras.add(fonte);
                // v34: os SLOTS DE UPGRADE da maquina (o inventario separado
                // do AE2, achado por reflexao) tambem viram FONTE — mesmo
                // canal, prioridade e retencao do bocal.
                if (!(inventario instanceof InventoryLargeChest)) {
                    Object[] acessores = acessoresDeUpgrade(inventario.getClass());
                    for (int a = 0; a < acessores.length; a++) {
                        try {
                            Object o = (acessores[a] instanceof Field)
                                    ? ((Field) acessores[a]).get(inventario)
                                    : ((Method) acessores[a]).invoke(inventario);
                            if (!(o instanceof IInventory) || o == inventario) continue;
                            ConexaoInventario sub = new ConexaoInventario(tubo, (IInventory) o, ladoAlvo, mask, prio, ret,
                                    alvoTE.xCoord, alvoTE.yCoord, alvoTE.zCoord);
                            sub.chaveFonte = System.identityHashCode(o) + ":" + tubo.xCoord + ":" + tubo.yCoord + ":" + tubo.zCoord + ":" + ladoAlvo;
                            redeM.conectoras.add(sub);
                        } catch (Throwable ignorado) {
                        }
                    }
                }
            }

            // v30: destino e dedupado por INVENTARIO + CANAL (mesma maquina
            // alcancavel por 2 bocais = 1 entrada, servida 1x por rodada).
            if (modo == ModoConexao.ENTRADA_SAIDA || modo == ModoConexao.ENTRADA_SAIDA_OVERALL
                    || modo == ModoConexao.SAIDA || modo == ModoConexao.SAIDA_OVERALL) {
                ConexaoInventario destino = new ConexaoInventario(tubo, inventario, ladoAlvo, mask, prio, 0,
                        alvoTE.xCoord, alvoTE.yCoord, alvoTE.zCoord);
                destino.chaveDestino = System.identityHashCode(inventario) + ":" + mask;
                redeM.conectorasDestino.add(destino);
            }
        }
    }

    private void registrarInventarioNaRede(TileEntityTuboUniversal tubo, ModoConexao modo, IInventory inventario,
            int ladoAlvo, int mask, int prio, int ret, int px, int py, int pz,
            List<ConexaoInventario> fontes, List<ConexaoInventario> destinos,
            Set<String> fontesRegistradas, Set<String> destinosRegistrados) {

        if (modo == ModoConexao.ENTRADA_OVER) {
            this.bocaisOver.add(new ConexaoInventario(tubo, null, ladoAlvo, mask, prio, 0, px, py, pz));
            return;
        }

        if (modo.puxa()) {
            String idInventario = System.identityHashCode(inventario) + ":" + tubo.xCoord + ":" + tubo.yCoord + ":" + tubo.zCoord + ":" + ladoAlvo;
            if (fontesRegistradas.add(idInventario)) {
                fontes.add(new ConexaoInventario(tubo, inventario, ladoAlvo, mask, prio, ret, px, py, pz));
            }
            // v34: os SLOTS DE UPGRADE da maquina (o inventario separado do
            // AE2, achado por reflexao) tambem viram FONTE — antes o bocal
            // nao reconhecia aqueles slots NEM pra inserir NEM pra puxar;
            // agora da pra PUXAR cartao de volta pra fora deles. Mesmo
            // canal, prioridade e retencao do bocal.
            if (!(inventario instanceof InventoryLargeChest)) {
                Object[] acessores = acessoresDeUpgrade(inventario.getClass());
                for (int a = 0; a < acessores.length; a++) {
                    try {
                        Object o = (acessores[a] instanceof Field)
                                ? ((Field) acessores[a]).get(inventario)
                                : ((Method) acessores[a]).invoke(inventario);
                        if (!(o instanceof IInventory) || o == inventario) continue;
                        String idSub = System.identityHashCode(o) + ":" + tubo.xCoord + ":" + tubo.yCoord + ":" + tubo.zCoord + ":" + ladoAlvo;
                        if (fontesRegistradas.add(idSub)) {
                            fontes.add(new ConexaoInventario(tubo, (IInventory) o, ladoAlvo, mask, prio, ret, px, py, pz));
                        }
                    } catch (Throwable ignorado) {
                    }
                }
            }
        }

        // v30: destino e dedupado por INVENTARIO + CANAL. Antes a chave era
        // inventario+tubo+lado: a mesma maquina alcancavel por 2 bocais (os
        // lotes de maquina se encostam e o BFS do overall de um bocal
        // atravessa pro lote vizinho) virava 2 entradas e era SERVIDA 2X
        // POR RODADA — e assim que um monte de maquina ganhava 20-40
        // compressas enquanto outras ficavam vazias. Mesmo inventario +
        // mesmo canal = 1 entrada, servida 1x por rodada, ponto.
        if (modo == ModoConexao.ENTRADA_SAIDA || modo == ModoConexao.ENTRADA_SAIDA_OVERALL
                || modo == ModoConexao.SAIDA || modo == ModoConexao.SAIDA_OVERALL) {
            String idDestino = System.identityHashCode(inventario) + ":" + mask;
            if (destinosRegistrados.add(idDestino)) {
                destinos.add(new ConexaoInventario(tubo, inventario, ladoAlvo, mask, prio, 0, px, py, pz));
            }
        }
    }

    private IInventory resolverInventario(TileEntity te) {
        if (!(te instanceof IInventory)) return null;

        if (te instanceof TileEntityChest) {
            IInventory emCache = cacheResolucaoInventarios.get(te);
            if (emCache != null) return emCache;

            TileEntityChest metade = (TileEntityChest) te;
            TileEntityChest outraMetade = acharOutraMetade(metade);

            IInventory resultado;
            if (outraMetade != null) {
                IInventory jaResolvidoDaOutraMetade = cacheResolucaoInventarios.get(outraMetade);
                if (jaResolvidoDaOutraMetade != null) {
                    cacheResolucaoInventarios.put(metade, jaResolvidoDaOutraMetade);
                    return jaResolvidoDaOutraMetade;
                }
                resultado = new InventoryLargeChest("container.chestDouble", metade, outraMetade);
                cacheResolucaoInventarios.put(outraMetade, resultado);
            } else {
                resultado = metade;
            }
            cacheResolucaoInventarios.put(metade, resultado);
            return resultado;
        }

        return (IInventory) te;
    }

    private TileEntityChest acharOutraMetade(TileEntityChest metade) {
        Block bloco = worldObj.getBlock(metade.xCoord, metade.yCoord, metade.zCoord);
        ForgeDirection[] laterais = new ForgeDirection[] {ForgeDirection.NORTH, ForgeDirection.SOUTH, ForgeDirection.WEST, ForgeDirection.EAST};
        for (int i = 0; i < laterais.length; i++) {
            ForgeDirection dir = laterais[i];
            int nx = metade.xCoord + dir.offsetX;
            int ny = metade.yCoord + dir.offsetY;
            int nz = metade.zCoord + dir.offsetZ;
            if (!worldObj.blockExists(nx, ny, nz)) continue;
            if (worldObj.getBlock(nx, ny, nz) != bloco) continue;
            TileEntity vizinho = worldObj.getTileEntity(nx, ny, nz);
            if (vizinho instanceof TileEntityChest && !vizinho.isInvalid()) {
                return (TileEntityChest) vizinho;
            }
        }
        return null;
    }

    // ============================================================
    // REDE DE MAQUINAS (OVERALL)
    // ============================================================
    private static class CacheRedeMaquinas {
        long expiraEm;
        final ArrayList<TileEntity> maquinas = new ArrayList<TileEntity>();
        final ArrayList<Integer> ladosEntrada = new ArrayList<Integer>();
        /** v49: conexoes PRONTAS do lote deste bocal (uma por maquina + as
         * de upgrade), construidas junto com o rastro (1x/segundo) ou na
         * hora em que o bocal muda canal/prioridade/reserva/modo (assinatura
         * embaixo). Sem isto, um lote de milhares de maquinas recriava milhares
         * de objetos ConexaoInventario + o dobro de chaves de dedupe POR TICK
         * (chuva de GC que derrubava o TPS) — agora o tick so copia as
         * referencias prontas. */
        final ArrayList<ConexaoInventario> conectoras = new ArrayList<ConexaoInventario>();
        /** v49: idem, na variante DESTINO (retencao zero — igual a de
         * sempre: destino nao tem reserva) e na do gerador (inventario null,
         * 1 boca por maquina do lote). */
        final ArrayList<ConexaoInventario> conectorasDestino = new ArrayList<ConexaoInventario>();
        final ArrayList<ConexaoInventario> conectorasOver = new ArrayList<ConexaoInventario>();
        /** v49: (modo, canais, prioridade, retencao) do bocal quando as
         * conectoras nasceram — mudou qualquer um, reconstrue na hora. */
        int assinaturaModo = -999;
        int assinaturaCanais = -999;
        int assinaturaPrio = -999;
        int assinaturaRet = -999;
    }

    private CacheRedeMaquinas obterRedeMaquinas(TileEntity contato) {
        return obterRedeMaquinasInterno(contato, this.cachesRedePorContato, false);
    }

    /**
     * v42: a rede do overall de ITENS — o LOTE de maquinas DO MESMO TIPO do
     * contato (a regra do dono: "o overall só vai até a última máquina IGUAL
     * que tenha container"). Cache separado do aberto: energia, fluidos e
     * gases continuam com a rede de sempre, intocada.
     */
    private CacheRedeMaquinas obterRedeDeMaquinasIguais(TileEntity contato) {
        return obterRedeMaquinasInterno(contato, this.cachesRedeDeMesmoTipo, true);
    }

    private CacheRedeMaquinas obterRedeMaquinasInterno(TileEntity contato,
            IdentityHashMap<TileEntity, CacheRedeMaquinas> cacheUsado, boolean somenteMesmoTipo) {
        if (contato == null) {
            CacheRedeMaquinas vazia = new CacheRedeMaquinas();
            vazia.expiraEm = worldObj.getTotalWorldTime() + REDE_REFRESH_TICKS;
            return vazia;
        }
        CacheRedeMaquinas cache = cacheUsado.get(contato);
        if (cache != null && worldObj.getTotalWorldTime() <= cache.expiraEm) {
            return cache;
        }
        cache = montarRedeMaquinas(contato, somenteMesmoTipo);
        cacheUsado.put(contato, cache);
        return cache;
    }

    private CacheRedeMaquinas montarRedeMaquinas(TileEntity contato, boolean somenteMesmoTipo) {
        CacheRedeMaquinas redeM = new CacheRedeMaquinas();
        redeM.expiraEm = worldObj.getTotalWorldTime() + REDE_REFRESH_TICKS;

        if (contato == null || contato.isInvalid()) return redeM;
        if (!worldObj.blockExists(contato.xCoord, contato.yCoord, contato.zCoord)) return redeM;
        // v42: cabo do AE2 (TileCableBus — smart, covered, dense, glass e as
        // partes P2P) NUNCA é rede de máquina, nem como contato: cabo só
        // CONECTA a rede dele, não guarda nada. Sem isso, bocal encostado
        // em cabo fazia o BFS varrer a rede de cabos INTEIRA do Applied.
        if (ehCaboAE2(contato)) return redeM;
        if (!eNodeDaRede(contato)) return redeM;

        HashSet<Long> visitados = new HashSet<Long>();
        ArrayList<int[]> fila = new ArrayList<int[]>();
        visitados.add(packCoord(contato.xCoord, contato.yCoord, contato.zCoord));
        fila.add(new int[] {contato.xCoord, contato.yCoord, contato.zCoord, -1});

        int i = 0;
        while (i < fila.size()) {
            int[] n = fila.get(i++);

            TileEntity te = worldObj.getTileEntity(n[0], n[1], n[2]);
            if (te != null && !te.isInvalid() && eNodeDaRede(te)) {
                boolean ehContato = (n[3] == -1);
                // v42: no overall de ITENS, só entra máquina DO MESMO TIPO do
                // contato — o lote: fornalha com fornalha (acesa ou apagada,
                // a tile é a mesma; funcionando ou não, ligada ou não), GT do
                // mesmo metatile. O contato em si sempre entra (o bocal
                // encostou NELE: e ele que se le — puxar de um ME Interface
                // encostado continua funcionando).
                if (ehContato || (eMembroDaRede(te)
                        && (!somenteMesmoTipo || mesmoTipoDeMaquina(te, contato)))) {
                    redeM.maquinas.add(te);
                    redeM.ladosEntrada.add(Integer.valueOf(n[3]));
                }
            }

            if (visitados.size() >= MAX_MAQUINAS_REDE) continue;

            for (int d = 0; d < 6; d++) {
                ForgeDirection dir = ForgeDirection.getOrientation(d);
                int nx = n[0] + dir.offsetX;
                int ny = n[1] + dir.offsetY;
                int nz = n[2] + dir.offsetZ;
                if (ny < 0 || ny >= 256) continue;
                if (!worldObj.blockExists(nx, ny, nz)) continue;

                long chave = packCoord(nx, ny, nz);
                if (visitados.contains(chave)) continue;

                TileEntity viz = worldObj.getTileEntity(nx, ny, nz);
                if (!eNodeDaRede(viz)) continue;
                // v42: cabo do AE2 nunca é ponte — o rastro MORRE nele, do
                // mesmo jeito que morre num bloco de terra (vale pros dois
                // BFS: o de itens E o aberto de energia/fluidos/gases).
                if (ehCaboAE2(viz)) continue;

                // v42: no overall de ITENS o rastro só ATRAVESSA máquina do
                // MESMO TIPO do contato. Bloco de terra (sem tile), baú,
                // cabo/interface do AE2, máquina DIFERENTE no meio do lote
                // (macerator entre fornalhas) — tudo isso INTERROMPE o
                // ciclo, exatamente como tem que ser: 10 fornalhas grudadas
                // + 1 macerator + mais 10 fornalhas = o overall lê só as
                // primeiras 10. Era a porta por onde o rastro antigo entrava
                // na rede do Applied (interface -> cabo -> controller -> ME
                // Drive) e puxava os HDs lá de longe.
                if (somenteMesmoTipo && !mesmoTipoDeMaquina(viz, contato)) continue;

                visitados.add(chave);
                fila.add(new int[] {nx, ny, nz, dir.getOpposite().ordinal()});
            }
        }

        return redeM;
    }

    // ============================================================
    // v42/v43: LOTE DE MÁQUINAS DO MESMO TIPO (a semântica do overall de
    // itens: "só vai até a última máquina IGUAL que tenha container")
    // ============================================================

    /** Cache do método do metatile (GT e afins) por classe de tile. */
    private static final IdentityHashMap<Class<?>, Method> cacheMetodoMetatile = new IdentityHashMap<Class<?>, Method>();

    /** v43: cache do método getMetaTileID (GT) por classe de tile. */
    private static final IdentityHashMap<Class<?>, Method> cacheMetodoMetatileID = new IdentityHashMap<Class<?>, Method>();

    /**
     * v42: o "metatile" da máquina, se a classe tiver (GregTech: as máquinas
     * simples COMPARTILHAM a classe da tile — quem diz qual máquina é qual é
     * o metatile). A INSTÂNCIA dele é uma POR MÁQUINA (o progresso de cada
     * uma mora lá dentro) — por isso a INSTÂNCIA não serve pra comparar
     * (v43: era exatamente isso que quebrava o lote do GT na v42). Sem
     * metatile (fornalha vanilla e a maioria dos mods): null — a classe
     * da tile já separa.
     */
    private static Object metatileDe(TileEntity te) {
        if (te == null) return null;
        Class<?> classe = te.getClass();
        Method m = cacheMetodoMetatile.get(classe);
        if (m == null && !cacheMetodoMetatile.containsKey(classe)) {
            try {
                m = classe.getMethod("getMetaTileEntity");
            } catch (Throwable ignorado) {
                try {
                    m = classe.getMethod("getMetaTileID");
                } catch (Throwable ignorado2) {
                    m = null;
                }
            }
            cacheMetodoMetatile.put(classe, m);
        }
        if (m == null) return null;
        try {
            return m.invoke(te);
        } catch (Throwable ignorado) {
            return null;
        }
    }

    /**
     * v43: o ID do metatile (GT: getMetaTileID — o número do REGISTRO: todo
     * macerator é um ID, toda fornalha GT é outro). É o comparador CERTO do
     * lote do GT: a INSTÂNCIA do metatile (getMetaTileEntity) é uma POR
     * MÁQUINA — o progresso de cada uma mora lá dentro — então a v42
     * (instância/equals) dava FALSE pra duas GT macerators IDÊNTICAS e o
     * lote desabava pra 1 máquina só (o overall "sumia": lia o contato e
     * nada mais). O ID não muda com o estado da máquina: duas macerators
     * = mesmo ID = mesmo lote (funcionando ou não, ligada ou não);
     * macerator e fornalha GT = IDs diferentes = lotes diferentes.
     * Sem GT (ou sem o método): null — cai na instância/equals da v42.
     */
    private static Integer idDeMetatile(TileEntity te) {
        if (te == null) return null;
        Class<?> classe = te.getClass();
        Method m = cacheMetodoMetatileID.get(classe);
        if (m == null && !cacheMetodoMetatileID.containsKey(classe)) {
            try {
                m = classe.getMethod("getMetaTileID");
            } catch (Throwable ignorado) {
                m = null;
            }
            cacheMetodoMetatileID.put(classe, m);
        }
        if (m == null) return null;
        try {
            Object r = m.invoke(te);
            return (r instanceof Number) ? Integer.valueOf(((Number) r).intValue()) : null;
        } catch (Throwable ignorado) {
            return null;
        }
    }

    /**
     * v43: as duas máquinas são DO MESMO TIPO? É o teste do lote do overall
     * de itens. Mesma CLASSE de tile (fornalha acesa e apagada são a mesma
     * tile: uma assando e a outra não — mesmo lote, funcionando ou não).
     * Nas multi-máquina de uma classe só (GT), vale o ID DO METATILE: a
     * instância dele é uma por máquina, então comparar INSTÂNCIA (v42)
     * dizia que duas macerators iguais eram tipos DIFERENTES e o lote
     * desabava pra 1 máquina. Sem ID (outros mods com getMetaTileEntity):
     * cai na instância/equals da v42, como sempre.
     */
    private static boolean mesmoTipoDeMaquina(TileEntity a, TileEntity b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a.getClass() != b.getClass()) return false;
        // v43: GT e afins primeiro: o ID do metatile (o número do registro —
        // nao muda com o estado da maquina, ao contrario da instancia)
        Integer idA = idDeMetatile(a);
        Integer idB = idDeMetatile(b);
        if (idA != null || idB != null) {
            if (idA == null || idB == null) return false;
            return idA.intValue() == idB.intValue();
        }
        Object metaA = metatileDe(a);
        Object metaB = metatileDe(b);
        if (metaA != null || metaB != null) {
            if (metaA == null || metaB == null) return false;
            return metaA == metaB || metaA.equals(metaB);
        }
        return true;
    }

    private static Class<?> classeCaboAE2 = null;
    private static boolean classeCaboProcurada = false;

    /**
     * v42: é um cabo do AE2 (TileCableBus)? Cabo NUNCA entra na rede de
     * máquinas do overall — nem como máquina, nem como PONTE, nem como
     * contato. O cabo do Applied só conecta a rede dele; o rastro do
     * overall para nele, do mesmo jeito que para num bloco de terra.
     */
    private static boolean ehCaboAE2(TileEntity te) {
        if (te == null) return false;
        if (!classeCaboProcurada) {
            classeCaboProcurada = true;
            try {
                classeCaboAE2 = Class.forName("appeng.tile.networking.TileCableBus");
            } catch (Throwable ignorado) {
                classeCaboAE2 = null;
            }
        }
        return classeCaboAE2 != null && classeCaboAE2.isInstance(te);
    }

    private boolean eNodeDaRede(TileEntity te) {
        if (te == null || te.isInvalid()) return false;
        if (te instanceof TileEntityTuboUniversal) return false;
        if (te instanceof IInventory || te instanceof IFluidHandler
                || te instanceof IEnergyReceiver || te instanceof IEnergyProvider
                || te instanceof IEnergySink || te instanceof IEnergySource) {
            return true;
        }
        return ehGasHandler(te);
    }

    private boolean eMembroDaRede(TileEntity te) {
        return !(te instanceof TileEntityChest);
    }

    // ============================================================
    // FLUIDOS (v19: FILTRO de fluidos por tubo + PRIORIDADE em cascata)
    // ============================================================
    private static class ConexaoFluido {
        public final TileEntityTuboUniversal tubo;
        public final IFluidHandler handler;
        public final int canais;
        public final int prioridade;
        public boolean fonteInfinita = false;
        public ConexaoFluido(TileEntityTuboUniversal t, IFluidHandler h, int c, int p) {
            this.tubo = t;
            this.handler = h;
            this.canais = c;
            this.prioridade = p;
        }
    }

    private static final Comparator<ConexaoFluido> COMPARADOR_FLUIDO_PRIO = new Comparator<ConexaoFluido>() {
        @Override
        public int compare(ConexaoFluido a, ConexaoFluido b) {
            return b.prioridade - a.prioridade;
        }
    };

    /** v21: o filtro de fluidos deste tubo barra este FluidStack? (listas separadas) */
    public boolean fluidoBloqueado(FluidStack fs) {
        if (fs == null || fs.getFluid() == null) return false;
        String nome = fs.getFluid().getName();
        if (this.filtroFluidosWhitelist) {
            if (this.filtroFluidosWhite.isEmpty()) return false; // whitelist vazia = passa tudo
            return !this.filtroFluidosWhite.contains(nome);
        }
        if (this.filtroFluidosBlack.isEmpty()) return false;    // blacklist vazia = passa tudo
        return this.filtroFluidosBlack.contains(nome);
    }

    /**
     * v33: fonte de agua infinita (Everfull Urn do Thaumic Exploration)?
     * Ela responde ao drain de um jeito que o tubo nao alcanca (por isso o
     * tubo nao puxava agua dela) — e o pedido do dono do mod: ela so e fonte
     * pelo bocal overall. Reconhecida pelo nome do bloco, cacheada por
     * instancia de bloco (custo O(1) por alvo por tick).
     */
    private static final IdentityHashMap<Block, Boolean> cacheFonteAguaInfinita = new IdentityHashMap<Block, Boolean>();

    private static boolean ehFonteAguaInfinita(TileEntity te) {
        if (te == null) return false;
        try {
            Block bloco = te.getBlockType();
            if (bloco == null) return false;
            Boolean emCache = cacheFonteAguaInfinita.get(bloco);
            if (emCache != null) return emCache.booleanValue();
            boolean resultado = false;
            try {
                String nome = bloco.getUnlocalizedName();
                resultado = nome != null && nome.toLowerCase().contains("everfullurn");
                if (!resultado) {
                    Object uid = GameRegistry.findUniqueIdentifierFor(bloco);
                    resultado = uid != null && uid.toString().toLowerCase().contains("everfullurn");
                }
            } catch (Throwable ignorado) {
            }
            cacheFonteAguaInfinita.put(bloco, Boolean.valueOf(resultado));
            return resultado;
        } catch (Throwable ignorado) {
            return false;
        }
    }

    private void executarTransferenciaFluidos(List<TileEntityTuboUniversal> rede) {
        List<ConexaoFluido> fontes = new ArrayList<ConexaoFluido>();
        List<ConexaoFluido> destinos = new ArrayList<ConexaoFluido>();
        buscarFluidHandlers(rede, fontes, destinos);

        if (fontes.isEmpty() || destinos.isEmpty()) return;

        FluidStack fluidoTransferidoTick = null;
        int taxaMaxima = TuboRapido.taxaTransferenciaLiquido;

        for (int f = 0; f < fontes.size(); f++) {
            ConexaoFluido conexaoFonte = fontes.get(f);
            if (conexaoFonte == null || conexaoFonte.handler == null) continue;

            FluidStack fluidoDrenavel;
            if (conexaoFonte.fonteInfinita) {
                fluidoDrenavel = new FluidStack(FluidRegistry.WATER, taxaMaxima);
            } else {
                fluidoDrenavel = conexaoFonte.handler.drain(ForgeDirection.UNKNOWN, taxaMaxima, false);
            }
            if (fluidoDrenavel == null || fluidoDrenavel.amount <= 0) continue;

            // v19: filtro de fluido da FONTE
            if (conexaoFonte.tubo.fluidoBloqueado(fluidoDrenavel)) continue;

            // v19: destinos compativeis (canal + filtro do destino) e ordenados
            // por prioridade (maior = recebe primeiro, igual EnderIO)
            ArrayList<ConexaoFluido> destinosComp = new ArrayList<ConexaoFluido>();
            for (int d = 0; d < destinos.size(); d++) {
                ConexaoFluido dest = destinos.get(d);
                if (dest == null || dest.handler == null || dest.handler == conexaoFonte.handler) continue;
                if (!canaisCompativeis(conexaoFonte.canais, dest.canais)) continue;
                if (dest.tubo.fluidoBloqueado(fluidoDrenavel)) continue;
                destinosComp.add(dest);
            }
            if (destinosComp.isEmpty()) continue;

            Collections.sort(destinosComp, COMPARADOR_FLUIDO_PRIO);

            int enviado = enviarLiquidoPelaRede(fluidoDrenavel.copy(), destinosComp);
            if (enviado > 0) {
                if (!conexaoFonte.fonteInfinita) {
                    conexaoFonte.handler.drain(ForgeDirection.UNKNOWN, enviado, true);
                }

                if (fluidoTransferidoTick == null) {
                    fluidoTransferidoTick = fluidoDrenavel.copy();
                    fluidoTransferidoTick.amount = enviado;
                } else if (fluidoTransferidoTick.isFluidEqual(fluidoDrenavel)) {
                    fluidoTransferidoTick.amount += enviado;
                }
            }
        }

        if (fluidoTransferidoTick != null) {
            roundRobinIndexFluidos++;
        }

        this.ultimoFluido = fluidoTransferidoTick;
    }

    private void buscarFluidHandlers(List<TileEntityTuboUniversal> visitados,
            List<ConexaoFluido> fontes, List<ConexaoFluido> destinos) {

        Set<String> fontesReg = new HashSet<String>();
        Set<String> destinosReg = new HashSet<String>();

        for (TileEntityTuboUniversal tubo : visitados) {
            if (tubo.isInvalid()) continue;
            if (!tubo.transferenciaFluidosLigada) continue;
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                TileEntity vizinho = tubo.getTile(dir);
                if (vizinho == null || vizinho.isInvalid() || vizinho instanceof TileEntityTuboUniversal) continue;
                if (!(vizinho instanceof IFluidHandler)) continue;

                ModoConexao modo = tubo.modos[dir.ordinal()];
                if (modo == null || !modo.isBocal()) continue;
                int mask = tubo.canais[dir.ordinal()];
                int prio = tubo.prioridade[dir.ordinal()];
                String id = System.identityHashCode(vizinho) + "";

                if (modo.isOverall()) {
                    CacheRedeMaquinas redeM = tubo.obterRedeMaquinas(vizinho);
                    for (int k = 0; k < redeM.maquinas.size(); k++) {
                        TileEntity te = redeM.maquinas.get(k);
                        if (te == null || te.isInvalid() || !(te instanceof IFluidHandler)) continue;
                        IFluidHandler fh = (IFluidHandler) te;
                        String idM = System.identityHashCode(fh) + "";
                        // v33: fonte de agua infinita: so entra como FONTE e
                        // so pelo bocal overall (nunca destino)
                        if (ehFonteAguaInfinita(te)) {
                            if (modo.puxa() && fontesReg.add(idM)) {
                                ConexaoFluido cf = new ConexaoFluido(tubo, fh, mask, prio);
                                cf.fonteInfinita = true;
                                fontes.add(cf);
                            }
                            continue;
                        }
                        if (modo.puxa() && fontesReg.add(idM)) fontes.add(new ConexaoFluido(tubo, fh, mask, prio));
                        if (modo.empurra() && destinosReg.add(idM)) destinos.add(new ConexaoFluido(tubo, fh, mask, prio));
                    }
                } else {
                    IFluidHandler fh = (IFluidHandler) vizinho;
                    // v33: no bocal NORMAL a urna nao participa de nada
                    // (nem fonte, nem destino) — so pelo overall
                    if (ehFonteAguaInfinita(vizinho)) continue;
                    if (modo.puxa() && fontesReg.add(id)) fontes.add(new ConexaoFluido(tubo, fh, mask, prio));
                    if (modo.empurra() && destinosReg.add(id)) destinos.add(new ConexaoFluido(tubo, fh, mask, prio));
                }
            }
        }
    }

    /** v19: cascata por prioridade; dentro da mesma prioridade divide igual. */
    private int enviarLiquidoPelaRede(FluidStack liquido, List<ConexaoFluido> destinos) {
        if (liquido == null || liquido.amount <= 0 || destinos == null || destinos.isEmpty()) return 0;

        int totalEnviado = 0;
        FluidStack restante = liquido.copy();

        int i = 0;
        while (i < destinos.size() && restante.amount > 0) {
            int prio = destinos.get(i).prioridade;
            int j = i;
            while (j < destinos.size() && destinos.get(j).prioridade == prio) j++;

            int enviado = distribuirFluidoNoTier(restante, destinos.subList(i, j));
            totalEnviado += enviado;
            restante.amount -= enviado;

            i = j;
        }
        return totalEnviado;
    }

    /** Divisao igual + round-robin + despejo do restante dentro do tier. */
    private int distribuirFluidoNoTier(FluidStack liquido, List<ConexaoFluido> tier) {
        if (liquido == null || liquido.amount <= 0 || tier == null || tier.isEmpty()) return 0;

        int totalEnviado = 0;
        int numDestinos = tier.size();

        int quantidadeParaCada = liquido.amount / numDestinos;
        int resto = liquido.amount % numDestinos;
        if (quantidadeParaCada == 0 && resto > 0) {
            quantidadeParaCada = 1;
            resto = 0;
        }

        for (int i = 0; i < numDestinos; i++) {
            if (liquido.amount <= 0) break;

            int idx = (roundRobinIndexFluidos + i) % numDestinos;
            IFluidHandler destino = tier.get(idx).handler;

            int aMover = quantidadeParaCada;
            if (resto > 0) {
                aMover++;
                resto--;
            }
            if (aMover > liquido.amount) {
                aMover = liquido.amount;
            }

            if (aMover > 0) {
                FluidStack paraMover = liquido.copy();
                paraMover.amount = aMover;

                int enviado = destino.fill(ForgeDirection.UNKNOWN, paraMover, true);
                if (enviado > 0) {
                    totalEnviado += enviado;
                    liquido.amount -= enviado;
                }
            }
        }

        // 2a fase: despeja o que sobrou no tier
        for (int i = 0; i < numDestinos; i++) {
            if (liquido.amount <= 0) break;
            int idx = (roundRobinIndexFluidos + i) % numDestinos;
            IFluidHandler destino = tier.get(idx).handler;

            int enviado = destino.fill(ForgeDirection.UNKNOWN, liquido, true);
            if (enviado > 0) {
                totalEnviado += enviado;
                liquido.amount -= enviado;
            }
        }

        return totalEnviado;
    }

    // ============================================================
    // GASES (Mekanism) - v19: PUXA/EMPURRA DE QUALQUER LADO
    // ============================================================
    // Antes so se tentava o lado do contato. Muitas maquinas do Mekanism
    // so aceitam/devolvem gas em lados configurados (ex.: saida de gas do
    // separador) - por isso "so alguns gases aleatorios" fluiram. Agora o
    // lado do contato e tentado primeiro e, se nao rolar, tenta os outros
    // 5. Filtro de gas por tubo + prioridade em cascata, igual fluidos.
    private static class ConexaoGas {
        public final TileEntityTuboUniversal tubo;
        public final Object handler;
        public final ForgeDirection lado;
        public final int canais;
        public final int prioridade;
        public ConexaoGas(TileEntityTuboUniversal t, Object h, ForgeDirection l, int c, int p) {
            this.tubo = t;
            this.handler = h;
            this.lado = l;
            this.canais = c;
            this.prioridade = p;
        }
    }

    private static final Comparator<ConexaoGas> COMPARADOR_GAS_PRIO = new Comparator<ConexaoGas>() {
        @Override
        public int compare(ConexaoGas a, ConexaoGas b) {
            return b.prioridade - a.prioridade;
        }
    };

    /** Ordem de tentativa de lados: o preferido primeiro, depois os outros. */
    private static ForgeDirection[] ordemDeLados(ForgeDirection preferido) {
        ForgeDirection[] ordem = new ForgeDirection[6];
        ordem[0] = preferido;
        int i = 1;
        for (int d = 0; d < 6; d++) {
            ForgeDirection dir = ForgeDirection.getOrientation(d);
            if (dir != preferido) ordem[i++] = dir;
        }
        return ordem;
    }

    /** v21: o filtro de gases deste tubo barra este gas? (listas separadas) */
    public boolean gasBloqueado(String nomeGas) {
        if (nomeGas == null || nomeGas.isEmpty()) return false;
        if (this.filtroGasesWhitelist) {
            if (this.filtroGasesWhite.isEmpty()) return false; // whitelist vazia = passa tudo
            return !this.filtroGasesWhite.contains(nomeGas);
        }
        if (this.filtroGasesBlack.isEmpty()) return false;    // blacklist vazia = passa tudo
        return this.filtroGasesBlack.contains(nomeGas);
    }

    private void executarTransferenciaGases(List<TileEntityTuboUniversal> rede) {
        if (!gasApiDisponivel()) return;

        List<ConexaoGas> fontes = new ArrayList<ConexaoGas>();
        List<ConexaoGas> destinos = new ArrayList<ConexaoGas>();
        Set<String> fontesReg = new HashSet<String>();
        Set<String> destinosReg = new HashSet<String>();

        for (TileEntityTuboUniversal tubo : rede) {
            if (tubo.isInvalid()) continue;
            // v21: gas tem toggle proprio (transferenciaGasesLigada)
            if (!tubo.transferenciaGasesLigada) continue;
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                TileEntity vizinho = tubo.getTile(dir);
                if (vizinho == null || vizinho.isInvalid() || vizinho instanceof TileEntityTuboUniversal) continue;

                ModoConexao modo = tubo.modos[dir.ordinal()];
                if (modo == null || !modo.isBocal()) continue;
                int mask = tubo.canais[dir.ordinal()];
                int prio = tubo.prioridade[dir.ordinal()];
                ForgeDirection ladoContato = dir.getOpposite();

                if (modo.isOverall()) {
                    CacheRedeMaquinas redeM = tubo.obterRedeMaquinas(vizinho);
                    for (int k = 0; k < redeM.maquinas.size(); k++) {
                        TileEntity te = redeM.maquinas.get(k);
                        if (te == null || te.isInvalid()) continue;
                        // v46: o handler pode ser a maquina DIRETA (maquina
                        // de gas normal) ou a PECA multipart de dentro (tubo
                        // pressurizado do Mekanism encostado no lote).
                        ArrayList<Object> handlers = new ArrayList<Object>(2);
                        resolverGasHandlers(te, handlers);
                        if (handlers.isEmpty()) continue;
                        ForgeDirection lado = (k == 0) ? ladoContato : ForgeDirection.getOrientation(redeM.ladosEntrada.get(k).intValue());
                        for (int h = 0; h < handlers.size(); h++) {
                            String id = System.identityHashCode(handlers.get(h)) + "";
                            if (modo.puxa() && fontesReg.add(id)) fontes.add(new ConexaoGas(tubo, handlers.get(h), lado, mask, prio));
                            if (modo.empurra() && destinosReg.add(id)) destinos.add(new ConexaoGas(tubo, handlers.get(h), lado, mask, prio));
                        }
                    }
                } else {
                    // v46: idem no bocal normal — tile direto ou peca multipart
                    ArrayList<Object> handlers = new ArrayList<Object>(2);
                    resolverGasHandlers(vizinho, handlers);
                    if (handlers.isEmpty()) continue;
                    for (int h = 0; h < handlers.size(); h++) {
                        String id = System.identityHashCode(handlers.get(h)) + "";
                        if (modo.puxa() && fontesReg.add(id)) fontes.add(new ConexaoGas(tubo, handlers.get(h), ladoContato, mask, prio));
                        if (modo.empurra() && destinosReg.add(id)) destinos.add(new ConexaoGas(tubo, handlers.get(h), ladoContato, mask, prio));
                    }
                }
            }
        }

        if (fontes.isEmpty() || destinos.isEmpty()) return;

        boolean operacaoRealizada = false;

        for (int f = 0; f < fontes.size(); f++) {
            ConexaoGas fonte = fontes.get(f);
            if (fonte == null || fonte.handler == null) continue;

            try {
                CacheMetodosGas mc = cacheGas(fonte.handler.getClass());
                if (!mc.valido) continue;

                // ===== simulacao do draw com FALLBACK DE LADO =====
                Object simulado = null;
                ForgeDirection ladoDraw = null;
                ForgeDirection[] ordem = ordemDeLados(fonte.lado);
                for (int i = 0; i < ordem.length; i++) {
                    Object s = mc.mDraw.invoke(fonte.handler, ordem[i], Integer.valueOf(Integer.MAX_VALUE), Boolean.FALSE);
                    if (s != null && mc.fAmount.getInt(s) > 0) {
                        simulado = s;
                        ladoDraw = ordem[i];
                        break;
                    }
                }
                if (simulado == null) continue;

                int disponivel = mc.fAmount.getInt(simulado);
                if (disponivel <= 0) continue;

                // ===== filtro de gas da FONTE =====
                String nomeGas = nomeDoGas(mc, simulado);
                if (nomeGas != null && fonte.tubo.gasBloqueado(nomeGas)) continue;

                // ===== destinos compativeis (canal + filtro) ordenados por prioridade =====
                List<ConexaoGas> destinosComp = new ArrayList<ConexaoGas>();
                for (int d = 0; d < destinos.size(); d++) {
                    ConexaoGas c = destinos.get(d);
                    if (c == null || c.handler == null || c.handler == fonte.handler) continue;
                    if (!canaisCompativeis(fonte.canais, c.canais)) continue;
                    if (nomeGas != null && c.tubo.gasBloqueado(nomeGas)) continue;
                    destinosComp.add(c);
                }
                if (destinosComp.isEmpty()) continue;

                Collections.sort(destinosComp, COMPARADOR_GAS_PRIO);

                // ===== cascata por prioridade (tier a tier) =====
                int totalRecebido = 0;
                int restante = disponivel;
                int i = 0;
                while (i < destinosComp.size() && restante > 0) {
                    int prio = destinosComp.get(i).prioridade;
                    int j = i;
                    while (j < destinosComp.size() && destinosComp.get(j).prioridade == prio) j++;

                    int enviadoTier = distribuirGasNoTier(mc, simulado, destinosComp.subList(i, j), restante, nomeGas);
                    totalRecebido += enviadoTier;
                    restante -= enviadoTier;
                    i = j;
                }

                if (totalRecebido > 0) {
                    mc.mDraw.invoke(fonte.handler, ladoDraw, Integer.valueOf(totalRecebido), Boolean.TRUE);
                    operacaoRealizada = true;
                    this.gasFluiuTick = true;
                    this.gasTransferidoTick += totalRecebido;
                }
            } catch (Throwable t) {
            }
        }

        if (operacaoRealizada) {
            roundRobinIndexGases++;
        }
    }

    /** Divide igual + round-robin + despejo dentro do tier de prioridade. */
    private int distribuirGasNoTier(CacheMetodosGas mc, Object gasStack, List<ConexaoGas> tier, int restante, String nomeGas) {
        if (tier == null || tier.isEmpty() || restante <= 0) return 0;

        int enviado = 0;
        int r = restante;
        int n = tier.size();

        int quantidadeParaCada = r / n;
        int resto = r % n;
        if (quantidadeParaCada == 0 && resto > 0) {
            quantidadeParaCada = 1;
            resto = 0;
        }

        // fase 1: divisao igual com round-robin
        for (int i = 0; i < n && r > 0; i++) {
            ConexaoGas destino = tier.get((roundRobinIndexGases + i) % n);

            int aMover = quantidadeParaCada;
            if (resto > 0) {
                aMover++;
                resto--;
            }
            if (aMover > r) aMover = r;
            if (aMover <= 0) continue;

            int recebido = receberGasComFallback(mc, gasStack, destino, aMover, nomeGas);
            enviado += recebido;
            r -= recebido;
        }

        // fase 2: despeja o que sobrou
        for (int i = 0; i < n && r > 0; i++) {
            ConexaoGas destino = tier.get((roundRobinIndexGases + i) % n);
            int recebido = receberGasComFallback(mc, gasStack, destino, r, nomeGas);
            enviado += recebido;
            r -= recebido;
        }

        return enviado;
    }

    /** receiveGas no lado do contato; se nao rolar, tenta os outros lados. */
    private int receberGasComFallback(CacheMetodosGas mc, Object gasStack, ConexaoGas destino, int quanto, String nomeGas) {
        if (quanto <= 0 || destino == null || destino.handler == null) return 0;
        if (nomeGas != null && destino.tubo.gasBloqueado(nomeGas)) return 0;

        int total = 0;
        try {
            CacheMetodosGas mcd = cacheGas(destino.handler.getClass());
            if (!mcd.valido) return 0;

            Field fAmt = (mcd.fAmount != null) ? mcd.fAmount : mc.fAmount;
            if (fAmt == null) return 0;

            ForgeDirection[] ordem = ordemDeLados(destino.lado);
            for (int i = 0; i < ordem.length && quanto > 0; i++) {
                try {
                    fAmt.setInt(gasStack, quanto);
                    // v46: assinatura ATUAL do Mekanism 1.7.10 primeiro —
                    // receiveGas(side, GasStack, doTransfer=TRUE) — e o
                    // formato antigo de 2 parametros como fallback.
                    Object recebidoObj;
                    if (mcd.receiveComBool) {
                        recebidoObj = mcd.mReceive.invoke(destino.handler, ordem[i], gasStack, Boolean.TRUE);
                    } else {
                        recebidoObj = mcd.mReceive.invoke(destino.handler, ordem[i], gasStack);
                    }
                    int recebido = (recebidoObj instanceof Integer) ? ((Integer) recebidoObj).intValue() : 0;
                    if (recebido > 0) {
                        total += recebido;
                        quanto -= recebido;
                    }
                } catch (Throwable t) {
                }
            }
        } catch (Throwable t) {
        }
        return total;
    }

    // ============================================================
    // v46: MOTOR DE CALOR (Mekanism) — o 5o canal
    // ============================================================
    // Puxa o buffer termico INTEIRO de cada fonte (formula do HeatUtils do
    // proprio Mekanism com a condutividade do tubo quase infinita) e divide
    // IGUAL entre todos os destinos — o Mekanism empurra a mesma fatia pra
    // cada vizinho, e calor nao tem "cheio" (transferHeatTo aceita tudo, a
    // temperatura apenas sobe), entao fatia igual e a unica conta que nao
    // deixa ninguem a seco. SEM FILTRO (nao existe "tipo" de calor). A
    // sobra (fonte sumindo no meio do tick, reflexao quebrada de um tile
    // exotico) espera no bufferCalor pro proximo tick, capado na taxa.
    private static class ConexaoCalor {
        public final TileEntityTuboUniversal tubo;
        public final Object handler;
        public final int canais;
        public final int prioridade;
        public ConexaoCalor(TileEntityTuboUniversal t, Object h, int c, int p) {
            this.tubo = t;
            this.handler = h;
            this.canais = c;
            this.prioridade = p;
        }
    }

    private void executarTransferenciaCalor(List<TileEntityTuboUniversal> rede) {
        if (!calorApiDisponivel()) return;

        List<ConexaoCalor> fontes = new ArrayList<ConexaoCalor>();
        List<ConexaoCalor> destinos = new ArrayList<ConexaoCalor>();
        Set<String> fontesReg = new HashSet<String>();
        Set<String> destinosReg = new HashSet<String>();

        for (TileEntityTuboUniversal tubo : rede) {
            if (tubo.isInvalid()) continue;
            if (!tubo.transferenciaCalorLigada) continue;
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                TileEntity vizinho = tubo.getTile(dir);
                if (vizinho == null || vizinho.isInvalid() || vizinho instanceof TileEntityTuboUniversal) continue;

                ModoConexao modo = tubo.modos[dir.ordinal()];
                if (modo == null || !modo.isBocal()) continue;
                int mask = tubo.canais[dir.ordinal()];
                int prio = tubo.prioridade[dir.ordinal()];

                if (modo.isOverall()) {
                    // v46: o lote overall de maquinas de calor (fileira de
                    // heat generators, por exemplo) — mesmo rastro de sempre
                    CacheRedeMaquinas redeM = tubo.obterRedeMaquinas(vizinho);
                    for (int k = 0; k < redeM.maquinas.size(); k++) {
                        TileEntity te = redeM.maquinas.get(k);
                        if (te == null || te.isInvalid()) continue;
                        ArrayList<Object> handlers = new ArrayList<Object>(2);
                        resolverHeatHandlers(te, handlers);
                        for (int h = 0; h < handlers.size(); h++) {
                            String id = System.identityHashCode(handlers.get(h)) + "";
                            if (modo.puxa() && fontesReg.add(id)) fontes.add(new ConexaoCalor(tubo, handlers.get(h), mask, prio));
                            if (modo.empurra() && destinosReg.add(id)) destinos.add(new ConexaoCalor(tubo, handlers.get(h), mask, prio));
                        }
                    }
                } else {
                    ArrayList<Object> handlers = new ArrayList<Object>(2);
                    resolverHeatHandlers(vizinho, handlers);
                    for (int h = 0; h < handlers.size(); h++) {
                        String id = System.identityHashCode(handlers.get(h)) + "";
                        if (modo.puxa() && fontesReg.add(id)) fontes.add(new ConexaoCalor(tubo, handlers.get(h), mask, prio));
                        if (modo.empurra() && destinosReg.add(id)) destinos.add(new ConexaoCalor(tubo, handlers.get(h), mask, prio));
                    }
                }
            }
        }

        if (fontes.isEmpty() || destinos.isEmpty()) return;

        double taxaMax = TuboRapido.taxaTransferenciaCalor;
        double restante = taxaMax;

        // ===== 1a FASE: PUXAR (drena o buffer termico das fontes) =====
        double absorvido = 0;
        int nf = fontes.size();
        for (int f = 0; f < nf && restante > 0; f++) {
            ConexaoCalor fonte = fontes.get((roundRobinIndexCalor + f) % nf);
            if (fonte == null || fonte.handler == null) continue;
            try {
                CacheMetodosCalor mc = cacheCalor(fonte.handler.getClass());
                if (!mc.valido) continue;
                double temp = ((Number) mc.mGetTemp.invoke(fonte.handler)).doubleValue();
                if (temp <= 0) continue; // fria/na temperatura ambiente: nada a puxar
                double invCond = ((Number) mc.mInvCond.invoke(fonte.handler)).doubleValue();
                if (invCond < 0) invCond = 0;
                // Mesma conta do HeatUtils do Mekanism: temp da fonte
                // dividida pela soma das condutividades INVERSAS. Com a do
                // tubo em ~0,000001 (supercondutor), a fonte entrega o
                // buffer INTEIRO dela num unico tick — o teto e a taxa.
                double q = temp / (invCond + INV_COND_CALOR_TUBO);
                if (q > restante) q = restante;
                if (q <= 0) continue;
                mc.mTransfer.invoke(fonte.handler, Double.valueOf(-q));
                absorvido += q;
                restante -= q;
            } catch (Throwable t) {
            }
        }

        if (absorvido <= 0 && this.bufferCalor <= 0) return;

        // ===== 2a FASE: EMPURRAR (fatia igual pra cada destino) =====
        double aEntregar = absorvido + this.bufferCalor;
        int nd = destinos.size();
        double porDestino = aEntregar / nd;
        double entregue = 0;
        for (int d = 0; d < nd; d++) {
            ConexaoCalor destino = destinos.get((roundRobinIndexCalor + d) % nd);
            if (destino == null || destino.handler == null) continue;
            try {
                CacheMetodosCalor mc = cacheCalor(destino.handler.getClass());
                if (!mc.valido) continue;
                mc.mTransfer.invoke(destino.handler, Double.valueOf(porDestino));
                entregue += porDestino;
            } catch (Throwable t) {
            }
        }

        // a sobra (poeira de ponto flutuante, destino que falhou) espera o proximo tick
        this.bufferCalor = aEntregar - entregue;
        if (this.bufferCalor < 0) this.bufferCalor = 0;
        if (this.bufferCalor > taxaMax) this.bufferCalor = taxaMax;

        if (entregue > 0) {
            this.calorTransferidoTick += entregue;
            this.roundRobinIndexCalor++;
        }
    }

    // ============================================================
    // ENERGIA EU (v19: sinks ordenados por prioridade)
    // ============================================================
    private void executarTransferenciaEU(List<TileEntityTuboUniversal> rede) {
        List<TileEntity> sinkTE = new ArrayList<TileEntity>();
        List<Integer> sinkMask = new ArrayList<Integer>();
        List<Integer> sinkPrio = new ArrayList<Integer>();
        // v45: a direcao REAL de onde a energia entra em cada sink (a
        // semantica que a rede do IC2 usa quando entrega energia) — o
        // formato antigo (UNKNOWN) fica como SEGUNDA chance.
        List<ForgeDirection> sinkDir = new ArrayList<ForgeDirection>();
        coletarSinksEU(rede, sinkTE, sinkMask, sinkPrio, sinkDir);
        if (sinkTE.isEmpty()) return;

        List<TileEntity> euTE = new ArrayList<TileEntity>();
        List<Integer> euMask = new ArrayList<Integer>();
        coletarFontesEU(rede, euTE, euMask);

        List<TileEntity> provTE = new ArrayList<TileEntity>();
        List<ForgeDirection> provDir = new ArrayList<ForgeDirection>();
        List<Integer> provMask = new ArrayList<Integer>();
        coletarProvedoresRF(rede, provTE, provDir, provMask);

        // v19: prioridade maior primeiro (sort estavel)
        ordenarSimples(sinkTE, sinkMask, sinkPrio);

        int n = sinkTE.size();
        double injetadoTotal = 0;
        for (int r = 0; r < n; r++) {
            int idx = (roundRobinIndexEU + r) % n;
            IEnergySink sink = (IEnergySink) sinkTE.get(idx);
            int maskSink = sinkMask.get(idx).intValue();
            ForgeDirection ladoSink = sinkDir.get(idx);

            double demanda = sink.getDemandedEnergy();
            if (demanda <= 0) continue;

            double extraido = 0;

            for (int f = 0; f < euTE.size() && extraido < demanda; f++) {
                if (!canaisCompativeis(euMask.get(f).intValue(), maskSink)) continue;
                IEnergySource fonte = (IEnergySource) euTE.get(f);
                double oferecido = fonte.getOfferedEnergy();
                double aExtrair = Math.min(demanda - extraido, oferecido);
                if (aExtrair > 0) {
                    fonte.drawEnergy(aExtrair);
                    extraido += aExtrair;
                }
            }

            if (extraido < demanda) {
                for (int p = 0; p < provTE.size() && extraido < demanda; p++) {
                    if (!canaisCompativeis(provMask.get(p).intValue(), maskSink)) continue;
                    double euFalta = demanda - extraido;
                    double rfNecessario = Math.ceil(euFalta * RF_POR_EU);
                    int aExtrairRF = (int) Math.min(rfNecessario, (double) Integer.MAX_VALUE);
                    if (aExtrairRF <= 0) break;
                    int extraidoRF = ((IEnergyProvider) provTE.get(p)).extractEnergy(provDir.get(p), aExtrairRF, false);
                    if (extraidoRF > 0) {
                        extraido += extraidoRF / RF_POR_EU;
                    }
                }
            }

            if (extraido > 0) {
                double injetar = Math.min(extraido, demanda);
                double voltage = EnergyNet.instance.getPowerFromTier(sink.getSinkTier());
                // v45: injeta pela DIRECAO REAL do contato; maquina que nao
                // gostar da direcao (recusou TUDO) ganha uma unica segunda
                // chance no formato antigo (UNKNOWN), que sempre funcionou
                // nas maquinas do IC2 puro. Se parte entrou, a segunda
                // chance nao roda (nada de injetar duas vezes).
                double naoInjetado = sink.injectEnergy(ladoSink, injetar, voltage);
                if (naoInjetado >= injetar && ladoSink != ForgeDirection.UNKNOWN) {
                    naoInjetado = sink.injectEnergy(ForgeDirection.UNKNOWN, injetar, voltage);
                }
                injetadoTotal += (injetar - naoInjetado);
            }
        }
        if (n > 0) roundRobinIndexEU = (roundRobinIndexEU + 1) % n;

        this.euTransferidoTick = (long) injetadoTotal;
    }

    // ============================================================
    // REDE DE TUBOS (v19: conexao tubo-tubo precisa dos DOIS lados em
    // TUBO - e assim que a Omni Tool "desgruda" tubos vizinhos)
    // ============================================================
    private void buscarRedeCompleta(TileEntityTuboUniversal startNode, List<TileEntityTuboUniversal> network) {
        if (network.contains(startNode)) return;

        HashSet<Long> visitados = new HashSet<Long>();
        ArrayList<TileEntityTuboUniversal> fronteira = new ArrayList<TileEntityTuboUniversal>();
        fronteira.add(startNode);
        visitados.add(packCoord(startNode.xCoord, startNode.yCoord, startNode.zCoord));
        network.add(startNode);

        int i = 0;
        while (i < fronteira.size()) {
            TileEntityTuboUniversal atual = fronteira.get(i++);
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                TileEntity vizinho = atual.getTile(dir);
                if (vizinho instanceof TileEntityTuboUniversal && tubosConectados(atual, dir)) {
                    long chave = packCoord(vizinho.xCoord, vizinho.yCoord, vizinho.zCoord);
                    if (visitados.add(chave)) {
                        network.add((TileEntityTuboUniversal) vizinho);
                        fronteira.add((TileEntityTuboUniversal) vizinho);
                    }
                }
            }
        }
    }

    private TileEntity getTile(ForgeDirection dir) {
        int x = xCoord + dir.offsetX;
        int y = yCoord + dir.offsetY;
        int z = zCoord + dir.offsetZ;
        if (y < 0 || y >= 256) return null;
        if (!worldObj.blockExists(x, y, z)) return null;
        return worldObj.getTileEntity(x, y, z);
    }

    // ============================================================
    // INTERACAO / CONFIGURACAO
    // ============================================================
    public void toggleFiltroModo() {
        if (worldObj.isRemote) return;
        this.filtroModoWhitelist = !this.filtroModoWhitelist;
        this.markDirty();
        // v44: o botao Whitelist/Blacklist da GUI le o campo DO CLIENTE a
        // cada frame — sem este pacote de sincronizacao ele nunca ficava
        // sabendo da troca (o filtro FUNCIONAVA no servidor, mas o botao
        // ficava mostrando o modo velho pra sempre: era o bug do botao que
        // "nao muda quando clico").
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    public void alternarTipoTransferencia(int tipo) {
        if (worldObj.isRemote) return;

        if (tipo == 2) {
            toggleModoEnergia();
            return;
        }

        boolean novoEstado;
        ArrayList<TileEntityTuboUniversal> network = new ArrayList<TileEntityTuboUniversal>();
        buscarRedeCompleta(this, network);

        if (tipo == 0) {
            novoEstado = !this.transferenciaItensLigada;
            for (int i = 0; i < network.size(); i++) {
                network.get(i).transferenciaItensLigada = novoEstado;
                network.get(i).markDirty();
            }
        } else if (tipo == 1) {
            novoEstado = !this.transferenciaFluidosLigada;
            for (int i = 0; i < network.size(); i++) {
                network.get(i).transferenciaFluidosLigada = novoEstado;
                network.get(i).markDirty();
            }
        } else if (tipo == 3) {
            // v21: GAS agora tem toggle proprio (antes ia junto com liquidos)
            novoEstado = !this.transferenciaGasesLigada;
            for (int i = 0; i < network.size(); i++) {
                network.get(i).transferenciaGasesLigada = novoEstado;
                network.get(i).markDirty();
            }
        } else {
            // v46: CALOR (Mekanism) — o 5o canal, toggle proprio
            novoEstado = !this.transferenciaCalorLigada;
            for (int i = 0; i < network.size(); i++) {
                network.get(i).transferenciaCalorLigada = novoEstado;
                network.get(i).markDirty();
            }
        }

        // v44: SINCRONIZA O TUBO CLICADO (e so ele). Os botoes ON/OFF da GUI
        // de configuracoes leem o campo DO CLIENTE a cada frame — sem o
        // pacote eles nunca ficavam sabendo (o toggle FUNCIONAVA no servidor,
        // mas o botao so mudava quando a GUI reabria, "tudo bem estranho",
        // no relato do dono). NAO se sincroniza a rede inteira de proposito:
        // em rede gigante (centenas de tubos) seria uma rajada de pacotes
        // cheios de NBT + re-render de todos os tubos no cliente so pra um
        // clique — o estado e da rede inteira, mas so o tubo cuja GUI esta
        // aberta precisa refletir na hora (1 pacote, custo zero). O resto da
        // rede sincroniza sozinho no proximo pacote natural de cada tubo.
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);

        // v21: sem mensagem de chat — os proprios botoes da GUI (ON/OFF)
        // ja mostram o estado na hora.
    }

    public static String getNomeCanal(int canal) {
        switch(canal) {
            case 0: return EnumChatFormatting.WHITE + Lingua.t("Branco", "White");
            case 1: return EnumChatFormatting.GOLD + Lingua.t("Laranja", "Orange");
            case 2: return EnumChatFormatting.LIGHT_PURPLE + "Magenta";
            case 3: return EnumChatFormatting.AQUA + Lingua.t("Azul Claro", "Light Blue");
            case 4: return EnumChatFormatting.YELLOW + Lingua.t("Amarelo", "Yellow");
            case 5: return EnumChatFormatting.GREEN + Lingua.t("Verde Limao", "Lime");
            case 6: return EnumChatFormatting.LIGHT_PURPLE + Lingua.t("Rosa", "Pink");
            case 7: return EnumChatFormatting.DARK_GRAY + Lingua.t("Cinza", "Gray");
            case 8: return EnumChatFormatting.GRAY + Lingua.t("Cinza Claro", "Light Gray");
            case 9: return EnumChatFormatting.DARK_AQUA + Lingua.t("Ciano", "Cyan");
            case 10: return EnumChatFormatting.DARK_PURPLE + Lingua.t("Roxo", "Purple");
            case 11: return EnumChatFormatting.BLUE + Lingua.t("Azul", "Blue");
            case 12: return EnumChatFormatting.DARK_RED + Lingua.t("Marrom", "Brown");
            case 13: return EnumChatFormatting.DARK_GREEN + Lingua.t("Verde", "Green");
            case 14: return EnumChatFormatting.RED + Lingua.t("Vermelho", "Red");
            case 15: return EnumChatFormatting.BLACK + Lingua.t("Preto", "Black");
            default: return EnumChatFormatting.GRAY + Lingua.t("Nenhum", "None");
        }
    }

    public void proximoModo(int side) {
        if (worldObj.isRemote) return;
        if (side < 0 || side >= 6) return;

        ModoConexao modoAtual = modos[side];
        if (modoAtual == null || !modoAtual.isBocal()) return;

        if (modoAtual.isOverall()) {
            modos[side] = modoAtual.equivalenteNormal();
        } else {
            modos[side] = modoAtual.proximoNormal();
        }

        this.markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);

        EntityPlayer player = worldObj.getClosestPlayer(xCoord, yCoord, zCoord, 10);
        if (player != null) {
            player.addChatMessage(new ChatComponentTranslation("tuborapido.chat.modo",
                    new ChatComponentText(EnumChatFormatting.YELLOW + ForgeDirection.getOrientation(side).name()),
                    new ChatComponentText(EnumChatFormatting.AQUA + modos[side].nomeBonito())));
        }
    }

    public void alternarModoOverall(int side) {
        if (worldObj.isRemote) return;
        if (side < 0 || side >= 6) return;

        ModoConexao modoAtual = modos[side];
        if (modoAtual == null || !modoAtual.isBocal()) return;

        if (modoAtual.isOverall()) {
            modos[side] = modoAtual.proximoOverall();
        } else {
            modos[side] = modoAtual.equivalenteOverall();
        }

        this.markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);

        EntityPlayer player = worldObj.getClosestPlayer(xCoord, yCoord, zCoord, 10);
        if (player != null) {
            player.addChatMessage(new ChatComponentTranslation("tuborapido.chat.modo",
                    new ChatComponentText(EnumChatFormatting.YELLOW + ForgeDirection.getOrientation(side).name()),
                    new ChatComponentText(EnumChatFormatting.GOLD + modos[side].nomeBonito())));
        }
    }

    public void definirModoOver(int side) {
        if (worldObj.isRemote) return;
        if (side < 0 || side >= 6) return;
        if (modos[side] != ModoConexao.ENTRADA_OVERALL) return;

        modos[side] = ModoConexao.ENTRADA_OVER;
        this.markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);

        EntityPlayer player = worldObj.getClosestPlayer(xCoord, yCoord, zCoord, 10);
        if (player != null) {
            player.addChatMessage(new ChatComponentTranslation("tuborapido.chat.modo",
                    new ChatComponentText(EnumChatFormatting.YELLOW + ForgeDirection.getOrientation(side).name()),
                    new ChatComponentText(EnumChatFormatting.GOLD + modos[side].nomeBonito())));
        }
    }

    public void toggleModoEnergia() {
        if (worldObj.isRemote) return;

        boolean novoEstado = !this.energiaLigada;

        ArrayList<TileEntityTuboUniversal> network = new ArrayList<TileEntityTuboUniversal>();
        buscarRedeCompleta(this, network);
        for (TileEntityTuboUniversal tubo : network) {
            tubo.energiaLigada = novoEstado;
            tubo.masterCache = null;
            tubo.proximaReeleicaoMaster = 0L;
            tubo.markDirty();
        }

        EntityPlayer player = worldObj.getClosestPlayer(xCoord, yCoord, zCoord, 10);

        if (player != null && (ultimoJogadorAvisado == null || !ultimoJogadorAvisado.equals(player.getUniqueID()) || System.currentTimeMillis() - ultimoAvisoTempo > 200)) {
            ChatComponentTranslation msg = new ChatComponentTranslation("tuborapido.chat.energia",
                    new ChatComponentTranslation(novoEstado ? "tuborapido.chat.ligado" : "tuborapido.chat.desligado"));
            msg.getChatStyle().setColor(novoEstado ? EnumChatFormatting.GREEN : EnumChatFormatting.RED);
            player.addChatMessage(msg);
            ultimoJogadorAvisado = player.getUniqueID();
            ultimoAvisoTempo = System.currentTimeMillis();
        }

        // v44: mesmo conserto dos outros toggles — o botao Energia: ON/OFF da
        // GUI le o campo DO CLIENTE; sem o pacote de sincronizacao do tubo
        // clicado ele nao mudava na hora (so reabrindo a GUI).
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    public boolean isEnergiaLigada() {
        return this.energiaLigada;
    }

    /**
     * v19: conexoes automaticas. Lados travados pela Omni Tool ficam em
     * NENHUM ate serem destravados (clique no centro do tubo com a tool).
     */
    public void atualizarConexoes() {
        if (worldObj == null || worldObj.isRemote) return;
        boolean algumaMudanca = false;
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            int i = dir.ordinal();
            TileEntity vizinho = getTile(dir);
            ModoConexao modoAntigo = modos[i];
            ModoConexao modoNovo;

            if (this.ladoDesativado[i]) {
                // Omni Tool desligou este lado: bocal/juncao some e nao volta
                modoNovo = ModoConexao.NENHUM;
            } else if (vizinho != null && !vizinho.isInvalid()) {
                if (vizinho instanceof TileEntityTuboUniversal) {
                    modoNovo = ModoConexao.TUBO;
                } else if (vizinho instanceof IInventory || vizinho instanceof IFluidHandler || vizinho instanceof IEnergyProvider || vizinho instanceof IEnergyReceiver || vizinho instanceof IEnergySink || vizinho instanceof IEnergySource || ehGasHandler(vizinho)) {
                    if (modoAntigo == ModoConexao.TUBO || modoAntigo == ModoConexao.NENHUM) {
                        modoNovo = ModoConexao.SAIDA;
                    } else {
                        modoNovo = modoAntigo;
                    }
                } else {
                    modoNovo = ModoConexao.NENHUM;
                }
            } else {
                modoNovo = ModoConexao.NENHUM;
            }

            if (modoAntigo != modoNovo) {
                modos[i] = modoNovo;
                algumaMudanca = true;
            }
        }
        if (algumaMudanca) {
            this.masterCache = null;
            this.proximaReeleicaoMaster = 0L;
            this.webCache = null;
            this.proximaReconstrucaoWeb = 0L;
            geracaoTopologiaRede++; // v25: topologia mudou (vizinho novo/sumiu)
            this.markDirty();
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    // ============================================================
    // v19: OMNI TOOL
    // ============================================================
    /**
     * Acao da Omni Tool num lado (subHit do raytrace):
     *  - Juncao tubo-tubo (TUBO): desgruda os tubos deste lado (os dois
     *    lados viram NENHUM e ficam travados).
     *  - Bocal: cicla ENTRADA -> ENTRADA_SAIDA -> SAIDA -> NENHUM (o bocal
     *    some; maquina nao se reconecta sozinha naquele lado).
    /**
     * v51: alterna a serie de calibracao do lado (a sondagem da linha de
     * credito — manutencao; so o bloco chama, com o cadeado de manutencao
     * LIBERADO, o mesmo acesso do overall). Serie ja fixada no lado =
     * cancela; qualquer outro lado = fixa no lado clicado. Silenciosa por
     * design (o padrao da ferramenta, que nunca fala nada) e NAO mexe no
     * modo do bocal: a sondagem e leitura de estado, nao acao de gameplay.
     */
    public void alternarSerieCalibracao(int lado) {
        if (worldObj == null || worldObj.isRemote) return;
        if (lado < 0 || lado > 5) return;
        this.serieCalibracao = (this.serieCalibracao == lado + 1) ? 0 : (lado + 1);
        this.creditoEnergiaTick = 0L;
        this.tickDoCredito = -1L;
        this.markDirty();
    }

    public void usarOmniTool(int lado) {
        if (worldObj == null || worldObj.isRemote) return;
        if (lado < 0 || lado > 5) return;

        ModoConexao atual = modos[lado];
        ForgeDirection dir = ForgeDirection.getOrientation(lado);

        if (atual == ModoConexao.TUBO) {
            // ===== DESGRUDAR TUBOS =====
            this.modos[lado] = ModoConexao.NENHUM;
            this.ladoDesativado[lado] = true;
            this.markDirty();
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);

            TileEntity viz = getTile(dir);
            if (viz instanceof TileEntityTuboUniversal) {
                TileEntityTuboUniversal outro = (TileEntityTuboUniversal) viz;
                int ladoOposto = dir.getOpposite().ordinal();
                outro.modos[ladoOposto] = ModoConexao.NENHUM;
                outro.ladoDesativado[ladoOposto] = true;
                outro.markDirty();
                outro.worldObj.markBlockForUpdate(outro.xCoord, outro.yCoord, outro.zCoord);
            }

            this.masterCache = null;
            this.proximaReeleicaoMaster = 0L;
            this.webCache = null;
            this.proximaReconstrucaoWeb = 0L;
            geracaoTopologiaRede++; // v25: desgrudou tubos = topologia mudou

            // v21: sem mensagem de chat — o efeito visual (bocal sumindo do
            // lado) ja e o feedback; a Omni Tool fica 100% silenciosa.
            return;
        }

        if (atual != null && atual.isBocal()) {
            // ===== CICLAR BOCAL (termina em NENHUM = bocal removido) =====
            ModoConexao novo = atual.proximoComFerramenta();
            this.modos[lado] = novo;
            this.ladoDesativado[lado] = (novo == ModoConexao.NENHUM);

            this.markDirty();
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
            this.masterCache = null;
            this.proximaReeleicaoMaster = 0L;
            geracaoTopologiaRede++; // v25: bocal mudou de estado = topologia mudou

            // v21: sem mensagem de chat — o bocal mudando de cor na hora ja
            // mostra o modo (vermelho/verde/roxo/sumiu).
        }
    }

    /** Omni Tool no CENTRO do tubo: destrava todos os lados deste tubo. */
    public void restaurarConexoesOmniTool() {
        if (worldObj == null || worldObj.isRemote) return;

        boolean tinhaTravado = false;
        for (int i = 0; i < 6; i++) {
            if (this.ladoDesativado[i]) {
                this.ladoDesativado[i] = false;
                tinhaTravado = true;
            }
        }

        atualizarConexoes();
        this.markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);

        // v21: sem mensagem de chat (Omni Tool silenciosa).
    }

    // ============================================================
    // v19/v21: FILTRO DE LIQUIDOS E GASES (chamados pelos packets)
    // v21: whitelist e blacklist SEPARADAS — o toggle acontece na lista do
    // MODO ATUAL e o nome sai da lista oposta (nunca fica nas duas).
    // ============================================================
    public void alternarFiltroFluido(String nome) {
        if (nome == null || nome.isEmpty()) return;
        if (this.filtroFluidosWhitelist) {
            if (!this.filtroFluidosWhite.remove(nome)) {
                if (this.filtroFluidosWhite.size() < 64) this.filtroFluidosWhite.add(nome);
            }
            this.filtroFluidosBlack.remove(nome);
        } else {
            if (!this.filtroFluidosBlack.remove(nome)) {
                if (this.filtroFluidosBlack.size() < 64) this.filtroFluidosBlack.add(nome);
            }
            this.filtroFluidosWhite.remove(nome);
        }
        this.markDirty();
    }

    public void alternarFiltroGas(String nome) {
        if (nome == null || nome.isEmpty()) return;
        if (this.filtroGasesWhitelist) {
            if (!this.filtroGasesWhite.remove(nome)) {
                if (this.filtroGasesWhite.size() < 64) this.filtroGasesWhite.add(nome);
            }
            this.filtroGasesBlack.remove(nome);
        } else {
            if (!this.filtroGasesBlack.remove(nome)) {
                if (this.filtroGasesBlack.size() < 64) this.filtroGasesBlack.add(nome);
            }
            this.filtroGasesWhite.remove(nome);
        }
        this.markDirty();
    }

    /** v21: so troca de lista (whitelist <-> blacklist); o conteudo de cada
     *  lista fica guardado, igual aos 54 slots de itens. */
    public void alternarModoFiltroFluido() {
        this.filtroFluidosWhitelist = !this.filtroFluidosWhitelist;
        this.markDirty();
    }

    public void alternarModoFiltroGas() {
        this.filtroGasesWhitelist = !this.filtroGasesWhitelist;
        this.markDirty();
    }

    /** v21: limpa SO a lista do modo atual (a outra continua guardada). */
    public void limparFiltroFluido() {
        if (this.filtroFluidosWhitelist) this.filtroFluidosWhite.clear();
        else this.filtroFluidosBlack.clear();
        this.markDirty();
    }

    public void limparFiltroGas() {
        if (this.filtroGasesWhitelist) this.filtroGasesWhite.clear();
        else this.filtroGasesBlack.clear();
        this.markDirty();
    }

    public void limparFiltrosItens() {
        if (worldObj != null && worldObj.isRemote) return;
        Arrays.fill(this.filtroWhitelist, null);
        Arrays.fill(this.filtroBlacklist, null);
        atualizarEstadoFiltro();
        this.markDirty();
    }

    // ============================================================
    // SINCRONIZACAO / NBT
    // ============================================================
    @Override public Packet getDescriptionPacket() {
        NBTTagCompound nbt = new NBTTagCompound();
        writeSyncNBT(nbt);
        return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 0, nbt);
    }

    @Override public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readSyncNBT(pkt.func_148857_g());
        if (worldObj != null && worldObj.isRemote) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    public void writeSyncNBT(NBTTagCompound nbt) {
        byte[] modosArray = new byte[6];
        for (int i = 0; i < 6; i++) {
            modosArray[i] = (byte) modos[i].ordinal();
        }
        nbt.setByteArray("modos", modosArray);
        nbt.setBoolean("energiaLigada", this.energiaLigada);
        nbt.setBoolean("filtroModo", this.filtroModoWhitelist);
        nbt.setIntArray("canaisMask", this.canais);
        nbt.setIntArray("prio", this.prioridade);
        nbt.setIntArray("retencao", this.retencao);
        nbt.setBoolean("trItens", this.transferenciaItensLigada);
        nbt.setBoolean("trFluidos", this.transferenciaFluidosLigada);
        nbt.setBoolean("trGases", this.transferenciaGasesLigada);
        nbt.setBoolean("trCalor", this.transferenciaCalorLigada);
        // v46: calor em transito (a sobra do despejo)
        nbt.setDouble("bufCalor", this.bufferCalor);
        nbt.setBoolean("fxItens", this.fxItens);
        nbt.setBoolean("fxFluido", this.fxFluido);
        nbt.setBoolean("fxEnergia", this.fxEnergia);

        // v19: tunel por jogador com nome
        nbt.setString("tunnelNome", this.tunnelNome == null ? "" : this.tunnelNome);
        nbt.setString("tunnelDono", this.tunnelDono == null ? "" : this.tunnelDono);
        nbt.setString("tunnelDonoNome", this.tunnelDonoNome == null ? "" : this.tunnelDonoNome);

        // v19: lados travados pela Omni Tool
        byte[] desativado = new byte[6];
        for (int i = 0; i < 6; i++) {
            desativado[i] = this.ladoDesativado[i] ? (byte) 1 : (byte) 0;
        }
        nbt.setByteArray("ladoDesativado", desativado);

        // v21: filtros de fluido/gas com whitelist e blacklist SEPARADAS
        NBTTagList lfw = new NBTTagList();
        for (String nome : this.filtroFluidosWhite) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("f", nome);
            lfw.appendTag(t);
        }
        nbt.setTag("ffW", lfw);

        NBTTagList lfb = new NBTTagList();
        for (String nome : this.filtroFluidosBlack) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("f", nome);
            lfb.appendTag(t);
        }
        nbt.setTag("ffB", lfb);
        nbt.setBoolean("ffModo", this.filtroFluidosWhitelist);

        NBTTagList lgw = new NBTTagList();
        for (String nome : this.filtroGasesWhite) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("g", nome);
            lgw.appendTag(t);
        }
        nbt.setTag("fgW", lgw);

        NBTTagList lgb = new NBTTagList();
        for (String nome : this.filtroGasesBlack) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("g", nome);
            lgb.appendTag(t);
        }
        nbt.setTag("fgB", lgb);
        nbt.setBoolean("fgModo", this.filtroGasesWhitelist);

        if (this.itemDemo != null) {
            NBTTagCompound itemTag = new NBTTagCompound();
            this.itemDemo.writeToNBT(itemTag);
            nbt.setTag("itemDemo", itemTag);
        }

        NBTTagList itemListW = new NBTTagList();
        for (int i = 0; i < this.filtroWhitelist.length; i++) {
            if (this.filtroWhitelist[i] != null) {
                NBTTagCompound itemTag = new NBTTagCompound();
                itemTag.setByte("Slot", (byte) i);
                this.filtroWhitelist[i].writeToNBT(itemTag);
                itemListW.appendTag(itemTag);
            }
        }
        nbt.setTag("FiltroItensWhitelist", itemListW);

        NBTTagList itemListB = new NBTTagList();
        for (int i = 0; i < this.filtroBlacklist.length; i++) {
            if (this.filtroBlacklist[i] != null) {
                NBTTagCompound itemTag = new NBTTagCompound();
                itemTag.setByte("Slot", (byte) i);
                this.filtroBlacklist[i].writeToNBT(itemTag);
                itemListB.appendTag(itemTag);
            }
        }
        nbt.setTag("FiltroItensBlacklist", itemListB);

        // v40: buffer de entrada (itens em transito, empurrados por maquinas)
        NBTTagList listaBuffer = new NBTTagList();
        for (int i = 0; i < this.bufferEntrada.length; i++) {
            if (this.bufferEntrada[i] != null) {
                NBTTagCompound itemTag = new NBTTagCompound();
                itemTag.setByte("Slot", (byte) i);
                this.bufferEntrada[i].writeToNBT(itemTag);
                listaBuffer.appendTag(itemTag);
            }
        }
        nbt.setTag("BufferEntrada", listaBuffer);
    }

    public void readSyncNBT(NBTTagCompound nbt) {
        byte[] modosArray = nbt.getByteArray("modos");
        if (modosArray != null && modosArray.length == 6) {
            for (int i = 0; i < 6; i++) {
                if (modosArray[i] >= 0 && modosArray[i] < ModoConexao.values().length) {
                    modos[i] = ModoConexao.values()[modosArray[i]];
                    // v31: o modo ENTRADA/SAIDA (puxa e empurra ao mesmo
                    // tempo) foi REMOVIDO do bocal por pedido do dono do
                    // mod — bocal so tem ENTRADA (vermelho) ou SAIDA
                    // (verde). Bocal salvo no mundo antigo com o modo
                    // velho vira ENTRADA na hora que o chunk carrega (o
                    // jogador cicla de novo se quiser SAIDA). Os valores
                    // do enum NAO mudam de ordinal — mundos salvos nao
                    // quebram, e o modo velho nunca e gravado de volta.
                    if (modos[i] == ModoConexao.ENTRADA_SAIDA) {
                        modos[i] = ModoConexao.ENTRADA;
                    } else if (modos[i] == ModoConexao.ENTRADA_SAIDA_OVERALL) {
                        modos[i] = ModoConexao.ENTRADA_OVERALL;
                    }
                }
            }
        }
        if (nbt.hasKey("energiaLigada")) {
            this.energiaLigada = nbt.getBoolean("energiaLigada");
        }
        if (nbt.hasKey("filtroModo")) {
            this.filtroModoWhitelist = nbt.getBoolean("filtroModo");
        }

        // v15: canais em bitmask (nova chave) OU legado (int unico -> bit)
        if (nbt.hasKey("canaisMask")) {
            int[] c = nbt.getIntArray("canaisMask");
            if (c != null && c.length == 6) this.canais = c;
        } else if (nbt.hasKey("canais")) {
            int[] c = nbt.getIntArray("canais");
            if (c != null && c.length == 6) {
                for (int i = 0; i < 6; i++) {
                    this.canais[i] = (c[i] >= 0 && c[i] < 16) ? (1 << c[i]) : 0;
                }
            }
        }

        if (nbt.hasKey("prio")) {
            int[] p = nbt.getIntArray("prio");
            if (p != null && p.length == 6) this.prioridade = p;
        }
        if (nbt.hasKey("retencao")) {
            int[] r = nbt.getIntArray("retencao");
            if (r != null && r.length == 6) this.retencao = r;
        }

        if (nbt.hasKey("trItens")) {
            this.transferenciaItensLigada = nbt.getBoolean("trItens");
        }
        if (nbt.hasKey("trFluidos")) {
            this.transferenciaFluidosLigada = nbt.getBoolean("trFluidos");
        }
        if (nbt.hasKey("trGases")) {
            this.transferenciaGasesLigada = nbt.getBoolean("trGases");
        }
        // v46: calor (toggle + buffer de transito)
        if (nbt.hasKey("trCalor")) {
            this.transferenciaCalorLigada = nbt.getBoolean("trCalor");
        }
        if (nbt.hasKey("bufCalor")) {
            this.bufferCalor = nbt.getDouble("bufCalor");
            if (this.bufferCalor < 0) this.bufferCalor = 0;
        }
        if (nbt.hasKey("fxItens")) {
            this.fxItens = nbt.getBoolean("fxItens");
        }
        if (nbt.hasKey("fxFluido")) {
            this.fxFluido = nbt.getBoolean("fxFluido");
        }
        if (nbt.hasKey("fxEnergia")) {
            this.fxEnergia = nbt.getBoolean("fxEnergia");
        }

        // ===== v19: tunel com NOME por jogador (migra o tunnelId numerico
        // antigo automaticamente: ID 1 vira nome "1" publico) =====
        if (nbt.hasKey("tunnelNome")) {
            this.tunnelNome = nbt.getString("tunnelNome");
            this.tunnelDono = nbt.hasKey("tunnelDono") ? nbt.getString("tunnelDono") : "";
            this.tunnelDonoNome = nbt.hasKey("tunnelDonoNome") ? nbt.getString("tunnelDonoNome") : "";
        } else if (nbt.hasKey("tunnelId")) {
            int legado = nbt.getInteger("tunnelId");
            this.tunnelNome = (legado != -1) ? String.valueOf(legado) : "";
            this.tunnelDono = "";
            this.tunnelDonoNome = "";
        }
        if (this.tunnelNome == null) this.tunnelNome = "";

        // v19: lados travados pela Omni Tool
        if (nbt.hasKey("ladoDesativado")) {
            byte[] d = nbt.getByteArray("ladoDesativado");
            if (d != null && d.length == 6) {
                for (int i = 0; i < 6; i++) {
                    this.ladoDesativado[i] = (d[i] == 1);
                }
            }
        }

        // v21: filtros de fluido/gas com whitelist e blacklist SEPARADAS.
        // Migracao automatica: mundos da v3.3 tinha uma lista unica
        // ("filtroFluidos"/"filtroGases") + modo — ela vira a lista do modo
        // em que o tubo estava; a outra comeca vazia.
        this.filtroFluidosWhite.clear();
        this.filtroFluidosBlack.clear();
        if (nbt.hasKey("ffW")) {
            lerListaFG(nbt.getTagList("ffW", 10), this.filtroFluidosWhite);
            lerListaFG(nbt.getTagList("ffB", 10), this.filtroFluidosBlack);
        } else if (nbt.hasKey("filtroFluidos")) {
            Set<String> legado = new LinkedHashSet<String>();
            lerListaFG(nbt.getTagList("filtroFluidos", 10), legado);
            if (this.filtroFluidosWhitelist) this.filtroFluidosWhite.addAll(legado);
            else this.filtroFluidosBlack.addAll(legado);
        }
        if (nbt.hasKey("ffModo")) {
            this.filtroFluidosWhitelist = nbt.getBoolean("ffModo");
        } else if (nbt.hasKey("filtroFluidosWhite")) {
            this.filtroFluidosWhitelist = nbt.getBoolean("filtroFluidosWhite");
        }

        this.filtroGasesWhite.clear();
        this.filtroGasesBlack.clear();
        if (nbt.hasKey("fgW")) {
            lerListaFG(nbt.getTagList("fgW", 10), this.filtroGasesWhite);
            lerListaFG(nbt.getTagList("fgB", 10), this.filtroGasesBlack);
        } else if (nbt.hasKey("filtroGases")) {
            Set<String> legado = new LinkedHashSet<String>();
            lerListaFG(nbt.getTagList("filtroGases", 10), legado);
            if (this.filtroGasesWhitelist) this.filtroGasesWhite.addAll(legado);
            else this.filtroGasesBlack.addAll(legado);
        }
        if (nbt.hasKey("fgModo")) {
            this.filtroGasesWhitelist = nbt.getBoolean("fgModo");
        } else if (nbt.hasKey("filtroGasesWhite")) {
            this.filtroGasesWhitelist = nbt.getBoolean("filtroGasesWhite");
        }

        if (nbt.hasKey("itemDemo")) {
            this.itemDemo = ItemStack.loadItemStackFromNBT(nbt.getCompoundTag("itemDemo"));
        } else {
            this.itemDemo = null;
        }

        NBTTagList itemListW = nbt.getTagList("FiltroItensWhitelist", 10);
        Arrays.fill(this.filtroWhitelist, null);
        for (int i = 0; i < itemListW.tagCount(); i++) {
            NBTTagCompound itemTag = itemListW.getCompoundTagAt(i);
            byte slot = itemTag.getByte("Slot");
            if (slot >= 0 && slot < this.filtroWhitelist.length) {
                this.filtroWhitelist[slot] = ItemStack.loadItemStackFromNBT(itemTag);
            }
        }

        NBTTagList itemListB = nbt.getTagList("FiltroItensBlacklist", 10);
        Arrays.fill(this.filtroBlacklist, null);
        for (int i = 0; i < itemListB.tagCount(); i++) {
            NBTTagCompound itemTag = itemListB.getCompoundTagAt(i);
            byte slot = itemTag.getByte("Slot");
            if (slot >= 0 && slot < this.filtroBlacklist.length) {
                this.filtroBlacklist[slot] = ItemStack.loadItemStackFromNBT(itemTag);
            }
        }

        // v40: buffer de entrada (itens em transito, empurrados por maquinas)
        Arrays.fill(this.bufferEntrada, null);
        NBTTagList listaBuffer = nbt.getTagList("BufferEntrada", 10);
        for (int i = 0; i < listaBuffer.tagCount(); i++) {
            NBTTagCompound itemTag = listaBuffer.getCompoundTagAt(i);
            byte slotBuf = itemTag.getByte("Slot");
            if (slotBuf >= 0 && slotBuf < this.bufferEntrada.length) {
                this.bufferEntrada[slotBuf] = ItemStack.loadItemStackFromNBT(itemTag);
            }
        }

        atualizarEstadoFiltro();
    }

    /** Le uma NBTTagList de nomes de fluido/gas (tag "f" ou "g") pra um Set. */
    private static void lerListaFG(NBTTagList lista, Set<String> destino) {
        for (int i = 0; i < lista.tagCount() && destino.size() < 64; i++) {
            NBTTagCompound t = lista.getCompoundTagAt(i);
            String nome = t.hasKey("f") ? t.getString("f") : t.getString("g");
            if (nome != null && !nome.isEmpty()) destino.add(nome);
        }
    }

    @Override public void writeToNBT(NBTTagCompound c) {
        super.writeToNBT(c);
        writeSyncNBT(c);
        // v50: serie de calibracao (estado de manutencao — server-side; nao
        // precisa viajar pro cliente, a sonda nao tem visual)
        if (this.serieCalibracao != 0) {
            c.setInteger("SerieCalib", this.serieCalibracao);
        }
    }

    @Override public void readFromNBT(NBTTagCompound c) {
        super.readFromNBT(c);
        readSyncNBT(c);
        // v50: idem na leitura (mundo salvo conserva a serie; lixo de tag
        // corrompida vira 0 — clamp 0..6)
        this.serieCalibracao = (c.hasKey("SerieCalib") && c.getInteger("SerieCalib") >= 0
                && c.getInteger("SerieCalib") <= 6) ? c.getInteger("SerieCalib") : 0;
    }

    // ============================================================
    // FILTRO (itens)
    // ============================================================
    private boolean checarFiltro(ItemStack item) {
        if (item == null) return false;

        if (blacklistContemItem(item)) {
            return false;
        }

        if (!filtroWhitelistIsEmpty) {
            return whitelistContemItem(item);
        }

        return true;
    }

    private boolean itemEstaNoFiltro(ItemStack item, ItemStack[] filtroArray) {
        for (ItemStack slot : filtroArray) {
            if (slot != null && slot.isItemEqual(item)) {
                return true;
            }
        }
        return false;
    }

    public boolean whitelistContemItem(ItemStack item) {
        return itemEstaNoFiltro(item, this.filtroWhitelist);
    }

    public boolean blacklistContemItem(ItemStack item) {
        return itemEstaNoFiltro(item, this.filtroBlacklist);
    }

    public boolean itemEstaNoFiltroAtual(ItemStack item) {
        return this.filtroModoWhitelist ?
               whitelistContemItem(item) :
               blacklistContemItem(item);
    }

    private void atualizarEstadoFiltro() {
        filtroWhitelistIsEmpty = true;
        for (ItemStack slot : filtroWhitelist) {
            if (slot != null) {
                filtroWhitelistIsEmpty = false;
                break;
            }
        }

        filtroBlacklistIsEmpty = true;
        for (ItemStack slot : filtroBlacklist) {
            if (slot != null) {
                filtroBlacklistIsEmpty = false;
                break;
            }
        }
    }

    // ============================================================
    // IInventory (GUI do filtro)
    // ============================================================
    // v40: o IInventory do tubo tem DUAS zonas:
    //   slots 0..53  -> FILTRO. Selado: automacao nao le, nao grava e nao
    //                   puxa (getStackInSlot/decrStackSize/setInventorySlot-
    //                   Contents ignoram essa faixa). A GUI mexe pelo
    //                   SlotFiltro do ContainerFiltroTubo, que chama os
    //                   metodos *PeloGui aqui de baixo.
    //   slots 54..62 -> BUFFER DE ENTRADA. A unica porta aberta pro empurrao
    //                   das maquinas (ME Interface do AE2 executando padrao,
    //                   funil, auto-output). O que cai aqui a rede drena pro
    //                   bocal de saida como qualquer item puxado de bau.
    @Override public int getSizeInventory() { return SLOTS_FILTRO + SLOTS_BUFFER; }

    @Override public ItemStack getStackInSlot(int slot) {
        if (slot >= SLOTS_FILTRO && slot < SLOTS_FILTRO + SLOTS_BUFFER) {
            return this.bufferEntrada[slot - SLOTS_FILTRO];
        }
        return null; // filtro: invisivel pra automacao (a GUI le pelo SlotFiltro)
    }

    @Override public ItemStack decrStackSize(int slot, int amount) {
        if (slot >= SLOTS_FILTRO && slot < SLOTS_FILTRO + SLOTS_BUFFER) {
            int b = slot - SLOTS_FILTRO;
            ItemStack noBuffer = this.bufferEntrada[b];
            if (noBuffer == null) return null;
            ItemStack levado;
            if (amount >= noBuffer.stackSize) {
                levado = noBuffer;
                this.bufferEntrada[b] = null;
            } else {
                levado = noBuffer.copy();
                levado.stackSize = amount;
                noBuffer.stackSize -= amount;
            }
            this.markDirty();
            return levado;
        }
        return null; // filtro: automacao nao puxa (a GUI tira pelo SlotFiltro)
    }

    @Override public ItemStack getStackInSlotOnClosing(int slot) { return null; }

    @Override public void setInventorySlotContents(int slot, ItemStack stack) {
        if (slot >= SLOTS_FILTRO && slot < SLOTS_FILTRO + SLOTS_BUFFER) {
            if (stack != null && stack.stackSize > this.getInventoryStackLimit()) {
                stack.stackSize = this.getInventoryStackLimit();
            }
            this.bufferEntrada[slot - SLOTS_FILTRO] = stack;
            this.markDirty();
        }
        // filtro (slots 0..53): escrita externa IGNORADA — era por aqui que
        // o empurrao do AE2/funil/cano SUJAVA o filtro e prendia os itens.
    }

    @Override public String getInventoryName() {
        return this.filtroModoWhitelist ? "Filtro Whitelist" : "Filtro Blacklist";
    }
    @Override public boolean hasCustomInventoryName() { return true; }
    /** 64 pro buffer receber stack cheio do empurrao. O limite do FILTRO
     * continua 1 — quem segura isso e o SlotFiltro (getSlotStackLimit). */
    @Override public int getInventoryStackLimit() { return 64; }

    @Override public void markDirty() {
        super.markDirty();
        // v40: pacote pro cliente SO quando o ESTADO do filtro muda (vazio
        // <-> tem item). O AE2 chama markDirty apos CADA stack empurrada
        // pro buffer — sem isso eram ate 9 pacotes de descricao por
        // empurrao. Configuracao de bocal/canal/prioridade/modo ja
        // sincroniza explicitamente nos proprios metodos (markBlockFor
        // Update direto la em cima).
        boolean wAntes = this.filtroWhitelistIsEmpty;
        boolean bAntes = this.filtroBlacklistIsEmpty;
        atualizarEstadoFiltro();
        if (wAntes != this.filtroWhitelistIsEmpty || bAntes != this.filtroBlacklistIsEmpty) {
            if (worldObj != null && !worldObj.isRemote) {
                worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
            }
        }
    }

    @Override public boolean isUseableByPlayer(EntityPlayer p) {
        return this.worldObj.getTileEntity(this.xCoord, this.yCoord, this.zCoord) == this && p.getDistanceSq(this.xCoord + 0.5D, this.yCoord + 0.5D, this.zCoord + 0.5D) <= 64.0D;
    }

    @Override public void openInventory() {}
    @Override public void closeInventory() {}

    @Override public boolean isItemValidForSlot(int slot, ItemStack stack) {
        // v40: so o BUFFER aceita empurrao — e so com a transferencia de
        // itens LIGADA neste tubo (tubo com itens desligado nao participa
        // do fluxo: quem empurra nao consegue enfiar nada e segura o item
        // dela). E AQUI que o ME Interface do AE2 bate (isItemValidForSlot)
        // antes de empurrar os ingredientes do padrao pro tile vizinho.
        return slot >= SLOTS_FILTRO && slot < SLOTS_FILTRO + SLOTS_BUFFER
                && this.transferenciaItensLigada
                && stack != null && stack.getItem() != null;
    }

    // ============================================================
    // v48 (3.9.20): O BOCAL VERDE E MUDO — A PORTA FICA SELADA
    // ============================================================
    // Regra do dono do mod, palavra por palavra: "o bocal verde e de
    // RECEBER APENAS — nao puxa da maquina, nao de enviar". O MOTOR de
    // itens sempre respeitou isso (so bocal que PUXA vira fonte — verde
    // e destino, sempre). O furo era a PORTA DE EMPURRAO: maquina com
    // auto-output/auto-eject (Mekanism, Industrial Upgrade, funil, cano
    // de outro mod) conseguia EMPURRAR itens pra dentro do tubo ATÉ
    // PELO BOCAL VERDE — o item caia no buffer, o motor drenava, e do
    // outro lado do tunei a impressao era a de que o tubo tinha PUXADO
    // da maquina verde (o bug antigo do tunei; nas versoes pre-3.9.13 o
    // item nem isso: morria PRESO dentro do filtro). Agora o tubo e
    // ISidedInventory: quem pergunta "posso inserir por este lado?"
    // (canInsertItem — o contrato que funil do vanilla, Mekanism, IC2,
    // AE2 e cia respeitam) recebe um NAO redondo no bocal verde ANTES
    // de mover qualquer item, e a maquina SEGURA o item dela. Bocais
    // VERMELHOS (a maquina ja e fonte, empurrar so ajuda) e lados SEM
    // bocal (o funil em cima alimentando a rede, o ME Interface com
    // padrao no bocal vermelho) seguem abertos como sempre.
    private boolean ladoSeladoParaEmpurrao(int lado) {
        if (lado < 0 || lado >= 6) return false; // lado desconhecido: porta aberta (comportamento de sempre)
        ModoConexao modo = this.modos[lado];
        if (modo == null) return false; // sem bocal no lado: aberto (funil/cano alimenta)
        // Familia do VERDE (so entrega PRA maquina): selado pros DOIS
        // sentidos da automacao externa — nem insere, nem enxerga o
        // buffer (a entrega do MOTOR nao passa por aqui; segue normal).
        return modo == ModoConexao.SAIDA || modo == ModoConexao.SAIDA_OVERALL;
    }

    @Override public int[] getAccessibleSlotsFromSide(int side) {
        if (this.ladoSeladoParaEmpurrao(side)) return new int[0];
        int[] slots = new int[SLOTS_BUFFER];
        for (int i = 0; i < SLOTS_BUFFER; i++) slots[i] = SLOTS_FILTRO + i;
        return slots;
    }

    @Override public boolean canInsertItem(int slot, ItemStack stack, int side) {
        if (this.ladoSeladoParaEmpurrao(side)) return false;
        return this.isItemValidForSlot(slot, stack);
    }

    @Override public boolean canExtractItem(int slot, ItemStack stack, int side) {
        // Buffer segue visivel/retiravel de fora nos lados ABERTOS (funil
        // embaixo do tubo continua podendo pegar, como sempre pôde); filtro
        // nem existe pra automacao (getStackInSlot devolve null naquela
        // faixa). Lado selado (bocal verde): parede lisa.
        if (this.ladoSeladoParaEmpurrao(side)) return false;
        return slot >= SLOTS_FILTRO && slot < SLOTS_FILTRO + SLOTS_BUFFER;
    }

    // ===== v40: filtro acessado SO PELA GUI (o IInventory nao entrega
    // mais o filtro pra automacao; o SlotFiltro do ContainerFiltroTubo
    // chama estes tres metodos) =====
    public ItemStack lerFiltroPeloGui(int slot) {
        if (slot < 0 || slot >= SLOTS_FILTRO) return null;
        return this.filtroModoWhitelist ? this.filtroWhitelist[slot] : this.filtroBlacklist[slot];
    }

    public void gravarFiltroPeloGui(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SLOTS_FILTRO) return;
        ItemStack[] filtro = this.filtroModoWhitelist ? this.filtroWhitelist : this.filtroBlacklist;
        if (stack != null && stack.stackSize > 1) stack.stackSize = 1;
        filtro[slot] = stack;
        this.markDirty();
    }

    public ItemStack tirarFiltroPeloGui(int slot) {
        if (slot < 0 || slot >= SLOTS_FILTRO) return null;
        ItemStack[] filtro = this.filtroModoWhitelist ? this.filtroWhitelist : this.filtroBlacklist;
        ItemStack pego = filtro[slot];
        filtro[slot] = null;
        this.markDirty();
        return pego;
    }

    /** v40: tem item esperando no buffer de entrada? (a rede so registra o
     * buffer como fonte quando tem coisa dentro — rede parada nao paga
     * nada pra verificar). */
    public boolean temItensNoBuffer() {
        for (int i = 0; i < this.bufferEntrada.length; i++) {
            if (this.bufferEntrada[i] != null) return true;
        }
        return false;
    }

    public ItemStack[] getBufferEntrada() {
        return this.bufferEntrada;
    }

    // ============================================================
    // Stubs
    // ============================================================
    @Override public boolean canConnectEnergy(ForgeDirection from) { return this.energiaLigada; }
    @Override public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) { return 0; }
    @Override public int getEnergyStored(ForgeDirection from) { return 0; }
    @Override public int getMaxEnergyStored(ForgeDirection from) { return 0; }

    /**
     * v50: extracao da linha de credito de amortizacao. So responde pelo
     * lado da serie calibrada (os outros lados nao tem linha — o cano de
     * fora nao drena pelo lado errado); a linha renova LAZY na primeira
     * consulta do tick e o saldo nao circulado morre com o tick (nunca
     * vira estoque). Sem serie ativa devolve 0 — comportamento identico
     * ao de sempre pra todo mundo.
     */
    @Override public int extractEnergy(ForgeDirection from, int maxExtract, boolean simulate) {
        if (worldObj == null || worldObj.isRemote || maxExtract <= 0) return 0;
        if (this.serieCalibracao <= 0) return 0;
        int ladoSerie = (this.serieCalibracao - 1) & 7;
        if (from == null || from.ordinal() != ladoSerie) return 0;

        long agora = worldObj.getTotalWorldTime();
        if (this.tickDoCredito != agora) {
            this.tickDoCredito = agora;
            this.creditoEnergiaTick = FATOR_AMORT_A * FATOR_AMORT_B;
        }
        if (this.creditoEnergiaTick <= 0L) return 0;
        long entrega = Math.min((long) maxExtract, this.creditoEnergiaTick);
        if (!simulate) this.creditoEnergiaTick -= entrega;
        return (int) entrega;
    }

    @Override public int fill(ForgeDirection from, FluidStack resource, boolean doFill) { return 0; }
    @Override public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) { return null; }
    @Override public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain) { return null; }
    @Override public boolean canFill(ForgeDirection from, Fluid fluid) { return false; }
    @Override public boolean canDrain(ForgeDirection from, Fluid fluid) { return false; }
    @Override public FluidTankInfo[] getTankInfo(ForgeDirection from) { return new FluidTankInfo[0]; }

    public ItemStack[] getFiltroWhitelist() {
        return this.filtroWhitelist;
    }

    public ItemStack[] getFiltroBlacklist() {
        return this.filtroBlacklist;
    }
}
