package com.zenyatus.tuborapido;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.List;
import java.util.Random;

public class BlocoTuboUniversal extends BlockContainer implements ITuboConTextura {

    private final float minTubo = 0.375F;
    private final float maxTubo = 0.625F;
    private final float minBocal = 0.30F;
    private final float maxBocal = 0.70F;

    private final AxisAlignedBB[] HITBOXES = {
            AxisAlignedBB.getBoundingBox(minTubo, minTubo, minTubo, maxTubo, maxTubo, maxTubo),
            AxisAlignedBB.getBoundingBox(minBocal, 0.0F, minBocal, maxBocal, minTubo, maxBocal),
            AxisAlignedBB.getBoundingBox(minBocal, maxTubo, minBocal, maxBocal, 1.0F, maxBocal),
            AxisAlignedBB.getBoundingBox(minBocal, minBocal, 0.0F, maxBocal, maxBocal, minTubo),
            AxisAlignedBB.getBoundingBox(minBocal, minBocal, maxTubo, maxBocal, maxBocal, 1.0F),
            AxisAlignedBB.getBoundingBox(0.0F, minBocal, minBocal, minTubo, maxBocal, maxBocal),
            AxisAlignedBB.getBoundingBox(maxTubo, minBocal, minBocal, 1.0F, maxBocal, maxBocal)
    };

    private IIcon texturaCorpo, texturaCorpoAtivo;
    private IIcon texturaNucleo, texturaNucleoAtivo;
    private IIcon texturaAnel, texturaAnelOverall;
    private IIcon texturaEntrada, texturaSaida, texturaEntradaSaida;
    private IIcon texturaEntradaOverall, texturaSaidaOverall, texturaEntradaSaidaOverall;
    private Random rand = new Random();

    public BlocoTuboUniversal() {
        super(Material.iron);
        setHardness(2.0F);
        setResistance(10.0F);
        setStepSound(soundTypeMetal);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getMixedBrightnessForBlock(IBlockAccess world, int x, int y, int z) {
        try {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityTuboUniversal) {
                TileEntityTuboUniversal tubo = (TileEntityTuboUniversal) te;
                if (tubo.fxItens || tubo.fxFluido || tubo.fxEnergia) {
                    return 0xF000F0;
                }
            }
        } catch (Throwable ignorado) {
        }
        return super.getMixedBrightnessForBlock(world, x, y, z);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int metadata) {
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityTuboUniversal) {
                TileEntityTuboUniversal tubo = (TileEntityTuboUniversal) te;
                tubo.aoQuebrarBloco();
                for (ItemStack stack : tubo.getFiltroWhitelist()) {
                    if (stack != null) dropItem(world, x, y, z, stack);
                }
                for (ItemStack stack : tubo.getFiltroBlacklist()) {
                    if (stack != null) dropItem(world, x, y, z, stack);
                }
                for (ItemStack stack : tubo.getBufferEntrada()) {
                    if (stack != null) dropItem(world, x, y, z, stack);
                }
            }
        }
        super.breakBlock(world, x, y, z, block, metadata);
    }

    private void dropItem(World world, int x, int y, int z, ItemStack stack) {
        float f = this.rand.nextFloat() * 0.8F + 0.1F;
        float f1 = this.rand.nextFloat() * 0.8F + 0.1F;
        float f2 = this.rand.nextFloat() * 0.8F + 0.1F;
        EntityItem entityitem = new EntityItem(world, x + f, y + f1, z + f2, stack.copy());
        entityitem.motionX = (float) this.rand.nextGaussian() * 0.05F;
        entityitem.motionY = (float) this.rand.nextGaussian() * 0.05F + 0.2F;
        entityitem.motionZ = (float) this.rand.nextGaussian() * 0.05F;
        world.spawnEntityInWorld(entityitem);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block block) {
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityTuboUniversal) {
                ((TileEntityTuboUniversal) te).atualizarConexoes();
            }
        }
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityTuboUniversal) {
                ((TileEntityTuboUniversal) te).atualizarConexoes();
            }
        }
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityTuboUniversal();
    }

    @Override public int getRenderType() { return TuboRapido.renderIdTubo; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }

    @Override
    public void addCollisionBoxesToList(World w, int x, int y, int z, AxisAlignedBB mask, List list, Entity e) {
        setBlockBoundsBasedOnState(w, x, y, z);
        super.addCollisionBoxesToList(w, x, y, z, mask, list, e);
    }

    @Override
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        updateBlockBounds(world, x, y, z);
        return AxisAlignedBB.getBoundingBox(
                x + this.minX, y + this.minY, z + this.minZ,
                x + this.maxX, y + this.maxY, z + this.maxZ);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        updateBlockBounds(world, x, y, z);
    }

    private void updateBlockBounds(IBlockAccess world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityTuboUniversal) {
            TileEntityTuboUniversal tubo = (TileEntityTuboUniversal) te;
            float minX = minTubo, minY = minTubo, minZ = minTubo;
            float maxX = maxTubo, maxY = maxTubo, maxZ = maxTubo;
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                if (tubo.modos[dir.ordinal()] != ModoConexao.NENHUM) {
                    switch (dir) {
                        case DOWN: minY = 0.0F; break;
                        case UP: maxY = 1.0F; break;
                        case NORTH: minZ = 0.0F; break;
                        case SOUTH: maxZ = 1.0F; break;
                        case WEST: minX = 0.0F; break;
                        case EAST: maxX = 1.0F; break;
                    }
                }
            }
            this.setBlockBounds(minX, minY, minZ, maxX, maxY, maxZ);
        } else {
            this.setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    @Override
    public MovingObjectPosition collisionRayTrace(World w, int x, int y, int z, Vec3 start, Vec3 end) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityTuboUniversal)) {
            return super.collisionRayTrace(w, x, y, z, start, end);
        }
        TileEntityTuboUniversal tubo = (TileEntityTuboUniversal) te;

        MovingObjectPosition bestHit = null;
        double bestDist = Double.MAX_VALUE;

        MovingObjectPosition mopCentro = testHit(HITBOXES[0], 7, x, y, z, start, end);
        if (mopCentro != null) {
            bestHit = mopCentro;
            bestDist = mopCentro.hitVec.squareDistanceTo(start);
        }

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            int dirIndex = dir.ordinal();
            if (tubo.modos[dirIndex] != ModoConexao.NENHUM) {
                MovingObjectPosition mopBocal = testHit(HITBOXES[dirIndex + 1], dirIndex, x, y, z, start, end);
                if (mopBocal != null) {
                    double dist = mopBocal.hitVec.squareDistanceTo(start);
                    if (dist < bestDist) {
                        bestHit = mopBocal;
                        bestDist = dist;
                    }
                }
            }
        }
        return bestHit;
    }

    private MovingObjectPosition testHit(AxisAlignedBB aabb, int subHit, int x, int y, int z, Vec3 start, Vec3 end) {
        MovingObjectPosition mop = aabb.getOffsetBoundingBox(x, y, z).calculateIntercept(start, end);
        if (mop != null) {
            mop.subHit = subHit;
            mop.blockX = x;
            mop.blockY = y;
            mop.blockZ = z;
        }
        return mop;
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
        if (w.isRemote) return true;

        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityTuboUniversal)) return false;

        TileEntityTuboUniversal tubo = (TileEntityTuboUniversal) te;
        ItemStack heldItem = player.getHeldItem();

        if (heldItem != null && heldItem.getItem() == Item.getItemFromBlock(this)) {
            return false;
        }

        if (heldItem != null && heldItem.getItem() instanceof ItemOmniTool) {
            Vec3 eye = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
            Vec3 look = player.getLook(1.0F);
            Vec3 fim = eye.addVector(look.xCoord * 5, look.yCoord * 5, look.zCoord * 5);
            MovingObjectPosition mop = this.collisionRayTrace(w, x, y, z, eye, fim);
            if (mop != null) {
                if (mop.subHit >= 0 && mop.subHit < 6) {
                    tubo.usarOmniTool(mop.subHit);
                } else {
                    tubo.restaurarConexoesOmniTool();
                }
            }
            return true;
        }

        if (isWrench(heldItem)) {
            tubo.toggleModoEnergia();
            return true;
        }

        boolean chaveRede = false;
        if (heldItem != null && heldItem.getItem() == Items.diamond_sword) {
            int nivel = EnchantmentHelper.getEnchantmentLevel(Enchantment.sharpness.effectId, heldItem);
            chaveRede = (nivel == 1 || nivel == 2);
        }

        Vec3 eye = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        Vec3 look = player.getLook(1.0F);
        Vec3 end = eye.addVector(look.xCoord * 5, look.yCoord * 5, look.zCoord * 5);
        MovingObjectPosition mop = this.collisionRayTrace(w, x, y, z, eye, end);

        if (mop == null) return false;

        if (mop.subHit >= 0 && mop.subHit < 6) {
            int ladoClicado = mop.subHit;
            ModoConexao modoAtual = tubo.modos[ladoClicado];
            if (modoAtual != null && modoAtual.isBocal()) {
                if (heldItem != null && (heldItem.getItem() == Items.dye
                        || heldItem.getItem() == Item.getItemFromBlock(Blocks.wool))) {
                    tubo.alternarCanal(ladoClicado, heldItem.getItemDamage());
                    return true;
                }
                if (heldItem != null && heldItem.getItem() == Items.redstone) {
                    tubo.ciclarPrioridade(ladoClicado);
                    return true;
                }
                if (heldItem != null && heldItem.getItem() == Items.glowstone_dust) {
                    tubo.reduzirPrioridade(ladoClicado);
                    return true;
                }
                if (heldItem != null && heldItem.getItem() == Items.paper) {
                    tubo.ciclarRetencao(ladoClicado);
                    return true;
                }
                if (chaveRede) {
                    tubo.alternarModoOverall(ladoClicado);
                    return true;
                }
                if (player.isSneaking()) {
                    player.openGui(TuboRapido.instance, TuboRapido.GUI_ID_MENU + ladoClicado, w, x, y, z);
                } else {
                    tubo.proximoModo(ladoClicado);
                }
                return true;
            }
        }
        return true;
    }

    private boolean isWrench(ItemStack is) {
        if (is == null) return false;
        String name = is.getItem().getClass().getName().toLowerCase();
        return name.contains("wrench") || name.contains("chave") || name.contains("screwdriver");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        String base = TuboRapido.MODID + ":tuboUniversal_";
        this.texturaCorpo = reg.registerIcon(base + "corpo");
        this.texturaCorpoAtivo = reg.registerIcon(base + "corpo_ativo");
        this.texturaNucleo = reg.registerIcon(base + "nucleo");
        this.texturaNucleoAtivo = reg.registerIcon(base + "nucleo_ativo");
        this.texturaAnel = reg.registerIcon(base + "anel");
        this.texturaAnelOverall = reg.registerIcon(base + "anel_overall");
        this.texturaEntrada = reg.registerIcon(base + "entrada");
        this.texturaSaida = reg.registerIcon(base + "saida");
        this.texturaEntradaSaida = reg.registerIcon(base + "entrada_saida");
        this.texturaEntradaOverall = reg.registerIcon(base + "entrada_overall");
        this.texturaSaidaOverall = reg.registerIcon(base + "saida_overall");
        this.texturaEntradaSaidaOverall = reg.registerIcon(base + "entrada_saida_overall");
    }

    @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int side, int meta) { return this.texturaCorpo; }
    @Override @SideOnly(Side.CLIENT) public IIcon getTexturaCorpo() { return this.texturaCorpo; }
    @Override @SideOnly(Side.CLIENT) public IIcon getTexturaCorpoAtivo() { return this.texturaCorpoAtivo; }
    @Override @SideOnly(Side.CLIENT) public IIcon getTexturaNucleo() { return this.texturaNucleo; }
    @Override @SideOnly(Side.CLIENT) public IIcon getTexturaNucleoAtivo() { return this.texturaNucleoAtivo; }
    @Override @SideOnly(Side.CLIENT) public IIcon getTexturaAnel() { return this.texturaAnel; }
    @Override @SideOnly(Side.CLIENT) public IIcon getTexturaAnelOverall() { return this.texturaAnelOverall; }
    @Override @SideOnly(Side.CLIENT) public IIcon getTexturaEntrada() { return this.texturaEntrada; }
    @Override @SideOnly(Side.CLIENT) public IIcon getTexturaSaida() { return this.texturaSaida; }
    @Override @SideOnly(Side.CLIENT) public IIcon getTexturaEntradaSaida() { return this.texturaEntradaSaida; }
    @Override @SideOnly(Side.CLIENT) public IIcon getTexturaEntradaOverall() { return this.texturaEntradaOverall; }
    @Override @SideOnly(Side.CLIENT) public IIcon getTexturaSaidaOverall() { return this.texturaSaidaOverall; }
    @Override @SideOnly(Side.CLIENT) public IIcon getTexturaEntradaSaidaOverall() { return this.texturaEntradaSaidaOverall; }
}