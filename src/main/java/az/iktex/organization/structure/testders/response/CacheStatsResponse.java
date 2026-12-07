package az.iktex.organization.structure.testders.response;

import java.util.Map;

public record CacheStatsResponse(
        long secondLevelCacheHitCount,
        long secondLevelCacheMissCount,
        long secondLevelCachePutCount,
        long queryCacheHitCount,
        long queryCacheMissCount,
        Map<String, RegionStats> regions) {}
