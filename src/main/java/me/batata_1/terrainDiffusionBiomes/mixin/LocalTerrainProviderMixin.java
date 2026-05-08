//package me.batata_1.terrainDiffusionBiomes.mixin;
//
//import com.github.xandergos.terraindiffusionmc.pipeline.LocalTerrainProvider;
//import com.github.xandergos.terraindiffusionmc.pipeline.WorldPipeline;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.spongepowered.asm.mixin.Final;
//import org.spongepowered.asm.mixin.Mixin;
//import org.spongepowered.asm.mixin.Shadow;
//import org.spongepowered.asm.mixin.Unique;
//import org.spongepowered.asm.mixin.injection.At;
//import org.spongepowered.asm.mixin.injection.Inject;
//import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//
//@Mixin( LocalTerrainProvider.class )
//public abstract class LocalTerrainProviderMixin {
//
//    @Unique
//    private static Logger LOG = LoggerFactory.getLogger(LocalTerrainProvider.class);
//
//    @Shadow @Final private WorldPipeline pipeline;
//
//    @Unique
//    public WorldPipeline getPipeline() {
//        return this.pipeline;
//    }
//
//    @Inject(method = "fetchHeightmap", at = @At("HEAD"))
//    public void hmapMixin(int i1, int j1, int i2, int j2, CallbackInfoReturnable<LocalTerrainProvider.HeightmapData> cir) {
//        LOG.info("testeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee297u6bvy2486gy289457686fgy23459-8y6mnfg-82y4589-2gmfn289-4ymg-892y4-" +
//                "425" +
//                "2345" +
//                "6" +
//                "2456" +
//                "bv234" +
//                "5bgv67" +
//                "34w" +
//                "5673w" +
//                "467" +
//                "h35" +
//                "467hn" +
//                "e4578" +
//                "nm3b567m35e678ejh5768ne5b6e7ghe56nb846758nb" +
//                "4567" +
//                "84" +
//                "5678" +
//                "bmn467nb8m36578nb3578bu567uenbr67u4n67ubeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee");
//    }
//
//}
