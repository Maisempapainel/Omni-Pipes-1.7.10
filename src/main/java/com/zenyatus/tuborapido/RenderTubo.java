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
 * v19: RENDER ENXUGADO PRA FPS.
 *  - Era: 16 texturas animadas trocando de frame a cada 6 ticks (o client
 *    pedia markBlockForUpdate do chunk inteiro a cada 6t por tubo ativo -
 *    era ISSO que comia FPS olhando pro tubo).
 *  - Agora: 1 textura padrao + 1 textura "ativa" (azul um pouco mais
 *    escuro) usada quando qualquer coisa esta fluindo. O brilho no escuro
 *    vem do getMixedBrightnessForBlock do bloco (fullbright), que nao
 *    custa NADA a mais - o chunk so re-renderiza quando o estado
 *    ligado/desligado muda.
 * GEOMETRIA INTACTA - mesmos tamanhos e formas de sempre.
 */
public class RenderTubo implements ISimpleBlockRenderingHandler {

    private static final float MIN_TUBO = 0.375F;
    private static final float MAX_TUBO = 0.625F;
    private static final float MIN_BOCAL = 0.30F;
    private static final float MAX_BOCAL = 0.70F;

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        if (!(block instanceof ITuboConTextura)) return;
        ITuboConTextura texturas = (ITuboConTextura) block;

        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);

        renderer.setRenderBounds(MIN_TUBO, MIN_TUBO, MIN_TUBO, MAX_TUBO, MAX_TUBO, MAX_TUBO);
        renderFaces(renderer, block, texturas.getTexturaCorpo());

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

        // ===== v19: corpo padrao OU ativo (sem animacao, sem troca de frame) =====
        boolean ativo = tubo.fxItens || tubo.fxFluido || tubo.fxEnergia;
        IIcon texturaCorpo = ativo ? texturas.getTexturaCorpoAtivo() : texturas.getTexturaCorpo();

        renderer.setRenderBounds(MIN_TUBO, MIN_TUBO, MIN_TUBO, MAX_TUBO, MAX_TUBO, MAX_TUBO);
        renderer.overrideBlockTexture = texturaCorpo;
        renderer.renderStandardBlock(block, x, y, z);
        renderer.clearOverrideBlockTexture();

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            ModoConexao modo = tubo.modos[dir.ordinal()];
            if (modo == null || modo == ModoConexao.NENHUM) continue;

            IIcon texturaBocal;
            switch (modo) {
                case ENTRADA:               texturaBocal = texturas.getTexturaEntrada(); break;
                case SAIDA:                 texturaBocal = texturas.getTexturaSaida(); break;
                case ENTRADA_SAIDA:         texturaBocal = texturas.getTexturaEntradaSaida(); break;
                case ENTRADA_OVERALL:       texturaBocal = texturas.getTexturaEntradaOverall(); break;
                case SAIDA_OVERALL:         texturaBocal = texturas.getTexturaSaidaOverall(); break;
                case ENTRADA_SAIDA_OVERALL: texturaBocal = texturas.getTexturaEntradaSaidaOverall(); break;
                case ENTRADA_OVER:         texturaBocal = texturas.getTexturaEntradaOverall(); break;
                case TUBO:
                default:
                    texturaBocal = texturaCorpo; // conexao tubo-tubo acompanha o corpo
                    break;
            }

            setBocalBounds(block, dir, modo == ModoConexao.TUBO);
            renderer.setRenderBoundsFromBlock(block);
            renderer.overrideBlockTexture = texturaBocal;
            renderer.renderStandardBlock(block, x, y, z);
            renderer.clearOverrideBlockTexture();
        }

        block.setBlockBounds(0, 0, 0, 1, 1, 1);
        return true;
    }

    private void setBocalBounds(Block block, ForgeDirection dir, boolean isConexaoTubo) {
        float minExt = isConexaoTubo ? MIN_TUBO : MIN_BOCAL;
        float maxExt = isConexaoTubo ? MAX_TUBO : MAX_BOCAL;

        switch (dir) {
            case DOWN:  block.setBlockBounds(minExt, 0.0F, minExt, maxExt, MIN_TUBO, maxExt); break;
            case UP:    block.setBlockBounds(minExt, MAX_TUBO, minExt, maxExt, 1.0F, maxExt); break;
            case NORTH: block.setBlockBounds(minExt, minExt, 0.0F, maxExt, maxExt, MIN_TUBO); break;
            case SOUTH: block.setBlockBounds(minExt, minExt, MAX_TUBO, maxExt, maxExt, 1.0F); break;
            case WEST:  block.setBlockBounds(0.0F, minExt, minExt, MIN_TUBO, maxExt, maxExt); break;
            case EAST:  block.setBlockBounds(MAX_TUBO, minExt, minExt, 1.0F, maxExt, maxExt); break;
        }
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

    @Override public boolean shouldRender3DInInventory(int modelId) { return true; }
    @Override public int getRenderId() { return TuboRapido.renderIdTubo; }
}
