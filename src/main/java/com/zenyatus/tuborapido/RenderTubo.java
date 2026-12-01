package com.zenyatus.tuborapido;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.opengl.GL11;

/**
 * RENDERER 3D ULTRA-TECNOLOGICO DO OMNIPIPE (ISimpleBlockRenderingHandler - ZERO TESR LAG).
 * - Nucleo central de plasma recuado (0.365..0.635) envolvido por 8 capsulas de armadura
 *   nos cantos (0.34..0.425 / 0.575..0.66) criando janelas 3D reais sem Z-fighting.
 * - Bracos com duto interno energizado + aneis de acoplamento usinados (ou dourados no modo Overall).
 * - Bocais escalonados com base metalica, anel quantico e cabeca frontal de modo.
 * - Tudo compilado estaticamente na display list da chunk: 0 impacto de FPS com 10.000+ tubos.
 */
public class RenderTubo implements ISimpleBlockRenderingHandler {

    // Nucleo interno e exoesqueleto de cantos (sem faces coplanares = zero Z-fighting)
    private static final float CORE_MIN = 0.365F;
    private static final float CORE_MAX = 0.635F;
    private static final float FRAME_MIN = 0.340F;
    private static final float FRAME_MAX = 0.660F;
    private static final float CAP_TAM = 0.085F; // 0.340..0.425 e 0.575..0.660

    // Bracos e aneis de conexao tubo-tubo
    private static final float ARM_MIN = 0.405F;
    private static final float ARM_MAX = 0.595F;
    private static final float RING_TUBO_MIN = 0.375F;
    private static final float RING_TUBO_MAX = 0.625F;

    // Bocais de maquina (haste + anel + cabeca)
    private static final float STEM_MIN = 0.395F;
    private static final float STEM_MAX = 0.605F;
    private static final float COLLAR_MIN = 0.335F;
    private static final float COLLAR_MAX = 0.665F;
    private static final float MIN_BOCAL = 0.300F;
    private static final float MAX_BOCAL = 0.700F;

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        if (!(block instanceof ITuboConTextura)) return;
        ITuboConTextura texturas = (ITuboConTextura) block;

        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);

        IIcon corpo = texturas.getTexturaCorpoAtivo();
        IIcon nucleo = texturas.getTexturaNucleoAtivo();
        IIcon anel = texturas.getTexturaAnelOverall();

        // 1. Nucleo central brilhante
        renderBoxInv(renderer, block, nucleo, CORE_MIN, CORE_MIN, CORE_MIN, CORE_MAX, CORE_MAX, CORE_MAX);

        // 2. 8 capsulas de armadura nos cantos do reator
        renderArmorCornersInv(renderer, block, corpo);

        // 3. Eixo horizontal (Oeste <-> Leste) com aneis quanticos e ponteiras
        renderBoxInv(renderer, block, corpo, 0.14F, STEM_MIN, STEM_MIN, 0.38F, STEM_MAX, STEM_MAX);
        renderBoxInv(renderer, block, corpo, 0.62F, STEM_MIN, STEM_MIN, 0.86F, STEM_MAX, STEM_MAX);

        renderBoxInv(renderer, block, anel, 0.12F, COLLAR_MIN, COLLAR_MIN, 0.21F, COLLAR_MAX, COLLAR_MAX);
        renderBoxInv(renderer, block, anel, 0.79F, COLLAR_MIN, COLLAR_MIN, 0.88F, COLLAR_MAX, COLLAR_MAX);

        renderBoxInv(renderer, block, texturas.getTexturaEntradaOverall(), 0.02F, MIN_BOCAL, MIN_BOCAL, 0.12F, MAX_BOCAL, MAX_BOCAL);
        renderBoxInv(renderer, block, texturas.getTexturaSaidaOverall(), 0.88F, MIN_BOCAL, MIN_BOCAL, 0.98F, MAX_BOCAL, MAX_BOCAL);

        GL11.glTranslatef(0.5F, 0.5F, 0.5F);
        block.setBlockBounds(0, 0, 0, 1, 1, 1);
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId, RenderBlocks renderer) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityTuboUniversal) || !(block instanceof ITuboConTextura)) {
            return false;
        }

        TileEntityTuboUniversal tubo = (TileEntityTuboUniversal) te;
        ITuboConTextura texturas = (ITuboConTextura) block;

        boolean ativo = tubo.fxItens || tubo.fxFluido || tubo.fxEnergia;
        IIcon texturaCorpo = ativo ? texturas.getTexturaCorpoAtivo() : texturas.getTexturaCorpo();
        IIcon texturaNucleo = ativo ? texturas.getTexturaNucleoAtivo() : texturas.getTexturaNucleo();
        IIcon texturaAnel = texturas.getTexturaAnel();
        IIcon texturaAnelOverall = texturas.getTexturaAnelOverall();

        // 1) Nucleo interno de plasma
        renderSubBoxWorld(renderer, block, x, y, z, texturaNucleo,
                CORE_MIN, CORE_MIN, CORE_MIN, CORE_MAX, CORE_MAX, CORE_MAX);

        // 2) Exoesqueleto 3D (8 cantos chanfrados deixando janelas para o nucleo)
        renderArmorCornersWorld(renderer, block, x, y, z, texturaCorpo);

        // 3) Conexoes por direcao (tubos e bocais)
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            ModoConexao modo = tubo.modos[dir.ordinal()];
            if (modo == null || modo == ModoConexao.NENHUM) continue;

            if (modo == ModoConexao.TUBO) {
                // Haste de plasma ate a borda do bloco + anel de acoplamento mecanico
                renderArmWorld(renderer, block, x, y, z, dir, texturaCorpo, ARM_MIN, ARM_MAX, 0.0F, 0.38F);
                renderArmWorld(renderer, block, x, y, z, dir, texturaAnel, RING_TUBO_MIN, RING_TUBO_MAX, 0.24F, 0.32F);
                continue;
            }

            IIcon texturaBocal;
            switch (modo) {
                case ENTRADA:               texturaBocal = texturas.getTexturaEntrada(); break;
                case SAIDA:                 texturaBocal = texturas.getTexturaSaida(); break;
                case ENTRADA_SAIDA:         texturaBocal = texturas.getTexturaEntradaSaida(); break;
                case ENTRADA_OVERALL:       texturaBocal = texturas.getTexturaEntradaOverall(); break;
                case SAIDA_OVERALL:         texturaBocal = texturas.getTexturaSaidaOverall(); break;
                case ENTRADA_SAIDA_OVERALL: texturaBocal = texturas.getTexturaEntradaSaidaOverall(); break;
                case ENTRADA_OVER:          texturaBocal = texturas.getTexturaEntrada(); break;
                default:                    texturaBocal = texturas.getTexturaEntrada(); break;
            }

            IIcon anelBocal = modo.isOverall() ? texturaAnelOverall : texturaAnel;

            // Haste conectando o nucleo ao colar do bocal
            renderArmWorld(renderer, block, x, y, z, dir, texturaCorpo, STEM_MIN, STEM_MAX, 0.20F, 0.38F);
            // Colar escalonado (dourado se modo Overall)
            renderArmWorld(renderer, block, x, y, z, dir, anelBocal, COLLAR_MIN, COLLAR_MAX, 0.135F, 0.235F);
            // Cabeca frontal do bocal encostando na maquina
            renderArmWorld(renderer, block, x, y, z, dir, texturaBocal, MIN_BOCAL, MAX_BOCAL, 0.0F, 0.135F);
        }

        renderer.clearOverrideBlockTexture();
        block.setBlockBounds(0, 0, 0, 1, 1, 1);
        return true;
    }

    private void renderArmorCornersWorld(RenderBlocks renderer, Block block, int x, int y, int z, IIcon icon) {
        float c0 = FRAME_MIN;
        float c1 = FRAME_MIN + CAP_TAM;
        float c2 = FRAME_MAX - CAP_TAM;
        float c3 = FRAME_MAX;

        for (int ix = 0; ix < 2; ix++) {
            float x0 = (ix == 0) ? c0 : c2;
            float x1 = (ix == 0) ? c1 : c3;
            for (int iy = 0; iy < 2; iy++) {
                float y0 = (iy == 0) ? c0 : c2;
                float y1 = (iy == 0) ? c1 : c3;
                for (int iz = 0; iz < 2; iz++) {
                    float z0 = (iz == 0) ? c0 : c2;
                    float z1 = (iz == 0) ? c1 : c3;
                    renderSubBoxWorld(renderer, block, x, y, z, icon, x0, y0, z0, x1, y1, z1);
                }
            }
        }
    }

    private void renderArmorCornersInv(RenderBlocks renderer, Block block, IIcon icon) {
        float c0 = FRAME_MIN;
        float c1 = FRAME_MIN + CAP_TAM;
        float c2 = FRAME_MAX - CAP_TAM;
        float c3 = FRAME_MAX;

        for (int ix = 0; ix < 2; ix++) {
            float x0 = (ix == 0) ? c0 : c2;
            float x1 = (ix == 0) ? c1 : c3;
            for (int iy = 0; iy < 2; iy++) {
                float y0 = (iy == 0) ? c0 : c2;
                float y1 = (iy == 0) ? c1 : c3;
                for (int iz = 0; iz < 2; iz++) {
                    float z0 = (iz == 0) ? c0 : c2;
                    float z1 = (iz == 0) ? c1 : c3;
                    renderBoxInv(renderer, block, icon, x0, y0, z0, x1, y1, z1);
                }
            }
        }
    }

    private void renderArmWorld(RenderBlocks renderer, Block block, int x, int y, int z,
                                ForgeDirection dir, IIcon icon,
                                float crossMin, float crossMax, float dNear, float dFar) {
        switch (dir) {
            case DOWN:
                renderSubBoxWorld(renderer, block, x, y, z, icon,
                        crossMin, dNear, crossMin, crossMax, dFar, crossMax);
                break;
            case UP:
                renderSubBoxWorld(renderer, block, x, y, z, icon,
                        crossMin, 1.0F - dFar, crossMin, crossMax, 1.0F - dNear, crossMax);
                break;
            case NORTH:
                renderSubBoxWorld(renderer, block, x, y, z, icon,
                        crossMin, crossMin, dNear, crossMax, crossMax, dFar);
                break;
            case SOUTH:
                renderSubBoxWorld(renderer, block, x, y, z, icon,
                        crossMin, crossMin, 1.0F - dFar, crossMax, crossMax, 1.0F - dNear);
                break;
            case WEST:
                renderSubBoxWorld(renderer, block, x, y, z, icon,
                        dNear, crossMin, crossMin, dFar, crossMax, crossMax);
                break;
            case EAST:
                renderSubBoxWorld(renderer, block, x, y, z, icon,
                        1.0F - dFar, crossMin, crossMin, 1.0F - dNear, crossMax, crossMax);
                break;
            default:
                break;
        }
    }

    private void renderSubBoxWorld(RenderBlocks renderer, Block block, int x, int y, int z, IIcon icon,
                                   float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
        renderer.setRenderBounds(minX, minY, minZ, maxX, maxY, maxZ);
        renderer.overrideBlockTexture = icon;
        renderer.renderStandardBlock(block, x, y, z);
        renderer.clearOverrideBlockTexture();
    }

    private void renderBoxInv(RenderBlocks renderer, Block block, IIcon icon,
                              float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
        renderer.setRenderBounds(minX, minY, minZ, maxX, maxY, maxZ);
        renderFaces(renderer, block, icon);
    }

    private void renderFaces(RenderBlocks renderer, Block block, IIcon icon) {
        Tessellator t = Tessellator.instance;
        GL11.glColor3f(1.0F, 1.0F, 1.0F);

        t.startDrawingQuads();
        t.setNormal(0.0F, -1.0F, 0.0F); renderer.renderFaceYNeg(block, 0.0D, 0.0D, 0.0D, icon);
        t.setNormal(0.0F, 1.0F, 0.0F);  renderer.renderFaceYPos(block, 0.0D, 0.0D, 0.0D, icon);
        t.setNormal(0.0F, 0.0F, -1.0F); renderer.renderFaceZNeg(block, 0.0D, 0.0D, 0.0D, icon);
        t.setNormal(0.0F, 0.0F, 1.0F);  renderer.renderFaceZPos(block, 0.0D, 0.0D, 0.0D, icon);
        t.setNormal(-1.0F, 0.0F, 0.0F); renderer.renderFaceXNeg(block, 0.0D, 0.0D, 0.0D, icon);
        t.setNormal(1.0F, 0.0F, 0.0F);  renderer.renderFaceXPos(block, 0.0D, 0.0D, 0.0D, icon);
        t.draw();
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return TuboRapido.renderIdTubo;
    }
}