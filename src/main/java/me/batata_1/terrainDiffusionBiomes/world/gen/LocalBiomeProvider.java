//package me.batata_1.terrainDiffusionBiomes.world.gen;
//
//import com.github.xandergos.terraindiffusionmc.infinitetensor.FloatTensor;
//import com.github.xandergos.terraindiffusionmc.pipeline.*;
//import com.github.xandergos.terraindiffusionmc.world.WorldScaleManager;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//
//import java.util.Iterator;
//import java.util.LinkedHashMap;
//import java.util.Map;
//import java.util.concurrent.*;
//
//import static com.github.xandergos.terraindiffusionmc.pipeline.LocalTerrainProvider.*;
//
//
//public final class LocalBiomeProvider {
//    private static final Logger LOG = LoggerFactory.getLogger(com.github.xandergos.terraindiffusionmc.pipeline.LocalTerrainProvider.class);
//    private static final float NATIVE_RESOLUTION = WorldPipelineModelConfig.nativeResolution();
//    private static final FastNoiseLite ELEV_NOISE_COARSE = makeFnl(99999, 0.041666668F, 3, 2.0F, 0.5F);
//    private static final FastNoiseLite ELEV_NOISE_FINE = makeFnl(88888, 0.16666667F, 2, 2.0F, 0.6F);
//    private static final int MAX_CACHE_SIZE = 64;
//    private static final Object CACHE_LOCK = new Object();
//    private static final Map<String, BiomemapData> CACHE = new LinkedHashMap<>(16, 0.75F, true);
//    private static final Map<String, Future<BiomemapData>> PENDING = new ConcurrentHashMap<>();
//    private static final ExecutorService INFERENCE_EXECUTOR = Executors.newSingleThreadExecutor((r) -> {
//        Thread t = new Thread(r, "terrain-diffusion-biomes-inference");
//        t.setDaemon(true);
//        return t;
//    });
//
//    private static FastNoiseLite makeFnl(int seed, float freq, int oct, float lac, float gain) {
//        FastNoiseLite fnl = new FastNoiseLite(seed);
//        fnl.SetNoiseType(FastNoiseLite.NoiseType.Perlin);
//        fnl.SetFrequency(freq);
//        fnl.SetFractalType(FastNoiseLite.FractalType.FBm);
//        fnl.SetFractalOctaves(oct);
//        fnl.SetFractalLacunarity(lac);
//        fnl.SetFractalGain(gain);
//        return fnl;
//    }
//
//    public static void clearCache() {
//        synchronized(CACHE_LOCK) {
//            CACHE.clear();
//        }
//
//        PENDING.clear();
//    }
//
//    public static float[][] getPipelineData(int i1, int j1, int i2, int j2, boolean withClimate) throws Exception {
//        return (float[][])submitToInferenceThread(() -> {
//            return getInstance().getPipeline().get(i1, j1, i2, j2, withClimate);
//        });
//    }
//
//    public static FloatTensor getPipelineCoarse(int ci0, int cj0, int ci1, int cj1) throws Exception {
//        return (FloatTensor)submitToInferenceThread(() -> {
//            return getInstance().getPipeline().getCoarseSlice(ci0, cj0, ci1, cj1);
//        });
//    }
//
//    private static <T> T submitToInferenceThread(Callable<T> task) throws Exception {
//        return INFERENCE_EXECUTOR.submit(task).get();
//    }
//
//    public BiomemapData fetchHeightmap(int i1, int j1, int i2, int j2) {
//        String key = "" + i1 + "," + j1 + "," + i2 + "," + j2;
//        synchronized(CACHE_LOCK) {
//            BiomemapData cached = CACHE.get(key);
//            if (cached != null) {
//                return cached;
//            }
//        }
//
//        int scale = WorldScaleManager.getCurrentScale();
//        FutureTask<BiomemapData> task = new FutureTask<>(() -> {
//            long computedWindowCountBefore = getInstance().getPipeline().getTotalComputedWindowCount();
//            BiomemapData data = scale <= 1 ? this.handle1x(i1, j1, i2, j2) : this.handleUpsampled(i1, j1, i2, j2, scale);
//            long computedWindowCountAfter = getInstance().getPipeline().getTotalComputedWindowCount();
//            long newlyComputedWindowCount = computedWindowCountAfter - computedWindowCountBefore;
//            int regionWidth = j2 - j1;
//            int regionHeight = i2 - i1;
//            LOG.info("Terrain Diffusion Biomes ({}) finished generating region {}x{} ({} newly computed windows)", new Object[]{OnnxModel.getResolvedInferenceProvider(), regionWidth, regionHeight, newlyComputedWindowCount});
//            synchronized(CACHE_LOCK) {
//                CACHE.put(key, data);
//                evictLruTo(64);
//            }
//
//            PENDING.remove(key);
//            return data;
//        });
//        Future<BiomemapData> existing = PENDING.putIfAbsent(key, task);
//        FutureTask<BiomemapData> toRun = existing == null ? task : (FutureTask)existing;
//        if (existing == null) {
//            int regionWidth = j2 - j1;
//            int regionHeight = i2 - i1;
//            LOG.info("Terrain Diffusion Biomes ({}) uncached region requested: ({}, {})-({}, {}) size {}x{}", new Object[]{OnnxModel.getResolvedInferenceProvider(), j1, i1, j2, i2, regionWidth, regionHeight});
//            INFERENCE_EXECUTOR.submit(toRun);
//        }
//
//        try {
//            return toRun.get();
//        } catch (Exception var12) {
//            Exception e = var12;
//            PENDING.remove(key);
//            throw new RuntimeException("Terrain tile failed: " + key, e);
//        }
//    }
//
//    private static void evictLruTo(int maxSize) {
//        Iterator<Map.Entry<String, BiomemapData>> it = CACHE.entrySet().iterator();
//
//        while(CACHE.size() > maxSize && it.hasNext()) {
//            it.next();
//            it.remove();
//        }
//
//    }
//
//    private BiomemapData handle1x(int i1, int j1, int i2, int j2) {
//        int H = i2 - i1;
//        int W = j2 - j1;
//        float[] elevPadded = LocalTerrainProvider.getInstance().getPipeline().get(i1 - 1, j1 - 1, i2 + 1, j2 + 1, false)[0];
//        float[][] out = LocalTerrainProvider.getInstance().getPipeline().get(i1, j1, i2, j2, true);
//        float[] elevFlat = out[0];
//        float[] climate = out[1];
//        float[] resNativeFlat = LocalTerrainProvider.getInstance().getPipeline().getResidualSlice(i1,j1,i2,j2);
//        float[] resPadded = LocalTerrainProvider.getInstance().getPipeline().getResidualSlice(i1 - 1, j1 - 1, i2 + 1, j2 + 1);
//        float[] transformedClimateVariables = ClimateVariableTransform.transform(elevFlat,elevPadded,climate,resNativeFlat,resPadded,i1,j1,H,W,NATIVE_RESOLUTION);
//        return new BiomemapData(transformedClimateVariables,H,W);
//    }
//
//    private BiomemapData handleUpsampled(int i1, int j1, int i2, int j2, int scale) {
//        int H = i2 - i1;
//        int W = j2 - j1;
//        float pixelSizeM = NATIVE_RESOLUTION / (float)scale;
//        int i1n = Math.floorDiv(i1, scale);
//        int j1n = Math.floorDiv(j1, scale);
//        int i2n = -Math.floorDiv(-i2, scale);
//        int j2n = -Math.floorDiv(-j2, scale);
//        int i1p = i1n - 2;
//        int j1p = j1n - 2;
//        int i2p = i2n + 2;
//        int j2p = j2n + 2;
//        int nH = i2p - i1p;
//        int nW = j2p - j1p;
//        float[][] out = LocalTerrainProvider.getInstance().getPipeline().get(i1p, j1p, i2p, j2p, true);
//        float[] resNativeFlat = LocalTerrainProvider.getInstance().getPipeline().getResidualSlice(i1p,j1p,i2p,j2p);
//        float[] elevNativeFlat = out[0];
//        float[] climateNativeFlat = out[1];
//        float[][] elevNative2D = to2D(elevNativeFlat, nH, nW);
//        float[][] resNative2D = to2D(resNativeFlat,nH,nW);
//        float[][] elevUp = LaplacianUtils.bilinearResize(elevNative2D, nH * scale, nW * scale);
//        float[][] resUp = LaplacianUtils.bilinearResize(resNative2D,nH * scale,nW * scale);
//        int padUp = 2 * scale;
//        int offsetI = i1 - i1n * scale;
//        int offsetJ = j1 - j1n * scale;
//        int cropI1 = padUp + offsetI;
//        int cropJ1 = padUp + offsetJ;
//        float[] elevSmooth = cropFlat(elevUp, cropI1, cropJ1, H, W, nH * scale, nW * scale);
//        float[] elevPadded = cropFlat(elevUp, cropI1 - 1, cropJ1 - 1, H + 2, W + 2, nH * scale, nW * scale);
//        float[] resPadded = cropFlat(resUp,cropI1 - 1, cropJ1 - 1, H + 2, W + 2, nH * scale, nW * scale);
//        float[] resSmooth = cropFlat(resUp, cropI1, cropJ1, H, W, nH * scale, nW * scale);
//        float[] climate = upsampleClimate(climateNativeFlat, nH, nW, cropI1, cropJ1, H, W, scale, nH * scale, nW * scale);
//        float[] transformedClimateVariables = ClimateVariableTransform.transform(elevSmooth,elevPadded,climate,resSmooth,resPadded,i1,j1,H,W,pixelSizeM);
//        return new BiomemapData(transformedClimateVariables,H,W);
//    }
//
//    private float[] addElevationNoise(float[] elevSmooth, float[] elevPadded, int i1, int j1, int H, int W, float pixelSizeM) {
//        float[] slopeGradient = sobelGradient(elevPadded, H + 2, W + 2, H, W);
//        float[] elevOut = (float[])elevSmooth.clone();
//        float normFactor = 40.0F * pixelSizeM / NATIVE_RESOLUTION;
//        float ampC = 100.0F * pixelSizeM / NATIVE_RESOLUTION;
//        float ampF = 70.0F * pixelSizeM / NATIVE_RESOLUTION;
//
//        for(int r = 0; r < H; ++r) {
//            for(int c = 0; c < W; ++c) {
//                int idx = r * W + c;
//                float e = elevSmooth[idx];
//                if (!(e < 0.0F)) {
//                    float grad = slopeGradient[idx];
//                    float sf = Math.min(1.0F, grad / normFactor);
//                    sf = sf * sf * (float)Math.sqrt((double)sf);
//                    float nx = (float)(j1 + c);
//                    float ny = (float)(i1 + r);
//                    elevOut[idx] = e + ELEV_NOISE_COARSE.GetNoise(nx, ny) * ampC * sf + ELEV_NOISE_FINE.GetNoise(nx, ny) * ampF * sf;
//                }
//            }
//        }
//
//        return elevOut;
//    }
//
//    private static float[] sobelGradient(float[] padded, int pH, int pW, int H, int W) {
//        float[] SOBEL_X = new float[]{-1.0F, 0.0F, 1.0F, -2.0F, 0.0F, 2.0F, -1.0F, 0.0F, 1.0F};
//        float[] SOBEL_Y = new float[]{-1.0F, -2.0F, -1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 2.0F, 1.0F};
//        float[] result = new float[H * W];
//
//        for(int r = 0; r < H; ++r) {
//            for(int c = 0; c < W; ++c) {
//                float dx = 0.0F;
//                float dy = 0.0F;
//
//                for(int k = 0; k < 9; ++k) {
//                    float v = padded[(r + k / 3) * pW + c + k % 3];
//                    dx += v * SOBEL_X[k];
//                    dy += v * SOBEL_Y[k];
//                }
//
//                dx /= 8.0F;
//                dy /= 8.0F;
//                result[r * W + c] = (float)Math.sqrt((double)(dx * dx + dy * dy));
//            }
//        }
//
//        return result;
//    }
//
//    private static float[] upsampleClimate(float[] climNative, int nH, int nW, int cropI1, int cropJ1, int H, int W, int scale, int upH, int upW) {
//        if (climNative == null) {
//            return null;
//        } else {
//            float[] result = new float[4 * H * W];
//
//            for(int ch = 0; ch < 4; ++ch) {
//                float[][] chNative = new float[nH][nW];
//
//                for(int r = 0; r < nH; ++r) {
//                    System.arraycopy(climNative, ch * nH * nW + r * nW, chNative[r], 0, nW);
//                }
//
//                float[][] chUp = LaplacianUtils.bilinearResize(chNative, upH, upW);
//
//                for(int r = 0; r < H; ++r) {
//                    for(int c = 0; c < W; ++c) {
//                        result[ch * H * W + r * W + c] = chUp[cropI1 + r][cropJ1 + c];
//                    }
//                }
//            }
//
//            return result;
//        }
//    }
//
//    private static float[] cropFlat(float[][] src, int r0, int c0, int H, int W, int srcH, int srcW) {
//        float[] out = new float[H * W];
//
//        for(int r = 0; r < H; ++r) {
//            int sr = Math.max(0, Math.min(srcH - 1, r0 + r));
//
//            for(int c = 0; c < W; ++c) {
//                out[r * W + c] = src[sr][Math.max(0, Math.min(srcW - 1, c0 + c))];
//            }
//        }
//
//        return out;
//    }
//
//    private static float[][] to2D(float[] flat, int H, int W) {
//        float[][] a = new float[H][W];
//
//        for(int r = 0; r < H; ++r) {
//            System.arraycopy(flat, r * W, a[r], 0, W);
//        }
//
//        return a;
//    }
//
//
//    public static final class BiomemapData {
//        public final float[] climateVariables;
//        public final int width;
//        public final int height;
//
//        public BiomemapData(float[] climateVariables, int width, int height) {
//            this.climateVariables = climateVariables;
//            this.width = width;
//            this.height = height;
//        }
//    }
//}
