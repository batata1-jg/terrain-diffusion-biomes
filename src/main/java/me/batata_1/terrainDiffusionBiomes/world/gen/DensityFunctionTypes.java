//package me.batata_1.terrainDiffusionBiomes.world.gen;
//
//import com.github.xandergos.terraindiffusionmc.config.TerrainDiffusionConfig;
//import com.github.xandergos.terraindiffusionmc.pipeline.LocalTerrainProvider;
//import com.github.xandergos.terraindiffusionmc.world.HeightConverter;
//import com.mojang.serialization.MapCodec;
//import net.minecraft.util.dynamic.CodecHolder;
//import net.minecraft.world.gen.densityfunction.DensityFunction;
//
//
//public class DensityFunctionTypes {
//
//    public static class ContinentalnessDensity implements DensityFunction {
//        public static final MapCodec<ContinentalnessDensity> CODEC =
//                MapCodec.unit(ContinentalnessDensity::new);
//
//        public static final CodecHolder<ContinentalnessDensity> CODEC_HOLDER = CodecHolder.of(CODEC);
//
//        @Override
//        public double sample(DensityFunction.NoisePos pos) {
//            return compute(pos);
//        }
//
//        public double compute(DensityFunction.NoisePos context) {
//            int x = context.blockX();
//            int z = context.blockZ();
//            int y = context.blockY();
//
//            int tileSize = TerrainDiffusionConfig.tileSize();
//            int tileShift = Integer.numberOfTrailingZeros(tileSize);
//
//            int tileX = x >> tileShift;
//            int tileZ = z >> tileShift;
//
//            int blockStartX = tileX << tileShift;
//            int blockStartZ = tileZ << tileShift;
//            int blockEndX = blockStartX + tileSize;
//            int blockEndZ = blockStartZ + tileSize;
//
//            LocalTerrainProvider.HeightmapData data = LocalTerrainProvider.getInstance().fetchHeightmap(blockStartZ, blockStartX, blockEndZ, blockEndX);
//            if (data == null || data.heightmap == null) {
//                return -y;
//            }
//
//            int localX = Math.max(0, Math.min(data.width  - 1, x - blockStartX));
//            int localZ = Math.max(0, Math.min(data.height - 1, z - blockStartZ));
//
//            int targetHeight = HeightConverter.convertToMinecraftHeight(data.heightmap[localZ][localX]);
//            return targetHeight - y;
//        }
//
//        @Override
//        public void fill(double[] densities, DensityFunction.EachApplier applier) {
//            applier.fill(densities, this);
//        }
//
//        @Override
//        public DensityFunction apply(DensityFunction.DensityFunctionVisitor visitor) {
//            return visitor.apply(this);
//        }
//
//        @Override
//        public double minValue() {
//            return -2;
//        }
//
//        @Override
//        public double maxValue() {
//            return 2;
//        }
//
//        @Override
//        public CodecHolder<? extends DensityFunction> getCodecHolder() {
//            return CODEC_HOLDER;
//        }
//    }
//}
