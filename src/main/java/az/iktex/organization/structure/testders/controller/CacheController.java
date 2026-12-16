package az.iktex.organization.structure.testders.controller;


import io.swagger.v3.oas.annotations.Hidden;
import az.iktex.organization.structure.testders.response.CacheStatsResponse;
import az.iktex.organization.structure.testders.response.RegionStats;
import jakarta.persistence.Cache;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.CacheRegionStatistics;
import org.hibernate.stat.Statistics;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.function.EntityResponse;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

@RequestMapping("/api/cache")
@Hidden
@RestController
public class CacheController {
    private EntityManagerFactory emf;

    public CacheController(EntityManagerFactory emf) {
        this.emf = emf;
    }



    @GetMapping("/stats")
    public ResponseEntity<CacheStatsResponse> getStats() {
        Statistics s = emf.unwrap(SessionFactory.class).getStatistics();

        Map<String, RegionStats> regions= new LinkedHashMap<>();
        for (String name : s.getSecondLevelCacheRegionNames()) {
            CacheRegionStatistics r = s.getCacheRegionStatistics(name);
            regions.put(name, new RegionStats(
                    r.getHitCount(), r.getMissCount(), r.getPutCount(), r.getElementCountInMemory()));
        }

        return ResponseEntity.ok(new CacheStatsResponse(
                s.getSecondLevelCacheHitCount(),
                s.getSecondLevelCacheMissCount(),
                s.getSecondLevelCachePutCount(),
                s.getQueryCacheHitCount(),
                s.getQueryCacheMissCount(),
                regions));
    }

    @DeleteMapping("")
    public ResponseEntity<Void> clearCache() {
        emf.getCache().evictAll();
        return ResponseEntity.noContent().build();
    }
    @DeleteMapping("/{region}")
    public ResponseEntity<Void> clearRegionCache(@PathVariable String region) {
        emf.unwrap(SessionFactory.class).getCache().evictRegion(region);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/stats")
    public ResponseEntity<Void > clearStats(){
        Statistics s = emf.unwrap(SessionFactory.class).getStatistics();
        s.clear();
        return ResponseEntity.noContent().build();


    }



}

